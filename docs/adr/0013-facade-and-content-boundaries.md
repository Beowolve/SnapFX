# ADR 0013: Protect framework state and isolate content serialization

Status: Accepted

## Context

Applications could replace the running drag service's drop handlers or clear the hidden-node list without updating panel placement. Exported controllers exposed implementation details. Implementing the content serializer required a direct Gson dependency even when an application used another JSON library.

## Decision

Expose JavaFX Base, Graphics and Controls transitively in JPMS. Applications need these modules to use the properties, nodes and controls in public signatures. Declare JavaFX Controls as a Gradle API dependency so the generated Maven POM also includes it at compile time. Keep Gson private to the implementation.

Keep the graph public for layout construction. Limit access to the facade's engine and drag service to its package. Provide factories for diagnostics that observe the same graph and drag state. Place controllers and snapshot orchestration under each domain's non-exported `internal` package. Expose a live unmodifiable list of hidden nodes and use the existing removal operation during demo reset.

Exchange content as JSON object text at the application boundary. Parse it strictly on save and embed the object directly so older layouts remain readable. A Java null omits state. Arrays, primitives and JSON null are invalid top-level content.

## Consequences

The application owns the lifetime of each diagnostic view. Graph and drag listeners use weak registrations so long-lived services cannot retain discarded views. Detaching explicitly unregisters the listeners to stop work even when the application keeps a view for reuse. Automatic clipboard exports pause with the inspector. Only the overlay needs frame updates because drag targets can change without replacing the drag object. Hiding its window, detaching or ending the drag stops the timer.

Applications using the earlier facade or content APIs must migrate and recompile. JPMS enforces the internal package boundary. Classpath users can still reach public classes in those packages, which remain unsupported. Gson remains a core runtime dependency. Text conversion adds parsing work on save but leaves the choice of JSON library to the application.
