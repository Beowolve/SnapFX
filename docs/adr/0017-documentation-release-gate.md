# ADR 0017: Verify documentation before publication

Status: Accepted

## Context

A library consumer needs to reproduce the first layout outside the repository. The demo has dependencies that ordinary consumers do not have, and compiling core alone cannot detect an obsolete installation snippet or a broken API link.

## Decision

Publish the source files used by JavaFX example tests. Compile them as an independent module with the descriptor extracted from Getting Started. Compile short Java fragments as part of the demo test source set, which includes the optional AtlantaFX dependency. Keep the samples out of the shipped core JAR.

Build the portal in the required base release job. Check generated links and local assets, including JavaDoc method anchors. Keep Pages deployment separate. Require a manual review of the published candidate for the first stable release.

Serve a single preview version until stable publication. After that, freeze guide text, sample sources and API pages at the same annotated release tag.

## Consequences

The release job needs the existing website toolchain. A documentation error prevents publication even if the demo packages build. A deferred demo retry does not repeat the base job or replace an existing release. The compiled snippets use a small application context, so fresh Gradle and Maven consumer checks remain part of the release review.
