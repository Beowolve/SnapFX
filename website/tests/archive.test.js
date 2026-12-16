const {test} = require("node:test");
const assert = require("node:assert/strict");
const {freezeGuide, archive} = require("../archive");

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

test("rejects unsafe archive names before writing", () => {
  assert.throws(() => archive(".", "../invalid", "."), /numeric release version/);
});
