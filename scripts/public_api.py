"""Compare JDK 21 public and protected declarations with the reviewed JPMS surface."""
import argparse
import difflib
import json
import os
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
CLASSES = ROOT / "snapfx-core/build/classes/java/main"
BASELINE = ROOT / "snapfx-core/api/public-api.txt"
INDEX = ROOT / "snapfx-core/build/docs/javadoc/type-search-index.js"


def javap(*args):
    executable = str(Path(os.environ["JAVA_HOME"]) / "bin/javap") if os.getenv("JAVA_HOME") else "javap"
    return subprocess.check_output([executable, "-J-Dfile.encoding=UTF-8", *args],
                                   text=True, encoding="utf-8").replace("\r\n", "\n")


def surface(module, declarations):
    exports = re.findall(r"^  exports ([\w.]+);", module, re.MULTILINE)
    requires = re.findall(r"^  requires transitive ([\w.]+);", module, re.MULTILINE)
    if "module org.snapfx {" not in module or not exports:
        raise ValueError("Missing org.snapfx exports")
    result = ["module org.snapfx {"]
    result.extend(f"  requires transitive {name};" for name in sorted(requires))
    result.extend(f"  exports {name};" for name in sorted(exports))
    result.append("}")
    types = {}
    for block in re.finditer(r"^((?:public|protected) [^\n]+ \{)\n(.*?)^\}", declarations, re.M | re.S):
        header, members = block.groups()
        name = re.search(r"\b(?:class|interface|enum) ([\w.$]+)", header)[1]
        if name.rpartition(".")[0] in exports:
            types[name] = (header, members)
    if not types:
        raise ValueError("No accessible classes found")
    for name, (header, members) in sorted(types.items()):
        if "$" in name and name.rsplit("$", 1)[0] not in types:
            continue
        result.append("\n" + header)
        result.extend(members.rstrip().splitlines())
        result.append("}")
    return "\n".join(result) + "\n"


def check_javadoc(api, index):
    documented = {item["p"] + "." + item["l"].replace(".", "$")
                  for item in json.loads(index[index.index("["):index.rindex("]") + 1]) if "p" in item}
    exported = set(re.findall(r"^(?:public|protected) .*?\b(?:class|interface|enum) ([\w.$]+)", api, re.M))
    if documented != exported:
        raise ValueError(f"JavaDoc missing {sorted(exported - documented)}, "
                         f"non-exported types {sorted(documented - exported)}")


def current():
    module = javap(str(CLASSES / "module-info.class"))
    classes = sorted(str(path.relative_to(CLASSES).with_suffix("")).replace(os.sep, ".")
                     for path in CLASSES.rglob("*.class") if path.stem not in {"module-info", "package-info"})
    return surface(module, javap("-protected", "-constants", "-classpath", str(CLASSES), *classes))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="Replace the baseline for review")
    args = parser.parse_args()
    actual = current()
    check_javadoc(actual, INDEX.read_text(encoding="utf-8"))
    if args.write:
        BASELINE.parent.mkdir(exist_ok=True)
        BASELINE.write_text(actual, encoding="utf-8", newline="\n")
    expected = BASELINE.read_text(encoding="utf-8")
    if actual != expected:
        print("".join(difflib.unified_diff(expected.splitlines(True), actual.splitlines(True),
                                           fromfile="reviewed", tofile="compiled")))
        raise SystemExit("Public API changed. Review compatibility before updating the baseline.")
    print("Public API matches the reviewed baseline.")
