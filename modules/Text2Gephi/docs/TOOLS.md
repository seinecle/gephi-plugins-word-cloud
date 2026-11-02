> Historical internal implementation reference. The current product and supported beginner workflow are documented in the repository README and docs/. General chat/MCP described below is not exposed by the first-steps panel.

# Tool catalogue

Every entry below is created from a `ToolDefinition`. The same definition (name, description, JSON input schema, risk, availability, cancellation flag, and output limit) feeds OpenAI, Anthropic, compatible endpoints, MCP, and the integrated activity UI.

Risk codes: **RO** read-only, **RV** reversible, **D** destructive with confirmation and optional snapshot, **FS** file-system confirmation, **PR** project-replacement confirmation.

## Inspection

| Tool | Risk | Purpose |
|---|---:|---|
| `plugin_health` | RO | Gephi services, workspace, EDT and lock guidance |
| `get_project_info`, `get_workspace_info`, `list_workspaces` | RO | Project/workspace state using stable workspace ids |
| `get_graph_summary`, `get_graph_type`, `get_graph_counts` | RO | Counts, density, average degree, isolates and direction |
| `list_columns` | RO | Bounded node/edge column metadata |
| `get_node`, `search_nodes`, `list_edges` | RO | Bounded element inspection/search/page |
| `column_value_frequencies` | RO | Bounded sorted frequencies with truncation metadata |
| `get_selection` | RO | Current visualization selection |
| `list_metric_capabilities` | RO | Native Graph API metrics, materialized numeric columns, and installed statistic outputs |
| `rank_nodes_by_metric` | RO | Bounded ranking by a native metric or any materialized numeric column |

## Projects and workspaces

| Tool | Risk | Purpose |
|---|---:|---|
| `new_project`, `open_project` | PR | Replace/open the active project |
| `save_project` | FS | Save to an exact validated `.gephi` path |
| `new_workspace`, `duplicate_workspace`, `rename_workspace` | RV | Workspace management |
| `switch_workspace` | RO | Switch using a stable id |
| `delete_workspace` | D | Permanently delete one workspace |
| `create_undo_snapshot` | RV | Create the rolling manual snapshot |
| `undo_last_destructive_action` | D | Restore the last snapshot and report counts |

## Graph and Data Laboratory

| Tool | Risk | Purpose |
|---|---:|---|
| `add_node`, `add_nodes` | RV | Add one or a bounded batch with attributes/position |
| `remove_node`, `remove_nodes` | D | Remove nodes and incident edges |
| `add_edge`, `add_edges` | RV | Add one or a bounded batch of edges |
| `remove_edge` | D | Remove an edge by endpoints |
| `add_column` | RV | Add a typed node/edge column |
| `set_node_label`, `set_node_attributes`, `set_node_position` | RV | Update node data with type/finite-value checks |
| `clear_graph` | D | Remove every node and edge |
| `merge_nodes` | D | Merge through the installed Data Laboratory service |

## Layouts

| Tool | Risk | Purpose |
|---|---:|---|
| `list_layouts` | RO | Discover all installed builders |
| `get_layout_properties` | RO | Names, types, descriptions and defaults |
| `set_layout_properties` | RV | Validate and stage property values |
| `run_layout` | RV | Asynchronous bounded/stabilized run with coordinate recovery |
| `get_layout_status` | RO | Running state, iteration, stability and error |
| `stop_layout` | RV | Cancel the active layout |

## Statistics

| Tool | Risk | Purpose |
|---|---:|---|
| `list_statistics` | RO | Discover all installed builders |
| `run_statistic` | RV | Generic installed statistic with validated parameters |
| `compute_modularity` | RV | Modularity/community assignment |
| `compute_degree` | RV | Degree columns/statistic |
| `compute_weighted_degree` | RV | Weighted degree/in-degree/out-degree columns |
| `compute_pagerank` | RV | PageRank |
| `compute_connected_components` | RV | Connected components |
| `compute_betweenness` | RV | Graph distance, betweenness and path measures |
| `compute_clustering_coefficient` | RV | Clustering coefficient |
| `compute_hits` | RV | HITS when installed |
| `compute_eigenvector_centrality` | RV | Eigenvector centrality when installed |

## Appearance

| Tool | Risk | Purpose |
|---|---:|---|
| `set_uniform_node_color`, `set_uniform_node_size` | RV | Uniform node appearance |
| `color_nodes_by_partition` | RV | Deterministic categorical palette |
| `color_nodes_by_ranking`, `size_nodes_by_ranking` | RV | Numeric mappings from a native metric or materialized column |
| `set_uniform_edge_color`, `set_edge_thickness_by_weight` | RV | Edge appearance/weight scaling |
| `reset_appearance`, `refresh_view` | RV | Reset and refresh visualization |

## Filters, selection, and focus

| Tool | Risk | Purpose |
|---|---:|---|
| `list_filters` | RO | Discover installed static/dynamic filters |
| `apply_filter` | RV | Visible query, new workspace, or membership column |
| `filter_by_degree`, `filter_by_weight` | RV | Installed range filters |
| `isolate_giant_component`, `extract_ego_network` | RV | Installed topology filters |
| `remove_isolates` | D | Permanently remove zero-degree nodes |
| `reset_filters` | RV | Restore complete graph visibility |
| `select_nodes`, `focus_view` | RV | Selection and graph/origin/node camera focus |

## Preview, export, and import

| Tool | Risk | Purpose |
|---|---:|---|
| `get_preview_settings` | RO | Read JSON-safe Preview properties |
| `set_preview_settings` | RV | Set existing typed Preview properties |
| `export_gexf`, `export_graphml`, `export_csv` | FS | Exact validated graph export paths |
| `export_png`, `export_svg`, `export_pdf` | FS | Exact validated visualization export paths |
| `import_graph` | PR | Import through Gephi's installed importers/processors |

Availability is evaluated at call/list time. An algorithm or format supplied by another plugin becomes usable through its generic discovery tool; missing optional Gephi services produce a structured failure rather than a false success.

### Metric planning

`degree`, `in_degree`, `out_degree`, coordinates, and current node size are read directly from Gephi's Graph API and do not require a statistic or persistent column. The capability catalogue separately reports numeric columns already present in the node table and known outputs from installed statistics: weighted degrees, PageRank, betweenness/closeness/eccentricity, components, clustering, HITS, eigenvector centrality, and modularity classes. When one of these outputs is absent, the catalogue names the computation tool to run before a ranking or appearance operation. This shared resolver is used by the integrated agent and MCP; it prevents redundant statistics and supports explicit multi-tool chains.
