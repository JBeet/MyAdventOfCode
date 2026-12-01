package aoc2026

import utils.read2026

private fun part1(input: String) =
    input.lines().groupBy { it.toInt() }.entries.sortedBy { -it.value.size }.let { it[0].key * it[1].key * it[2].key }

sealed interface NumberParseState {
    fun digit(digit: Int): NumberParseState

    object Boundary : NumberParseState {
        override fun digit(digit: Int): NumberParseState = Number(digit.toLong())
    }

    data class Number(val nr: Long) : NumberParseState {
        val i: Int get() = Math.toIntExact(nr)
        override fun digit(digit: Int): NumberParseState = Number(10 * nr + digit)
    }
}

private const val CODE_ZERO = '0'.code
private const val CODE_NINE = '9'.code

private fun String.ints(): Sequence<Int> = sequence {
    var state: NumberParseState = NumberParseState.Boundary
    for (ch in this@ints) {
        val code = ch.code
        if (code in CODE_ZERO..CODE_NINE)
            state = state.digit(code - CODE_ZERO)
        else {
            if (state is NumberParseState.Number) yield(state.i)
            state = NumberParseState.Boundary
        }
    }
    if (state is NumberParseState.Number) yield(state.i)
}

private fun part1superfast(input: String): Int {
    val array = IntArray(1000)
    input.ints().forEach { array[it]++ }
    fun takeMostCommon(): Int {
        var v = 0
        array.forEachIndexed { index, c -> if (array[v] < c) v = index }
        return v.also { array[v] = 0 }
    }
    return takeMostCommon() * takeMostCommon() * takeMostCommon()
}

private fun part2(input: String) =
    input.lines().groupBy { it.toInt() }.entries.sortedBy { it.value.size }.let { it[0].key * it[1].key * it[2].key }

fun main() {
    val test = read2026("Day01_test")
    val test1 = part1(test)
    require(186276 == test1) { "Answer was $test1" }
    val problem = read2026("Day01")
    println(part1(problem))
    require(193050 == part2(test))
    println(part2(problem))
}
