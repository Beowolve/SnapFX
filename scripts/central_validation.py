"""Verify a signed Maven Local publication and request manual Central validation only."""
import argparse
from base64 import b64encode
from hashlib import new as digest
from http.client import HTTPException, HTTPSConnection
from io import BytesIO
import json
import os
from pathlib import Path
import re
import subprocess
import time
from urllib.parse import urlencode
from uuid import UUID, uuid4
from xml.etree import ElementTree
from zipfile import ZipFile, ZIP_DEFLATED

ARTIFACT = Path("org/snapfx/snapfx-core")
SUFFIXES = (".pom", ".jar", "-sources.jar", "-javadoc.jar", ".module")
API = "/api/v1/publisher/"


def verify_signature(file, fingerprint):
    result = subprocess.run(["gpg", "--batch", "--no-auto-key-retrieve", "--status-fd=1",
                             "--verify", str(file) + ".asc", str(file)],
                            check=True, stdout=subprocess.PIPE, text=True)
    valid = [line.split()[-1] for line in result.stdout.splitlines()
             if line.startswith("[GNUPG:] VALIDSIG ")]
    if valid != [fingerprint] or re.search(r"\[GNUPG:\] (EXPKEYSIG|EXPSIG|REVKEYSIG)", result.stdout):
        raise ValueError(f"Unexpected or expired signer for {file.name}")


def check_version(version):
    if not re.fullmatch(r"\d+\.\d+\.\d+(?:[-.][A-Za-z0-9]+)*", version) or version.endswith("-SNAPSHOT"):
        raise ValueError("Expected a non-snapshot jgitver version")


def build_bundle(repo, fingerprint):
    poms = list((repo / ARTIFACT).glob("*/*.pom"))
    if len(poms) != 1:
        raise ValueError("Expected one isolated snapfx-core publication")
    pom = ElementTree.parse(poms[0])
    version = poms[0].parent.name
    check_version(version)
    if [pom.findtext("{*}" + key) for key in ("groupId", "artifactId", "version")] != [
            "org.snapfx", "snapfx-core", version]:
        raise ValueError("Unexpected publication coordinates")
    entries = {}
    for suffix in SUFFIXES:
        file = poms[0].parent / f"snapfx-core-{version}{suffix}"
        verify_signature(file, fingerprint)
        name = file.relative_to(repo).as_posix()
        entries[name] = file.read_bytes()
        entries[name + ".asc"] = Path(str(file) + ".asc").read_bytes()
        for algorithm in ("md5", "sha1", "sha256", "sha512"):
            entries[name + "." + algorithm] = digest(algorithm, entries[name], usedforsecurity=False).hexdigest().encode()
    return version, entries


def forbidden_hint(body):
    """Only return fixed labels. Portal or proxy responses can echo credentials."""
    text = body.lower()
    if b"request blocked" in text or b"ip has been blocked" in text:
        return "request blocked"
    if b"namespace" in text:
        return "namespace mentioned"
    if any(term in text for term in (b"invalid token", b"expired token", b"invalid credentials",
                                     b"invalid user token", b"token expired")):
        return "credentials rejected"
    if b"<html" in text:
        return "HTML error page"
    return "unspecified denial"


def request(method, path, body=None, content_type=None):
    raw = os.environ["MAVEN_CENTRAL_USERNAME"] + ":" + os.environ["MAVEN_CENTRAL_PASSWORD"]
    headers = {"Authorization": "Bearer " + b64encode(raw.encode()).decode(),
               "User-Agent": "SnapFX-Central-Validation/1.0 (+https://github.com/Beowolve/SnapFX)"}
    if content_type:
        headers["Content-Type"] = content_type
    connection = HTTPSConnection("central.sonatype.com", timeout=90)
    try:
        connection.request(method, API + path, body, headers)
        response = connection.getresponse()
        if response.status not in (200, 201):
            hint = f" ({forbidden_hint(response.read(8192))})" if response.status == 403 else ""
            raise RuntimeError(f"Central {path.split('?')[0]} returned HTTP {response.status}{hint}. "
                               "Check the Portal before retrying.")
        return response.read()
    finally:
        connection.close()


def stable_tag(tag):
    return bool(re.fullmatch(r"v[1-9][0-9]*\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)", tag))


def public_file(version, suffix):
    """Read from the public repository without Portal credentials."""
    check_version(version)
    path = f"/maven2/{ARTIFACT.as_posix()}/{version}/snapfx-core-{version}{suffix}"
    connection = HTTPSConnection("repo.maven.apache.org", timeout=30)
    try:
        connection.request("GET", path, headers={"User-Agent": "SnapFX-Release/1.0"})
        response = connection.getresponse()
        if response.status == 404:
            return None
        if response.status != 200:
            raise RuntimeError(f"Public Maven Central returned HTTP {response.status} for {path}")
        return response.read()
    finally:
        connection.close()


def wait_for_public(tag, expected, attempts=60):
    """Require every public file to match the verified deployment before announcing it."""
    if not stable_tag(tag) or set(expected) != set(SUFFIXES):
        raise ValueError("Expected a stable tag and the complete deployment manifest")
    pending = list(SUFFIXES)
    for attempt in range(attempts):
        if attempt:
            time.sleep(60)
        while pending:
            suffix = pending[0]
            try:
                content = public_file(tag[1:], suffix)
            except (OSError, HTTPException) as error:
                print(f"Retrying public download after {type(error).__name__}", flush=True)
                break
            if content is None:
                print(f"Waiting for {tag} on Maven Central ({suffix})", flush=True)
                break
            if digest("sha256", content).hexdigest() != expected[suffix]:
                raise ValueError(f"Public {suffix} differs from the verified deployment")
            pending.pop(0)
        if not pending:
            return
    raise TimeoutError("Check manual Central approval and retry only the failed jobs.")


def upload(version, entries, release_tag=None):
    if release_tag is not None and (not stable_tag(release_tag) or release_tag != f"v{version}"):
        raise ValueError("Stable tag must match the signed core version")
    deployment_name = f"SnapFX release {release_tag}" if release_tag else f"SnapFX validation only {version}"
    data = BytesIO()
    with ZipFile(data, "w", ZIP_DEFLATED) as archive:
        for name, content in entries.items():
            archive.writestr(name, content)
    boundary = uuid4().hex
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="bundle"; filename="bundle.zip"\r\n'
            'Content-Type: application/octet-stream\r\n\r\n').encode()
    body += data.getvalue() + f"\r\n--{boundary}--\r\n".encode()
    query = urlencode({"publishingType": "USER_MANAGED", "name": deployment_name})
    result = request("POST", "upload?" + query, body, "multipart/form-data; boundary=" + boundary)
    return str(UUID(result.decode().strip()))


def wait_for_validation(deployment, attempts=60):
    for attempt in range(attempts):
        if attempt:
            time.sleep(10)
        status = json.loads(request("POST", "status?id=" + deployment))
        state = status["deploymentState"]
        if status["deploymentId"] != deployment:
            raise RuntimeError("Unexpected deployment ID")
        if state == "VALIDATED":
            return
        if state not in ("PENDING", "VALIDATING"):
            raise RuntimeError(f"Unexpected Central status {state}. Inspect the deployment in the Portal.")
        print(f"Central status {state}", flush=True)
    raise TimeoutError("Validation timed out. Inspect the existing deployment before retrying.")


def report(message):
    print(message, flush=True)
    if os.getenv("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            summary.write(message + "\n\n")


def fetch_existing(deployment, version, destination, fingerprint):
    """Fetch only the signed runtime JAR from an already validated deployment."""
    deployment = str(UUID(deployment))
    check_version(version)
    wait_for_validation(deployment)
    path = ARTIFACT / version / f"snapfx-core-{version}.jar"
    jar = destination / path
    jar.parent.mkdir(parents=True, exist_ok=True)
    for suffix in ("", ".asc"):
        content = request("GET", f"deployment/{deployment}/download/{path.as_posix()}{suffix}")
        Path(str(jar) + suffix).write_bytes(content)
    verify_signature(jar, fingerprint)
    report(f"Verified the signed {jar.name} from deployment {deployment}. No upload requested.")


def validate(version, entries, destination, release_tag=None):
    deployment = upload(version, entries, release_tag)
    instruction = ("Approve only after the validation job passes and the public download check starts." if release_tag else
                   "**Drop** this rehearsal after review.")
    report(f"**org.snapfx:snapfx-core:{version}** — deployment \x60{deployment}\x60. "
           f"[Open Central](https://central.sonatype.com/publishing). {instruction}")
    wait_for_validation(deployment)
    report("**VALIDATED** — manual review required. No publication requested.")
    for name, expected in entries.items():
        if not name.endswith(SUFFIXES):
            continue
        actual = request("GET", f"deployment/{deployment}/download/{name}")
        if actual != expected:
            raise ValueError(f"Central download differs from the signed file: {name}")
        target = destination / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(actual)
    report("All five downloaded artifacts match their verified originals.")
    if release_tag and os.getenv("GITHUB_OUTPUT"):
        base = f"{ARTIFACT.as_posix()}/{version}/snapfx-core-{version}"
        hashes = {suffix: digest("sha256", entries[base + suffix]).hexdigest() for suffix in SUFFIXES}
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            print("hashes=" + json.dumps(hashes), file=output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("fingerprint")
    parser.add_argument("destination", type=Path)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument("--repository", type=Path)
    source.add_argument("--existing", nargs=2, metavar=("DEPLOYMENT", "VERSION"))
    parser.add_argument("--release-tag")
    args = parser.parse_args()
    if args.release_tag and args.existing:
        parser.error("--release-tag requires --repository")
    if args.existing:
        deployment, version = args.existing
        fetch_existing(deployment, version, args.destination, args.fingerprint)
    else:
        version, entries = build_bundle(args.repository, args.fingerprint)
        validate(version, entries, args.destination, args.release_tag)
    if os.getenv("GITHUB_ENV"):
        jar = args.destination / ARTIFACT / version / f"snapfx-core-{version}.jar"
        with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as env:
            env.write(f"VALIDATED_CORE_JAR={jar}\n")
