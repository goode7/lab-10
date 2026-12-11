package com.helpbridge.service;

import com.helpbridge.model.WorkRequest;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.function.Predicate;

/** Aggregations used by the dashboards (built with the Streams API). */
public final class ReportService {

    private ReportService() {
    }

    public static long count(List<WorkRequest> list, Predicate<WorkRequest> condition) {
        return list.stream().filter(condition).count();
    }

    /** Counts per group, keeping the order in which the groups first appear in {@code order}. */
    public static <K> Map<String, Integer> countBy(List<WorkRequest> list, Function<WorkRequest, K> key, List<K> order) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (K k : order) {
            int n = (int) list.stream().filter(w -> k.equals(key.apply(w))).count();
            if (n > 0) {
                result.put(k.toString(), n);
            }
        }
        return result;
    }

    /** Average hours from creation to resolution, for requests that have been resolved. */
    public static OptionalDouble averageResolutionHours(List<WorkRequest> list) {
        return list.stream()
                .filter(w -> w.getResolvedAt() != null && w.getCreatedAt() != null)
                .mapToDouble(w -> Duration.between(w.getCreatedAt(), w.getResolvedAt()).toMinutes() / 60.0)
                .average();
    }
}
