"""Verify that the Pages deployment can resolve exactly the current upload."""

import os
import subprocess
import time


def wait_for_upload(repository, run_id, name, artifact_id):
    endpoint = f"repos/{repository}/actions/runs/{run_id}/artifacts?name={name}"
    for attempt in range(13):
        if attempt:
            time.sleep(5)
        ids = subprocess.check_output(["gh", "api", endpoint, "--jq", ".artifacts[].id"],
                                      text=True, timeout=15)
        if ids.splitlines() == [artifact_id]:
            return
    raise TimeoutError(f"Expected {name} ({artifact_id}), found {ids!r}")


if __name__ == "__main__":
    wait_for_upload(os.environ["GITHUB_REPOSITORY"], os.environ["GITHUB_RUN_ID"],
                    os.environ["PAGES_ARTIFACT"], os.environ["UPLOAD_ID"])
