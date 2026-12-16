# 0019. Require manual approval for Maven Central releases

Status — Accepted

## Context

The previous Gradle staging endpoint left the Portal handoff unverified. A valid signature alone cannot establish that applications can consume the uploaded library.

## Decision

Use the same Central Portal workflow for rehearsals and stable releases. Gradle signs into an isolated repository. Only the upload step receives both Portal credentials during submission. Require a matching stable tag for release naming and always request `USER_MANAGED`.

Compare all five downloaded files with their verified originals. Run the demos with the downloaded runtime and run the standalone projects against the downloaded repository. Block GitHub publication on any failure for a stable tag.

## Consequences

An independent job fetches the five public files without credentials and checks their SHA-256 digests before GitHub publication and Discord notification. A timeout can be retried without another upload. Pages keeps the previous site until the documented GitHub release exists. The maintainer checks the exact deployment ID before approval. A retry can create a duplicate deployment. Follow the [release checklist](../../RELEASING.md) and never approve a rehearsal.
