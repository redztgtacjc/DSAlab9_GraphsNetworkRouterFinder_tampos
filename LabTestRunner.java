import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class LabTestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        run("conflicting directed/undirected declaration throws IllegalArgumentException",
                LabTestRunner::conflictingDeclarationsThrow);
        run("BFS A->F returns shortest path A->B->D->F with 3 edges",
                LabTestRunner::bfsReturnsShortestPathAndEdgeCount);
        run("permanent graph state is unchanged after BFS and cycle detection",
                LabTestRunner::permanentStateUnchangedAfterTraversal);
        run("undirected parent edge is not misclassified as a cycle",
                LabTestRunner::undirectedParentIsNotCycle);
        run("directed back edge is detected as a cycle",
                LabTestRunner::directedBackEdgeIsCycle);
        run("mixed representation snapshot after undirected A-B and directed B->D",
                LabTestRunner::mixedRepresentationSnapshot);
        run("self-loops are cycles for directed and undirected declarations",
                LabTestRunner::selfLoopsAreCycles);
        run("undirected non-parent edge creates a cycle",
                LabTestRunner::undirectedNonParentEdgeIsCycle);
        run("disconnected components are all checked",
                LabTestRunner::disconnectedComponentsChecked);
        run("directed forward edge to a black vertex is not a cycle",
                LabTestRunner::directedForwardEdgeIsNotCycle);
        run("duplicate declarations are idempotent and anti-parallel directed edges cycle",
                LabTestRunner::duplicatesAndAntiparallelEdges);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("PASS: " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL: " + name);
            System.out.println("      " + t);
        }
    }

    private static void conflictingDeclarationsThrow() {
        Graph<String> graph = new Graph<>();
        graph.addVertex("A");
        graph.addVertex("B");
        graph.addEdge("A", "B", true);

        try {
            graph.addEdge("A", "B", false);
            throw new AssertionError("expected IllegalArgumentException when undirected A-B is re-declared directed");
        } catch (IllegalArgumentException expected) {
        }
    }

    private static void bfsReturnsShortestPathAndEdgeCount() {
        Graph<String> graph = labGraph();
        List<String> path = graph.bfs("A", "F");

        check(path != null, "bfs returned null");
        checkEquals(Arrays.asList("A", "B", "D", "F"), path, "BFS path");
        checkEquals(3, path.size() - 1, "BFS edge count");
    }

    private static void permanentStateUnchangedAfterTraversal() {
        Graph<String> graph = labGraph();
        Map<String, List<String>> adjacencyBefore = graph.adjacencySnapshot();
        Set<Set<String>> undirectedBefore = graph.undirectedEdgesSnapshot();

        graph.bfs("A", "F");
        graph.hasCycle();

        checkEquals(adjacencyBefore, graph.adjacencySnapshot(), "adjacency mutated by traversal");
        checkEquals(undirectedBefore, graph.undirectedEdgesSnapshot(), "undirectedEdges mutated by traversal");
        checkEquals(6, adjacencyBefore.size(), "vertex count");
        checkEquals(14, adjacencyEntryCount(adjacencyBefore), "directed adjacency entry count");
        checkEquals(7, undirectedBefore.size(), "undirected edge count");
    }

    private static void undirectedParentIsNotCycle() {
        Graph<String> graph = new Graph<>();
        graph.addVertex("A");
        graph.addVertex("B");
        graph.addVertex("C");
        graph.addEdge("A", "B", true);
        graph.addEdge("B", "C", true);

        check(!graph.hasCycle(), "tree A-B-C must not be reported as a cycle; parent edge must be skipped");
    }

    private static void directedBackEdgeIsCycle() {
        Graph<String> graph = new Graph<>();
        graph.addVertex("A");
        graph.addVertex("B");
        graph.addVertex("C");
        graph.addEdge("A", "B", false);
        graph.addEdge("B", "C", false);
        graph.addEdge("C", "A", false);

        check(graph.hasCycle(), "directed back edge C->A must be detected as a cycle");
    }

    private static void mixedRepresentationSnapshot() {
        Graph<String> graph = new Graph<>();
        graph.addEdge("A", "B", true);
        graph.addEdge("B", "D", false);

        Map<String, List<String>> adjacency = graph.adjacencySnapshot();
        checkEquals(Arrays.asList("B"), adjacency.get("A"), "A neighbors");
        checkEquals(Arrays.asList("A", "D"), adjacency.get("B"), "B neighbors");
        checkEquals(Collections.emptyList(), adjacency.get("D"), "D neighbors");
        checkEquals(3, adjacencyEntryCount(adjacency), "directed adjacency entries");

        Set<Set<String>> undirected = graph.undirectedEdgesSnapshot();
        checkEquals(1, undirected.size(), "undirected edge count");
        check(undirected.contains(new HashSet<>(Arrays.asList("A", "B"))), "A-B must be undirected");
    }

    private static void selfLoopsAreCycles() {
        Graph<String> undirected = new Graph<>();
        undirected.addEdge("A", "A", true);
        check(undirected.hasCycle(), "undirected self-loop must be a cycle");
        checkEquals(Arrays.asList("A"), undirected.adjacencySnapshot().get("A"), "self-loop added once");

        Graph<String> directed = new Graph<>();
        directed.addEdge("A", "A", false);
        check(directed.hasCycle(), "directed self-loop must be a cycle");
    }

    private static void undirectedNonParentEdgeIsCycle() {
        Graph<String> graph = new Graph<>();
        graph.addEdge("A", "B", true);
        graph.addEdge("B", "C", true);
        graph.addEdge("C", "A", true);

        check(graph.hasCycle(), "triangle A-B-C-A must be a cycle");
    }

    private static void disconnectedComponentsChecked() {
        Graph<String> trees = new Graph<>();
        trees.addEdge("A", "B", true);
        trees.addEdge("C", "D", true);
        check(!trees.hasCycle(), "disconnected trees must not report a cycle");

        trees.addEdge("D", "E", true);
        trees.addEdge("E", "C", true);
        check(trees.hasCycle(), "cycle in the second component must be detected");
    }

    private static void directedForwardEdgeIsNotCycle() {
        Graph<String> graph = new Graph<>();
        graph.addEdge("A", "B", false);
        graph.addEdge("A", "C", false);
        graph.addEdge("B", "C", false);

        check(!graph.hasCycle(), "forward edge A->C to a black vertex must not be a cycle");
    }

    private static void duplicatesAndAntiparallelEdges() {
        Graph<String> graph = new Graph<>();
        graph.addEdge("A", "B", true);
        Map<String, List<String>> adjacencyBefore = graph.adjacencySnapshot();
        Set<Set<String>> undirectedBefore = graph.undirectedEdgesSnapshot();
        graph.addEdge("A", "B", true);
        checkEquals(adjacencyBefore, graph.adjacencySnapshot(), "duplicate undirected edge changed adjacency");
        checkEquals(undirectedBefore, graph.undirectedEdgesSnapshot(), "duplicate undirected edge changed edge set");

        Graph<String> directed = new Graph<>();
        directed.addEdge("A", "B", false);
        directed.addEdge("A", "B", false);
        checkEquals(Arrays.asList("B"), directed.adjacencySnapshot().get("A"), "duplicate directed edge duplicated an entry");
        directed.addEdge("B", "A", false);
        check(directed.hasCycle(), "anti-parallel directed edges form a 2-cycle");
    }

    private static Graph<String> labGraph() {
        Graph<String> graph = new Graph<>();
        for (String vertex : new String[] {"A", "B", "C", "D", "E", "F"}) {
            graph.addVertex(vertex);
        }
        graph.addEdge("A", "B", true);
        graph.addEdge("A", "C", true);
        graph.addEdge("B", "D", true);
        graph.addEdge("C", "D", true);
        graph.addEdge("C", "E", true);
        graph.addEdge("D", "F", true);
        graph.addEdge("E", "F", true);
        return graph;
    }

    private static int adjacencyEntryCount(Map<String, List<String>> adjacency) {
        int entries = 0;
        for (List<String> neighbors : adjacency.values()) {
            entries += neighbors.size();
        }
        return entries;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
