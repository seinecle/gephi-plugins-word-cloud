# Third-party notices

Gephi assistant for your first steps is licensed under the Apache License 2.0.

## gephi-ai

Design and implementation patterns for workspace snapshots, renderer pausing, layout cancellation/stability checks, and Gephi graph-lock discipline were studied and adapted from:

- **gephi-ai**, Copyright 2025 Matt Artz, https://github.com/MattArtzAnthro/gephi-ai
- License: Apache License 2.0, https://github.com/MattArtzAnthro/gephi-ai/blob/main/LICENSE

Adapted code is identified in source comments where the lineage is direct. Gephi assistant for your first steps does not include gephi-ai's Python server or its internal HTTP bridge; providers, agent loop, Swing UI, tool decomposition, Keyring integration, and MCP transport were implemented in Java for this module.

## Gson

- **Gson 2.15.0**, Copyright 2008 Google Inc.
- License: Apache License 2.0, https://github.com/google/gson/blob/main/LICENSE

Gson and [Error Prone annotations 2.50.0](https://github.com/google/error-prone/blob/master/COPYING) (Google Inc., Apache-2.0) are bundled in the NBM class path. Gephi and NetBeans modules are runtime dependencies supplied by the host installation and retain their respective licenses.

## Gephi Tutorials knowledge source

The bundled exploration knowledge is an original, concise operational synthesis informed by Clément Levallois's public **Gephi Tutorials**, especially “Simple Gephi Project from A to Z” and the lessons about filters, CSV import, semantic, multipartite, and dynamic networks:

- https://seinecle.github.io/gephi-tutorials/
- https://github.com/seinecle/gephi-tutorials

No tutorial page, image, slide, dataset, or source file is redistributed. The module stores only a short tool-oriented synthesis with attribution; it does not copy the tutorial text.

## Beginner-oriented implementation and inspiration

Matt Artz’s original Gephi AI assistant idea and work inspired this development:
https://github.com/MattArtzAnthro/gephi-ai

Clément Levallois implemented this deliberately beginner-oriented guided-workflow direction.
This statement credits intellectual inspiration; it does not imply Matt designed, approved or endorsed the new direction.
The pre-existing source adaptations described above remain credited; new workflow/routing code is independent.
Historical Text2Gephi/text2gephi module identifiers are retained for upgrade compatibility.

## NetworkX Les Misérables representation

NetworkX 3.5, Copyright 2004–2025 NetworkX Developers (BSD-3-Clause).
https://github.com/networkx/networkx/blob/networkx-3.5/networkx/generators/social.py
Full license is bundled in firststeps/NETWORKX-LICENSE.txt. The fixture preserves the weighted network, credited upstream to Donald E. Knuth, The Stanford GraphBase (1993).
