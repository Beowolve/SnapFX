"""Exercise the release workflow's Gradle version check on the current checkout."""

import os
from pathlib import Path
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]
WRAPPER = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")


class ReleaseVersionTest(unittest.TestCase):
    def test_demo_preserves_numeric_version_without_suffix(self):
        with tempfile.TemporaryDirectory() as directory:
            init = Path(directory) / "demo-version.gradle"
            init.write_text("""
gradle.beforeProject { project ->
    if (project.path == ':snapfx-demo') {
        project.version = project.property('testDemoVersion')
        project.afterEvaluate {
            println "Demo version: ${project.extensions.jlink.jpackageData.get().appVersion}"
        }
    }
}
""", encoding="utf-8")
            for version, expected in [("0.11.1-8-main", "0.11.1"), ("1.0.0", "1.0.0")]:
                with self.subTest(version=version):
                    result = subprocess.run(
                        [str(WRAPPER), "-q", "-I", str(init), f"-PtestDemoVersion={version}", ":snapfx-demo:help"],
                        cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
                    )
                    self.assertEqual(result.returncode, 0, result.stdout)
                    self.assertIn(f"Demo version: {expected}\n", result.stdout)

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
