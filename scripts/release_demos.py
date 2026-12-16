"""Gate publication on demo results and append missing assets on retries."""

import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
from urllib.error import HTTPError
from urllib.parse import quote
from urllib.request import Request, urlopen


PLATFORMS = ("linux", "windows", "macos")
NO_RUNNER = "The job was not acquired by Runner of type hosted even after multiple attempts"


def latest_jobs(run):
    latest = {}
    page = 1
    while True:
        jobs = api(f"actions/runs/{run}/jobs?filter=all&per_page=100&page={page}")["jobs"]
        for job in jobs:
            name = job["name"]
            if name not in latest or latest[name]["run_attempt"] < job["run_attempt"]:
                latest[name] = job
        if len(jobs) < 100:
            return list(latest.values())
        page += 1


def available(jobs, annotations):
    ready = []
    for platform in PLATFORMS:
        matches = [job for job in jobs if job["name"] == f"Demo ({platform})"]
        if len(matches) != 1:
            raise RuntimeError(f"Expected one job for {platform}")
        job = matches[0]
        if job["conclusion"] == "success":
            ready.append(platform)
        elif (job["conclusion"] == "cancelled" and job.get("steps") == []
              and job.get("runner_name") in ("", None)
              and any(a["message"] == NO_RUNNER for a in annotations(job))):
            print(f"::warning::No runner acquired for {platform}. Retry the job to append its demo.")
        else:
            raise RuntimeError(f"Cannot publish with unresolved {platform} build ({job['conclusion']})")
    return ready


def missing(name, digest, assets):
    checksum = name + ".sha256"
    if name not in assets:
        if checksum in assets:
            raise RuntimeError(f"Orphan checksum for {name}")
        return [name, checksum]
    if checksum in assets:
        return []
    if assets[name] != "sha256:" + digest:
        raise RuntimeError(f"Cannot verify existing {name}")
    return [checksum]


def api(path):
    url = f"https://api.github.com/repos/{os.environ['GITHUB_REPOSITORY']}/{path}"
    request = Request(url, headers={"Authorization": "Bearer " + os.environ["GH_TOKEN"]})
    with urlopen(request, timeout=30) as response:
        return json.load(response)


def release(tag):
    try:
        return api("releases/tags/" + quote(tag, safe=""))
    except HTTPError as error:
        if error.code == 404:
            return None
        raise


def gate(tag, run):
    ready = available(latest_jobs(run), lambda job: api(f"check-runs/{job['id']}/annotations"))
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        print("platforms=" + " ".join(ready), file=output)
        print("existing=" + str(release(tag) is not None).lower(), file=output)


def checksum(path):
    with path.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    path.with_name(path.name + ".sha256").write_text(f"{digest}  {path.name}\n", encoding="ascii")
    return digest


def download(run, platform, tag):
    if platform not in PLATFORMS:
        raise ValueError(platform)
    directory = Path("release-assets/jpackage")
    subprocess.run(["gh", "run", "download", run, "-n", f"demo-jpackage-{platform}",
                    "-D", str(directory)], check=True)
    path = directory / f"snapfx-demo-jpackage-image-{platform}-{tag}.zip"
    if not path.is_file():
        raise RuntimeError(f"Missing {path}")
    return path


def append(tag, run, platforms):
    if not re.fullmatch(r"v[0-9][A-Za-z0-9.+-]*", tag):
        raise ValueError("Expected a version tag")
    current = release(tag)
    if not current or current["draft"] or current["immutable"]:
        raise RuntimeError("Expected an existing, published, mutable release")
    assets = {asset["name"]: asset.get("digest") for asset in current["assets"]}
    for platform in platforms:
        name = f"snapfx-demo-jpackage-image-{platform}-{tag}.zip"
        if name in assets and name + ".sha256" in assets:
            continue
        path = download(run, platform, tag)
        for filename in missing(name, checksum(path), assets):
            subprocess.run(["gh", "release", "upload", tag, str(path.with_name(filename))], check=True)


if __name__ == "__main__":
    args = os.environ["RELEASE_TAG"], os.environ["GITHUB_RUN_ID"]
    if sys.argv[1] == "gate":
        gate(*args)
    elif sys.argv[1] == "append":
        append(*args, os.environ["PLATFORMS"].split())
    elif sys.argv[1] == "prepare":
        for platform in os.environ["PLATFORMS"].split():
            download(args[1], platform, args[0])
        for asset in Path("release-assets").rglob("*"):
            if asset.suffix in (".zip", ".tar", ".jar"):
                checksum(asset)
    else:
        raise ValueError("Unknown release command")
