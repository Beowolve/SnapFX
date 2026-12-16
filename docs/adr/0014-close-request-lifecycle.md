# ADR 0014: Close request lifecycle

Status: Accepted

## Context

A decision or completion callback can synchronously close the same panel again. A retained window can also forward close requests after its panels have returned to the main layout.

## Decision

Track active nodes by object identity per SnapFX instance. Ignore overlapping requests in full to preserve the scope of a floating group decision. Keep unrelated closes available during callbacks. Release reservations in a finally block so cancellation and exceptions never block later requests.

Use the same unregistration path for reattachment, silent removal and normal window closure. Disconnect window callbacks, shortcut filters and providers when ownership ends.

## Consequences

An ignored nested request emits no completion event. Decision exceptions propagate before the requested action. Completion exceptions propagate after the action. Neither rolls back independent changes made by user callbacks. The guard handles synchronous reentry and does not provide synchronization across threads.
