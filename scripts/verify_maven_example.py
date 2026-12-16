"""Launch the Maven example through an age-checking loopback mirror in CI."""
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
from threading import Thread
from urllib.error import HTTPError

from scripts.verify_runtime_dependency_age import MAVEN_CENTRAL, open_metadata, verify_age


def artifact_path(path):
    if not re.fullmatch(r"/[A-Za-z0-9._+/-]+", path) or ".." in path:
        raise ValueError("Invalid Maven path")
    return re.sub(r"\.(md5|sha1|sha256|sha512)$", "", path)


class CentralMirror(BaseHTTPRequestHandler):
    """Serve only fixed Central paths, checking publication dates before forwarding bytes."""

    def do_GET(self):
        self.forward(True)

    def do_HEAD(self):
        self.forward(False)

    def forward(self, body):
        try:
            artifact = artifact_path(self.path)
            with open_metadata(MAVEN_CENTRAL + self.path, "GET" if body else "HEAD") as response:
                if artifact == self.path:
                    verify_age(artifact, response.headers)
                self.send_response(200)
                if response.headers.get("Content-Length"):
                    self.send_header("Content-Length", response.headers["Content-Length"])
                self.end_headers()
                if body:
                    shutil.copyfileobj(response, self.wfile)
        except HTTPError as error:
            self.send_error(error.code)
        except (SystemExit, ValueError, TypeError) as error:
            self.send_error(403, str(error))


@contextmanager
def mirror():
    with ThreadingHTTPServer(("127.0.0.1", 0), CentralMirror) as server:
        thread = Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            yield f"http://127.0.0.1:{server.server_port}"
        finally:
            server.shutdown()
            thread.join()


def run(project, version):
    with tempfile.TemporaryDirectory() as temp, mirror() as url:
        settings = Path(temp) / "settings.xml"
        settings.write_text(f"""<settings><mirrors><mirror>
          <id>verified-central</id><mirrorOf>*</mirrorOf><url>{url}</url>
        </mirror></mirrors></settings>""", encoding="utf-8")
        return subprocess.run([shutil.which("mvn"), "-B", "-ntp", "-s", str(settings),
                               f"-Dsnapfx.version={version}", "compile", "javafx:run"],
                              cwd=project, check=True, timeout=600, env={**os.environ, "SNAPFX_SMOKE": "1"},
                              stdout=subprocess.PIPE, text=True, errors="replace")


if __name__ == "__main__":
    print(run(*sys.argv[1:]).stdout)
