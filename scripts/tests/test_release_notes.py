import re
import tomllib
import unittest
from pathlib import Path


class ReleaseNotesTest(unittest.TestCase):
    def test_only_version_preparation_is_skipped(self):
        config = Path(__file__).resolve().parents[2] / "cliff.toml"
        parsers = tomllib.loads(config.read_text(encoding="utf-8"))["git"]["commit_parsers"]
        for subject, skip in (
            ("chore(release): prepare v0.10.0", True),
            ("chore(release): prepare v0.7.1 changelog and demo preview", True),
            ("chore(release): prepare v1.0.0-rc.1", True),
            ("chore(release): validate demo checksums", False),
            ("build: publish core coverage reports", False),
            ("ci: allow deferred demo publishing", False),
        ):
            with self.subTest(subject=subject):
                rule = next(rule for rule in parsers if re.search(rule["message"], subject))
                self.assertEqual(skip, rule.get("skip", False))
                if not skip:
                    self.assertEqual("Build and Tooling", rule["group"])
