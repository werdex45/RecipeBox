package ru.werdex.recipebox.domain.model

enum class DishType(internal val titleWords: List<String>) {
    SOUP(listOf("суп", "борщ", "щи", "окрошка", "рассольник", "солянка", "уха")),
    SALAD(listOf("салат", "винегрет", "оливье")),
    BAKING(listOf("пирог", "пирожки", "кекс", "кексы", "булочки", "печенье", "хлеб", "торт")),
    DRINK(listOf("смузи", "компот", "лимонад", "морс", "коктейль")),
    SAUCE(listOf("соус", "кетчуп", "майонез"));

    companion object {
        private val titleSeparators = Regex("[ «»\\-]+")

        internal fun matchingTitle(title: String): List<DishType> {
            val words = title.lowercase().replace('ё', 'е').split(titleSeparators).toSet()
            return entries.filter { type -> type.titleWords.any { it in words } }
        }
    }
}
