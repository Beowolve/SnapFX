const {test} = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const root = path.resolve(__dirname, "..");
const read = file => fs.readFileSync(path.join(root, file), "utf8");

test("each walkthrough has a guide, a WebM and matching widescreen stills", () => {
  const recordings = require("../recordings.json");
  const docs = fs.readdirSync(path.join(root, "docs")).filter(file => file.endsWith(".md"))
    .map(file => read("docs/" + file)).join("\n");
  const names = new Set([...docs.matchAll(/<Walkthrough name="(\w+)"/g)].map(match => match[1]));
  assert.deepEqual(names, new Set(Object.keys(recordings)));
  const slugs = Object.values(recordings).map(item => item.slug);
  assert.equal(new Set(slugs).size, slugs.length);
  for (const slug of slugs) {
    const img = path.join(root, "static/img");
    const video = fs.readFileSync(path.join(img, slug + ".webm"));
    assert.equal(video.readUInt32BE(), 0x1a45dfa3, slug);
    const still = suffix => fs.readFileSync(path.join(img, "stills", slug + suffix + ".png"));
    const poster = still("");
    assert.equal(poster.readUInt32BE(16) * 9, poster.readUInt32BE(20) * 16, slug);
    assert.deepEqual(still("-detail").subarray(0, 24), poster.subarray(0, 24), slug);
  }
});

test("onboarding uses the same preview coordinates as the tested README", () => {
  const guide = read("docs/getting-started.md");
  const coordinates = read("../README.md").match(/org\.snapfx:snapfx-core:([\d.]+)/);
  assert.ok(coordinates);
  assert.ok(guide.includes(coordinates[0]));
  assert.ok(guide.includes("<version>" + coordinates[1] + "</version>"));
  assert.ok(guide.includes("v" + coordinates[1]));
  assert.ok(guide.includes("publishToMavenLocal"));
  assert.ok(read("src/pages/index.js").includes("v" + coordinates[1]));
  assert.ok(read("docs/release-status.md").includes(coordinates[1]));
});

test("guide sources are UTF-8 and avoid stale roadmap copy", () => {
  for (const file of fs.readdirSync(path.join(root, "docs")).filter(name => /\.mdx?$/.test(name))) {
    assert.doesNotMatch(read("docs/" + file), /\uFFFD|Ã[\x80-\xbf]/, file);
  }
});

test("the sidebar includes every guide exactly once", () => {
  const ids = [];
  function collect(items) {
    for (const item of items) {
      if (item.items) collect(item.items);
      else ids.push(item.id ?? item);
    }
  }
  collect(require("../sidebars").docsSidebar);
  const files = fs.readdirSync(path.join(root, "docs")).filter(file => /\.mdx?$/.test(file));
  assert.deepEqual(ids.sort(), files.map(name => path.parse(name).name).sort());
});
