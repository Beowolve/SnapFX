from io import BytesIO
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from zipfile import ZipFile

from scripts import central_validation as central

DEPLOYMENT = "28570f16-da32-4c14-bd2e-c1acc0782365"


def status(state):
    return json.dumps({"deploymentId": DEPLOYMENT, "deploymentState": state}).encode()


class CentralValidationTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.version = "0.11.1-3-main"
        self.path = self.root / central.ARTIFACT / self.version
        self.path.mkdir(parents=True)
        for suffix in central.SUFFIXES:
            file = self.path / ("snapfx-core-" + self.version + suffix)
            file.write_bytes(b"fixture")
            Path(str(file) + ".asc").write_bytes(b"signature")
        self.pom = next(self.path.glob("*.pom"))
        self.pom.write_text("<project><groupId>org.snapfx</groupId><artifactId>snapfx-core</artifactId>"
                            f"<version>{self.version}</version></project>")

    @patch.dict(central.os.environ, {"MAVEN_CENTRAL_USERNAME": "test", "MAVEN_CENTRAL_PASSWORD": "token"})
    @patch.object(central, "HTTPSConnection")
    def test_authentication_and_errors_do_not_leak_the_token(self, connection):
        client = connection.return_value
        response = client.getresponse.return_value
        response.status = 401
        with self.assertRaisesRegex(RuntimeError, "HTTP 401") as failure:
            central.request("POST", "upload")
        connection.assert_called_once_with("central.sonatype.com", timeout=90)
        auth = client.request.call_args.args[3]["Authorization"]
        self.assertEqual("Bearer dGVzdDp0b2tlbg==", auth)
        self.assertNotIn(auth, str(failure.exception))
        client.close.assert_called_once()

    @patch.dict(central.os.environ, {"MAVEN_CENTRAL_USERNAME": "test", "MAVEN_CENTRAL_PASSWORD": "token"})
    @patch.object(central, "HTTPSConnection")
    def test_forbidden_response_is_classified_without_echoing_server_data(self, connection):
        client = connection.return_value
        response = client.getresponse.return_value
        response.status = 403
        for body, hint in [(b"Invalid token", "credentials"), (b"Unauthorized namespace", "namespace"),
                           (b"<html>Request blocked</html>", "blocked"),
                           (b"Forbidden", "unspecified")]:
            response.read.return_value = body + b" private-data"
            with self.assertRaises(RuntimeError) as failure:
                central.request("POST", "upload")
            self.assertIn(hint, str(failure.exception))
            self.assertNotIn("private-data", str(failure.exception))
        self.assertIn("SnapFX", client.request.call_args.args[3]["User-Agent"])

    @patch.object(central, "verify_signature")
    def test_exact_signed_files_only(self, verify):
        (self.path / "private.txt").write_bytes(b"excluded")
        version, entries = central.build_bundle(self.root, "fingerprint")
        self.assertEqual(self.version, version)
        self.assertEqual(5, verify.call_count)
        self.assertEqual(30, len(entries))
        self.assertFalse(any("private" in key for key in entries))
        self.assertTrue(all(name.startswith("org/snapfx/snapfx-core/") for name in entries))
        self.pom.write_text("<project/>")
        with self.assertRaises(ValueError):
            central.build_bundle(self.root, "fingerprint")

    @patch.object(central.subprocess, "run")
    def test_wrong_or_expired_key_is_rejected(self, run):
        for output in ("[GNUPG:] VALIDSIG another", "[GNUPG:] EXPKEYSIG key\n[GNUPG:] VALIDSIG key"):
            run.return_value.stdout = output
            with self.assertRaises(ValueError):
                central.verify_signature(self.pom, "key")

    @patch.object(central.time, "sleep")
    @patch.object(central, "report")
    @patch.object(central, "request")
    def test_upload_once_and_only_read_downloads_after_validation(self, request, report, sleep):
        request.side_effect = [DEPLOYMENT.encode(), status("PENDING"), status("VALIDATING"),
                               status("VALIDATED"), b"jar"]
        central.validate(self.version, {"core.jar": b"jar"}, self.root)
        calls = [call.args for call in request.call_args_list]
        self.assertEqual("POST", calls[0][0])
        self.assertTrue(calls[0][1].startswith("upload?publishingType=USER_MANAGED&"))
        self.assertIn(b'name="bundle"', calls[0][2])
        with ZipFile(BytesIO(calls[0][2])) as bundle:
            self.assertEqual(b"jar", bundle.read("core.jar"))
        self.assertEqual(calls[1:4], [("POST", "status?id=" + DEPLOYMENT)] * 3)
        self.assertEqual(calls[4:], [("GET", "deployment/" + DEPLOYMENT + "/download/core.jar")])
        self.assertEqual(b"jar", (self.root / "core.jar").read_bytes())

    @patch.object(central, "request")
    def test_fail_closed_on_unexpected_states_and_timeout(self, request):
        for state in ("FAILED", "PUBLISHING", "PUBLISHED", "unknown"):
            request.return_value = status(state)
            with self.assertRaises(RuntimeError):
                central.wait_for_validation(DEPLOYMENT)
        request.return_value = status("VALIDATING")
        with self.assertRaises(TimeoutError):
            central.wait_for_validation(DEPLOYMENT, attempts=1)

    @patch.object(central, "report")
    @patch.object(central, "request")
    def test_download_mismatch_fails_before_install(self, request, report):
        request.side_effect = [DEPLOYMENT.encode(), status("VALIDATED"), b"different"]
        with self.assertRaises(ValueError):
            central.validate(self.version, {"core.jar": b"jar"}, self.root)
        self.assertFalse((self.root / "core.jar").exists())

    @patch.object(central, "report")
    @patch.object(central, "verify_signature")
    @patch.object(central, "request")
    def test_existing_deployment_only_checks_status_and_downloads_signed_jar(self, request, verify, report):
        request.side_effect = [status("VALIDATED"), b"jar", b"asc"]
        central.fetch_existing(DEPLOYMENT, self.version, self.root, "key")
        jar = self.path / f"snapfx-core-{self.version}.jar"
        url = f"deployment/{DEPLOYMENT}/download/{jar.relative_to(self.root).as_posix()}"
        self.assertEqual([call.args for call in request.call_args_list], [
            ("POST", "status?id=" + DEPLOYMENT), ("GET", url), ("GET", url + ".asc")])
        verify.assert_called_once_with(jar, "key")
        self.assertEqual(jar.read_bytes(), b"jar")
        self.assertEqual(Path(str(jar) + ".asc").read_bytes(), b"asc")

    @patch.object(central, "request")
    def test_invalid_existing_coordinates_never_contact_central(self, request):
        for deployment, version in [(DEPLOYMENT, "../bad"), ("invalid", self.version)]:
            with self.assertRaises(ValueError):
                central.fetch_existing(deployment, version, self.root, "key")
        request.assert_not_called()

    @patch.object(central, "request")
    def test_release_upload_requires_an_exact_stable_tag_and_manual_approval(self, request):
        for tag in ("v0.11.0", "v1.0.0-rc.1", "v1.0.1", "1.0.0"):
            with self.assertRaises(ValueError):
                central.upload("1.0.0", {}, tag)
        request.assert_not_called()
        request.return_value = DEPLOYMENT.encode()
        central.upload("1.0.0", {}, "v1.0.0")
        self.assertEqual(request.call_args.args[1], "upload?publishingType=USER_MANAGED&name=SnapFX+release+v1.0.0")

    @patch.object(central, "report")
    @patch.object(central, "request")
    def test_release_exports_verified_hashes_for_the_public_check(self, request, report):
        files = {"org/snapfx/snapfx-core/1.0.0/snapfx-core-1.0.0" + suffix: suffix.encode()
                 for suffix in central.SUFFIXES}
        request.side_effect = [DEPLOYMENT.encode(), status("VALIDATED"), *files.values()]
        output = self.root / "output"
        with patch.dict(central.os.environ, {"GITHUB_OUTPUT": str(output)}):
            central.validate("1.0.0", files, self.root, "v1.0.0")
        hashes = json.loads(output.read_text().removeprefix("hashes="))
        self.assertEqual(hashes, {suffix: central.digest("sha256", suffix.encode()).hexdigest()
                                  for suffix in central.SUFFIXES})

    def test_only_stable_tags_require_central_before_github_publication(self):
        for tag in ("v1.0.0", "v2.12.3"):
            self.assertTrue(central.stable_tag(tag))
        for tag in ("v0.11.0", "v1.0.0-rc.1", "v1.0", "main"):
            self.assertFalse(central.stable_tag(tag))
        workflow = (Path(__file__).resolve().parents[2] / ".github/workflows/release.yml").read_text()
        self.assertIn("uses: ./.github/workflows/central-validation.yml", workflow)
        self.assertIn("needs.verify-public-central.result == 'success' || needs.release-gate.outputs.central == 'false'", workflow)

        self.assertIn("needs: [release-gate, publish-maven-central]", workflow)
        pages = (Path(__file__).resolve().parents[2] / ".github/workflows/docs-pages.yml").read_text()
        self.assertIn("workflows: [Release]", pages)
        self.assertIn("if: steps.central.outputs.available == 'true'", pages)

    @patch.object(central.time, "sleep")
    @patch.object(central, "HTTPSConnection")
    def test_public_downloads_require_all_verified_bytes_without_credentials(self, connection, sleep):
        client = connection.return_value
        response = client.getresponse.return_value
        response.read.return_value = b"verified"
        expected = {suffix: central.digest("sha256", b"verified").hexdigest() for suffix in central.SUFFIXES}
        response.status = 404
        with self.assertRaises(TimeoutError):
            central.wait_for_public("v1.0.0", expected, attempts=1)
        response.status = 200
        client.reset_mock()
        central.wait_for_public("v1.0.0", expected, attempts=1)
        self.assertEqual(client.request.call_count, len(expected))
        for call in client.request.call_args_list:
            self.assertEqual(call.args[0], "GET")
            self.assertTrue(call.args[1].startswith("/maven2/org/snapfx/snapfx-core/1.0.0/snapfx-core-1.0.0"))
            self.assertNotIn("Authorization", call.kwargs.get("headers", {}))
        response.read.return_value = b"different"
        with self.assertRaises(ValueError):
            central.wait_for_public("v1.0.0", expected, attempts=1)
        with self.assertRaises(ValueError):
            central.wait_for_public("v1.0.0", {}, attempts=1)

    def test_workflow_separates_signing_from_upload(self):
        workflow = (Path(__file__).resolve().parents[2] / ".github/workflows/central-validation.yml").read_text()
        self.assertIn('git fetch --force origin "refs/tags/$GITHUB_REF_NAME:refs/tags/$GITHUB_REF_NAME"', workflow)
        self.assertLess(workflow.index("git fetch --force"), workflow.index("./gradlew"))
        self.assertIn('git rev-parse "$GITHUB_REF^{commit}"', workflow)
        self.assertIn('git cat-file -t "$GITHUB_REF"', workflow)
        self.assertIn("on:\n  workflow_dispatch:\n    inputs:", workflow)
        self.assertIn("workflow_call:", workflow)
        self.assertIn("ORG_GRADLE_PROJECT_releaseTag", workflow)
        self.assertIn('--release-tag "$GITHUB_REF_NAME"', workflow)
        self.assertIn("default: test-existing", workflow)
        self.assertIn("if: inputs.operation == 'upload-new'", workflow)
        self.assertIn("-PvalidatedCoreJar=$VALIDATED_CORE_JAR", workflow)
        self.assertIn("refs/heads/main", workflow)
        self.assertIn("publishMavenJavaPublicationToMavenLocal", workflow)
        self.assertNotIn("ToSonatypeCentralRepository", workflow)
        self.assertNotIn("contents: write", workflow)
