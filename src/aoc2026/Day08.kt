package aoc2026

import utils.assertEquals
import utils.read2026

fun main() {
    val testInput = read2026("Day08_test")
    val testOutput = Day08(testInput).part1(true)
    assertEquals("dceacbed", testOutput)
    val input = read2026("Day08")
    println()
    val problem = Day08(input)
    println("part 1: " + problem.part1(false))
    println("part 2: " + problem.part2())
}

private class Day08(private val seed: String, private val pwStart: Int, private val pwLength: Int) {
    constructor(s: String) : this(
        s.lines().let { [l1, l2, l3] ->
            Triple(
                l1.substringAfter("Seed: "),
                l2.substringAfter("Password start: ").toInt() - 1,
                l3.substringAfter("Password length: ").toInt()
            )
        })

    constructor(params: Triple<String, Int, Int>) : this(params.first, params.second, params.third)

    fun part1(print: Boolean): String {
        val s = generateSequence(seed to 1) { [prev, n] ->
            prev + prev.substring(n - 1, n - 1 + n).reversed() to n + 1
        }.onEach { [s, nr] ->
            if (print)
                println("$nr: $s [${s.length}]")
        }.map {
            it.first.drop(pwStart).take(pwLength)
        }.first {
            it.length == pwLength
        }
        return findString(pwStart.toLong(), pwStart + pwLength.toLong())
    }

    fun part2(): String {
        val newStart = pwStart + 100000000000000L
        val newEnd = pwStart + 100000000000000L + pwLength
        return findString(newStart, newEnd)
    }

    fun findString(start: Long, end: Long): String =
        if (end < seed.length.toLong())
            seed.substring(start.toInt(), end.toInt())
        else if (start < seed.length.toLong())
            seed.substring(start.toInt(), seed.length) + findString(seed.length.toLong(), end)
        else
            buildString {
                var generatedLength = seed.length.toLong()
                var n = 1
                while (generatedLength < end) {
                    val prevLength = generatedLength
                    generatedLength += n
                    if (generatedLength >= start) {
                        val unreversedStart = start.coerceAtLeast(prevLength) - prevLength
                        val unreversedEnd = end.coerceAtMost(generatedLength) - prevLength
                        val sectionAddedEnd = n + n - 1
                        val start = sectionAddedEnd - unreversedEnd
                        val end = sectionAddedEnd - unreversedStart
                        append(findString(start, end).reversed())
                    }
                    n++
                }
            }
}
