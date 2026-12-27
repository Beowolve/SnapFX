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

## Stable release policy

- Preserve public API compatibility with the 1.0.0 baseline unless a breaking release is explicitly planned. Review changes in consumer applications.
- Use the manual Central validation workflow to rehearse changes to signing or publication. Verify both demos against the signed deployment.
- Confirm release approval after reviewing CI, documentation, packaging and platform checks.
- Verify that the packaged demo uses the numeric project version (`X.Y.Z`) on every platform.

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
- After updating the example coordinates, [render the showcase](docs/ANIMATED_GIFS.md#render-the-showcase) with `.\scripts\update-showcase.ps1` and review both videos and the poster.
- Complete the [documentation release gate](#documentation-release-gate) for user-visible changes and stable releases.
- Review [CHANGELOG.md](CHANGELOG.md) and move the relevant `Unreleased` entries into the release section before tagging.
- Run `python -B -m scripts.release_docs candidate vX.Y.Z` with the intended stable tag. Expect the numeric release version. Check the README links, introduction, upgrade instructions and framework comparison against the new release, including changes to supported features and limitations.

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

The shared `action-policy` job runs before external Actions. Pin each action to the full release commit with a trailing version comment such as `# v1.2.3`. Run `python -B -m scripts.verify_action_age` to verify the tag, publication date and Node runtime, including nested Actions. CI requires seven full days since publication. Dependabot checks for GitHub Actions version updates weekly with a nine-day cooldown because a Git tag can predate the published release.

Pages and release builds use the Node 24 version in `website/.node-version`. Keep the git-cliff binary version explicit in the release workflow and review it alongside the action. The Gradle setup uses the standard GitHub Actions cache.

- CI workflow (`.github/workflows/ci.yml`) runs tests on every push and pull request.
- Release workflow (`.github/workflows/release.yml`) runs when a `v*` tag is pushed.
- Release workflow runs the following jobs:
  - `build-release-assets` (Linux): tests, core JAR, JavaDoc, demo distributions and documentation release checks
  - `build-demo-jpackage` (matrix: Windows/macOS/Linux): `:snapfx-demo:jpackageImage` + `:snapfx-demo:packageJPackageImageZip`
  - `release-gate`: requires successful base assets and checks the latest attempt for each demo before either publication. Only a cancelled job with no runner, no steps and GitHub's explicit hosted-runner acquisition failure may be deferred. Build failures, ambiguous cancellations and missing job data block publication.
  - `publish-maven-central` (Linux, stable tags `>= v1.0.0`): stages the signed core in Central Portal for manual approval and verifies the downloaded files
  - `publish-release` (Linux): collects base assets and successful demos, generates SHA256 checksums (`*.sha256`) and notes with `git-cliff`, publishes one GitHub Release, and posts the release notes to Discord when `DISCORD_RELEASE_WEBHOOK` is configured
  - **Append missing demo assets** (`append-demos`) adds missing demo assets to an existing release without repeating Maven publication, release notes or Discord notifications.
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

Stable tags from `v1.0.0` reuse the validation workflow with the tag as a required version check. The deployment name is `SnapFX release vX.Y.Z`. Preview tags skip Central. A successful validation includes all five file comparisons, the demo suite and the three example ZIPs. The next job waits for public availability without Portal credentials.

1. Before tagging, review the candidate documentation and check that no deployment for the target version is pending.
2. Wait for validation to pass and **Await manual Central approval and verify public downloads** to start. Match the deployment ID in its summary, the release name, the tag and the exact coordinates in [Central Portal](https://central.sonatype.com/publishing).
3. Only after explicit final approval select **Publish** on that release deployment. Never publish a rehearsal. Inspect the Portal before retrying an upload to avoid duplicates.
4. The public check polls Maven Central once per minute for about an hour. It verifies all five SHA-256 digests before GitHub publication and Discord notification. If approval or propagation takes longer, use **Re-run failed jobs** after publication. Do not rerun the upload. Investigate any checksum mismatch before continuing.
5. After publication, run all three downloads without version overrides in clean environments. Check that they resolve the stable version from Maven Central.

### Required GitHub Secrets

- `MAVEN_CENTRAL_USERNAME` (Sonatype Central portal token username)
- `MAVEN_CENTRAL_PASSWORD` (Sonatype Central portal token password)
- `SIGNING_KEY` (ASCII-armored private PGP key)
- `SIGNING_PASSWORD` (PGP key passphrase)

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

Use Python 3.11+, JDK 21 and Maven 3.9 on PATH. Run `./gradlew :snapfx-core:publishToMavenLocal` and `python -B -m scripts.verify_examples` at the repository root with a display. The check extracts the public ZIPs into fresh directories and overrides the example dependency version with the candidate from its generated POM. Maven downloads pass through a temporary loopback mirror that checks publication dates. The website build also uses Python to package the downloads.

Review the locally served production build before creating the stable tag. Record the results in the release checklist or candidate issue. A green build alone does not establish that the walkthroughs match the product.

1. Run `./gradlew test :snapfx-core:javadoc` on JDK 21. This runs the applications, verifies restore across sessions, compiles the consumer module and compiles short Java snippets against the demo dependencies.
2. In `website`, run `node check-age.js` before `npm ci --no-fund --no-audit`, then `npm run build` and `node verify.js --require-api`. Serve the production output with `npm run serve`. The tag workflow repeats these build checks before publication.
3. Use a fresh project for each installation route. Follow the published Gradle and Maven instructions with and without a module descriptor. Open the first layout and move a panel. Check that the README, guides and examples use the same release coordinates.
4. Compare the candidate settings and API with the guides. Verify defaults, persistence keys, theme changes, shortcut bindings and the close lifecycle. Check upgrades from the previous release with a saved layout.
5. On desktop and mobile, check both themes, keyboard-only navigation, search, downloads, the interactive diagram and video playback. Follow deep links to the generated API. Compare screen recordings with the current MainDemo and flag older controls.
6. Verify links on the local build before tagging. After Pages deployment, check the domain, JavaDoc version, coverage and download links.

## Documentation Site Publishing (GitHub Pages + `snapfx.org`)

- The Release workflow builds a temporary archive from the annotated stable tag before Central upload. It checks the rendered stable selector, JavaDoc title and the default SnapFX dependency inside each example ZIP. The job does not commit the archive.
- Docs Pages (`.github/workflows/docs-pages.yml`) builds on pushes to `main`, manual dispatch and completion of the Release workflow. Deployment waits for a published stable GitHub release matching the example POM and the first entry in `website/versions.json`. A missing archive leaves the current site live and adds a warning to the workflow summary. A mismatched built archive fails validation.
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
  - Serve the current guides and JavaDoc at the root.
  - Build each archive from the corresponding annotated tag.

After publication, check out the clean annotated stable tag in detached mode. Run `./gradlew :snapfx-core:javadoc --rerun-tasks` and then, in `website`, `npm run archive -- 1.1.0` (substitute the actual stable version). The command checks the tag and JavaDoc title and refuses to replace an archive. Verify that the archived API uses English navigation. If the local JDK used another locale, use the contents of the published JavaDoc JAR (excluding `META-INF`) after matching its SHA-256 digest to the GitHub release. Check the archived introduction, FAQ and migration guide for references to the development branch. Run `npm run build`, inspect the version selector, guides and API links, then bring the new versions manifest, versioned docs and sidebars, static downloads and API directory back to the integration branch for review. Keep current guides at the root and archives under their numeric version.

### Complete the documentation release

1. After building the reviewed archive, run `python -B -m scripts.release_docs verify` from the repository root. Update [STATUS.md](STATUS.md) with the published release and its links. Review [DONE.md](DONE.md) and [ROADMAP.md](ROADMAP.md).
2. Commit the reviewed archive and status updates together. Push to `main` to trigger Docs Pages. Confirm that the deployment step ran, since the workflow can also finish successfully while waiting for an archive.
3. On `snapfx.org`, switch between Development, the new stable version and the previous release. Check version-specific search results, the migration guide, comparison, JavaDoc and all three downloads. Record the results in the release issue or local notes.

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
