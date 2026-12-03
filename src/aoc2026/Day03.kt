package aoc2026

import utils.CharGrid
import utils.Position
import utils.read2026
import utils.splitBy
import kotlin.math.min


fun main() {
    fun part1(grid: CharGrid): Int {
        var count = 0
        for (i in 1..<min(grid.height, grid.width)) {
            val d1 = Position(i, 0)
            val d2 = Position(i, i)
            val d3 = Position(0, i)
            grid.forEachNonEmpty { pos ->
                if (grid[pos] == '#' && grid[pos + d1] == '#' && grid[pos + d2] == '#' && grid[pos + d3] == '#')
                    count++
            }
        }
        return count
    }

    fun part2(grid: CharGrid): Int {
        var count = 0
        val maxDelta = min(grid.height, grid.width)
        for (i in 1..<maxDelta) {
            for (j in 0..<maxDelta) {
                val d1 = Position(i, j)
                val d2 = Position(i - j, i + j)
                val d3 = Position(-j, i)
                grid.forEachNonEmpty { pos ->
                    if (grid[pos] == '#' && grid[pos + d1] == '#' && grid[pos + d2] == '#' && grid[pos + d3] == '#')
                        count++
                }
            }
        }
        return count
    }

    val testInput = read2026("Day03_test")
    val testOutput = testInput.lines().splitBy { it.isEmpty() }.map { part1(CharGrid(it)) }.toList()
    require(listOf(1, 1, 1, 1, 2, 2, 2, 2, 5, 30) == testOutput) { "Answer was $testOutput" }
    val problem = read2026("Day03")
    println(part1(CharGrid(problem)))
    val testInput2 = read2026("Day03_test2")
    val testOutput2 = testInput2.lines().splitBy { it.isEmpty() }.map { part2(CharGrid(it)) }.toList()
    require(listOf(1, 1, 1, 1, 6, 6, 5, 196) == testOutput2) { "Answer was $testOutput2" }
    println(part2(CharGrid(problem)))
}
