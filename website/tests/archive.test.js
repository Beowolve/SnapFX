const {test} = require("node:test");
const assert = require("node:assert/strict");
const {freezeGuide, archive} = require("../archive");

test("the newest archived release is stable and keeps its public URL", () => {
  const [stable] = require("../versions.json");
  const {docs} = require("../docusaurus.config").presets[0][1];
  assert.equal(docs.lastVersion, stable);
  assert.equal(docs.versions[stable].path, stable);
  assert.equal(docs.versions[stable].banner, "none");
  assert.equal(docs.versions.current.path, "/");
  assert.equal(docs.versions.current.label, "Development");
});

test("archives keep guide, API, source and download references together", () => {
  const page = freezeGuide(
    '[Guide](/closing#policy) [Ref](https://snapfx.org/api/org.snapfx/index.html) ![Tool](/img/tool.png)\n<Example name="Demo"/>',
    "1.2.0", {Demo:"class Demo {}"});
  assert.ok(page.includes("(/1.2.0/closing#policy)"));
  assert.ok(page.includes("/api-versions/1.2.0/org.snapfx/index.html"));
  assert.ok(page.includes("(/img/tool.png)"));
  assert.ok(page.includes("class Demo {}"));
  assert.ok(page.includes("/downloads/1.2.0/Demo.java"));
});

test("archived guides link to the matching starter ZIP", () => {
  assert.equal(freezeGuide("[ZIP](/downloads/gradle.zip)", "1.2.0", {}),
    "[ZIP](/downloads/1.2.0/gradle.zip)");
});

test("archive pins repository links without changing resource paths", () => {
  const repo = "https://github.com/Beowolve/SnapFX";
  for (const [source, target] of [
    ["releases/latest", "releases/tag/v1.2.0"],
    ["blob/main/CHANGELOG.md", "blob/v1.2.0/CHANGELOG.md"],
    ["tree/main/src/main/resources", "tree/v1.2.0/src/main/resources"],
    ["issues", "issues"]
  ]) {
    assert.equal(freezeGuide("[Link](" + repo + "/" + source + ")", "1.2.0", {}),
      "[Link](" + repo + "/" + target + ")");
  }
});

test("rejects unsafe archive names before writing", () => {
  assert.throws(() => archive(".", "../invalid", "."), /numeric release version/);
});
