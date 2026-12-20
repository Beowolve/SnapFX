// Validate the built output, including assets and fragment links that Markdown checks miss.
const fs = require("node:fs");
const path = require("node:path");
const root = path.join(__dirname, "build");
const api = path.resolve(__dirname, "../snapfx-core/build/docs/javadoc");
const domain = "https://snapfx.org";
const pages = require("./.generated/index.json");
const {stories, model} = require("./src/components/flow-model");
const errors = new Set();
const documents = new Map();

const showcase = require("./showcase.json");
const home = documentAt("/").replaceAll("<!-- -->", "");
if (!home.includes(`v${showcase.version} · Migration guide`) || !home.includes(`SnapFX in ${showcase.seconds} seconds.`)) {
  errors.add("Homepage release or duration differs from the showcase");
}

function documentAt(url) {
  if (!documents.has(url)) {
    const file = path.join(root, url === "/" ? "index.html" : url + ".html");
    documents.set(url, fs.existsSync(file) ? fs.readFileSync(file, "utf8") : "");
  }
  return documents.get(url);
}

function checkLink(source, link) {
  const url = new URL(link, domain + source);
  if (url.origin !== domain) return;
  const target = decodeURIComponent(url.pathname);
  if (target.startsWith("/api/")) {
    if (!fs.existsSync(api) && !process.argv.includes("--require-api")) return;
    const file = path.join(api, target.slice(5) || "index.html");
    if (!fs.existsSync(file)) {
      errors.add(source + " → missing JavaDoc " + target);
    } else if (url.hash && !fs.readFileSync(file, "utf8").includes('id="' + decodeURIComponent(url.hash.slice(1)) + '"')) {
      errors.add(source + " → missing JavaDoc member " + link);
    }
    return;
  }
  const asset = path.join(root, target);
  if (target.startsWith("/api-versions/") && target.endsWith("/") &&
      fs.existsSync(path.join(asset, "index.html"))) return;
  if (fs.existsSync(asset) && fs.statSync(asset).isFile()) return;
  const html = documentAt(target);
  if (!html) errors.add(source + " → missing page or asset " + target);
  const fragment = decodeURIComponent(url.hash.slice(1));
  if (html && fragment && !html.includes('id="' + fragment + '"')) {
    errors.add(source + " → missing section " + link);
  }
}

const archives = fs.existsSync(path.join(__dirname, "versions.json")) ? require("./versions.json") : [];
const archivedPages = archives.flatMap(version =>
  fs.readdirSync(path.join(__dirname, "versioned_docs/version-" + version))
    .filter(file => /\.mdx?$/.test(file)).map(file => "/" + version + "/" + path.parse(file).name));
const indexes = [pages, ...Object.values(require("./.generated/archives.json"))];
for (const guide of indexes.flat()) {
  for (const section of guide.sections) {
    if (section.fragment) checkLink(guide.url, guide.url + "#" + section.fragment);
  }
}
for (const source of ["/", ...pages.map(page => page.url), ...archivedPages]) {
  const html = documentAt(source);
  if (!html) errors.add("Missing output for " + source);
  const story = source.slice(1);
  if (Object.hasOwn(stories, story)) {
    const graph = model(story, 0, 320);
    if ((html.match(/react-flow__node-guide/g) || []).length !== graph.nodes.length ||
        (html.match(/react-flow__edge-path/g) || []).length !== graph.edges.length) {
      errors.add("Missing server-rendered diagram elements on " + source);
    }
  }
  for (const match of html.matchAll(/<video\b[^>]*?\sposter="([^"]+)"/g)) {
    checkLink(source, match[1]);
  }
  for (const match of html.matchAll(/<(?:a|img|video|source)\b[^>]*?\s(?:href|src)="([^"]+)"/g)) {
    checkLink(source, match[1]);
  }
}
if (process.argv.includes("--require-api") && !fs.existsSync(path.join(root, "api/search.html"))) {
  errors.add("The built portal is missing JavaDoc search");
}
if (errors.size) throw new Error([...errors].join("\n"));
console.log("Checked " + documents.size + " pages, including links, assets and section anchors.");
