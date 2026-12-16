"""Build and smoke-test the same standalone ZIPs provided to documentation readers."""
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile
from xml.etree import ElementTree

from scripts.package_examples import ROOT, PROJECTS, DOWNLOADS, package
from scripts.verify_maven_example import run as run_maven


def verify():
    pom = ROOT / "snapfx-core/build/publications/mavenJava/pom-default.xml"
    version = ElementTree.parse(pom).findtext("{*}version")
    if not version:
        raise ValueError("Publish snapfx-core to Maven Local first")
    with tempfile.TemporaryDirectory() as temp:
        for name in PROJECTS:
            directory = Path(temp) / name
            with ZipFile(package(name, DOWNLOADS)) as archive:
                archive.extractall(directory)
            if name == "maven":
                result = run_maven(directory, version)
            else:
                wrapper = directory / ("gradlew.bat" if os.name == "nt" else "gradlew")
                wrapper.chmod(0o755)
                result = subprocess.run([str(wrapper), "run", f"-PsnapfxVersion={version}"], cwd=directory,
                                        env={**os.environ, "SNAPFX_SMOKE": "1"}, check=True, timeout=360,
                                        stdout=subprocess.PIPE, text=True, errors="replace")
            print(result.stdout)
            expected = "Verified FXML lifecycle" if name == "fxml" else "Verified editor workspace"
            if expected not in result.stdout:
                raise RuntimeError(f"{name} exited without exercising its workspace")


if __name__ == "__main__":
    verify()
