# SnapFX Releasing Guide

This guide describes the maintainer release flow for SnapFX.

## Versioning Model

- Versioning is Git-driven via `gradle-jgitver` (configured in `build.gradle.kts`).
- Use annotated tags for releases and RCs. Lightweight tags can add a distance suffix such as `-0` to the artifact version. The release workflow checks the resolved Gradle version against the requested tag before building.
- Without matching tags in local history, builds derive from `0.0.0`.

Inspect the resolved version:

```bash
./gradlew version
```

## Release-Ready Track (`0.x`) vs Public Launch (`1.0.0`)

- Feature scope is frozen for 1.0. Keep release automation healthy and prioritize stability, compatibility and documentation.
- Validate the documented setup in a separate consumer project and record the supported API baseline before freezing signatures.
- Use RC drill tags (`v0.x.y-rc.z`) to validate full release automation without committing to a public stable cut.
- Only cut `v1.0.0` after an explicit go-public decision and after release-readiness gates are green (docs, packaging, publishing, QA, platform validation).
- Before the final `v1.x` cut, remove the temporary macOS jpackage app-version major-floor workaround so demo and core versions match exactly again.

## Branch and Release Flow

- Current phase: active implementation happens on `main`.
- Future phase (after `develop` exists): integrate features on `develop`, then merge `develop` -> `main` for releases.
- Create release tags from `main`.

## Pre-Release Checklist

- Ensure local branch is up to date.
- Ensure working tree is clean.
- Run full test suite:
  - `./gradlew test`
  - `python -B scripts/test_release_version.py` (matching and mismatched tags)
- Complete the [documentation release gate](#documentation-release-gate) for user-visible changes and before the first stable release.
- Ensure [CHANGELOG.md](CHANGELOG.md) contains an up-to-date `Unreleased` section for the release scope.

## Tag and Publish

Create and push release tag:

```bash
git tag -a vX.Y.Z -m "Release vX.Y.Z"
git switch --detach vX.Y.Z
./gradlew version "-PreleaseTag=vX.Y.Z"
git switch main
git push --atomic origin main refs/tags/vX.Y.Z
```

Milestone helper script:

```bash
./scripts/tag-roadmap-milestone.ps1 -Milestone "0.2"
```

Optional push using helper:

```bash
./scripts/tag-roadmap-milestone.ps1 -Milestone "0.2" -Push
```

## CI/CD Release Automation

- CI workflow (`.github/workflows/ci.yml`) runs tests on every push and pull request.
- Release workflow (`.github/workflows/release.yml`) runs when a `v*` tag is pushed.
- Release workflow runs the following jobs:
  - `build-release-assets` (Linux): tests, core JAR, JavaDoc, demo distributions and documentation release checks
  - `build-demo-jpackage` (matrix: Windows/macOS/Linux): `:snapfx-demo:jpackageImage` + `:snapfx-demo:packageJPackageImageZip`
  - `release-gate`: requires successful base assets and checks the latest attempt for each demo before either publication. Only a cancelled job with no runner, no steps and GitHub's explicit hosted-runner acquisition failure may be deferred. Build failures, ambiguous cancellations and missing job data block publication.
  - `publish-maven-central` (Linux, stable tags `>= v1.0.0`): publishes `:snapfx-core` to Sonatype Central via the OSSRH staging API compatibility endpoint
  - `publish-release` (Linux): collects base assets and successful demos, generates SHA256 checksums (`*.sha256`) and notes with `git-cliff`, publishes one GitHub Release, and posts the release notes to Discord when `DISCORD_RELEASE_WEBHOOK` is configured
  - `append-demos`: adds missing demo assets to an existing release without repeating Maven publication, release notes or Discord notifications.
- Demo `jpackage` assets are published with OS-specific names:
  - `snapfx-demo-jpackage-image-windows-<tag>.zip`
  - `snapfx-demo-jpackage-image-macos-<tag>.zip`
  - `snapfx-demo-jpackage-image-linux-<tag>.zip`

### Recover a deferred demo

The Actions run can remain red after a runner shortage. Check the release and the gate warning, then re-run the affected matrix job. Its dependent jobs check the release again and append the missing ZIP and SHA256 file. Never move the tag.

For an expired run, choose **Actions → Release → Run workflow** on the default branch and supply the existing tag and platform. For example:

```powershell
gh workflow run release.yml -f tag=v0.9.1 -f platform=macos
```

Manual runs build only the selected platform from the tag and cannot create releases. Existing pairs are skipped. A missing checksum can be repaired only if the ZIP digest matches. Investigate mismatches manually. This recovery path requires mutable releases.

### Optional GitHub Secret (Discord Notification)

- `DISCORD_RELEASE_WEBHOOK` (Discord webhook URL for release-note notifications after GitHub Release publish)

## Maven Central Publishing (`snapfx-core`)

### Manual validation without publication

1. In GitHub Actions open **Maven Central Validation**, select **Run workflow** and choose `main` in the upstream repository. For a new rehearsal select `upload-new` and leave both other fields empty. No tag is needed. The run uses the jgitver version at the selected commit.
2. The workflow checks secret presence, runs tests, builds the API docs and signs a private local Maven repository. GnuPG checks the binary, sources, JavaDoc, POM and Gradle metadata against the expected primary fingerprint. Review the pinned fingerprint in the workflow when rotating keys.
3. This run makes a **real upload** to the [Central Portal](https://central.sonatype.com/publishing). Token authentication and namespace permissions are exercised by the upload. The [Publisher API](https://central.sonatype.org/publish/publish-portal-api/) receives `USER_MANAGED`. The workflow never calls a publish or delete endpoint.
4. The summary records the deployment ID. After `VALIDATED`, the workflow downloads all five files, compares them with the signed originals and launches the example projects using those downloads. Wait for the example step to finish.
5. In the Portal, match the deployment ID and select **Drop** for this rehearsal. Never click **Publish** on a validation run. After an interrupted upload, a timeout or a failed example, inspect the Portal before retrying. Keep failed deployments if Sonatype support is investigating.

### Test an existing deployment

Select `test-existing` and enter the deployment UUID and the exact core version from the original run summary. Keep the deployment in Central until the tests finish. This mode checks the status and downloads the runtime JAR and detached signature. It never signs or uploads. A missing deployment fails the check.

Both modes run the demo test suite against the verified JAR using `-PvalidatedCoreJar=<absolute path>`. The tests verify class origin, start MainDemo and SimpleExample and check the visible docking panels. The ordinary demo build continues to depend on the local core project.

### Stable tags

The separate release workflow targets stable tags `>= v1.0.0`. It still uses the OSSRH compatibility endpoint. Before the first stable release, complete the handoff to Central Portal and verify manual approval. The Gradle upload alone does not complete publication.

### Required GitHub Secrets

- `MAVEN_CENTRAL_USERNAME` (Sonatype Central portal token username)
- `MAVEN_CENTRAL_PASSWORD` (Sonatype Central portal token password)
- `SIGNING_KEY` (ASCII-armored private PGP key)
- `SIGNING_PASSWORD` (PGP key passphrase)

### Gradle Wiring

- Repository target: `sonatypeCentral`
- Default publish URL:
  - `https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/`
- Override options (if needed):
  - Gradle property: `mavenCentralReleaseUrl`
  - Environment variable: `MAVEN_CENTRAL_RELEASE_URL`

### Local Validation

- Always validate packaging/signing prerequisites locally before tagging:

```bash
./gradlew :snapfx-core:publishToMavenLocal
```

- Use the manual validation workflow above for remote checks.

### Release Checklist Additions (Central)

- Namespace ownership is verified in Sonatype Central (`org.snapfx`).
- Portal token is valid and stored in GitHub secrets.
- PGP key is valid (not expired/revoked) and loaded via `SIGNING_KEY` / `SIGNING_PASSWORD`.
- Release tag is stable and `>= v1.0.0` (`vX.Y.Z`) when Central publishing should run.

## Release Asset Checksums

Release workflow generates SHA256 checksum files for all uploaded release assets:

- `release-assets/base/*.(zip|tar|jar).sha256`
- `release-assets/jpackage/*.zip.sha256`

Each checksum file contains one line:

```text
<sha256>  <filename>
```

Local verification examples:

```powershell
Get-FileHash -Algorithm SHA256 .\path\to\artifact.zip
Get-Content .\path\to\artifact.zip.sha256
```

```bash
sha256sum artifact.zip
cat artifact.zip.sha256
```

## Documentation release gate

Build with JDK 21 and run `./gradlew :snapfx-core:javadoc --rerun-tasks` followed by `python -B scripts/public_api.py`. Inspect any diff against the previous release, including changes to return types and transitive module requirements. Update migration notes and compatibility tests before using `--write` to propose a new baseline. Review the resulting diff. The signature check cannot prove semantic compatibility, compare behavior, callbacks and persistence separately.

Use Python 3.11+, JDK 21 and Maven 3.9 on PATH. Run `./gradlew :snapfx-core:publishToMavenLocal` and `python -B -m scripts.verify_examples` at the repository root with a display. The check extracts the public ZIPs into fresh directories and overrides the preview version with the candidate from its generated POM. Maven downloads pass through a temporary loopback mirror that checks publication dates. The website build also uses Python to package the downloads.

Documentation is a release criterion for 1.0.0. Review the published candidate before creating the stable tag. Record the results in the release checklist or candidate issue. A green build alone does not establish that the walkthroughs match the product.

1. Run `./gradlew test :snapfx-core:javadoc` on JDK 21. This runs the applications, verifies restore across sessions, compiles the consumer module and compiles short Java snippets against the demo dependencies.
2. In `website`, run `node check-age.js` before `npm ci --no-fund --no-audit`, then `npm run build` and `node verify.js --require-api`. Serve the production output with `npm run serve`. The tag workflow repeats these build checks before publication.
3. Use a fresh project for each installation route. Follow the published Gradle and Maven instructions with and without a module descriptor. Open the first layout and move a panel. For 1.0.0 switch the preview instructions and their tests to the verified stable coordinates before tagging.
4. Compare the candidate settings and API with the guides. Verify defaults, persistence keys, theme changes, shortcut bindings and the close lifecycle. Check upgrades from the previous release with a saved layout.
5. On desktop and mobile, check both themes, keyboard-only navigation, search, downloads, the interactive diagram and video playback. Follow deep links to the generated API. Compare screen recordings with the current MainDemo and flag older controls.
6. On the deployed candidate, check the domain, JavaDoc version, coverage and download links. Resolve broken workflows before the stable tag.

## Documentation Site Publishing (GitHub Pages + `snapfx.org`)

- Docs workflow (`.github/workflows/docs-pages.yml`) runs on every push to `main` and via manual `workflow_dispatch`.
- Workflow build/publish steps:
  - verify dependency ages, then run both test suites and generate JavaDoc and core coverage with `xvfb-run -a ./gradlew --no-daemon -Pcoverage test :snapfx-core:javadoc jacocoTestReport`
  - include JavaDoc through the website preparation script (`website/.generated/assets/api`) and verify the packaged search page
  - build the Docusaurus site (`website`)
  - include the JaCoCo HTML report under `/coverage/` and the generated README badge at `/coverage/badge.svg`
  - publish the built site (`website/build`) to GitHub Pages
  - write `CNAME` with `snapfx.org` so custom-domain routing stays attached
- Repository requirements:
  - GitHub Pages source must be set to `GitHub Actions`
  - DNS for `snapfx.org` must point to the repository Pages endpoint
- Published URLs:
  - docs portal: `https://snapfx.org/`
  - API JavaDoc: `https://snapfx.org/api/`
- Versioning policy:
  - keep docs/API publication as `latest` only during pre-`1.0.0` release-readiness
  - start multi-version docs/API publication after the first stable `1.0.0` release

After publication, check out the clean annotated stable tag in detached mode. Run `./gradlew :snapfx-core:javadoc --rerun-tasks` and then, in `website`, `npm run archive -- 1.0.0` (substitute the actual stable version). The command checks the tag and JavaDoc title and refuses to replace an archive. Run `npm run build`, inspect the version selector, guides and API links, then bring the new versions manifest, versioned docs and sidebars, static downloads and API directory back to the integration branch for review. Keep current guides at the root and archives under their numeric version.

## Demo Smoke Validation (Per OS)

Use these commands after unpacking `snapfx-demo-jpackage-image-<os>-<tag>.zip`:

- Windows:
  - `.\SnapFX-Demo\SnapFX-Demo.exe`
- macOS:
  - `open ./SnapFX-Demo.app`
- Linux:
  - `chmod +x ./SnapFX-Demo/bin/SnapFX-Demo`
  - `./SnapFX-Demo/bin/SnapFX-Demo`

Smoke policy:
- Required: validate the package on at least one local/developer OS environment per release candidate.
- Nice to have: validate additional OS packages manually when hardware/VMs are available.
- Covered by CI: release pipeline already builds/packages all OS artifacts; manual smoke exists to detect runtime UX regressions not covered by build success alone.

Minimum smoke checklist for the tested OS package(s):
- App starts without local JDK installation.
- Main window opens with expected default layout.
- One basic interaction works (for example moving a panel tab and closing/reopening a node).
- App exits cleanly without crash dialog.

### Optional CI Startup Smoke (Recommended)

Feasible CI automation scope:
- Start the packaged demo executable/app image per OS in a short timeout window.
- Verify process startup and non-crash exit path (or controlled termination after successful start probe).

Out of scope for pure CI startup smoke:
- Rich GUI interaction checks like drag-and-drop UX parity across OS (these remain manual or require dedicated UI automation infrastructure).

## Release Notes

- Release notes are generated with `git-cliff` (`cliff.toml`).
- Notes are grouped by commit prefix between tags. Version preparation commits (`chore(release): prepare vX.Y.Z`) are omitted from GitHub and Discord release notes.
- Keep [CHANGELOG.md](CHANGELOG.md) aligned with tagged releases by moving `Unreleased` entries into the new tag section.
