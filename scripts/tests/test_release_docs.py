import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
from zipfile import ZipFile

from scripts import release_docs as docs


class ReleaseDocsTest(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.write("examples/editor/pom.xml", "<project><properties><snapfx.version>1.2.0</snapfx.version></properties></project>")
        self.write("website/versions.json", json.dumps(["1.1.0"]))
        self.write("CHANGELOG.md", "## v1.2.0 - 2027-01-01\n")

    def write(self, name, content):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")

    def test_candidate_allows_previous_archive_but_checks_tag_and_release_notes(self):
        self.assertEqual(docs.candidate(self.root, "v1.2.0"), "1.2.0")
        self.assertIsNone(docs.candidate(self.root, "v1.2.0-rc.1"))
        with self.assertRaisesRegex(ValueError, "1.3.0"):
            docs.candidate(self.root, "v1.3.0")
        self.write("CHANGELOG.md", "## v1.1.0 - 2026-12-20\n")
        with self.assertRaisesRegex(ValueError, "CHANGELOG"):
            docs.candidate(self.root, "v1.2.0")

    @patch("builtins.print")
    @patch.dict("os.environ", {"GITHUB_STEP_SUMMARY": ""})
    @patch.object(docs, "release")
    def test_pages_waits_for_both_publication_and_matching_archive(self, release, log):
        for result in (None, {"draft": True, "prerelease": False}, {"draft": False, "prerelease": True}):
            release.return_value = result
            self.assertFalse(docs.ready(self.root))
        release.return_value = {"draft": False, "prerelease": False}
        self.assertFalse(docs.ready(self.root))
        release.assert_called_with("v1.2.0")
        self.assertIn("Archive v1.2.0", log.call_args.args[0])
        self.write("website/versions.json", json.dumps(["1.2.0", "1.1.0"]))
        self.assertTrue(docs.ready(self.root))

    def download(self, name, version):
        path = self.root / f"website/build/downloads/1.2.0/{name}.zip"
        path.parent.mkdir(parents=True, exist_ok=True)
        with ZipFile(path, "w") as archive:
            if name == "maven":
                archive.writestr("pom.xml", f"<project><properties><snapfx.version>{version}</snapfx.version></properties></project>")
            else:
                archive.writestr("build.gradle.kts", f'val snapfxVersion = providers.gradleProperty("snapfxVersion").orElse("{version}")')

    def test_rendered_archive_must_offer_matching_stable_guides_api_and_downloads(self):
        base = "website/build/"
        self.write(base + "1.2.0/intro.html", '<a href="/1.2.0/intro">1.2.0 (stable)</a>')
        self.write(base + "api-versions/1.2.0/index.html", "<title>snapfx-core 1.2.0 API</title>")
        for name in ("gradle", "maven", "fxml"):
            self.download(name, "1.2.0")
        docs.verify_archive(self.root, "1.2.0")
        for name in ("1.2.0/intro.html", "api-versions/1.2.0/index.html", "downloads/1.2.0/maven.zip"):
            path = self.root / base / name
            original = path.read_bytes()
            path.write_bytes(original.replace(b"1.2.0", b"1.1.0") if name.endswith(".html") else b"")
            with self.assertRaisesRegex(ValueError, name):
                docs.verify_archive(self.root, "1.2.0")
            path.write_bytes(original)
        for name in ("gradle", "maven", "fxml"):
            self.download(name, "1.1.0")
            with self.assertRaisesRegex(ValueError, name + ".zip"):
                docs.verify_archive(self.root, "1.2.0")
            self.download(name, "1.2.0")
