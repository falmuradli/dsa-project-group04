import model.CampusGraph;
import model.Route;
import java.util.Arrays;

public class CampusGraphTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectInvalid(Runnable action, String message) {
        boolean rejected = false;
        try {
            action.run();
        } catch (IllegalArgumentException exception) {
            rejected = true;
        }
        check(rejected, message);
    }

    private static void checkRoute(Route route, long expectedCost,
                                   String... expectedPath) {
        check(route != null, "Expected a reachable route.");
        check(route.travelTime() == expectedCost,
                "Expected cost " + expectedCost + ", got " + route.travelTime());
        check(Arrays.asList(expectedPath).equals(route.path()),
                "Expected path " + Arrays.asList(expectedPath)
                        + ", got " + route.path());
    }

    private static CampusGraph referenceGraph() {
        CampusGraph graph = new CampusGraph();

        graph.addVertex("A");
        graph.addVertex("B");
        graph.addVertex("C");
        graph.addVertex("D");

        graph.addRoad("A", "B", 2);
        graph.addRoad("B", "C", 3);
        graph.addRoad("A", "C", 8);
        graph.addRoad("C", "D", 2);
        graph.addRoad("B", "D", 7);

        return graph;
    }

    public static void main(String[] args) {
        CampusGraph graph = referenceGraph();

        checkRoute(graph.shortestRoute("A", "D"), 7L, "A", "B", "C", "D");
        checkRoute(graph.shortestRoute("D", "A"), 7L, "D", "C", "B", "A");
        checkRoute(graph.shortestRoute("A", "A"), 0L, "A");
        checkRoute(graph.shortestRoute("A", "C"), 5L, "A", "B", "C");

        graph.addVertex("E");
        check(graph.shortestRoute("A", "E") == null,
                "A to disconnected E should return null.");
        check(graph.shortestRoute("E", "A") == null,
                "Disconnected E to A should return null.");
        checkRoute(graph.shortestRoute("E", "E"), 0L, "E");

        expectInvalid(() -> graph.shortestRoute("UNKNOWN", "A"),
                "Unknown starting building should be rejected.");
        expectInvalid(() -> graph.shortestRoute("A", "UNKNOWN"),
                "Unknown destination should be rejected.");
        expectInvalid(() -> graph.shortestRoute(null, "A"),
                "Null starting building should be rejected.");
        expectInvalid(() -> graph.shortestRoute("A", null),
                "Null destination should be rejected.");

        CampusGraph negative = new CampusGraph();
        negative.addVertex("A");
        negative.addVertex("B");
        expectInvalid(() -> negative.addRoad("A", "B", -1),
                "Negative travel time should be rejected.");
        check(negative.shortestRoute("A", "B") == null,
                "Rejected road must not be added to the graph.");

        CampusGraph zero = new CampusGraph();
        zero.addVertex("A");
        zero.addVertex("B");
        zero.addVertex("C");
        zero.addRoad("A", "B", 0);
        zero.addRoad("B", "C", 2);
        zero.addRoad("A", "C", 5);
        checkRoute(zero.shortestRoute("A", "B"), 0L, "A", "B");
        checkRoute(zero.shortestRoute("A", "C"), 2L, "A", "B", "C");

        expectInvalid(() -> graph.addVertex("A"),
                "Duplicate building should be rejected.");
        checkRoute(graph.shortestRoute("A", "D"), 7L, "A", "B", "C", "D");

        expectInvalid(() -> graph.addRoad("A", "UNKNOWN", 2),
                "Road with unknown destination should be rejected.");
        expectInvalid(() -> graph.addRoad("UNKNOWN", "A", 2),
                "Road with unknown starting building should be rejected.");

        CampusGraph empty = new CampusGraph();
        expectInvalid(() -> empty.shortestRoute("A", "B"),
                "Route on an empty graph should be rejected.");
        expectInvalid(() -> empty.addRoad("A", "B", 1),
                "Road on an empty graph should be rejected.");

        CampusGraph large = new CampusGraph();
        large.addVertex("A");
        large.addVertex("B");
        large.addVertex("C");
        large.addRoad("A", "B", Integer.MAX_VALUE);
        large.addRoad("B", "C", Integer.MAX_VALUE);
        checkRoute(large.shortestRoute("A", "C"),
                4_294_967_294L, "A", "B", "C");

        System.out.println("All campus graph tests passed.");
    }
}