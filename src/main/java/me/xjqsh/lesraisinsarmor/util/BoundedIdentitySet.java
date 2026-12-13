package me.xjqsh.lesraisinsarmor.util;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Set;

/**
 * Identity-based set with a hard size bound. When the bound is reached the set starts a new epoch
 * by clearing itself; this keeps long-lived servers from retaining transient objects forever while
 * still preventing duplicate processing inside one ordinary application window.
 */
public final class BoundedIdentitySet<T> {
    private final int maxSize;
    private final Set<T> values = Collections.newSetFromMap(new IdentityHashMap<>());

    public BoundedIdentitySet(int maxSize) {
        if (maxSize < 1) {
            throw new IllegalArgumentException("Bounded identity set size must be positive");
        }
        this.maxSize = maxSize;
    }

    /**
     * @return {@code true} when this exact object was not in the current epoch
     */
    public boolean add(T value) {
        Objects.requireNonNull(value, "value");
        if (values.size() >= maxSize) {
            values.clear();
        }
        return values.add(value);
    }

    public int size() {
        return values.size();
    }
}
