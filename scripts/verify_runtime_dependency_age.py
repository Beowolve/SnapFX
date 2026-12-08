"""Verify the publication age of OpenJFX, Gson, and their runtime dependencies."""

from datetime import datetime, timedelta, timezone
from email.utils import parsedate_to_datetime
from functools import cache
from pathlib import Path
import re
import tomllib
from urllib.request import urlopen
from xml.etree import ElementTree


MINIMUM_RELEASE_AGE = timedelta(days=7)
MAVEN_CENTRAL = "https://repo.maven.apache.org/maven2"
POM_NAMESPACE = {"pom": "http://maven.apache.org/POM/4.0.0"}


def coordinates_of(element):
    return tuple(element.findtext(f"pom:{part}", namespaces=POM_NAMESPACE) for part in ("groupId", "artifactId", "version"))


@cache
def verify_pom(group, artifact, version):
    coordinates = (group, artifact, version)
    if not all(part and re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9_.-]*", part) for part in coordinates):
        raise SystemExit(f"Expected explicit Maven coordinates, got {coordinates}")
    url = f"{MAVEN_CENTRAL}/{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.pom"
    with urlopen(url, timeout=30) as response:
        published = parsedate_to_datetime(response.headers["Last-Modified"])
        if datetime.now(timezone.utc) - published < MINIMUM_RELEASE_AGE:
            raise SystemExit(f"{group}:{artifact}:{version} was published fewer than seven days ago")
        pom = ElementTree.parse(response).getroot()
    print(f"Verified {group}:{artifact}:{version} (published {published.date()})")

    parent = pom.find("pom:parent", POM_NAMESPACE)
    if parent is not None:
        verify_pom(*coordinates_of(parent))
    return pom


@cache
def verify_runtime_dependencies(group, artifact, version):
    pom = verify_pom(group, artifact, version)
    for dependency in pom.findall("pom:dependencies/pom:dependency", POM_NAMESPACE):
        scope = dependency.findtext("pom:scope", "compile", POM_NAMESPACE)
        optional = dependency.findtext("pom:optional", "false", POM_NAMESPACE)
        coordinates = coordinates_of(dependency)
        # OpenJFX references the platform-specific JAR under the same Maven coordinates.
        if scope in {"compile", "runtime"} and optional != "true" and coordinates != (group, artifact, version):
            verify_runtime_dependencies(*coordinates)


if __name__ == "__main__":
    catalog = Path(__file__).resolve().parents[1] / "gradle" / "libs.versions.toml"
    with catalog.open("rb") as source:
        versions = tomllib.load(source)["versions"]
    verify_runtime_dependencies("org.openjfx", "javafx-controls", versions["javafx-runtime"])
    verify_runtime_dependencies("com.google.code.gson", "gson", versions["gson"])
