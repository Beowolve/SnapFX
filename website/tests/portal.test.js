const {test} = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const root = path.resolve(__dirname, "..");
const read = file => fs.readFileSync(path.join(root, file), "utf8");

test("the script, Gradle and music guide agree on the default track", () => {
  const defaultTrack = read("../scripts/update-showcase.ps1").match(/\$Music = "([a-z-]+)"/)[1];
  assert.ok(read("../snapfx-demo/build.gradle.kts").includes(`gradleProperty("showcaseMusic").getOrElse("${defaultTrack}")`));
  assert.ok(read("../docs/music/README.md").includes(`\`-Music ${defaultTrack}\` (default)`));
});

test("all showcase music masters contain 58 seconds of stereo audio", () => {
  for (const track of ["afterglow", "window-seat", "a-paper-sky"]) {
    const flac = fs.readFileSync(path.join(root, "../docs/music", track + ".flac"));
    assert.equal(flac.toString("ascii", 0, 4), "fLaC", track);
    // FLAC STREAMINFO packs sample rate, channel count, bit depth and sample count together.
    const info = flac.readBigUInt64BE(18);
    assert.equal((info >> 41n) & 7n, 1n, track);
    assert.equal(info & ((1n << 36n) - 1n), 58n * (info >> 44n), track);
  }
});

test("the showcase ships both MP4 editions and a widescreen poster", () => {
  const {version, seconds} = require("../showcase.json");
  assert.ok(read("../examples/editor/pom.xml").includes(`<snapfx.version>${version}</snapfx.version>`));
  assert.ok(Number.isInteger(seconds) && seconds > 0);
  for (const file of ["static/img/snapfx-showcase.mp4", "../docs/images/snapfx-showcase.mp4"]) {
    const video = fs.readFileSync(path.join(root, file));
    assert.equal(video.toString("ascii", 4, 8), "ftyp", file);
    assert.ok(video.indexOf("moov") > 0 && video.indexOf("moov") < video.indexOf("mdat"), file);
    const header = video.subarray(0, video.indexOf("mdat"));
    assert.ok(header.includes("SnapFX " + version), file);
    assert.equal(header.includes("soun"), file.startsWith("../docs/"), file);
    const movie = header.indexOf("mvhd");
    assert.ok(movie > 0);
    assert.equal(header.readUInt32BE(movie + 20) / header.readUInt32BE(movie + 16), seconds, file);
  }
  const poster = fs.readFileSync(path.join(root, "static/img/snapfx-showcase.png"));
  assert.equal(poster.readUInt32BE(16) * 9, poster.readUInt32BE(20) * 16);
});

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

test("onboarding uses the same stable coordinates as the tested README", () => {
  const guide = read("docs/getting-started.md");
  const coordinates = read("../README.md").match(/org\.snapfx:snapfx-core:([\d.]+)/);
  assert.ok(coordinates);
  for (const project of ["fxml", "editor"]) {
    const gradle = read("../examples/" + project + "/build.gradle.kts");
    assert.ok(gradle.includes('if (providers.gradleProperty("snapfxVersion").isPresent) {'));
    assert.ok(gradle.includes('orElse("' + coordinates[1] + '")'));
    const catalog = read("../gradle/libs.versions.toml");
    for (const key of ["javafx-runtime", "javafx-plugin"]) {
      const version = catalog.match(new RegExp(key + ' = "([^"]+)"'))[1];
      assert.ok(gradle.includes('"' + version + '"'));
    }
  }
  assert.ok(read("../examples/editor/pom.xml").includes("<snapfx.version>" + coordinates[1] + "</snapfx.version>"));
  assert.ok(guide.includes(coordinates[0]));
  assert.ok(guide.includes("<version>" + coordinates[1] + "</version>"));
  assert.ok(guide.includes("v" + coordinates[1]));
  for (const file of ["../README.md", "docs/getting-started.md", "docs/release-status.md",
    "docs/troubleshooting.md", "../examples/editor/README.md", "../examples/fxml/README.md"]) {
    const content = read(file);
    assert.match(content, /Maven Central/, file);
    assert.doesNotMatch(content, /publishToMavenLocal|mavenLocal\s*\{|until .*available|once available|before publication|locally installed build/i, file);
  }
  assert.equal(require("../showcase.json").version, coordinates[1]);
  assert.ok(read("docs/intro.md").includes("Upgrade to " + coordinates[1]),
    "Update the upgrade link for the documented release");
  assert.ok(read("docs/release-status.md").includes(coordinates[1]));
  assert.ok(read("docs/comparison.md").includes("| SnapFX " + coordinates[1] + " |"),
    "Review the framework comparison for the documented release");
});

test("guide sources are UTF-8 and avoid stale roadmap copy", () => {
  for (const file of fs.readdirSync(path.join(root, "docs")).filter(name => /\.mdx?$/.test(name))) {
    assert.doesNotMatch(read("docs/" + file), /\uFFFD|Ã[\x80-\xbf]/, file);
  }
});

test("search ranks the right guide section for tasks, identifiers and typos", () => {
  const {matches} = require("../search.cjs");
  const guides = JSON.parse(read(".generated/index.json"));
  for (const [query, expected] of Object.entries({
    "FXML": "/fxml",
    "DockFX": "/from-dockfx",
    "AnchorFX": "/from-anchorfx",
    "InfoNode": "/from-infonode",
    "save layout": "/persistence#try-two-sessions",
    "restore workspace": "/persistence",
    "reorder tabs": "/docking#reorder-tabs",
    "setNodeFactory": "/persistence",
    "splitter": "/splitters",
    "floating window": "/floating",
    "dark mode": "/themes",
    "sideabr": "/sidebars",
    "drag and drop": "/docking"
  })) {
    const first = matches(query, guides)[0];
    assert.equal(expected.includes("#") ? first?.url : first?.url.split("#")[0], expected, query);
  }
  assert.deepEqual(matches("  ", guides), []);
  assert.deepEqual(matches("zzzunknown999", guides), []);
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
