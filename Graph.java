import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Graph<T> {

    private static final int WHITE = 0;
    private static final int GRAY = 1;
    private static final int BLACK = 2;

    private final Map<T, List<T>> adjacency = new HashMap<>();
    private final Set<Set<T>> undirectedEdges = new HashSet<>();

    public void addVertex(T vertex) {
        if (vertex == null) {
            throw new IllegalArgumentException("vertex must not be null");
        }
        adjacency.computeIfAbsent(vertex, key -> new ArrayList<>());
    }

    public void addEdge(T u, T v, boolean undirected) {
        if (u == null || v == null) {
            throw new IllegalArgumentException("endpoints must not be null");
        }
        addVertex(u);
        addVertex(v);

        if (undirected) {
            if (undirectedEdges.contains(edgeKey(u, v))) {
                return;
            }
            if (adjacency.get(u).contains(v) || adjacency.get(v).contains(u)) {
                throw new IllegalArgumentException(
                        "conflicting declaration: directed edge already exists between " + u + " and " + v);
            }
            adjacency.get(u).add(v);
            if (!u.equals(v)) {
                adjacency.get(v).add(u);
            }
            undirectedEdges.add(edgeKey(u, v));
        } else {
            if (undirectedEdges.contains(edgeKey(u, v))) {
                throw new IllegalArgumentException(
                        "conflicting declaration: undirected edge already exists between " + u + " and " + v);
            }
            if (!adjacency.get(u).contains(v)) {
                adjacency.get(u).add(v);
            }
        }
    }

    public List<T> bfs(T start, T goal) {
        if (start == null || goal == null) {
            throw new IllegalArgumentException("start and goal must not be null");
        }
        if (!adjacency.containsKey(start) || !adjacency.containsKey(goal)) {
            return Collections.emptyList();
        }
        if (start.equals(goal)) {
            return Collections.singletonList(start);
        }

        Deque<T> queue = new ArrayDeque<>();
        Set<T> visited = new HashSet<>();
        Map<T, T> parent = new HashMap<>();

        queue.addLast(start);
        visited.add(start);
        parent.put(start, null);

        while (!queue.isEmpty()) {
            T current = queue.removeFirst();
            for (T neighbor : adjacency.get(current)) {
                if (visited.add(neighbor)) {
                    parent.put(neighbor, current);
                    if (neighbor.equals(goal)) {
                        return buildPath(parent, start, goal);
                    }
                    queue.addLast(neighbor);
                }
            }
        }
        return Collections.emptyList();
    }

    public int bfsDistance(T start, T goal) {
        List<T> path = bfs(start, goal);
        return path.isEmpty() ? -1 : path.size() - 1;
    }

    public List<T> dfsOrder(T start) {
        if (start == null) {
            throw new IllegalArgumentException("start must not be null");
        }
        List<T> order = new ArrayList<>();
        if (!adjacency.containsKey(start)) {
            return order;
        }
        dfsOrder(start, new HashSet<>(), order);
        return order;
    }

    public boolean hasCycle() {
        Map<T, Integer> color = new HashMap<>();
        for (T vertex : adjacency.keySet()) {
            if (colorOf(color, vertex) == WHITE && detectCycle(vertex, null, color)) {
                return true;
            }
        }
        return false;
    }

    public Map<T, List<T>> adjacencySnapshot() {
        Map<T, List<T>> snapshot = new LinkedHashMap<>();
        for (Map.Entry<T, List<T>> entry : adjacency.entrySet()) {
            snapshot.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return snapshot;
    }

    public Set<Set<T>> undirectedEdgesSnapshot() {
        Set<Set<T>> snapshot = new HashSet<>();
        for (Set<T> edge : undirectedEdges) {
            snapshot.add(new HashSet<>(edge));
        }
        return snapshot;
    }

    private void dfsOrder(T current, Set<T> visited, List<T> order) {
        visited.add(current);
        order.add(current);
        for (T neighbor : adjacency.get(current)) {
            if (!visited.contains(neighbor)) {
                dfsOrder(neighbor, visited, order);
            }
        }
    }

    private boolean detectCycle(T current, T parent, Map<T, Integer> color) {
        color.put(current, GRAY);
        for (T neighbor : adjacency.get(current)) {
            if (neighbor.equals(current)) {
                return true;
            }
            boolean undirected = undirectedEdges.contains(edgeKey(current, neighbor));
            if (undirected && neighbor.equals(parent)) {
                continue;
            }
            int colorValue = colorOf(color, neighbor);
            if (undirected) {
                if (colorValue == GRAY || colorValue == BLACK) {
                    return true;
                }
                if (detectCycle(neighbor, current, color)) {
                    return true;
                }
            } else {
                if (colorValue == GRAY) {
                    return true;
                }
                if (colorValue == WHITE && detectCycle(neighbor, current, color)) {
                    return true;
                }
            }
        }
        color.put(current, BLACK);
        return false;
    }

    private int colorOf(Map<T, Integer> color, T vertex) {
        return color.getOrDefault(vertex, WHITE);
    }

    private Set<T> edgeKey(T u, T v) {
        Set<T> key = new HashSet<>();
        key.add(u);
        key.add(v);
        return key;
    }

    private List<T> buildPath(Map<T, T> parent, T start, T goal) {
        LinkedList<T> path = new LinkedList<>();
        T current = goal;
        while (current != null) {
            path.addFirst(current);
            if (current.equals(start)) {
                break;
            }
            current = parent.get(current);
        }
        return path;
    }
}
