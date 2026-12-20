import React from "react";
import Layout from "@theme/Layout";
import Link from "@docusaurus/Link";
import useBrokenLinks from "@docusaurus/useBrokenLinks";
import CodeBlock from "@theme/CodeBlock";
import Docking from "../components/Docking";
import samples from "../../.generated/samples.json";
import showcase from "../../showcase.json";

export default function Home() {
  useBrokenLinks().collectAnchor("showcase");
  return <Layout title="JavaFX docking layouts" description="Build dockable workspaces in JavaFX. Try the layout, install SnapFX and run a complete Java example.">
    <main className="landing">
      <header className="mast">
        <div className="spread">
          <div>
            <Link to="/release-status" className="edition">v{showcase.version} · Migration guide</Link>
            <h1>Docking for<br/><em>JavaFX.</em></h1>
            <p>Give users control of their workspace. Split editors, group tabs, float tools and restore the layout on the next launch.</p>
            <div className="actions"><Link className="primary" to="/getting-started">Get started →</Link>
              <Link to="#showcase">Watch the showcase · {showcase.seconds}s</Link></div>
            <small>JDK 21　 /　 JavaFX 21　 /　 Gradle &amp; Maven</small>
          </div>
          <div><Docking/><small className="caption">Try a position to move Console relative to Editor.</small></div>
        </div>
      </header>
      <div className="spread feature">
        <div><span className="edition">01　 /　 Compose</span><h2>Start with two panels.</h2>
          <p>Wrap existing JavaFX controls in a docking layout. Keep your own data model and event handlers.</p>
          <Link to="/tutorial-first-layout">Run the complete editor →</Link></div>
        <CodeBlock language="java">{samples.quickStart}</CodeBlock>
      </div>
      <div className="spread feature">
        <div><span className="edition">02　 /　 Explore</span><h2 id="showcase">SnapFX in {showcase.seconds} seconds.</h2>
          <p>Watch SnapFX {showcase.version} reorder tabs, expand a group and run a custom command while the layout stays locked.</p>
          <p><Link to="/gallery#showcase">Watch in Full HD with music and explore the demo gallery →</Link></p>
          <a href="https://github.com/Beowolve/SnapFX/releases/latest">Download a desktop demo ↗</a></div>
        <video controls playsInline preload="none" poster="/img/snapfx-showcase.png" aria-label="SnapFX showcase without sound" src="/img/snapfx-showcase.mp4"/>
      </div>
      <nav className="pathways" aria-label="Explore the documentation">
        <Link to="/user-guide">Understand the model →</Link>
        <Link to="/persistence">Save a workspace →</Link>
        <Link to="/api-reference">Explore the API →</Link>
      </nav>
    </main>
  </Layout>;
}
