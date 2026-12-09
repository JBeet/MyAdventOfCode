package aoc2026

import utils.grid.CharGrid
import utils.grid.Position
import utils.read2026
import utils.splitBy
import utils.head
import utils.tail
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

    fun hasSquare(cells: Set<Position>, upperLeft: Position, upperRight: Position): Boolean {
        val delta = Position(upperRight.column - upperLeft.column, upperLeft.row - upperRight.row)
        return (upperLeft + delta) in cells && (upperRight + delta) in cells
    }

    fun part2(cells: Set<Position>): Int {
        if (cells.isEmpty()) return 0
        (val head, val tail) = cells
        return tail.count { hasSquare(tail, head, it) } + part2(tail)
    }

    fun part2(grid: CharGrid): Int = part2(grid.nonEmptyCells.mapTo(mutableSetOf()) { it.first })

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

