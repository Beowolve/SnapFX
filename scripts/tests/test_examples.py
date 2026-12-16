from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from zipfile import ZipFile

from scripts.package_examples import PROJECTS, package
from scripts.verify_maven_example import artifact_path


class ExampleTest(unittest.TestCase):
    def test_project_contents(self):
        with TemporaryDirectory() as temp:
            for name in PROJECTS:
                with self.subTest(name=name), ZipFile(package(name, Path(temp))) as archive:
                    files = set(archive.namelist())
                    self.assertIn("README.md", files)
                    self.assertIn("src/main/java/module-info.java", files)
                    self.assertFalse(any(f.startswith(("target/", ".gradle/", "build/")) for f in files))
                    self.assertEqual("pom.xml" in files, name == "maven")
                    self.assertEqual("src/main/resources/example/counter.fxml" in files, name == "fxml")
                    if name != "maven":
                        self.assertIn("gradlew.bat", files)
                        self.assertIn("gradle/wrapper/gradle-wrapper.jar", files)
                        self.assertTrue(archive.getinfo("gradlew").external_attr >> 16 & 0o111)

    def test_mirror_paths(self):
        self.assertEqual(artifact_path("/group/tool.jar.sha1"), "/group/tool.jar")
        for path in ("../", "/org/../tool.jar", "https://other.invalid", "/%2e%2e"):
            with self.assertRaises(ValueError):
                artifact_path(path)
