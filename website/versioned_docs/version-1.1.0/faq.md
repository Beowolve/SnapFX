# Frequently asked questions

## Can I keep my existing JavaFX application?

Yes. Insert the result of `buildLayout()` into an existing container. Your menu bar, status bar and application lifecycle can stay outside the workspace. See the [dashboard tutorial](/1.1.0/dashboard).

## Do I need the demo or AtlantaFX?

No. Install snapfx-core and its dependencies. The [demo](/1.1.0/gallery) demonstrates optional controls and themes.

## Why are two IDs needed?

A type key tells the factory what to build. An instance ID tells the layout which copy is where. Multiple editors can share a type. Use your own identity for a file or business object. [See the example](/1.1.0/user-guide#two-forms-of-identity).

## Does saving a layout save my documents?

Only if you explicitly supply application state. The [snapshot format](/1.1.0/format) supports optional panel data. Save user documents separately and do not assume hidden or removed views are your data store.

## Can I prevent a panel from closing?

Set `setCloseable(false)` for the interactive affordance. Use a [close request handler](/1.1.0/closing) for conditional decisions such as unsaved changes. Protect the application shutdown path separately.

## Can I use the main graph to inspect every floating panel?

Each window has a graph. Iterate `workspace.getFloatingWindows()` and inspect each window's graph alongside the main graph. Use the facade to save them together.

## Why does the API version differ from my JAR?

Use the [1.1.0 JavaDoc](https://snapfx.org/api-versions/1.1.0/) with this guide. If your application uses another version, select it in the version menu. See the [upgrade checklist](/1.1.0/release-status) if you are moving from 1.0.0.
