import React, {useState} from "react";

const positions = {LEFT:"Left", TOP:"Top", CENTER:"Tab", BOTTOM:"Bottom", RIGHT:"Right"};
export default function Docking() {
  const [position, setPosition] = useState("BOTTOM");
  const [locked, setLocked] = useState(false);
  return <section className="dock-lab" aria-label="Interactive docking diagram">
    <div className="lab-toolbar">
      <span>Workspace.java</span>
      <button aria-pressed={locked} onClick={() => setLocked(!locked)}>{locked ? "Unlock" : "Lock"}</button>
    </div>
    <div className={"layout-grid place-" + position} key={position}>
      <div className="lab-project"><strong>Project</strong><span>⌄ src<br/>　Main<br/>　View<br/>› test</span></div>
      <div className="lab-editor"><strong>Editor</strong>
        <div aria-hidden="true">{[70,46,80,54,30].map(w => <i key={w} style={{width:w+"%"}}/>)}</div>
      </div>
      <div className="lab-console"><strong>Console</strong><span>❯ Ready</span></div>
    </div>
    <div className="lab-controls" role="group" aria-label="Dock Console relative to Editor">
      {Object.entries(positions).map(([key,label]) =>
        <button key={key} disabled={locked} aria-pressed={position === key} onClick={() => setPosition(key)}>{label}</button>)}
    </div>
    <output>{locked ? "workspace.setLocked(true)" : "DockPosition." + position}</output>
  </section>;
}
