import java.util.List;
import java.util.Map;
import java.util.Set;

public class Lab9Runner {

    public static void main(String[] args) {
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

        Map<String, List<String>> adjacencyBefore = graph.adjacencySnapshot();
        Set<Set<String>> undirectedBefore = graph.undirectedEdgesSnapshot();

        System.out.println("Adjacency: " + adjacencyBefore);
        System.out.println("Directed adjacency entries: " + countEntries(adjacencyBefore));
        System.out.println("Undirected edges: " + undirectedBefore.size());

        List<String> path = graph.bfs("A", "F");
        System.out.println("BFS A->F path: " + path);
        System.out.println("BFS A->F edge count: " + graph.bfsDistance("A", "F"));
        System.out.println("DFS order from A: " + graph.dfsOrder("A"));
        System.out.println("Cycle present: " + graph.hasCycle());

        boolean adjacencyUnchanged = adjacencyBefore.equals(graph.adjacencySnapshot());
        boolean undirectedUnchanged = undirectedBefore.equals(graph.undirectedEdgesSnapshot());
        System.out.println("Permanent adjacency unchanged: " + adjacencyUnchanged);
        System.out.println("Permanent undirectedEdges unchanged: " + undirectedUnchanged);

        try {
            graph.addEdge("A", "B", false);
            System.out.println("Conflict guard: FAILED (no exception)");
        } catch (IllegalArgumentException expected) {
            System.out.println("Conflict guard: threw IllegalArgumentException as expected");
        }
    }

    private static int countEntries(Map<String, List<String>> adjacency) {
        int entries = 0;
        for (List<String> neighbors : adjacency.values()) {
            entries += neighbors.size();
        }
        return entries;
    }
}
