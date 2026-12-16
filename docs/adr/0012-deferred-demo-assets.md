# ADR 0012: Defer demo assets only for unassigned hosted runners

Status: Accepted

## Context

A hosted macOS runner shortage blocked a release before any demo step ran. Publishing before packaging completes would hide real platform-specific build failures.

## Decision

Wait for the matrix and inspect the latest job per platform, including partial retries. Require successful builds unless a cancelled job has no runner, an empty step list and the explicit GitHub runner acquisition failure annotation. Unknown results block both publication targets.

Use the existing GitHub release as the boundary between initial publication and append-only recovery. Manual recovery builds the selected tag with read-only permissions. The upload job uses the workflow revision and never executes the downloaded package.

## Consequences

Runner queues can still delay publication. A changed GitHub diagnostic fails closed until reviewed. The workflow can report failure alongside a published release. Recovery requires mutable releases and preserves existing downloads.
