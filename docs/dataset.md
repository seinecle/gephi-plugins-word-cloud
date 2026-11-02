# Les Misérables bundled fixture

Derived mechanically from the literal weighted edges in NetworkX 3.5 `networkx/generators/social.py`, function `les_miserables_graph`:
https://github.com/networkx/networkx/blob/networkx-3.5/networkx/generators/social.py

NetworkX credits Donald E. Knuth, The Stanford GraphBase (1993), pp. 74–87:
https://networkx.org/documentation/stable/reference/generated/networkx.generators.social.les_miserables_graph.html

These are character coappearances, not necessarily friendship. We do not assert “same chapter”, because downstream descriptions disagree about scenes/chapters. The fixture preserves all numeric weights verbatim; pedagogical text does not assign an undocumented unit to them. It contains 77 named nodes and 254 undirected edges, checked against the fixture and native Gephi loading.

The source representation is BSD-3-Clause. Its complete license and copyright notice are bundled as `firststeps/NETWORKX-LICENSE.txt`, in both artifacts. The graph is serialized as JSON, not executable Python. Neither plugin nor server requires Python or downloads the dataset at runtime.
