// Freeze a Docusaurus guide set, its Java sources and the JavaDoc generated at the same tag.
const fs = require("node:fs");
const path = require("node:path");
const {execFileSync} = require("node:child_process");

function freezeGuide(markdown, version, samples) {
  return markdown
    .replace(/https:\/\/github\.com\/Beowolve\/SnapFX\/(releases\/latest|(?:tree|blob)\/main\/)/g,
      (url, route) => route === "releases/latest"
        ? url.replace("latest", "tag/v" + version)
        : url.replace("/main/", "/v" + version + "/"))
    .replace(/https:\/\/snapfx\.org\/api\//g, "https://snapfx.org/api-versions/" + version + "/")
    .replace(/\]\(\/(?!img\/|downloads\/|main-demo\.png)/g, "](/" + version + "/")
    .replace(/\]\(\/downloads\//g, "](/downloads/" + version + "/")
    .replace(/^import Example from .*$/gm, "")
    .replace(/<Example name="(\w+)"\s*\/>/g, (_, name) => {
      if (!samples[name]) throw new Error("Unknown sample " + name);
      return "```java\n" + samples[name].trim() + "\n```\n\n" +
        "[Download " + name + ".java](/downloads/" + version + "/" + name + ".java)";
    });
}

function archive(site, version, api) {
  if (!/^\d+\.\d+\.\d+$/.test(version)) throw new Error("Expected a numeric release version");
  const file = name => path.join(site, name);
  const versions = fs.existsSync(file("versions.json")) ? require(file("versions.json")) : [];
  const guides = file("versioned_docs/version-" + version);
  const sidebar = file("versioned_sidebars/version-" + version + "-sidebars.json");
  const reference = file("static/api-versions/" + version);
  const downloads = file("static/downloads/" + version);
  if (versions.includes(version) || [guides, sidebar, reference, downloads].some(f => fs.existsSync(f))) {
    throw new Error("Refusing to overwrite an existing archive");
  }
  const title = fs.readFileSync(path.join(api, "index.html"), "utf8");
  if (!title.includes("<title>snapfx-core " + version + " API</title>")) {
    throw new Error("Generate JavaDoc on the detached release tag before archiving");
  }
  const samples = require(file(".generated/samples.json"));
  fs.mkdirSync(guides, {recursive:true});
  for (const name of fs.readdirSync(file("docs")).filter(name => /\.mdx?$/.test(name))) {
    const source = fs.readFileSync(file("docs/" + name), "utf8");
    fs.writeFileSync(path.join(guides, name), freezeGuide(source, version, samples));
  }
  fs.mkdirSync(path.dirname(sidebar), {recursive:true});
  fs.writeFileSync(sidebar, JSON.stringify(require(file("sidebars.js")), null, 2) + "\n");
  fs.cpSync(api, reference, {recursive:true});
  fs.cpSync(file(".generated/assets/downloads"), downloads, {recursive:true});
  fs.writeFileSync(file("versions.json"), JSON.stringify([version, ...versions], null, 2) + "\n");
}

if (require.main === module) {
  const version = process.argv[2];
  if (!/^[1-9]\d*\.\d+\.\d+$/.test(version)) throw new Error("Archives begin at stable 1.0.0");
  const git = (...args) => execFileSync("git", args, {cwd:__dirname, encoding:"utf8"}).trim();
  if (git("describe", "--exact-match", "--match", "v" + version, "HEAD") !== "v" + version ||
      git("status", "--porcelain", "--untracked-files=no")) {
    throw new Error("Use a clean checkout of the annotated stable tag");
  }
  require("./prepare");
  archive(__dirname, version, path.resolve(__dirname, "../snapfx-core/build/docs/javadoc"));
}

module.exports = {freezeGuide, archive};
