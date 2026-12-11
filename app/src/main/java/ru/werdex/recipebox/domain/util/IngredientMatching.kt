package ru.werdex.recipebox.domain.util

internal object IngredientMatching {
    private fun stemWord(word: String): String {
        return when {
            word.length >= 5 -> word.dropLast(2)
            word.length == 4 -> word.dropLast(1)
            else -> word
        }
    }

    fun variantsOf(name: String): List<List<String>> {
        val words = nameWords(name).filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()

        for ((index, word) in words.withIndex()) {
            val group = SYNONYM_GROUPS.firstOrNull { members ->
                members.any { stemWord(it) == stemWord(word) }
            } ?: continue
            return group.map { member ->
                words.mapIndexed { i, w -> stemWord(if (i == index) member else w) }.sorted()
            }.distinct()
        }
        return listOf(words.map(::stemWord).sorted())
    }

    private val wordPattern = Regex("[\\p{L}\\p{N}]+")

    private fun nameWords(name: String): List<String> =
        wordPattern.findAll(name.lowercase().replace('ё', 'е')).map { it.value }.toList()

    fun key(name: String): List<String> = nameWords(name).map { word ->
        SYNONYM_GROUPS.firstOrNull { word in it }?.first() ?: word
    }.sorted()

    fun matchesQuery(query: List<String>, candidate: List<String>): Boolean =
        query.all { prefix ->
            candidate.any { word ->
                word.startsWith(prefix) ||
                    SYNONYM_GROUPS.any { group ->
                        group.first() == word && group.any { it.startsWith(prefix) }
                    }
            }
        }

    fun matchesTerm(name: String, variants: List<List<String>>): Boolean {
        return variants.any { matchesVariant(name, it) }
    }

    private fun matchesVariant(name: String, variant: List<String>): Boolean {
        val words = nameWords(name)
        if (!variant.all { stem -> words.any { it.startsWith(stem) } }) return false

        val blocked = variant.any { stem ->
            FALSE_FRIENDS[stem]?.any { bad -> words.any { it.startsWith(bad) } } == true
        }
        return !blocked
    }

        val FALSE_FRIENDS = mapOf("кури" to listOf("яйц", "яичн", "бульон"))
        val SYNONYM_GROUPS = listOf(
            listOf("картофель", "картошка"),
            listOf("помидор", "томат"),
            listOf("кабачок", "цуккини"),
            listOf("курица", "курятина", "цыпленок"),
            listOf("свинина", "свиной", "свиная"),
            listOf("говядина", "говяжий", "говяжья"),
            listOf("баранина", "бараний", "баранья"),
            listOf("индейка", "индюшка", "индюшатина")
        )
}
