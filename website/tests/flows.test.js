const {test} = require("node:test");
const assert = require("node:assert/strict");
const {verifyDate} = require("../check-age");

test("npm publication dates require seven full days, including transitive artifacts", () => {
  const now = Date.parse("2026-12-16T10:00:00Z");
  verifyDate("example", "2026-12-09T10:00:00Z", now);
  for (const date of [undefined, "invalid", "2026-12-09T10:00:00.001Z"]) {
    assert.throws(() => verifyDate("example", date, now));
  }
});

const {stories, model} = require("../src/components/flow-model");

test("each illustrated guide has a valid graph at every step and width", () => {
  for (const [name, story] of Object.entries(stories)) {
    const guide = require("node:fs").readFileSync(__dirname + "/../docs/" + name + ".md","utf8");
    assert.ok(guide.includes('<Flow story="' + name + '"'), name);
    for (let step=0; step<story.options.length; step++) {
      for (const width of [280, 390, 740]) {
        const {nodes, edges, height} = model(name, step, width);
        const ids = new Set(nodes.map(n => n.id));
        assert.equal(ids.size, nodes.length);
        for (const edge of edges) assert.ok(ids.has(edge.source) && ids.has(edge.target));
        for (const node of nodes) {
          assert.ok(node.position.x >= 0 && node.position.x + node.width <= width);
          assert.ok(node.position.y + node.height <= height);
          for (const other of nodes) {
            if (node !== other && node.position.y === other.position.y) {
              assert.ok(Math.abs(node.position.x - other.position.x) >= node.width, name);
            }
          }
        }
      }
    }
  }
});

test("a transfer moves the panel between graphs exactly once", () => {
  for (const [step, owner] of ["main","float","main"].entries()) {
    const graph = model("floating", step, 700);
    assert.deepEqual(graph.edges.filter(e => e.target === "console").map(e => e.source), [owner]);
  }
});
