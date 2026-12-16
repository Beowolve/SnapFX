"""Exercise the release workflow's Gradle version check on the current checkout."""

import os
from pathlib import Path
import subprocess
import unittest


ROOT = Path(__file__).resolve().parents[1]
WRAPPER = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")


class ReleaseVersionTest(unittest.TestCase):
    def run_version(self, tag=None):
        env = os.environ.copy()
        env.pop("ORG_GRADLE_PROJECT_releaseTag", None)
        if tag is not None:
            env["ORG_GRADLE_PROJECT_releaseTag"] = tag
        return subprocess.run(
            [str(WRAPPER), "-q", "version"], cwd=ROOT, env=env,
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
        )

    def test_only_matching_tag_is_accepted(self):
        baseline = self.run_version()
        self.assertEqual(baseline.returncode, 0, baseline.stdout)
        self.assertRegex(baseline.stdout, r"(?m)^Version: \S+")
        version = baseline.stdout.split("Version: ", 1)[1].split()[0]
        matching = self.run_version(f"v{version}")
        self.assertEqual(matching.returncode, 0, matching.stdout)
        mismatch = self.run_version(f"v{version}-0")
        self.assertNotEqual(mismatch.returncode, 0, mismatch.stdout)
        self.assertIn("does not match Gradle version", mismatch.stdout)


if __name__ == "__main__":
    unittest.main()
