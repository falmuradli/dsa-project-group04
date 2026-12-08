package model;

import java.util.List;

public record Route(List<String> path, long travelTime) {
    public Route {
        path = List.copyOf(path);
    }

    public List<String> getPath() {
        return path;
    }

    public long getTravelTime() {
        return travelTime;
    }
    
    public int getCost() {
        return Math.toIntExact(travelTime);
    }
}
