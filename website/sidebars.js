/** @type {import('@docusaurus/plugin-content-docs').SidebarsConfig} */
const sidebars = {
  docsSidebar: [
    {type: "doc", id: "intro", label: "Overview"},
    {type: "category", label: "Start here", collapsed: false,
      items: ["getting-started", "tutorial-first-layout", "gallery"]},
    {type: "category", label: "Concepts", items: ["user-guide", "architecture"]},
    {type: "category", label: "Guides", items: [
      "docking", "floating", "sidebars", "closing", "shortcuts", "themes", "splitters", "localization"
    ]},
    {type: "category", label: "Tutorials & recipes", items: ["dashboard", "persistence", "fxml", "examples"]},
    {type: "category", label: "Switching to SnapFX", items: ["comparison", "from-dockfx", "from-anchorfx", "from-infonode"]},
    {type: "category", label: "Reference", items: ["api-reference", "configuration", "css", "format"]},
    {type: "category", label: "Help", items: ["faq", "troubleshooting", "release-status"]}
  ]
};

module.exports = sidebars;
