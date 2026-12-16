"""Verify pinned Actions and their composite steps before runner setup."""
from base64 import b64decode
from datetime import datetime, timezone
from functools import cache
import json
from pathlib import Path
import re

from scripts.verify_runtime_dependency_age import MINIMUM_RELEASE_AGE, open_metadata


def metadata(path):
    with open_metadata("https://api.github.com/repos/" + path) as response:
        return json.load(response)


def check_release(repo, tag, sha=None, now=None):
    release = metadata(f"{repo}/releases/tags/{tag}")
    cutoff = (now or datetime.now(timezone.utc)) - MINIMUM_RELEASE_AGE
    if release["draft"] or release["prerelease"] or datetime.fromisoformat(release["published_at"]) > cutoff:
        raise ValueError(f"{repo} {tag} must be a stable release at least seven full days old")
    if sha and metadata(f"{repo}/commits/{tag}")["sha"] != sha:
        raise ValueError(f"{repo} {tag} does not match the pinned commit")
    print(f"Verified {repo} {tag} published {release['published_at']}")


def check_actions(content):
    for ref in re.findall(r"^\s*(?:-\s*)?uses:\s*(.+)$", content, re.MULTILINE):
        if ref.startswith("./"):
            continue
        pin = re.fullmatch(r"([\w.-]+/[\w./-]+)@([0-9a-f]{40})\s+#\s*(v\d+\.\d+\.\d+)", ref.strip())
        if not pin:
            raise ValueError(f"Expected a full action SHA and release comment: {ref}")
        check_action(*pin.groups())


@cache
def check_action(action, sha, tag):
    owner, name, *subdir = action.split("/")
    repo = f"{owner}/{name}"
    check_release(repo, tag, sha)
    path = "/".join([*subdir, "action.yml"])
    source = metadata(f"{repo}/contents/{path}?ref={sha}")
    manifest = b64decode(source["content"]).decode()
    if not re.search(r"""^\s*using:\s*['"]?(?:node24|composite)['"]?\s*$""", manifest, re.MULTILINE):
        raise ValueError(f"Unsupported action runtime for {action}")
    check_actions(manifest)


if __name__ == "__main__":
    for workflow in Path(".github/workflows").glob("*.y*ml"):
        check_actions(workflow.read_text(encoding="utf-8"))
    node = Path("website/.node-version").read_text().strip()
    if not re.fullmatch(r"24\.\d+\.\d+", node):
        raise ValueError("Expected an exact Node.js 24 release")
    check_release("nodejs/node", "v" + node)
    release_workflow = Path(".github/workflows/release.yml").read_text(encoding="utf-8")
    cliff = re.search(r"^\s+version: (v\d+\.\d+\.\d+)\s*$", release_workflow, re.MULTILINE)
    if not cliff:
        raise ValueError("Pin the git-cliff binary version")
    check_release("orhun/git-cliff", cliff.group(1))
