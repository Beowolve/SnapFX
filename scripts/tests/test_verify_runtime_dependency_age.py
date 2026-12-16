from datetime import datetime, timezone
from io import BytesIO
import unittest
from unittest.mock import call, patch
from urllib.error import HTTPError
import os

from scripts import verify_runtime_dependency_age


class ReleaseAgeTest(unittest.TestCase):
    def setUp(self):
        verify_runtime_dependency_age.verify_pom.cache_clear()

    def validate_pom_published_at(self, published_at):
        response = BytesIO(b'<project xmlns="http://maven.apache.org/POM/4.0.0" />')
        response.headers = {"Last-Modified": published_at}
        with (
            patch.object(verify_runtime_dependency_age, "urlopen", return_value=response),
            patch.object(verify_runtime_dependency_age, "datetime") as clock,
        ):
            clock.now.return_value = datetime(2026, 12, 9, 12, tzinfo=timezone.utc)
            verify_runtime_dependency_age.verify_pom("org.example", "example", "1.0")

    def test_accepts_exactly_seven_days(self):
        self.validate_pom_published_at("Wed, 02 Dec 2026 12:00:00 GMT")

    @patch("time.sleep")
    def test_retries_transient_maven_404_and_timeout(self, sleep):
        error = HTTPError("https://repo.maven.apache.org/maven2/example.jar", 404, "Not Found", {}, None)
        with patch.object(verify_runtime_dependency_age, "urlopen") as fetch:
            response = fetch.return_value
            response.__enter__.return_value.headers = {"Last-Modified": "Wed, 02 Apr 2025 08:39:45 GMT"}
            fetch.side_effect = [error, TimeoutError(), response, response]
            verify_runtime_dependency_age.verify_coverage_tools("0.8.13")
            self.assertEqual([call(2), call(4)], sleep.call_args_list)

    @patch("time.sleep")
    def test_persistent_maven_failure_stops_verification(self, sleep):
        with patch.object(verify_runtime_dependency_age, "urlopen", side_effect=TimeoutError()) as fetch:
            with self.assertRaises(TimeoutError):
                verify_runtime_dependency_age.verify_coverage_tools("0.8.13")
            self.assertEqual(3, fetch.call_count)

    @patch.dict(os.environ, GITHUB_TOKEN="test-token")
    @patch("time.sleep")
    def test_github_rate_limit_and_token_scope(self, sleep):
        error = HTTPError("https://api.github.com/", 403, "rate limit exceeded", {"Retry-After": "5"}, None)
        with patch.object(verify_runtime_dependency_age, "urlopen") as fetch:
            fetch.side_effect = [error, None, None, None]
            for url in ("https://api.github.com/repos/gradle/gradle/releases/tags/v9.9.3",
                        "https://services.gradle.org/distributions/gradle-9.9.3-bin.zip.sha256",
                        "https://repo.maven.apache.org/maven2/example.pom"):
                verify_runtime_dependency_age.open_metadata(url)
            sleep.assert_called_once_with(5)
            requests = [item.args[0] for item in fetch.call_args_list]
            self.assertEqual(["Bearer test-token"] * 2 + [None, None],
                             [request.get_header("Authorization") for request in requests])
            self.assertNotIn("Authorization", requests[0].headers)

    @patch("time.sleep")
    def test_permission_denied_is_not_retried(self, sleep):
        error = HTTPError("https://api.github.com/", 403, "Forbidden", {}, None)
        self.addCleanup(error.close)
        with patch.object(verify_runtime_dependency_age, "urlopen", side_effect=error):
            with self.assertRaises(HTTPError):
                verify_runtime_dependency_age.open_metadata("https://api.github.com/")
            sleep.assert_not_called()

    def test_checks_both_standalone_coverage_artifacts(self):
        with patch.object(verify_runtime_dependency_age, "urlopen") as fetch:
            fetch.return_value.__enter__.return_value.headers = {"Last-Modified": "Wed, 02 Apr 2025 08:39:45 GMT"}
            verify_runtime_dependency_age.verify_coverage_tools("0.8.13")
            requests = [call.args[0] for call in fetch.call_args_list]
            self.assertEqual(["HEAD", "HEAD"], [request.get_method() for request in requests])
            self.assertTrue(requests[0].full_url.endswith("org.jacoco.agent-0.8.13-runtime.jar"))
            self.assertTrue(requests[1].full_url.endswith("org.jacoco.cli-0.8.13-nodeps.jar"))

    def test_dynamic_coverage_versions_are_rejected(self):
        with self.assertRaises(SystemExit):
            verify_runtime_dependency_age.verify_coverage_tools("0.8.+")

    def test_rejects_a_version_one_second_too_recent(self):
        with self.assertRaisesRegex(SystemExit, "published fewer than seven days ago"):
            self.validate_pom_published_at("Wed, 02 Dec 2026 12:00:01 GMT")
