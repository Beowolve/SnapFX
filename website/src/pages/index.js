import React from "react";
import Layout from "@theme/Layout";
import Link from "@docusaurus/Link";
import CodeBlock from "@theme/CodeBlock";
import Docking from "../components/Docking";
import samples from "../../.generated/samples.json";

export default function Home() {
  return <Layout title="JavaFX docking layouts" description="Build dockable workspaces in JavaFX. Try the layout, install SnapFX and run a complete Java example.">
    <main className="landing">
      <header className="mast">
        <div className="spread">
          <div>
            <Link to="/release-status" className="edition">v0.11.0 · Public preview</Link>
            <h1>Docking for<br/><em>JavaFX.</em></h1>
            <p>Give users control of their workspace. Split editors, group tabs, float tools and restore the layout on the next launch.</p>
            <div className="actions"><Link className="primary" to="/getting-started">Get started →</Link>
              <Link to="/gallery">See the demo</Link></div>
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
        <div><span className="edition">02　 /　 Explore</span><h2>See it in a real app.</h2>
          <p>MainDemo puts the layout controls alongside the editor. Drag a tab, change the theme or inspect the live layout graph.</p>
          <a href="https://github.com/Beowolve/SnapFX/releases/latest">Download a desktop demo ↗</a></div>
        <video controls playsInline preload="none" poster="/img/stills/overview.png" aria-label="Explore Settings and Debug in MainDemo" src="/img/overview.webm"/>
      </div>
      <nav className="pathways" aria-label="Explore the documentation">
        <Link to="/user-guide">Understand the model →</Link>
        <Link to="/persistence">Save a workspace →</Link>
        <Link to="/api-reference">Explore the API →</Link>
      </nav>
    </main>
  </Layout>;
}
