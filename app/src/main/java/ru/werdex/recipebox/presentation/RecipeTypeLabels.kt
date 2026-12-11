package ru.werdex.recipebox.presentation

import androidx.annotation.StringRes
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.DishType
import ru.werdex.recipebox.domain.model.MealType

@StringRes
internal fun MealType.labelRes(): Int = when (this) {
    MealType.BREAKFAST -> R.string.meal_breakfast
    MealType.MAIN_COURSE -> R.string.meal_main_course
    MealType.SNACK -> R.string.meal_snack
    MealType.DESSERT -> R.string.meal_dessert
}

@StringRes
internal fun DishType.labelRes(): Int = when (this) {
    DishType.SOUP -> R.string.dish_soups
    DishType.SALAD -> R.string.dish_salads
    DishType.BAKING -> R.string.dish_baking
    DishType.DRINK -> R.string.dish_drinks
    DishType.SAUCE -> R.string.dish_sauces
}
