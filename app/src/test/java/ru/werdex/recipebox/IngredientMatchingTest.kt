package ru.werdex.recipebox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.werdex.recipebox.domain.util.IngredientMatching

class IngredientMatchingTest {
    @Test
    fun reversedProductNamesKeepTheSameCatalogIdentity() {
        val key = IngredientMatching.key("Лук репчатый")
        assertEquals(key, IngredientMatching.key("репчатый лук"))
        assertTrue(IngredientMatching.matchesQuery(IngredientMatching.key("реп лук"), key))
    }

    @Test
    fun autocompleteAcceptsAnUnfinishedSynonym() {
        val candidate = IngredientMatching.key("Помидор")
        assertEquals(candidate, IngredientMatching.key("Томат"))
        assertTrue(IngredientMatching.matchesQuery(IngredientMatching.key("тома"), candidate))
    }

    @Test
    fun pantryMatchingIgnoresOrderButKeepsQualifiers() {
        val pantry = IngredientMatching.variantsOf("репчатый лук")
        assertTrue(IngredientMatching.matchesTerm("Лук репчатый", pantry))
        assertTrue(IngredientMatching.matchesTerm("лука репчатого", pantry))
        assertFalse(IngredientMatching.matchesTerm("зелёный лук", pantry))
    }
}
