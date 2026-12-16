// Build a small, local search index and copy the exact sources compiled by Gradle.
const fs = require("node:fs");
const path = require("node:path");
const {stories} = require("./src/components/flow-model");
const recordings = require("./recordings.json");
const out = path.join(__dirname, ".generated");
const source = path.resolve(__dirname, "../snapfx-core/src/test/java/org/snapfx/documentation/examples");
fs.mkdirSync(path.join(out, "assets/downloads"), {recursive: true});
const samples = {};
const intro = fs.readFileSync(path.join(__dirname, "docs/intro.md"), "utf8");
samples.quickStart = intro.match(/```java\r?\n([\s\S]*?)```/)[1].trim();
for (const name of ["FirstLayout", "Dashboard", "Workspace"]) {
  const file = name + ".java";
  samples[name] = fs.readFileSync(path.join(source, file), "utf8");
  fs.writeFileSync(path.join(out, "assets/downloads", file), samples[name]);
}
fs.writeFileSync(path.join(out, "samples.json"), JSON.stringify(samples));
const docs = path.join(__dirname, "docs");
const pages = fs.readdirSync(docs).filter(f => /\.mdx?$/.test(f)).map(file => {
  const raw = fs.readFileSync(path.join(docs, file), "utf8");
  const title = raw.match(/^# (.+)$/m)?.[1];
  if (!title) throw new Error("Missing page heading in " + file);
  const text = raw.replace(/<Flow story="([\w-]+)"\s*\/>/g, (_, name) => {
    const story = stories[name];
    return [story.title, ...story.options, ...story.notes].join(" ");
  }).replace(/<Walkthrough name="(\w+)"\s*\/>/g, (_, name) => {
    const {title, caption} = recordings[name];
    return title + " " + caption;
  }).replace(/<Example name="(\w+)"\s*\/>/g, (_, name) => {
    if (!samples[name]) throw new Error("Unknown example " + name);
    return samples[name];
  }).replace(/^import .*$/gm, "").replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/[\x60#*_<>|]/g, " ").replace(/\s+/g, " ");
  return {title, url: "/" + path.parse(file).name, text};
});
fs.writeFileSync(path.join(out, "index.json"), JSON.stringify(pages));
const versions = fs.existsSync(path.join(__dirname, "versions.json")) ? require("./versions.json") : [];
const archived = {};
for (const version of versions) {
  const dir = path.join(__dirname, "versioned_docs/version-" + version);
  archived[version] = fs.readdirSync(dir).filter(f => /\.mdx?$/.test(f)).map(file => {
    const text = fs.readFileSync(path.join(dir, file), "utf8");
    return {title:text.match(/^# (.+)$/m)[1], url:"/" + version + "/" + path.parse(file).name, text};
  });
}
fs.writeFileSync(path.join(out, "archives.json"), JSON.stringify(archived));
