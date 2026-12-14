# Beginner feature review · 0.2.1

The first exercise asks a question with a checkable answer. The second uses a three-person file so that a beginner can predict the result before clicking. See [Your first network](first-network.md).

| Beginner task | What changed or stayed deliberate | Check |
| --- | --- | --- |
| Start without a file | The included example comes first on the creation screen. It opens separately. | 77 characters, 254 links, original workspace preserved. |
| Read circle sizes | The guide reports a local leader or a tie. Directions are available when all visible links have arrows. | Valjean has 36 links. In messages.csv Bob receives two. Alice and Cara each send one. |
| Understand a color | Reusing groups requires complete visible assignments. The worker checks membership before recoloring. | Missing assignments hide reuse. Mixed links and empty views get guidance. |
| Locate a name | The guide distinguishes a missing Label from an unseen element. A local string ID can identify the leader. | An edge-only CSV can have IDs and empty labels. |
| Change a network by hand | Recheck responds to empty, single-element, disconnected and filtered views. Switching workspace or editing while a suggestion is open invalidates stale work. | Back leaves the graph untouched. A completed step needs an explicit repeat. |
| Get help and keep control | Each of the 23 cards has specific help. The panel, Help, optional suggestions and worker use the same local prerequisites. | Network data stays local. A suggested action still needs a click. |
| Save work | The native project and exported image have different uses. | Reopen the project and inspect PNG and SVG output. |

## Verification on Linux with JDK 17

- Maven verifies 91 plugin tests and 19 server tests. The root build additionally checks Gephi plugin metadata. Its category must be `Tool` in the default module bundle. The Gephi 0.11.1 parent keeps the minimum supported host version. The keyring follows its NetBeans platform version.
- Two real Gephi launches with isolated profiles under Xvfb passed 111 desktop assertions each, including native import, cancellation, save/reopen, the example, both degree directions, export and a local simulated provider. The script loads the built module cluster. It does not exercise the interactive NBM installer.
- Five further Gephi 0.11.4 launches passed 842 English, 845 French, 842 Chinese, 842 Italian and 848 German checks, including controls in 240 and 320 pixel panels. These cover rendering and behavior. They do not measure translation quality or live provider accuracy.
- Release tests use a real NBM. They reject unrelated tags, mismatched versions, invalid notes and an archive with a different module identity. Release packaging and download checks are in [the release guide](release.md).

After the Maven builds, run the following sequentially on a desktop QA host with JDK 17, Maven, Python 3, ripgrep, Xvfb and CJK fonts. Override `QA_JDK` for another JDK 17 location. The native probes use disposable profiles under `target/qa` and the desktop scenario uses loopback port 19065 for a fake router.

```sh
QA_GEPHI=0.11.1 QA_USE_BUILT_ARTIFACTS=1 bash scripts/run-desktop-qa.sh
QA_GEPHI=0.11.4 QA_USE_BUILT_ARTIFACTS=1 bash scripts/run-desktop-qa.sh
bash scripts/run-i18n-qa.sh
python3 scripts/package-deliverables.py
python3 scripts/audit-artifacts.py
(cd target/deliverables && sha256sum --check SHA256SUMS)
```

Remaining manual checks include installation and upgrade through Gephi’s plugin manager on Windows and macOS, real assistive technology and observing a first-time user without coaching. The [September results](verification.md) describe earlier builds.
