# Beginner wording — local 0.2.1

The wording pass applies to **all five native locales** (FR/EN/simplified Chinese/IT/DE), all **23 workflow cards**, their Why explanations and choices, and the panel's summaries, result messages and errors. It is a revision of the unreleased 0.2.1 build, not a new production deployment.

## Vocabulary and explanations

- Network, not graph.
- Links, not edges or degree.
- Elements of the network, not nodes. Examples clarify that an element may be a person, place, word, etc.; characters are used for Les Misérables.
- Groups, not structural communities or modularity.
- Names, not labels, except for actual Gephi field names needed to find a control.
- Links with arrows, not directed graphs. Size choices count all links, links coming in or links going out.

Exact native control captions, such as “Add node”, “Edges table” or “Ajouter un nœud”, stay quoted where necessary to locate Gephi's own controls. The plugin does not rename the host controls or technical action IDs.

The French size explanation starts:

> Plus un élément a de liens, plus il apparaîtra grand. Cela permet de repérer les éléments les plus reliés, pas forcément les plus importants.

The remaining text explains the arrow choices and that only visible element sizes change, without deleting links. Internal size bounds and the equal-count calculation remain unchanged, but do not clutter the explanation. ForceAtlas2 is introduced as a first arrangement to try; timing/iteration details remain in developer documentation. The help still warns that screen distance is not a real-world relationship. Colors help recognize groups, not rank their importance or prove a social interpretation.

## Free text

The main instruction is exactly:

> Ecrivez ici ce que vous souhaitez accomplir sur le réseau

Equivalent plain instructions are provided in the other four languages. Service/provider/local-operation jargon is removed from this area. Settings explain explicit online message submission and that network data is not uploaded. Advanced options identify the TypeSafe service and submitted metadata. An explicit checkbox disables text routing while retaining the configured address. No credential is exposed or requested. Explicit submission, the 100-word counter, preserved draft and confirmations are unchanged.

Displayed counts now say, for example, “Affichés : 3 éléments et 2 liens”, rather than an unexplained “3 / 2”. Iteration counters are not shown as the action result; the underlying operation record remains intact.

## Preservation and verification

- Workflow version `firststeps-1`, all stable step/choice IDs, transitions, action bindings, prerequisites and technical checks are preserved. A structural comparison against the pre-edit JSON confirmed that only content and labels changed.
- Graph operations, import/export behavior, cancellation, scope, permission/confirmation boundaries, data files, attribution notices and budgeting are unchanged. Technical names remain in code and developer/API documentation.
- New `BeginnerWordingTest` tests guard everyday vocabulary in all five workflow/UI bundles, with explicit exceptions for exact native control captions; exact requested French text; privacy disclosure in Settings; clear displayed counts; and unchanged sizing action bindings.
- The independently built plugin/server package the same checked-in workflow translation bytes. Java17 verification: **74 plugin tests + 19 server tests**, no failures/errors/skips.
- Native language QA exercises all five real Gephi launches, all rendered titles/choices, buttons, help and Settings. It adds sizing and expanded free-text captures at **240/320px**, for **40 images** and **530 assertions**. These are implementation/display checks, not native-speaker proofreading or model accuracy calibration.
- The English native 84-assertion regression uses the updated plain button captions and only the diagnostic fake router on port 19065. No real provider call is needed.

Evidence is local under `target/qa/wording/`, `target/qa/i18n/` and `target/qa/desktop-report.txt`; QA files and edit-time snapshots/scripts are excluded from distributable artifacts. Translation authoring remains in the existing UTF-8 JSON sources; `scripts/generate-localizations.py --check` enforces matching generated native bundles.

**Public production remains 0.2.0.** The new local 0.2.1 NBM/server must be deployed together for five-language free-text routing. No deployment, service restart, paid dispatch or ledger reset is part of this wording pass.
