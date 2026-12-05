package aoc2026

import utils.read2026

sealed interface Button {
    fun press(oldValue: Long): Long

    data object Backspace : Button {
        override fun press(oldValue: Long): Long = oldValue / 10
    }

    data object Octal : Button {
        override fun press(oldValue: Long): Long = oldValue.toString(8).toLong(10)
    }

    data class Digit(val value: Int) : Button {
        override fun press(oldValue: Long): Long = oldValue * 10 + value
    }

    data class Multiply(val value: Int) : Button {
        override fun press(oldValue: Long): Long = oldValue * value
    }

    data class Divide(val value: Int) : Button {
        override fun press(oldValue: Long): Long = oldValue / value
    }

    data class Replace(val oldDigit: Char, val newDigit: Char) : Button {
        init {
            check(oldDigit in '0'..'9') { "Unexpected digit: $oldDigit" }
            check(newDigit in '0'..'9') { "Unexpected digit: $newDigit" }
        }

        override fun press(oldValue: Long): Long =
            oldValue.toString().replace(oldDigit.toString(), newDigit.toString()).toLong()
    }

    companion object {
        fun parseAll(input: String): List<Button> = input.split(" ").map { Button.parse(it) }
        fun parse(s: String): Button {
            check(s.startsWith("[") && s.endsWith("]")) { "Bad button: $s" }
            val part = s.drop(1).dropLast(1)
            return when {
                part == "bksp" -> Backspace
                part == "oct" -> Octal
                part.length == 1 -> Digit(part[0].digitToInt())
                part.length == 2 && part.startsWith("*") -> Multiply(part[1].digitToInt())
                part.length == 2 && part.startsWith("/") -> Divide(part[1].digitToInt())
                part.length == 4 && part.substring(1, 3) == "->" -> Replace(part[0], part[3])
                else -> error("Bad button: $s")
            }
        }
    }

}

private class FancyMicrowave(val buttons: List<Button>, val maxValue: Long) {
    fun allNumbers(pressesRemaining: Int, currentSet: Set<Long>): Set<Long> {
        if (pressesRemaining == 0) return currentSet
        val newSet = currentSet.flatMap { oldValue -> buttons.map { it.press(oldValue) } }
            .filterTo(mutableSetOf()) { it <= maxValue }
        return if (newSet == currentSet) newSet else allNumbers(pressesRemaining - 1, newSet)
    }
}

fun main() {
    fun part1(input: String) = FancyMicrowave(Button.parseAll(input), Long.MAX_VALUE).allNumbers(3, setOf(0L)).sum()
    fun part2(input: String) = FancyMicrowave(Button.parseAll(input), 9999).allNumbers(Int.MAX_VALUE, setOf(0L)).sum()

    val testInput = "[9] [*9] [/2] [1->9] [oct] [bksp]"
    val testOutput1 = part1(testInput)
    require(4268L == testOutput1) { "Answer was $testOutput1" }
    val problem = read2026("Day05")
    println(part1(problem))
    val testOutput2 = part2(testInput)
    require(35332647L == testOutput2) { "Answer was $testOutput2" }
    println(part2(problem))
}
