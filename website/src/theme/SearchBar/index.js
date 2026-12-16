import React, {useEffect, useRef, useState} from "react";
import Link from "@docusaurus/Link";
import pages from "../../../.generated/index.json";
import archives from "../../../.generated/archives.json";
import {useLocation} from "@docusaurus/router";

function matches(query, guides) {
  const terms = query.toLowerCase().trim().split(/\s+/);
  return guides.map(page => {
    const title = page.title.toLowerCase();
    const text = page.text.toLowerCase();
    const positions = terms.map(term => text.indexOf(term));
    if (positions.includes(-1)) return null;
    const start = Math.max(0, positions[0] - 42);
    const rank = terms.reduce((score, term) =>
      score + (title.includes(term) ? 3 : 0) + (text.includes(term + "(") ? 1 : 0), 0);
    return {...page, rank,
      preview: (start ? "…" : "") + page.text.slice(start, start + 130) + "…"};
  }).filter(Boolean).sort((a,b) => b.rank - a.rank);
}

export default function SearchBar() {
  const dialog = useRef(null);
  const input = useRef(null);
  const [query, setQuery] = useState("");
  const version = useLocation().pathname.split("/")[1];
  const guides = Object.hasOwn(archives, version) ? archives[version] : pages;
  const results = query.trim() ? matches(query, guides) : [];
  function open() {
    dialog.current.showModal();
    input.current.focus();
    input.current.select();
  }
  useEffect(() => {
    const key = e => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        open();
      }
    };
    document.addEventListener("keydown", key);
    return () => document.removeEventListener("keydown", key);
  }, []);
  return <>
    <button className="search-trigger" onClick={open} aria-label="Search documentation">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true"><circle cx="10" cy="10" r="7"/><path d="M15 15L22 22"/></svg>
      <span>Search docs</span><kbd>Ctrl K</kbd>
    </button>
    <dialog ref={dialog} className="docs-search" aria-label="Documentation search">
      <div><input ref={input} type="search" aria-label="Search guides" placeholder="Search guides and code…" value={query}
        onChange={e => setQuery(e.target.value)}
        onKeyDown={e => {if (e.key === "Enter") dialog.current.querySelector("a")?.click();}}/>
      <button onClick={() => dialog.current.close()}>Esc</button></div>
      <p role="status">{query.trim() ? results.length + " results" : "Try “sidebar”, “setNodeFactory” or “splitter”."}</p>
      {results.map(item => <Link key={item.url} to={item.url} onClick={() => dialog.current.close()}>
        <strong>{item.title}</strong><small>{item.preview}</small>
      </Link>)}
    </dialog>
  </>;
}
