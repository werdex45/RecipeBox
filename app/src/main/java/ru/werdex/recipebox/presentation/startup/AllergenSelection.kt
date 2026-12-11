package ru.werdex.recipebox.presentation.startup

import ru.werdex.recipebox.domain.model.Allergen

internal data class AllergenSelection(
    val selected: Set<Allergen>,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false
) {
    fun toggle(allergen: Allergen): AllergenSelection {
        if (isSaving) return this
        val updated = if (allergen in selected) selected - allergen else selected + allergen
        return copy(selected = updated, saveFailed = false)
    }

    fun saving() = copy(isSaving = true, saveFailed = false)
}
