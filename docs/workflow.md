# Implemented workflow — firststeps-1

Generated from workflow.json; Java Workflow validator checks references, translations and paths. Back, help, change goal and recheck are shared local controls, not Undo. No automatic mutations.

## Starting journeys and creation

```mermaid
flowchart TD
  start --> understand
  start --> open
  start --> create
  empty --> understand
  empty --> open
  empty --> create
  open --> importCheck
  open --> table
  importCheck --> understand
  importCheck --> open
  importCheck --> csvHelp
  csvHelp --> open
  csvHelp --> understand
  create --> example
  create --> texts
  create --> table
  create --> online
  create --> manual
  texts --> handoff
  texts --> open
  table --> open
  table --> handoff
  online --> bibliographic
  online --> onlineEnd
  bibliographic --> handoff
  bibliographic --> open
  onlineEnd --> start
  onlineEnd --> open
  handoff --> open
  handoff --> start
  manual --> understand
  example --> understand
  example --> create
```

## Common exploration

```mermaid
flowchart TD
  understand --> layout
  understand --> menu
  menu --> layout
  menu --> sizes
  menu --> communities
  menu --> readability
  menu --> export
  layout --> sizes
  sizes --> communities
  communities --> readability
  readability --> readResult
  readResult --> menu
  readResult --> export
  readResult --> finish
  export --> finish
  finish --> menu
  finish --> start
```

## Exact choice/action transitions

<details><summary>Full checked transition graph</summary>

```mermaid
flowchart TD
  start -->|"explore / inspect"| understand
  start -->|"open"| open
  start -->|"create"| create
  empty -->|"check / inspect"| understand
  empty -->|"open"| open
  empty -->|"create"| create
  open -->|"choose / import"| importCheck
  open -->|"table"| table
  importCheck -->|"check / inspect"| understand
  importCheck -->|"again"| open
  importCheck -->|"help"| csvHelp
  csvHelp -->|"file"| open
  csvHelp -->|"check / inspect"| understand
  create -->|"discover"| example
  create -->|"texts"| texts
  create -->|"table"| table
  create -->|"online"| online
  create -->|"manual"| manual
  texts -->|"cowo / resource:cowo"| handoff
  texts -->|"file"| open
  table -->|"edges"| open
  table -->|"gaze / resource:gaze"| handoff
  table -->|"similarity / resource:similarity"| handoff
  online -->|"yes"| bibliographic
  online -->|"no"| onlineEnd
  bibliographic -->|"vosviewer / resource:vosviewer"| handoff
  bibliographic -->|"file"| open
  onlineEnd -->|"start"| start
  onlineEnd -->|"file"| open
  handoff -->|"file"| open
  handoff -->|"instructions"| handoff
  handoff -->|"start"| start
  manual -->|"new / newWorkspace"| manual
  manual -->|"check / inspect"| understand
  example -->|"load / example"| understand
  example -->|"back"| create
  understand -->|"guided"| layout
  understand -->|"skip"| menu
  menu -->|"layout"| layout
  menu -->|"sizes"| sizes
  menu -->|"communities"| communities
  menu -->|"readability"| readability
  menu -->|"export"| export
  layout -->|"run / layout"| sizes
  layout -->|"skip"| sizes
  sizes -->|"total / degree"| communities
  sizes -->|"incoming / inDegree"| communities
  sizes -->|"outgoing / outDegree"| communities
  sizes -->|"skip"| communities
  communities -->|"compute / communities"| readability
  communities -->|"reuse / reuseCommunities"| readability
  communities -->|"skip"| readability
  readability -->|"labels / labels"| readResult
  readability -->|"spacing / spacing"| readResult
  readability -->|"skip"| readResult
  readResult -->|"adjust"| menu
  readResult -->|"export"| export
  readResult -->|"finish"| finish
  export -->|"svg / exportSvg"| finish
  export -->|"png / exportPng"| finish
  export -->|"skip"| finish
  finish -->|"adjust"| menu
  finish -->|"start"| start
```

</details>

Mutation failure/cancellation/recovery stays on the originating card unless a verified result permits the target. Empty inspection routes to empty; native import remains pending until a different nonempty destination and explicit report review. External handoffs persist locally.
