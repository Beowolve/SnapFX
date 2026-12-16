import unittest
from unittest.mock import patch

from scripts import pages_artifact


@patch("scripts.pages_artifact.time.sleep")
@patch("scripts.pages_artifact.subprocess.check_output")
class PagesArtifactTest(unittest.TestCase):
    def test_waits_until_upload_is_listed(self, query, sleep):
        query.side_effect = ["", "42\n"]
        pages_artifact.wait_for_upload("owner/repo", "123", "github-pages-2", "42")
        self.assertIn("repos/owner/repo/actions/runs/123/artifacts?name=github-pages-2",
                      query.call_args.args[0])
        sleep.assert_called_once()

    def test_rejects_stale_or_ambiguous_results(self, query, sleep):
        for result in ["41\n", "41\n42\n", ""]:
            query.return_value = result
            with self.assertRaises(TimeoutError):
                pages_artifact.wait_for_upload("owner/repo", "123", "github-pages-2", "42")
