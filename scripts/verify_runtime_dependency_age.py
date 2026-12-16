"""Verify publication ages and fetch dependency metadata for CI."""

from datetime import datetime, timedelta, timezone
from email.utils import parsedate_to_datetime
from functools import cache
import os
from pathlib import Path
import re
import time
import tomllib
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from xml.etree import ElementTree


MINIMUM_RELEASE_AGE = timedelta(days=7)
MAVEN_CENTRAL = "https://repo.maven.apache.org/maven2"
POM_NAMESPACE = {"pom": "http://maven.apache.org/POM/4.0.0"}


def retry_delay(error, delay):
    if not isinstance(error, HTTPError):
        return delay
    headers = error.headers
    rate_limited = error.code == 403 and (
        "Retry-After" in headers or headers.get("X-RateLimit-Remaining") == "0"
        or "rate limit" in str(error.reason).lower()
    )
    missing_maven_file = error.code == 404 and error.url.startswith(MAVEN_CENTRAL + "/")
    if not (rate_limited or missing_maven_file or error.code in {408, 429, 500, 502, 503, 504}):
        return None
    if "Retry-After" in headers:
        value = headers["Retry-After"]
        wait = int(value) if value.isdigit() else parsedate_to_datetime(value).timestamp() - time.time()
        return max(delay, wait) if wait <= 60 else None
    return delay


def open_metadata(url, method="GET"):
    request = Request(url, method=method)
    token = os.environ.get("GITHUB_TOKEN")
    if token and url.startswith("https://api.github.com/"):
        # Never forward credentials to a redirect target.
        request.add_unredirected_header("Authorization", f"Bearer {token}")
    for delay in (2, 4):
        try:
            return urlopen(request, timeout=30)
        except (URLError, TimeoutError, ConnectionError) as error:
            wait = retry_delay(error, delay)
            if wait is None:
                raise
            if isinstance(error, HTTPError):
                error.close()
            print(f"{method} {url} failed ({error!r}). Retrying in {wait}s.", flush=True)
            time.sleep(wait)
    return urlopen(request, timeout=30)


def coordinates_of(element):
    return tuple(element.findtext(f"pom:{part}", namespaces=POM_NAMESPACE) for part in ("groupId", "artifactId", "version"))


def verify_age(artifact, headers):
    published = parsedate_to_datetime(headers["Last-Modified"])
    if datetime.now(timezone.utc) - published < MINIMUM_RELEASE_AGE:
        raise SystemExit(f"{artifact} was published fewer than seven days ago")
    print(f"Verified {artifact} (published {published.date()})")


def verify_coverage_tools(version):
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version):
        raise SystemExit("Expected an explicit JaCoCo release version")
    for tool, classifier in (("agent", "runtime"), ("cli", "nodeps")):
        artifact = f"org.jacoco.{tool}"
        filename = f"{artifact}-{version}-{classifier}.jar"
        url = f"{MAVEN_CENTRAL}/org/jacoco/{artifact}/{version}/{filename}"
        with open_metadata(url, method="HEAD") as response:
            verify_age(filename, response.headers)


@cache
def verify_pom(group, artifact, version):
    coordinates = (group, artifact, version)
    if not all(part and re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9_.-]*", part) for part in coordinates):
        raise SystemExit(f"Expected explicit Maven coordinates, got {coordinates}")
    url = f"{MAVEN_CENTRAL}/{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.pom"
    with open_metadata(url) as response:
        verify_age(f"{group}:{artifact}:{version}", response.headers)
        pom = ElementTree.parse(response).getroot()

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
    verify_coverage_tools(versions["jacoco"])
    verify_runtime_dependencies("org.openjfx", "javafx-controls", versions["javafx-runtime"])
    verify_runtime_dependencies("org.openjfx", "javafx-fxml", versions["javafx-runtime"])
    verify_runtime_dependencies("com.google.code.gson", "gson", versions["gson"])
