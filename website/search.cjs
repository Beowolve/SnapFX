// Prefer exact terms over spelling corrections, especially for API identifiers.
function near(term, word) {
  if (term.length < 5 || Math.abs(term.length - word.length) > 1) return false;
  let i = 0;
  while (i < term.length && term[i] === word[i]) i++;
  if (term.length !== word.length) {
    return term.slice(i + Number(term.length > word.length)) === word.slice(i + Number(word.length > term.length));
  }
  return term.slice(i + 1) === word.slice(i + 1) ||
    (term[i] === word[i + 1] && term[i + 1] === word[i] && term.slice(i + 2) === word.slice(i + 2));
}

const synonyms = {persist: "save", divider: "splitter", detach: "float", unpin: "restore", rearrange: "reorder"};
function termsFor(query) {
  return [...new Set(query.toLowerCase().match(/[\p{L}\p{N}_]+/gu))].filter(t => !["a","the","and","to","how"].includes(t));
}

function score(page, section, terms) {
  const title = page.title.toLowerCase();
  const heading = section.heading.toLowerCase();
  const body = section.text.toLowerCase();
  const text = title + " " + body;
  let rank = 0;
  const hits = [];
  for (const term of terms) {
    let hit = term;
    if (!text.includes(hit)) {
      const alias = Object.hasOwn(synonyms, term) && synonyms[term];
      hit = alias && text.includes(alias) ? alias :
        text.match(/\w+/g)?.find(word => near(term, word) || (word.endsWith("s") && near(term, word.slice(0, -1))));
      if (!hit) return null;
      rank -= 18;
    }
    hits.push(hit);
    rank += heading.includes(hit) ? 12 : title.includes(hit) ? 10 : 1;
    if (title.startsWith(hit)) rank += 4;
    if (hit === term && body.includes(hit + "(") && hit.length > 5) rank += 8;
  }
  const phrase = terms.join(" ");
  if (heading === phrase) rank += 20;
  if (terms.length > 1 && body.replace(/\b(a|the|and|to) /g, "").includes(phrase)) rank += 24;
  const start = Math.max(0, body.indexOf(hits.find(hit => body.includes(hit)) || "") - 42);
  const preview = (start ? "…" : "") + section.text.slice(start, start + 150) + (body.length > start + 150 ? "…" : "");
  return {title: page.title, heading: section.heading, hits, rank, preview,
    url: page.url + (section.fragment ? "#" + section.fragment : "")};
}

function matches(query, guides) {
  const terms = termsFor(query);
  if (!terms.length) return [];
  return guides.flatMap(page => page.sections.map(section => score(page, section, terms)))
    .filter(Boolean).sort((a,b) => b.rank - a.rank).slice(0, 12);
}

module.exports = {matches};
