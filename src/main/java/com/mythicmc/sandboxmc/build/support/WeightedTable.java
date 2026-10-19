package com.mythicmc.sandboxmc.build.support;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class WeightedTable<T> {
    private final Map<T, Integer> weights = new LinkedHashMap<>();

    public void put(T type, int weight) {
        if (weight <= 0) {
            weights.remove(type);
        } else {
            weights.put(type, weight);
        }
    }

    public void remove(T type) {
        weights.remove(type);
    }

    public int getWeight(T type) {
        return weights.getOrDefault(type, 0);
    }

    public long getTotalWeight() {
        return weights.values().stream().mapToLong(Integer::longValue).sum();
    }

    public Set<T> getTypes() {
        return weights.keySet();
    }

    public List<WeightedEntry<T>> getTypeAndWeights() {
        List<WeightedEntry<T>> entries = new ArrayList<>(weights.size());
        weights.forEach((type, weight) -> entries.add(new WeightedEntry<>(type, weight)));
        return entries;
    }

    public T roll() {
        long total = getTotalWeight();
        if (total <= 0) {
            throw new IllegalStateException("Cannot roll an empty weighted table");
        }
        long target = ThreadLocalRandom.current().nextLong(total);
        long cursor = 0;
        for (Map.Entry<T, Integer> entry : weights.entrySet()) {
            cursor += entry.getValue();
            if (target < cursor) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("Weighted table roll fell through");
    }
}
