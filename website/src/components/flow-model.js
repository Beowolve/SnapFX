// Each row is a layer of the graph. Empty cells preserve a lane across steps.
const item = (id, label, detail, parent, active = true, select) =>
  ({id, label, detail, parent, active, select});

function layout(step, selection) {
  const panel = (id, title, parent, index) =>
    item(id, title, "DockNode", parent, selection === undefined || index === selection,
      selection === undefined ? undefined : index);
  if (step === 0) return [[panel("editor", "Editor")]];
  const vertical = item("stack", "Vertical split", "Editor + Console", step === 2 ? "root" : null, selection !== 0);
  const children = [panel("editor", "Editor", "stack", 1), panel("console", "Console", "stack", 2)];
  if (step === 1) return [[vertical], children];
  return [
    [item("root", "Horizontal split", "DockSplitPane")],
    [panel("project", "Project", "root", 0), vertical],
    [null, ...children]
  ];
}

const stories = {
  architecture: {
    title: "Where does a dock operation go?",
    options: ["Main window", "Floating window"],
    notes: [
      "The main graph records the split. Its layout engine updates the primary scene.",
      "A floating window has its own graph and layout engine. Moving a tool within it leaves the main graph unchanged."
    ],
    rows: step => [
      [item("app", "SnapFX", "Application API")],
      ...["DockGraph", "DockLayoutEngine", "JavaFX scene"].map((label, depth) =>
        ["Main", "Floating"].map((lane, i) => item(lane + depth, label,
          [lane + " window", lane + " renderer", i ? "Tool window" : "Primary stage"][depth],
          depth ? lane + (depth - 1) : "app", step === i, i)))
    ]
  },
  "user-guide": {
    title: "Select a panel or its graph node",
    options: ["Project", "Editor", "Console"],
    preview: () => 2,
    notes: [
      "Project is a direct child of the horizontal split. It spans the full height on the left.",
      "Editor is the first child of the vertical split on the right.",
      "Console sits below Editor. Both belong to the same inner split."
    ],
    rows: step => layout(2, step)
  },
  "tutorial-first-layout": {
    title: "Build the layout in three steps",
    options: ["1 · Editor", "2 · Console", "3 · Project"],
    preview: step => step,
    notes: [
      "Start with a single editor as the graph root.",
      "Dock Console below Editor. Their vertical split becomes the root.",
      "Dock Project to the left of the current root so it spans both rows."
    ],
    rows: step => layout(step)
  },
  persistence: {
    title: "Follow a workspace across sessions",
    options: ["Save", "Restore", "Read error"],
    notes: [
      "Capture layout state on the FX thread. Write the resulting string to storage.",
      "Read the snapshot, then load it on the FX thread. A factory supplies tools that need to be recreated.",
      "In this example an unreadable file disables automatic writes. Keep the original file for recovery."
    ],
    rows(step) {
      const paths = [
        [["Live workspace","Splits and windows"],["saveLayout()","FX thread"],["JSON snapshot","Write to disk"]],
        [["JSON snapshot","Read from disk"],["loadLayout()","FX thread"],["DockNodeFactory","Recreate tools"],["Workspace","Render the layout"]],
        [["Saved file","Read from disk"],["IOException","Cannot read file"],["Default layout","Saving disabled"]]
      ];
      return paths[step].map(([label, detail], i) => [item("stage"+i, label, detail, i ? "stage"+(i-1) : null)]);
    }
  },
  format: {
    title: "Explore the snapshot",
    options: ["Overview", "Main layout", "Floating windows"],
    notes: [
      "Expand a branch to inspect its fields. This is the multi-window envelope.",
      "The main graph describes its root and sidebars. It also tracks the lock and layout ID counter.",
      "Each floating entry carries a graph and window state. Position values may be absent."
    ],
    rows(step) {
      const rows = [
        [item("snapshot","Workspace","JSON object")],
        [item("main","mainLayout","Graph","snapshot",step !== 2,step === 1 ? 0 : 1),
          item("float","floatingWindows[]","Window list","snapshot",step !== 1,step === 2 ? 0 : 2)]
      ];
      if (step === 1) rows.push([item("root","root","Tree","main"),item("bars","sideBars","Tools","main")]);
      if (step === 2) rows.push([item("layout","layout","Graph","float"),item("bounds","Window state","Bounds + pin","float")]);
      return rows;
    }
  },
  floating: {
    title: "Transfer Console between windows",
    options: ["Before", "Float", "Reattach"],
    notes: [
      "Editor and Console share the main graph. The floating window does not exist yet.",
      "Console moves to the floating graph. Editor stays in the main window.",
      "Attach the window back. Its tools return to the main graph and the floating window closes."
    ],
    rows(step) {
      const floating = step === 1;
      return [
        [item("app","SnapFX","Workspace")],
        [item("main","Main","DockGraph","app"),floating ? item("float","Floating","DockGraph","app") : null].filter(Boolean),
        [item("editor","Editor","DockNode","main"),item("console","Console","DockNode",floating ? "float" : "main")]
      ];
    }
  },
  closing: {
    title: "Choose a close decision",
    options: ["Default", "Cancel", "Hide", "Remove"],
    notes: [
      "DEFAULT uses the configured behavior. A fresh workspace hides the tool.",
      "CANCEL leaves the requested tool in place. Use it when the user declines to discard edits.",
      "HIDE retains the instance for a later restore.",
      "REMOVE takes the tool out of the workspace. Release application resources after confirming the result."
    ],
    rows: step => [
      [item("request","Close request","Affected tools")],
      [item("decision",["DEFAULT","CANCEL","HIDE","REMOVE"][step],"Handler result","request")],
      [item("keep","Keep open","Visible","decision",step === 1,1),
        item("hide","Hide","Restorable","decision",step === 0 || step === 2,2),
        item("remove","Remove","Discard","decision",step === 3,3)]
    ]
  },
  localization: {
    title: "Where is the first matching translation?",
    options: ["Provider", "Locale", "English", "Missing"],
    notes: [
      "The application provider supplies the translation. No further lookup is needed.",
      "The provider returns null. A built-in translation exists for the selected locale.",
      "The active locale has no match. The English bundle supplies the text.",
      "No source has a translation. The raw key remains visible for diagnosis."
    ],
    rows: step => ["Application provider","Active locale","English bundle","Raw key"].map((label,i) =>
      [item("lookup"+i,label,step < i ? "Skipped" : step > i ? "No match" : i === 3 ? "Fallback" : "Match",
        i ? "lookup"+(i-1) : null,i <= step,i)])
  }
};

function model(name, step, width) {
  const rows = stories[name].rows(step);
  const nodes = [];
  const edges = [];
  const height = 68;
  const stride = 110;
  rows.forEach((row, depth) => {
    const cell = (width - 12) / row.length;
    const size = Math.min(row.length === 1 ? 224 : 194, Math.floor(cell - 8));
    row.forEach((data, index) => {
      if (!data) return;
      const {id, parent, active} = data;
      nodes.push({
        id, type: "guide", width:size, height,
        data: {...data, hasInput:Boolean(parent), hasOutput:rows[depth+1]?.some(next => next?.parent === id)},
        position: {x:Math.round(6 + cell * (index + 0.5) - size / 2), y:18 + depth * stride},
        handles: [
          {type:"target", position:"top", x:size/2-3, y:-3, width:6, height:6},
          {type:"source", position:"bottom", x:size/2-3, y:height-3, width:6, height:6}
        ]
      });
      if (parent) edges.push({id:parent + "-" + id, source:parent, target:id,
        type:"smoothstep", className:active ? "route-active" : "route-idle",
        pathOptions:{offset:10, borderRadius:9}, animated:active});
    });
  });
  return {nodes, edges, height: 18 + (rows.length-1)*stride + height + 32};
}

module.exports = {model, stories};
