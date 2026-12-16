// Run before npm ci. An unchanged artifact already locked seven days ago is old enough.
const {execFileSync} = require("node:child_process");
const {setTimeout: delay} = require("node:timers/promises");
const minimumAge = 7 * 24 * 60 * 60 * 1000;

function verifyDate(name, published, now) {
  if (!(Date.parse(published) <= now - minimumAge)) {
    throw new Error("Missing or too recent npm publication: " + name + " " + published);
  }
}

async function metadata(name) {
  for (let attempt = 0; ; attempt++) {
    try {
      const result = await fetch("https://registry.npmjs.org/" + encodeURIComponent(name), {
        signal: AbortSignal.timeout(30000)
      });
      if (!result.ok) throw new Error(name + ": HTTP " + result.status);
      return await result.json();
    } catch (error) {
      if (attempt === 2) throw error;
      await delay(1500 * (attempt + 1));
    }
  }
}

async function check() {
  const now = Date.now();
  const git = (...args) => execFileSync("git", args, {cwd:__dirname, encoding:"utf8", maxBuffer: 8e6}).trim();
  const cutoff = new Date(now - minimumAge).toISOString();
  const base = git("log", "-1", "--format=%H", "--before=" + cutoff, "--", "package-lock.json");
  const old = base ? JSON.parse(git("show", base + ":website/package-lock.json")).packages : {};
  const pending = Object.entries(require("./package-lock.json").packages).filter(([key, pkg]) => {
    const previous = old[key];
    return key && (!previous || ["name","version","resolved","integrity"].some(k => previous[k] !== pkg[k]));
  });
  const count = pending.length;
  async function worker() {
    while (pending.length) {
      const [key, pkg] = pending.pop();
      const name = pkg.name || key.split("node_modules/").pop();
      const info = await metadata(name);
      const dist = info.versions?.[pkg.version]?.dist;
      if (!dist || !pkg.integrity || pkg.integrity !== dist.integrity || pkg.resolved !== dist.tarball) {
        throw new Error("Registry artifact mismatch for " + name);
      }
      verifyDate(name, info.time?.[pkg.version], now);
      console.log(name, pkg.version, info.time[pkg.version]);
    }
  }
  await Promise.all(Array.from({length: 4}, worker));
  console.log("Verified " + count + " npm artifacts since " + cutoff);
}

if (require.main === module) check().catch(error => {console.error(error); process.exitCode = 1;});
module.exports = {verifyDate};
