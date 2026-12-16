# CpE 211 Lab 9 - Graphs: Network Route Finder

## Goal

Implement a generic graph with permanent adjacency state, BFS shortest-path search,
DFS traversal and cycle detection, and a simulation runner that proves traversal
state is temporary.

## Plan

### 1. Permanent Graph State

Two fields only:

- `HashMap<T, List<T>> adjacency` - vertex to ordered neighbor list.
- `Set<Set<T>> undirectedEdges` - normalized unordered pairs, used to distinguish
  undirected edges from one-way directed edges.

`addVertex(v)`:

- Null is rejected with `IllegalArgumentException`.
- Missing vertex gets an empty neighbor list; an existing vertex is a no-op.

`addEdge(u, v, undirected)`:

| Existing state | New declaration | Action |
|---|---|---|
| none | `u->v` directed | append `v` to `adj[u]` |
| none | `u-v` undirected | append both directions and record normalized pair |
| same declaration | identical declaration | silent no-op |
| directed exists | undirected `u-v` | throw `IllegalArgumentException` |
| undirected exists | directed `u->v` or `v->u` | throw `IllegalArgumentException` |
| `u->v` directed exists | `v->u` directed | allow anti-parallel directed edges |
| `u == v` | self-loop | append once; record pair if undirected |

Declared decisions:

- Duplicate identical declarations are idempotent.
- Missing endpoints are auto-created with `addVertex`.
- Mixed directed/undirected edges are supported; algorithms consult
  `undirectedEdges`.

Lab graph (all undirected):

```
A-B, A-C, B-D, C-D, C-E, D-F, E-F
```

Adjacency snapshot:

```
A: [B, C]      B: [A, D]      C: [A, D, E]
D: [B, C, F]   E: [C, F]      F: [D, E]
```

Seven undirected edges produce fourteen directed adjacency entries.

### 2. Temporary Traversal State

BFS locals:

- `Deque<T> queue`, `Set<T> visited`, `Map<T, T> parent`.

DFS and cycle-detection locals:

- `Set<T> visited` for traversal order; `Map<T, Integer> color` with
  `WHITE/GRAY/BLACK` for cycle detection; recursion `parent` parameter for
  undirected parent skipping.

State separation rule:

- Traversal methods only read `adjacency` and `undirectedEdges`.
- No `put`, `add`, or `remove` touches permanent fields after construction.
- Before/after snapshots of both permanent fields are compared for equality.

Cycle rules:

| Case | Detection |
|---|---|
| Self-loop | neighbor equals current vertex |
| Undirected parent edge | skip when neighbor equals recursion parent |
| Undirected non-parent visited | GRAY or BLACK neighbor means cycle |
| Directed back edge | GRAY neighbor means cycle |
| Directed forward/cross edge | BLACK neighbor is not a cycle |

### 3. Traces and Complexity

BFS from A to F:

```
dequeue A -> discover B, C (dist 1)
dequeue B -> discover D (dist 2)
dequeue C -> discover E (dist 2)
dequeue D -> discover F (dist 3)
parent chain F <- D <- B <- A
path A -> B -> D -> F (3 edges)
```

DFS order from A with adjacency insertion order:

```
A, B, D, C, E, F
```

During DFS, the undirected edge C-A is a back edge, so the lab graph contains a
cycle.

Complexity:

- Time `O(V + E)`: each vertex is queued or colored once, each adjacency entry is
  examined once.
- Auxiliary space `O(V)`: visited, parent, distance/color, queue, recursion stack.
- Permanent graph storage is separate and not counted.

## Verification

Commands:

```
javac -d out src/*.java test/*.java
java -ea -cp out LabTestRunner
```

Contract tests in `test/LabTestRunner.java`:

1. Conflicting directed/undirected declaration throws `IllegalArgumentException`.
2. BFS A->F returns the shortest edge count and path `A, B, D, F`.
3. Permanent adjacency and undirected-edge snapshots are unchanged after BFS and
   cycle detection; 6 vertices, 14 adjacency entries, 7 undirected edges.
4. Undirected tree A-B-C reports no cycle (parent edge skipped).
5. Directed back edge C->A reports a cycle.
6. Mixed representation after undirected A-B and directed B->D matches the expected snapshot.
7. Directed and undirected self-loops are cycles.
8. Undirected non-parent edge creates a cycle.
9. Disconnected components are all checked.
10. Directed forward edge A->C to a black vertex is not a cycle.
11. Duplicate declarations are idempotent; anti-parallel directed edges form a cycle.

Initial red state before implementation:

```
0 passed, 5 failed
UnsupportedOperationException: TODO: addVertex
```

Final green state after implementation:

```
PASS: conflicting directed/undirected declaration throws IllegalArgumentException
PASS: BFS A->F returns shortest path A->B->D->F with 3 edges
PASS: permanent graph state is unchanged after BFS and cycle detection
PASS: undirected parent edge is not misclassified as a cycle
PASS: directed back edge is detected as a cycle
PASS: mixed representation snapshot after undirected A-B and directed B->D
PASS: self-loops are cycles for directed and undirected declarations
PASS: undirected non-parent edge creates a cycle
PASS: disconnected components are all checked
PASS: directed forward edge to a black vertex is not a cycle
PASS: duplicate declarations are idempotent and anti-parallel directed edges cycle

11 passed, 0 failed
```

Runner output:

```
Adjacency: {A=[B, C], B=[A, D], C=[A, D, E], D=[B, C, F], E=[C, F], F=[D, E]}
Directed adjacency entries: 14
Undirected edges: 7
BFS A->F path: [A, B, D, F]
BFS A->F edge count: 3
DFS order from A: [A, B, D, C, E, F]
Cycle present: true
Permanent adjacency unchanged: true
Permanent undirectedEdges unchanged: true
Conflict guard: threw IllegalArgumentException as expected
```

## Audit Checkpoints

### 1. Representation Snapshot

```
new Graph<String>()
addEdge("A", "B", true)
addEdge("B", "D", false)

adjacency = {A=[B], B=[A, D], D=[]}
undirectedEdges = {{A, B}}
directed adjacency entries = 3
```

A-B is symmetric and recorded in `undirectedEdges`. B->D is one-way and D remains
as an empty key. No conflict occurs because B-D was not previously undirected.
Test `mixedRepresentationSnapshot` asserts this exact state.

### 2. BFS Trace A to F

```
start: queue [A], visited {A}, parent A=null, dist A=0
dequeue A: discover B (dist 1, parent A), C (dist 1, parent A); queue [B, C]
dequeue B: discover D (dist 2, parent B); queue [C, D]
dequeue C: A visited, D visited, discover E (dist 2, parent C); queue [D, E]
dequeue D: B visited, C visited, discover F (dist 3, parent D); queue [E, F]
```

Reconstruction:

```
F <- D <- B <- A
path [A, B, D, F], edge count 3
```

Ties A-C-D-F and A-C-E-F are also 3 edges; adjacency insertion order yields
A-B-D-F.

### 3. DFS Path/Stack at F and Edge Rules

Pure DFS uses adjacency insertion order:

```
A -> B -> D -> C -> E -> F
stack at F: [A, B, D, C, E, F]
```

At C, neighbor A is visited and is not C's DFS parent (parent D), so C-A is an
undirected back edge and the lab graph has a cycle. A cycle-detecting DFS returns
at that point and does not continue to F; the pure traversal above reaches F.

Edge rules:

- Undirected parent: at B, A is parent, skip; at D, B is parent, skip. No cycle.
- Undirected non-parent: at C, A is visited and not parent, report cycle.
- Directed back edge: no parent skip. GRAY neighbor means the target is on the
  current recursion stack, so report cycle (A->B->C->A).
- Directed forward/cross edge: BLACK neighbor is fully processed, not on the
  stack, so do not report cycle (A->B, A->C, B->C).
- Self-loop: neighbor equals current, report cycle for directed and undirected.

### 4. Agent Suggestions

Accepted: replace direct exposure of internal collections with deep-copy
`adjacencySnapshot()` and `undirectedEdgesSnapshot()`.

Evidence: `permanentStateUnchangedAfterTraversal` compares before/after snapshots
and `mixedRepresentationSnapshot` asserts the exact map/set. The runner prints both
permanent structures unchanged after BFS, DFS order, and cycle detection.

Rejected: use one uniform "any visited neighbor is a cycle" rule for all edge
kinds.

Evidence: `undirectedParentIsNotCycle` fails because the undirected parent A is
GRAY/visited, and `directedForwardEdgeIsNotCycle` fails because C is BLACK but not
a cycle. Directed and undirected edges require different rules.

### 5. Final Test and Audit Summary

| Concern | Result | Evidence |
|---|---|---|
| Hidden permanent mutation | None; traversal uses locals and only reads permanent fields | snapshot equality tests; runner prints unchanged |
| Self-loops | Detected for directed and undirected | `selfLoopsAreCycles` |
| Undirected parent edge | Skipped, not a cycle | `undirectedParentIsNotCycle` |
| Undirected non-parent edge | Reported as a cycle | `undirectedNonParentEdgeIsCycle` |
| Directed GRAY neighbor | Reported as a cycle | `directedBackEdgeIsCycle` |
| Directed BLACK neighbor | Not a cycle | `directedForwardEdgeIsNotCycle` |
| Disconnected components | Every component is colored/checked | `disconnectedComponentsChecked` |
| Time | O(V + E); each vertex and adjacency entry processed once | code review |
| Auxiliary space | O(V) for visited, parent, color, queue, recursion stack | code review |

Final suite: 11 passed, 0 failed. Compile clean with
`javac -d out src/*.java test/*.java`.
