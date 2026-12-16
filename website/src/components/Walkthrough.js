import React from "react";
import recordings from "../../recordings.json";

export default function Walkthrough({name}) {
  const {slug, title, caption} = recordings[name];
  return <figure className="walkthrough">
    <video controls playsInline preload="none" poster={"/img/stills/" + slug + ".png"}
      aria-label={title} src={"/img/" + slug + ".webm"} />
    <figcaption>
      <strong>{title}</strong>
      <a href={"/img/stills/" + slug + "-detail.png"} target="_blank" rel="noopener noreferrer">View still ↗</a>
      <span>{caption}</span>
    </figcaption>
  </figure>;
}
