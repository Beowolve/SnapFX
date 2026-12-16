import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from scripts import release_demos as demos


class ReleaseDemoTest(unittest.TestCase):
    def setUp(self):
        self.jobs = [
            dict(name=f"Demo ({os})", conclusion="success", id=i)
            for i, os in enumerate(("linux", "windows", "macos"))
        ]
        self.mac = self.jobs[-1]
        self.mac.update(conclusion="cancelled", steps=[], runner_name="")

    def evaluate(self, message="The job was not acquired by Runner of type hosted even after multiple attempts"):
        return demos.available(self.jobs, lambda job: [{"message": message}])

    @patch("builtins.print")
    def test_capacity_then_retry(self, warning):
        self.assertEqual(self.evaluate(), ["linux", "windows"])
        self.mac.update(conclusion="success")
        self.assertEqual(self.evaluate(), ["linux", "windows", "macos"])
        warning.assert_called_once_with("::warning::No runner acquired for macos. Retry the job to append its demo.")

    def test_capacity_notice_alone_is_insufficient(self):
        with self.assertRaises(RuntimeError):
            self.evaluate("Due to capacity constraints, jobs may experience longer queue times.")

    def test_started_or_failed_jobs_block_even_with_capacity_annotation(self):
        for change in (dict(steps=[{}]), dict(runner_name="runner"), dict(conclusion="failure")):
            with self.subTest(change=change), self.assertRaises(RuntimeError):
                self.mac.update(steps=[], runner_name="")
                self.mac.update(change)
                self.evaluate()

    def test_missing_platform_blocks(self):
        self.jobs.pop()
        with self.assertRaises(RuntimeError):
            self.evaluate()

    @patch.object(demos, "api")
    def test_partial_retry_keeps_successful_siblings(self, api):
        original = [dict(job, run_attempt=1) for job in self.jobs]
        retry = dict(self.mac, run_attempt=2, conclusion="success")
        api.return_value = {"jobs": [retry, *original]}
        self.assertEqual(demos.available(demos.latest_jobs("42"), None), list(demos.PLATFORMS))

    @patch.object(demos, "release")
    @patch.object(demos, "download")
    @patch.object(demos.subprocess, "run")
    def test_append_uploads_only_new_pair(self, run, download, release):
        name = "snapfx-demo-jpackage-image-linux-v1.0.0.zip"
        release.return_value = dict(draft=False, immutable=False, assets=[
            {"name": name}, {"name": name + ".sha256"}
        ])
        with TemporaryDirectory() as directory:
            path = Path(directory) / name.replace("linux", "macos")
            path.write_bytes(b"abc")
            download.return_value = path
            demos.append("v1.0.0", "42", ["linux", "macos"])
            download.assert_called_once_with("42", "macos", "v1.0.0")
            self.assertEqual([call.args[0] for call in run.call_args_list], [
                ["gh", "release", "upload", "v1.0.0", str(path) + suffix]
                for suffix in ("", ".sha256")
            ])
            self.assertEqual(Path(str(path) + ".sha256").read_text(),
                             "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
                             f"  {path.name}\n")

    def test_retry_only_adds_missing_files_and_checks_partial_pairs(self):
        self.assertEqual(demos.missing("demo.zip", "abc", {}), ["demo.zip", "demo.zip.sha256"])
        assets = {"demo.zip": "sha256:abc"}
        self.assertEqual(demos.missing("demo.zip", "abc", assets), ["demo.zip.sha256"])
        assets["demo.zip.sha256"] = "sha256:xyz"
        self.assertEqual(demos.missing("demo.zip", "different", assets), [])
        del assets["demo.zip.sha256"]
        with self.assertRaises(RuntimeError):
            demos.missing("demo.zip", "different", assets)
