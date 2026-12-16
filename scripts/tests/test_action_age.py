from datetime import datetime, timedelta, timezone
from unittest import TestCase
from unittest.mock import patch

from scripts import verify_action_age as policy


class ActionAgeTest(TestCase):
    def test_only_full_sha_with_release_tag_is_allowed(self):
        for ref in ("a/b@v1", "a/b@" + "a" * 40, "a/b@main # v1.2.3"):
            with self.assertRaises(ValueError):
                policy.check_actions("  - uses: " + ref)

    @patch.object(policy, "metadata")
    def test_release_age_and_tag_identity(self, metadata):
        now = datetime(2026, 12, 16, tzinfo=timezone.utc)
        release = {"draft": False, "prerelease": False, "published_at": "2026-12-09T00:00:00Z"}
        metadata.side_effect = [release, {"sha": "abc"}, release, release, {"sha": "wrong"}]
        policy.check_release("a/b", "v1.0.0", "abc", now)
        with self.assertRaises(ValueError):
            policy.check_release("a/b", "v1.0.0", "abc", now - timedelta(seconds=1))
        with self.assertRaises(ValueError):
            policy.check_release("a/b", "v1.0.0", "abc", now)

    @patch.object(policy, "check_action")
    def test_nested_action_and_local_workflow(self, check):
        sha = "a" * 40
        policy.check_actions("  uses: ./.github/workflows/ci.yml\n  - uses: gradle/actions/setup-gradle@" + sha + " # v6.4.1")
        check.assert_called_once_with("gradle/actions/setup-gradle", sha, "v6.4.1")
