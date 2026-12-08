from datetime import datetime, timezone
from io import BytesIO
import unittest
from unittest.mock import patch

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

    def test_rejects_a_version_one_second_too_recent(self):
        with self.assertRaisesRegex(SystemExit, "published fewer than seven days ago"):
            self.validate_pom_published_at("Wed, 02 Dec 2026 12:00:01 GMT")
