package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PackageLoading {
    private PackageLoading() {}

    public record Option(String id, int weight, int value) {
        public Option {
            if (weight < 0 || value < 0) {
                throw new IllegalArgumentException("Package weights and values must be nonnegative");
            }
        }
    }

    public record Plan(List<String> packageIds, int totalWeight, long totalValue) {}

    private record Choice(String id, long totalValue, Choice previous) {}

    public static Plan maximize(int capacity, List<Option> options) {
        if (capacity < 0) throw new IllegalArgumentException("Capacity must be nonnegative");

        Map<Integer, Choice> bestByWeight = new HashMap<>();
        bestByWeight.put(0, new Choice(null, 0, null));
        Set<String> seen = new HashSet<>();
        for (Option option : options) {
            if (!seen.add(option.id())) {
                throw new IllegalArgumentException("Duplicate package in load plan: " + option.id());
            }

            // Extend only the states from before this package, so it can be chosen once.
            Map<Integer, Choice> next = new HashMap<>(bestByWeight);
            for (var entry : bestByWeight.entrySet()) {
                if (option.weight() > capacity - entry.getKey()) continue;
                int weight = entry.getKey() + option.weight();
                Choice previous = entry.getValue();
                long value = previous.totalValue() + option.value();
                Choice existing = next.get(weight);
                if (existing == null || value > existing.totalValue()) {
                    next.put(weight, new Choice(option.id(), value, previous));
                }
            }
            bestByWeight = next;
        }

        int bestWeight = 0;
        Choice best = bestByWeight.get(0);
        for (var entry : bestByWeight.entrySet()) {
            Choice choice = entry.getValue();
            if (choice.totalValue() > best.totalValue()
                    || (choice.totalValue() == best.totalValue() && entry.getKey() < bestWeight)) {
                best = choice;
                bestWeight = entry.getKey();
            }
        }

        List<String> selected = new ArrayList<>();
        for (Choice choice = best; choice.previous() != null; choice = choice.previous()) {
            selected.add(choice.id());
        }
        Collections.reverse(selected);
        return new Plan(List.copyOf(selected), bestWeight, best.totalValue());
    }
}
