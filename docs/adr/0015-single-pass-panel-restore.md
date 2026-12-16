# ADR 0015: Create restored panels once

Status: Accepted

## Context

Validation used to create panels in temporary graphs and then repeat the same work after closing existing windows. A stateful factory could register duplicate editors or fail on the second call. Skipping malformed window entries also allowed incomplete snapshots to replace a working layout.

## Decision

Validate the snapshot structure and reject invalid window entries at their original JSON paths. Decode floating trees in isolated graphs in array order. Load the main tree last because the main serializer already constructs its tree and sidebar entries before applying them. Plain layouts use that serializer directly. Replace floating windows only after decoding succeeds, using the prepared roots.

Wrap factory exceptions in `DockLayoutLoadException` with the original cause and the path of the affected node.

## Consequences

The factory runs once per saved panel occurrence, including repeated IDs. Applications must supply fresh nodes and avoid relying on creation order. SnapFX cannot roll back external callback side effects or failures during native window creation.
