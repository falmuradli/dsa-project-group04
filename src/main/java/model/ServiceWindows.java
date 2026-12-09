package model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ServiceWindows {
    private ServiceWindows() {}

    public record Window(String id, int start, int end) {
        public Window {
            if (start < 0 || end <= start) {
                throw new IllegalArgumentException("A window requires 0 <= start < end: " + id);
            }
        }
    }

    public static List<Window> select(List<Window> windows) {
        Set<String> seen = new HashSet<>();
        for (Window window : windows) {
            if (!seen.add(window.id())) {
                throw new IllegalArgumentException("Duplicate window ID: " + window.id());
            }
        }
        List<Window> ordered = new ArrayList<>(windows);
        ordered.sort(Comparator.comparingInt(Window::end)
                .thenComparingInt(Window::start)
                .thenComparing(Window::id));

        List<Window> selected = new ArrayList<>();
        int previousEnd = 0;
        for (Window window : ordered) {
            if (window.start() >= previousEnd) {
                selected.add(window);
                previousEnd = window.end();
            }
        }
        return List.copyOf(selected);
    }
}
