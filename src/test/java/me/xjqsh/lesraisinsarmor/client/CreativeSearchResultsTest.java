package me.xjqsh.lesraisinsarmor.client;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CreativeSearchResultsTest {
    @Test
    void keepsFirstOfSixHitsAndPreservesOtherReferencesInOrder() {
        String armor = new String("armor");
        String variant = new String("armor");
        String other = "other";
        List<String> hits = List.of(other, armor, armor, variant, armor, other, armor, armor, armor);
        List<String> result = CreativeSearchResults.uniqueReferences(hits, armor::equals);
        assertEquals(List.of(other, armor, variant, other), result);
        assertSame(armor, result.get(1));
        assertSame(variant, result.get(2));
    }

    @Test
    void reusesUnchangedResults() {
        List<String> hits = List.of("helmet", "boots");
        assertSame(hits, CreativeSearchResults.uniqueReferences(hits, ignored -> true));
    }
}
