import React, {useEffect, useRef, useState} from "react";
import Link from "@docusaurus/Link";
import pages from "../../../.generated/index.json";
import archives from "../../../.generated/archives.json";
import {useLocation} from "@docusaurus/router";

import search from "../../../search.cjs";

function highlighted(text, hits) {
  // Search terms are restricted to letters, digits and underscores.
  const pattern = new RegExp("(" + hits.join("|") + ")", "giu");
  return text.split(pattern).map((part, i) => i % 2 ? <mark key={i}>{part}</mark> : part);
}

function navigate(event) {
  if (event.key === "Escape") {
    event.preventDefault();
    event.currentTarget.close();
    return;
  }
  const links = Array.from(event.currentTarget.querySelectorAll("a"));
  const index = links.indexOf(event.target);
  if (event.key === "Enter" && event.target.type === "search") {
    event.preventDefault();
    links[0]?.click();
  }
  if (!links.length || !["ArrowDown", "ArrowUp"].includes(event.key)) return;
  event.preventDefault();
  const next = (index < 0 && event.key === "ArrowUp" ? 0 : index) + (event.key === "ArrowDown" ? 1 : -1);
  if (index >= 0 && next === -1) event.currentTarget.querySelector("input").focus();
  else links[(next + links.length) % links.length].focus();
}

export default function SearchBar() {
  const dialog = useRef(null);
  const input = useRef(null);
  const [query, setQuery] = useState("");
  const version = useLocation().pathname.split("/")[1];
  const guides = Object.hasOwn(archives, version) ? archives[version] : pages;
  const api = guides === pages ? "/api/" : "/api-versions/" + version + "/";
  const results = query.trim() ? search.matches(query, guides) : [];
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
    <dialog onKeyDown={navigate} ref={dialog} className="docs-search" aria-label="Documentation search">
      <div><input ref={input} type="search" aria-label="Search guides" placeholder="Search guides and code…" value={query}
        onChange={e => setQuery(e.target.value)}/>
      <button onClick={() => dialog.current.close()}>Esc</button></div>
      <p role="status">{query.trim() ? results.length + " results" : "Try “sidebar”, “setNodeFactory” or “splitter”."}</p>
      {results.map(item => <Link key={item.url} to={item.url} onClick={() => dialog.current.close()}>
        <strong>{highlighted(item.title, item.hits)}</strong>
        {item.heading && <> › {highlighted(item.heading, item.hits)}</>}
        <small>{highlighted(item.preview, item.hits)}</small>
      </Link>)}
      {query.trim() && <a href={api + "search.html?q=" + encodeURIComponent(query.trim())}>
        Search JavaDoc for “{query.trim()}”
      </a>}
    </dialog>
  </>;
}
