package ru.werdex.recipebox.presentation

import androidx.annotation.StringRes
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.Allergen

@StringRes
internal fun Allergen.labelRes(): Int = when (this) {
    Allergen.DAIRY -> R.string.allergen_dairy
    Allergen.EGG -> R.string.allergen_egg
    Allergen.GLUTEN -> R.string.allergen_gluten
    Allergen.GRAIN -> R.string.allergen_grain
    Allergen.PEANUT -> R.string.allergen_peanut
    Allergen.SEAFOOD -> R.string.allergen_seafood
    Allergen.SESAME -> R.string.allergen_sesame
    Allergen.SHELLFISH -> R.string.allergen_shellfish
    Allergen.SOY -> R.string.allergen_soy
    Allergen.SULFITE -> R.string.allergen_sulfite
    Allergen.TREE_NUT -> R.string.allergen_tree_nut
    Allergen.WHEAT -> R.string.allergen_wheat
}
