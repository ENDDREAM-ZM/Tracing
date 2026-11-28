package com.enddream.tracing.data

import java.text.Collator
import java.util.Locale

object LineSort {

    private val collator: Collator = Collator.getInstance(Locale.CHINA).apply {
        strength = Collator.PRIMARY
    }

    private class Key(val group: Int, val head: String, val number: Int)

    private val cache = HashMap<String, Key>()

    private fun keyOf(raw: String): Key = cache.getOrPut(raw) {
        val name = raw.trim()
        var i = 0
        val head = StringBuilder()
        while (i < name.length && !name[i].isDigit()) {
            head.append(name[i])
            i++
        }
        val digits = StringBuilder()
        while (i < name.length && name[i].isDigit()) {
            digits.append(name[i])
            i++
        }
        val number = digits.toString().toIntOrNull() ?: Int.MAX_VALUE
        val custom = name.contains("定制")
        val group = when {
            custom -> 3
            head.isEmpty() -> 0
            else -> 1
        }
        Key(group, head.toString(), number)
    }

    val comparator: Comparator<String> = Comparator { a, b ->
        val ka = keyOf(a)
        val kb = keyOf(b)
        when {
            ka.group != kb.group -> ka.group - kb.group
            ka.head.isNotEmpty() && kb.head.isNotEmpty() -> {
                val h = collator.compare(ka.head, kb.head)
                if (h != 0) h else ka.number - kb.number
            }
            ka.number != kb.number -> ka.number - kb.number
            else -> collator.compare(a, b)
        }
    }

    fun <T> sort(items: List<T>, nameOf: (T) -> String): List<T> =
        items.sortedWith { x, y -> comparator.compare(nameOf(x), nameOf(y)) }
}
