"""Build the standalone project downloads from a small source allowlist."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
DOWNLOADS = ROOT / "website/.generated/assets/downloads"
PROJECTS = ("gradle", "maven", "fxml")


def package(name, destination):
    project = ROOT / "examples" / ("fxml" if name == "fxml" else "editor")
    files = [project / "README.md", *sorted((project / "src").rglob("*"))]
    if name == "maven":
        files.append(project / "pom.xml")
    else:
        files.extend(project / file for file in ("build.gradle.kts", "settings.gradle.kts"))
        files.extend(ROOT / file for file in ("gradlew", "gradlew.bat",
                     "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties"))
    destination.mkdir(parents=True, exist_ok=True)
    target = destination / (name + ".zip")
    with ZipFile(target, "w") as archive:
        for file in files:
            if file.is_dir():
                continue
            relative = file.relative_to(project if file.is_relative_to(project) else ROOT)
            entry = ZipInfo(relative.as_posix())
            entry.create_system = 3
            entry.external_attr = (0o100755 if file.name == "gradlew" else 0o100644) << 16
            data = file.read_bytes()
            if file.name == "gradlew":
                data = data.replace(b"\r\n", b"\n")
            archive.writestr(entry, data, compress_type=ZIP_DEFLATED)
    return target


if __name__ == "__main__":
    for project_name in PROJECTS:
        package(project_name, DOWNLOADS)
