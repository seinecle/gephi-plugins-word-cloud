# Native interface polish — 2026-09-28

This is a **local plugin update**, not a public deployment. The workflow, graph
operations and routing service are unchanged. Existing connection preferences
are preserved; the follow-up below updates settings/help wording and controls.

## Visual system

- Gephi's native sans-serif font, a 22px step heading, readable 14px instructions
  and a quieter 12px network summary.
- Consistent 16px content gutters, larger paragraph spacing, softly rounded
  choices and fine separators instead of competing borders.
- One blue accent for interaction, with panel-local light/dark palettes selected
  from the host theme. No global look-and-feel overrides or new dependencies.
- Primary choices separated from quieter navigation. Hover, pressed, keyboard
  focus, selected and disabled states are explicit; names remain accessible.
- Choice labels expand to their measured height. No fixed 84px ceiling, and
  wrapped text forwards real press/release/drag events rather than treating any
  release as a click.
- The optional text editor lives in the scrolling content, leaving navigation
  available in short/narrow docks. Its counter wraps, over-limit text remains
  editable, and focusing the editor highlights its border.

## Verification

Build with JDK 17, bypassing this server's Java-25-specific Maven startup:

```sh
rtk proxy env MAVEN_SKIP_RC=1 MAVEN_OPTS= \
  JAVA_HOME=/usr/lib/jvm/temurin-17-jdk-amd64 \
  mvn -B -ntp -f modules/Text2Gephi/pom.xml verify
rtk proxy env QA_USE_BUILT_ARTIFACTS=1 bash scripts/run-desktop-qa.sh
rtk proxy bash scripts/run-i18n-qa.sh
```

`FirstStepsStyleTest` covers light/dark text contrast (at least 4.5:1), growing
choice heights, stable measured bounds, mouse/keyboard activation, cancellation
of a drag-out click, and disabled/hover/pressed rendering.

Initial polish result: **78 unit tests passed**, **84 native desktop assertions
passed**, and **434 native assertions passed in each of the five languages**.
The final desktop and five-locale scripts both exited successfully. No paid
inference was used (the desktop integration uses an isolated fake service).

The native locale scenario verifies EN, FR, simplified Chinese, IT and DE inside
Gephi at 320px and 240px. It checks wrapped labels and parent containment, font
coverage, native dialogs, all authored steps/choices, and preserved 101-word
drafts with disabled submission. Scrollable draft contents are intentionally
excluded from parent-containment assertions. Screenshots and reports are in
`target/qa/i18n/<locale>/`; functional evidence is in
`target/qa/desktop-report.txt`. These diagnostic files are not bundled.

Artifact: `modules/Text2Gephi/target/nbm/text2gephi-0.2.1.nbm`.
No paid provider call or production change is part of this polish.

## Follow-up: user-focused Settings and Help

Settings no longer concatenate branding, command-line instructions, privacy,
attribution and raw URLs into a text box. They now show written-message consent
and a short privacy explanation first, then language information. Advanced
options contain the editable address, provider/metadata disclosure, restore
control and Italian launch help. Attribution is a separate disclosure with named
links. Static headings no longer receive a text caret.

Saving validates locally before changing preferences. An invalid address keeps
the dialog open, shows a readable footer error and scrolls the field into view.
Cancel/Escape do not apply changes. Disabling messages preserves the address for
later, retains the draft, disables Submit and explains offline mode in the guide.
No connection is attempted when changing settings.

Help opens directly from the Help button, without three menu items leading to
the same text dump. It identifies the current step, separates its explanation
from all available choices (not a guessed recommendation), and folds instructions,
network counts and named source links into secondary disclosures. Opening or
closing help does not navigate or execute a graph operation.

Latest local verification: **86 unit tests**, **84 desktop assertions**, and
**3,939 native assertions across EN/FR/zh/IT/DE**, all passing. The locale scenario
also covers settings Save/Cancel, invalid-address correction, remembered offline
configuration, help disclosures and contextual help. There are **135 complete UI
keys** per locale. Screenshots: `target/qa/i18n/fr/settings.png`,
`target/qa/i18n/fr/help.png` and `target/qa/i18n/fr/help-layout.png`.
