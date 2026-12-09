package model;

import java.util.*;

public class CampusGraph {

    private final Map<String, List<Road>> adjacencyList = new HashMap<>();
    private boolean locked;

    void lock() {
        locked = true;
    }

    private void requireUnlocked() {
        if (locked) throw new IllegalStateException("The campus map is locked");
    }

    public void addVertex(String name) {
        requireUnlocked();
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Building ID cannot be empty");
        if(adjacencyList.containsKey(name)) throw new IllegalArgumentException("This building already exists");
        adjacencyList.put(name, new ArrayList<>());
    }

    public void addRoad(String from, String to, int travelTime) {
        requireUnlocked();
        if (travelTime < 0) throw new IllegalArgumentException("Travel time can't be negative");


        List<Road> fromRoads = adjacencyList.get(from);
        List<Road> toRoads = adjacencyList.get(to);

        if (fromRoads == null || toRoads == null) throw new IllegalArgumentException("Both buildings must already exist");

        fromRoads.add(new Road(to, travelTime));
        toRoads.add(new Road(from, travelTime));

    }

    public boolean hasVertex(String name) {
        return adjacencyList.containsKey(name);
    }

    public Route shortestRoute(String from, String to) {
        if (from == null || to == null
                || !adjacencyList.containsKey(from)
                || !adjacencyList.containsKey(to)) {
            throw new IllegalArgumentException("Both buildings must exist");
        }

        Map<String, Long> distance = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        for (String building : adjacencyList.keySet()) {
            distance.put(building, Long.MAX_VALUE);
        }
        distance.put(from, 0L);

        Set<String> visited = new HashSet<>();

        while (true) {
            String current = null;
            long bestDistance = Long.MAX_VALUE;

            for (String building : distance.keySet()) {
                long cost = distance.get(building);
                if (!visited.contains(building) && (cost < bestDistance
                        || (cost == bestDistance && current != null && building.compareTo(current) < 0))) {
                    current = building;
                    bestDistance = cost;
                }
            }

            if (current == null) {
                return null;
            }

            if (current.equals(to)) {
                List<String> path = new ArrayList<>();
                String building = to;

                while (!building.equals(from)) {
                    path.add(building);
                    building = previous.get(building);
                }
                path.add(from);

                Collections.reverse(path);
                return new Route(path, bestDistance);
            }

            visited.add(current);

            for (Road road : adjacencyList.get(current)) {
                long newDistance = bestDistance + road.travelTime;
                if (newDistance < distance.get(road.destination)) {
                    distance.put(road.destination, newDistance);
                    previous.put(road.destination, current);
                }
            }
        }
    }
}
