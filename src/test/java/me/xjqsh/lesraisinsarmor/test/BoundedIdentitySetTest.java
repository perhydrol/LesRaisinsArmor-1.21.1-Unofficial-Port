package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.util.BoundedIdentitySet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundedIdentitySetTest {
    @Test
    void equalObjectsWithTheSameHashAreStillDistinctByIdentity() {
        BoundedIdentitySet<MutableKey> set = new BoundedIdentitySet<>(8);
        MutableKey first = new MutableKey(7);
        MutableKey second = new MutableKey(7);

        assertTrue(set.add(first));
        assertFalse(set.add(first));
        assertTrue(set.add(second));
        assertEquals(2, set.size());
    }

    @Test
    void identitySurvivesHashCodeMutation() {
        BoundedIdentitySet<MutableKey> set = new BoundedIdentitySet<>(8);
        MutableKey key = new MutableKey(7);
        assertTrue(set.add(key));
        key.hash = 99;
        assertFalse(set.add(key));
    }

    @Test
    void reachingCapacityStartsANewEpoch() {
        BoundedIdentitySet<MutableKey> set = new BoundedIdentitySet<>(2);
        MutableKey first = new MutableKey(1);
        MutableKey second = new MutableKey(2);
        MutableKey third = new MutableKey(3);

        assertTrue(set.add(first));
        assertTrue(set.add(second));
        assertTrue(set.add(third));
        assertEquals(1, set.size());
        assertTrue(set.add(first));
        assertEquals(2, set.size());
    }

    @Test
    void nullAndInvalidCapacityAreRejected() {
        BoundedIdentitySet<Object> set = new BoundedIdentitySet<>(1);
        assertThrows(NullPointerException.class, () -> set.add(null));
        assertThrows(IllegalArgumentException.class, () -> new BoundedIdentitySet<>(0));
    }

    private static final class MutableKey {
        private int hash;

        private MutableKey(int hash) {
            this.hash = hash;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof MutableKey key && key.hash == hash;
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
