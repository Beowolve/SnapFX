"""Verify documentation before a stable release and before switching GitHub Pages."""
import json
import os
from pathlib import Path
import re
import sys
from xml.etree import ElementTree
from zipfile import BadZipFile, ZipFile

from scripts.central_validation import stable_tag
from scripts.package_examples import PROJECTS
from scripts.release_demos import release


def pom_version(source):
    return ElementTree.parse(source).findtext("{*}properties/{*}snapfx.version")


def documented_version(root):
    version = pom_version(root / "examples/editor/pom.xml")
    if not version or not stable_tag("v" + version):
        raise ValueError("Expected a stable SnapFX version in examples/editor/pom.xml")
    return version


def candidate(root, tag):
    if not stable_tag(tag):
        return None
    version = documented_version(root)
    if tag != "v" + version:
        raise ValueError(f"{tag} does not match the documented version {version}")
    notes = (root / "CHANGELOG.md").read_text(encoding="utf-8")
    if not re.search(rf"^## {re.escape(tag)} - \d{{4}}-\d{{2}}-\d{{2}}$", notes, re.MULTILINE):
        raise ValueError(f"Missing dated CHANGELOG.md section for {tag}")
    return version


def ready(root):
    version = documented_version(root)
    published = release("v" + version)
    if not published or published["draft"] or published["prerelease"]:
        print(f"Keeping the current site until SnapFX {version} is released.")
        return False
    versions = json.loads((root / "website/versions.json").read_text(encoding="utf-8"))
    if versions[:1] != [version]:
        message = (f"Pages deployment paused. Archive v{version} from the annotated tag, review it and "
                   "commit the archive and versions.json to main. See RELEASING.md.")
        print("::warning::" + message)
        if os.getenv("GITHUB_STEP_SUMMARY"):
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
                print(message, file=summary)
        return False
    return True


def verify_download(file, project, version):
    try:
        with ZipFile(file) as archive:
            if project == "maven":
                with archive.open("pom.xml") as pom:
                    matches = pom_version(pom) == version
            else:
                script = archive.read("build.gradle.kts").decode("utf-8")
                matches = f'gradleProperty("snapfxVersion").orElse("{version}")' in script
    except (OSError, BadZipFile, KeyError, ElementTree.ParseError) as error:
        raise ValueError(f"Invalid download {file.as_posix()}") from error
    if not matches:
        raise ValueError(f"{file.name} must use SnapFX {version} by default")


def verify_archive(root, version):
    build = root / "website/build"
    expected = {
        f"{version}/intro.html": f'href="/{version}/intro">{version} (stable)</a>',
        f"api-versions/{version}/index.html": f"<title>snapfx-core {version} API</title>",
    }
    for name, marker in expected.items():
        file = build / name
        if not file.is_file() or marker not in file.read_text(encoding="utf-8"):
            raise ValueError(f"Missing or outdated {name} for SnapFX {version}")
    for project in PROJECTS:
        verify_download(build / "downloads" / version / f"{project}.zip", project, version)


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[1]
    if sys.argv[1:] == ["pages"]:
        available = ready(root)
        if available:
            verify_archive(root, documented_version(root))
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            print("available=" + str(available).lower(), file=output)
    elif len(sys.argv) == 3 and sys.argv[1] == "candidate":
        print(candidate(root, sys.argv[2]) or "")
    elif sys.argv[1:] == ["verify"]:
        verify_archive(root, documented_version(root))
    else:
        sys.exit("Usage: python -m scripts.release_docs candidate TAG | verify | pages")
