# ADR 0013: Protect framework state and isolate content serialization

Status: Accepted

## Context

Applications could replace the running drag service's drop handlers or clear the hidden-node list without updating panel placement. Exported controllers exposed implementation details. Implementing the content serializer required a direct Gson dependency even when an application used another JSON library.

## Decision

Keep the graph public for layout construction. Limit access to the facade's engine and drag service to its package. Provide factories for diagnostics that observe the same graph and drag state. Place controllers and snapshot orchestration under each domain's non-exported `internal` package. Expose a live unmodifiable list of hidden nodes and use the existing removal operation during demo reset.

Exchange content as JSON object text at the application boundary. Parse it strictly on save and embed the object directly so older layouts remain readable. A Java null omits state. Arrays, primitives and JSON null are invalid top-level content.

## Consequences

Applications using preview APIs must migrate and recompile. JPMS enforces the internal package boundary. Classpath users can still reach public classes in those packages, which remain unsupported. Gson remains a core runtime dependency. Text conversion adds parsing work on save but leaves the choice of JSON library to the application.
