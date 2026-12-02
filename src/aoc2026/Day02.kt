package aoc2026

import utils.read2026

private const val PATTERN = "roygbv"

fun main() {
    fun distance(nextIdx: Int, curIdx: Int): Int = if (nextIdx <= curIdx) (nextIdx - curIdx) + 6 else nextIdx - curIdx
    fun distance(pos: Int, char: Char): Int = distance(PATTERN.indexOf(char), pos % 6)
    fun part1(program: String): Int = program.fold(0) { acc, char -> acc + distance(acc, char) }
    fun part2(program: String): Int {
        var pos = 0
        val counts = program.groupingBy { it }.eachCount().toMutableMap()
        while (counts.isNotEmpty()) {
            val next = counts.keys.maxBy { distance(pos, it) }
            pos += distance(pos, next) + 6 * (counts.getValue(next) - 1)
            counts.remove(next)
        }
        return pos
    }

    val test1 = part1("obbvb")
    require(16 == test1) { "Answer was $test1" }
    val problem = read2026("Day02")
    println(part1(problem))
    require(32 == part2("rybryb"))
    require(33 == part2("vrvbvg"))
    require(103 == part2("roygbvroygbvroygbv"))
    println(part2(problem))
}
