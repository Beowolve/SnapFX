// Build a small, local search index and copy the exact sources compiled by Gradle.
const fs = require("node:fs");
const path = require("node:path");
const {stories} = require("./src/components/flow-model");
const recordings = require("./recordings.json");
const out = path.join(__dirname, ".generated");
const javaDoc = path.resolve(__dirname, "../snapfx-core/build/docs/javadoc");
const generatedApi = path.join(out, "assets/api");
// Never carry removed declarations forward from a previous build.
fs.rmSync(generatedApi, {recursive: true, force: true});
if (fs.existsSync(path.join(javaDoc, "index.html"))) {
  fs.cpSync(javaDoc, generatedApi, {recursive: true});
}
const source = path.resolve(__dirname, "../snapfx-core/src/test/java/org/snapfx/documentation/examples");
fs.mkdirSync(path.join(out, "assets/downloads"), {recursive: true});
require("node:child_process").execFileSync(process.platform === "win32" ? "python" : "python3",
  ["-B", "scripts/package_examples.py"], {cwd: path.resolve(__dirname, ".."), stdio: "inherit"});
const samples = {};
const intro = fs.readFileSync(path.join(__dirname, "docs/intro.md"), "utf8");
samples.quickStart = intro.match(/```java\r?\n([\s\S]*?)```/)[1].trim();
const fxml = path.resolve(__dirname, "../examples/fxml/src/main/java/example");
for (const name of ["FirstLayout", "Dashboard", "Workspace", "CounterApp", "CounterController"]) {
  const file = name + ".java";
  samples[name] = fs.readFileSync(path.join(name.startsWith("Counter") ? fxml : source, file), "utf8");
  fs.writeFileSync(path.join(out, "assets/downloads", file), samples[name]);
}
fs.writeFileSync(path.join(out, "samples.json"), JSON.stringify(samples));
const docs = path.join(__dirname, "docs");
function guide(raw, url) {
  const title = raw.match(/^# (.+)$/m)?.[1];
  if (!title) throw new Error("Missing page heading in " + url);
  const sections = raw.split(/(?=^## )/m).map((part, index) => {
    const heading = index ? part.match(/^## (.+)/)[1] : "";
    const fragment = heading.toLowerCase().replace(/[^\p{L}\p{N}_ -]/gu, "").replace(/ /g, "-");
    const text = part.replace(/^import .*$/gm, "").replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
      .replace(/[\x60#*<>|]/g, " ").replace(/\s+/g, " ").trim();
    return {heading, fragment, text};
  });
  return {title, url, sections};
}

const pages = fs.readdirSync(docs).filter(f => /\.mdx?$/.test(f)).map(file => {
  const raw = fs.readFileSync(path.join(docs, file), "utf8");
  const text = raw.replace(/<Flow story="([\w-]+)"\s*\/>/g, (_, name) => {
    const story = stories[name];
    return [story.title, ...story.options, ...story.notes].join(" ");
  }).replace(/<Walkthrough name="(\w+)"\s*\/>/g, (_, name) => {
    const {title, caption} = recordings[name];
    return title + " " + caption;
  }).replace(/<Example name="(\w+)"\s*\/>/g, (_, name) => {
    if (!samples[name]) throw new Error("Unknown example " + name);
    return samples[name];
  });
  return guide(text, "/" + path.parse(file).name);
});
fs.writeFileSync(path.join(out, "index.json"), JSON.stringify(pages));
const versions = fs.existsSync(path.join(__dirname, "versions.json")) ? require("./versions.json") : [];
const archived = {};
for (const version of versions) {
  const dir = path.join(__dirname, "versioned_docs/version-" + version);
  archived[version] = fs.readdirSync(dir).filter(f => /\.mdx?$/.test(f)).map(file => {
    const text = fs.readFileSync(path.join(dir, file), "utf8");
    return guide(text, "/" + version + "/" + path.parse(file).name);
  });
}
fs.writeFileSync(path.join(out, "archives.json"), JSON.stringify(archived));
