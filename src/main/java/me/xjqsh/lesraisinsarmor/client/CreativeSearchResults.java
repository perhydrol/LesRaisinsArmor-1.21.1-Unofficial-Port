package me.xjqsh.lesraisinsarmor.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class CreativeSearchResults {
    private CreativeSearchResults() {
    }

    public static <T> List<T> uniqueReferences(List<T> hits, Predicate<T> applies) {
        Set<T> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<T> result = null;
        int index = 0;
        for (T hit : hits) {
            if (applies.test(hit) && !seen.add(hit)) {
                if (result == null) {
                    result = new ArrayList<>(hits.subList(0, index));
                }
            } else if (result != null) {
                result.add(hit);
            }
            index++;
        }
        return result == null ? hits : result;
    }
}
