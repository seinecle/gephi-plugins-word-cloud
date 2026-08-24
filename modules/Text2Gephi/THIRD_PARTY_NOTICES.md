# Third-party notices

Text to Gephi is licensed under the Apache License 2.0.

## gephi-ai

Design and implementation patterns for workspace snapshots, renderer pausing, layout cancellation/stability checks, and Gephi graph-lock discipline were studied and adapted from:

- **gephi-ai**, Copyright 2025 Matt Artz, https://github.com/MattArtzAnthro/gephi-ai
- License: Apache License 2.0, https://github.com/MattArtzAnthro/gephi-ai/blob/main/LICENSE

Adapted code is identified in source comments where the lineage is direct. Text to Gephi does not include gephi-ai's Python server or its internal HTTP bridge; providers, agent loop, Swing UI, tool decomposition, Keyring integration, and MCP transport were implemented in Java for this module.

## Gson

- **Gson 2.13.2**, Copyright 2008 Google Inc.
- License: Apache License 2.0, https://github.com/google/gson/blob/main/LICENSE

Gson and its Error Prone annotations companion are bundled in the NBM class path. Gephi and NetBeans modules are runtime dependencies supplied by the host installation and retain their respective licenses.

## Gephi Tutorials knowledge source

The bundled exploration knowledge is an original, concise operational synthesis informed by Clément Levallois's public **Gephi Tutorials**, especially “Simple Gephi Project from A to Z” and the lessons about filters, CSV import, semantic, multipartite, and dynamic networks:

- https://seinecle.github.io/gephi-tutorials/
- https://github.com/seinecle/gephi-tutorials

No tutorial page, image, slide, dataset, or source file is redistributed. The module stores only a short tool-oriented synthesis with attribution; it does not copy the tutorial text.
