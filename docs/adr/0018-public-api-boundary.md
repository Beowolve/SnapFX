# ADR 0018 — Verify exported types and protect observable state

Status: Accepted

## Context

A direct write to the root property skipped layout ID assignment and revision tracking. Writing the revision could invalidate the inspector independently of a graph operation. The drag service separately tracks a pending press and an active drag, so a caller could announce a gesture without activating it. The generated JavaDoc also listed types outside the module exports.

## Decision

Use JavaFX read-only wrappers for the graph root, revision and active drag reference. Retain the graph operations and gesture lifecycle as the writers. Preserve listeners and the identity of live values. The model still offers low-level mutable children for layout construction, with explicit parent, selection and divider responsibilities.

Treat public and protected declarations in exported packages as supported. Keep the existing layout engine, views, model and drag service available to applications that own them. Prefer factory and callback composition through SnapFX for normal use. Internal controllers, theme helpers and Gson stay outside the supported signatures.

Check exported signatures, generic declarations, constants and transitive module requirements with JDK 21. Compare the JavaDoc type search index to the same set. Use compiler export diagnostics and strict JavaDoc checks to catch inaccessible types and broken references.

## Consequences

The three return type changes require recompilation during the preview. Listener-only consumers can keep observing the same properties. After the stable release, review any intentional baseline update for source and binary compatibility. A textual diff may include harmless declaration reordering. It cannot detect changes to behavior, defaults, annotations or serialized layouts. Keep real consumer builds, lifecycle tests and layout migration checks alongside it.
