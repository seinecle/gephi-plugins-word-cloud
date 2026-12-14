# Gephi assistant for your first steps

**Which character in Les Misérables appears with the most other characters?** Open the example, make the most connected characters bigger, then show their names. The assistant walks you through these steps inside Gephi. You can try the whole exercise offline, without a key or an account.

## Install the experimental plugin

1. [Download the NBM from Nocode Functions](https://nocodefunctions.com/gephi-plugins/). Keep the file as it is. This experimental build is distributed outside Gephi’s plugin catalogue.
2. In Gephi Desktop, open **Tools → Plugins → Downloaded → Add Plugins**. Select the `.nbm`, tick the plugin and choose **Install**. If Gephi asks about an unsigned plugin, check the source and [download checksum](docs/release.md#check-a-download) before deciding whether to continue. Restart if requested.
3. Open **Window → Gephi assistant for your first steps**. If the panel is missing, check **Tools → Plugins → Installed**.

Tested on Gephi Desktop **0.11.1 and 0.11.4**. The assistant follows Gephi’s language in English, French, German, Italian and simplified Chinese. See [language selection](docs/i18n.md) for the Italian launcher option.

## Start with one question

| What you have | First choice | What to check |
| --- | --- | --- |
| No data yet | **I don’t have a network yet → Try Les Misérables** | The new workspace should show 77 characters and 254 links. |
| A file | **I have a network → Choose a file…** | For a CSV of connections, choose an edges table. Read the report and import into a new workspace. |
| A network already open | **My network is already open in Gephi** | Check the counts. Filters can hide part of a network. |

Follow [two short exercises with answers](docs/first-network.md) or [download the three-person CSV](docs/messages.csv). You can also build a small network by hand. Add two elements and a link in Gephi, then click **Recheck**.

## Read the drawing

- **Arrange** uses ForceAtlas2 to move elements. Nearby circles can be worth investigating. Check the actual links between them.
- **Size** counts the visible links of each element. For arrows you can distinguish senders from recipients. A tie can give several circles the same size.
- **Color groups** suggests groups from the pattern of links. If you reuse earlier groups, check that they still fit edits you made.
- **Show names** uses the Label column. If your file only has IDs, enter names in Gephi’s Data Laboratory.
- **Save** an editable project with **File → Save As**. Export SVG or PNG to share a picture.

Skip any step. **Back** changes the page and leaves your drawing intact. **Repeat** runs a completed action again. **Stop** can leave partial changes. Save a copy before experimenting. For large networks the guide points you to Gephi’s own controls. [Troubleshooting](docs/first-network.md#when-the-result-looks-wrong) covers missing arrows, equal sizes and overlapping names.

## Optional messages

Buttons run locally. Only **Submit** sends what you type to the [routing service](docs/server.md) and its TypeSafe JEV Choice provider. The request includes the step, workflow version, language, request ID and empty context. The plugin does not attach graph data, files or history. Leave private information out of your message. The service suggests a choice for you to confirm.

Messages are limited to 100 words. An over-limit draft stays editable. Turn off sending in **Settings** for offline use. The default endpoint is `https://nocodefunctions.com/v1/intent`. Saved preferences are preserved. The hosted 0.2.0 router supports English and French. The five local guides work independently of the server.

## Build and contribute

Use JDK 17 and Maven on the **feature/first-steps** branch. The repository’s default branch belongs to a different plugin.

```sh
mvn -B -ntp verify --file pom.xml
mvn -B -ntp verify --file server/pom.xml
python3 scripts/generate-localizations.py --check
python3 scripts/generate-workflow-docs.py --check
python3 -B -m unittest discover -s scripts/release
```

Install the file under `modules/Text2Gephi/target/nbm/`. The server is a separate artifact. Neither runtime requires Python or Node. Keep private settings and ledgers outside the checkout and all public files. The ignored `private/` directory is never packaged.

- [Feature review and verification](docs/review.md) · [Developer guide](docs/developer.md) · [Major releases](docs/release.md)
- [Workflow diagram](docs/workflow.md) · [External resources](docs/resources.md) · [Example data and license](docs/dataset.md)
- [Server operations](docs/server.md) · [API, limits and billing](docs/api-budget.md) · [Earlier verification](docs/verification.md)

## Credits, license and retained names

**Matt Artz**'s original Gephi AI assistant idea and work inspired this development:
https://github.com/MattArtzAnthro/gephi-ai

**Clément Levallois** implemented the deliberate beginner-oriented, guided-workflow direction. This does not imply Matt designed, approved or endorsed that direction. Historical direct code adaptations are identified in the existing source comments and [third-party notices](modules/Text2Gephi/THIRD_PARTY_NOTICES.md); intellectual inspiration and code reuse are distinct.

Pedagogical synthesis is informed by Clément's **Gephi Tutorials**:
https://seinecle.github.io/gephi-tutorials/

Apache License 2.0; existing license headers and adapted-code notices are preserved. The NetworkX-derived dataset includes its BSD-3-Clause license. The historical `Text2Gephi` directory, `text2gephi` Maven/module identity, package names and `AssistantTopComponent` ID remain for upgrade compatibility, not public branding. Legacy provider credentials/preferences are not renamed or deleted, but the beginner panel never invokes the general AgentEngine or starts MCP.
