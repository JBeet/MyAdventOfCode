package aoc2026

import utils.grid.Direction
import utils.grid.Position
import utils.assertEquals
import utils.grid.Delta
import utils.grid.GridCell
import utils.grid.MutableFilledGrid
import utils.read2026
import java.util.EnumSet

fun main() {
    val testInput = read2026("Day09_test")
    val testProblem = Day09(testInput)
    assertEquals(1853455L, testProblem.part1())
    val input = read2026("Day09")
    println()
    val problem = Day09(input)
    println(problem.part1())
    assertEquals(2663193L, testProblem.part2())
    println(problem.part2())
}

private enum class Tile(val ch: Char, val baseCost: Int) : GridCell {
    Obstruction('#', 0), Damaged('.', 0), Vertical('|', 2), Horizontal('-', 3),
    BelowLeft('7', 7), BelowRight('F', 5), AboveLeft('J', 13), AboveRight('L', 11);

    val connections: Set<Direction>
        get() = when (this) {
            Obstruction -> emptySet()
            Damaged -> error("No connections known for damaged")
            Vertical -> setOf(Direction.N, Direction.S)
            Horizontal -> setOf(Direction.E, Direction.W)
            BelowLeft -> setOf(Direction.S, Direction.W)
            BelowRight -> setOf(Direction.S, Direction.E)
            AboveLeft -> setOf(Direction.N, Direction.W)
            AboveRight -> setOf(Direction.N, Direction.E)
        }
    override val directions: Set<Delta>
        get() = if (this == Damaged) emptySet() else connections

    override fun toString(): String = ch.toString()

    companion object {
        fun parse(ch: Char): Tile = Tile.entries.first { it.ch == ch }
    }
}

private val validTiles = EnumSet.of(
    Tile.Vertical, Tile.Horizontal, Tile.BelowLeft, Tile.BelowRight, Tile.AboveLeft, Tile.AboveRight
)

private class Day09(private val grid: MutableFilledGrid<Tile>) {
    constructor(s: String) : this(MutableFilledGrid(s.lines().map { line ->
        line.mapTo(mutableListOf()) { Tile.parse(it) }
    }, Tile.Obstruction))

    private val obstructionCount = grid.countAll(Tile.Obstruction)
    private val singleLoopLength = grid.cellCount - obstructionCount

    fun part1(): Long {
        fillKnown()
//        printGrid()
        return calculateCost()
    }

    private fun printGrid() {
        println(grid)
    }

    fun part2(): Long {
        val filled = fillSingleLoopFrom(Position.zero)
//        printGrid()
        check(filled) { "Board not filled!!!" }
        return calculateCost()
    }

    private fun fillSingleLoopFrom(pos: Position): Boolean = DeepRecursiveFunction { pos: Position ->
        if (pos.row >= grid.height) return@DeepRecursiveFunction true
        check(pos.column < grid.width)
        if (grid[pos] != Tile.Damaged) return@DeepRecursiveFunction callRecursive(pos.next())
        for (tile in Tile.entries) {
            if (impossibleTile(pos, tile)) continue
            grid[pos] = tile
            if (singleLoopPossible(pos) && callRecursive(pos.next())) return@DeepRecursiveFunction true
            grid[pos] = Tile.Damaged
        }
        return@DeepRecursiveFunction false
    }(pos)

    fun Position.next(): Position = if (column >= grid.width - 1) Position(row + 1, 0) else Position(row, column + 1)

    private fun singleLoopPossible(start: Position): Boolean {
        var cur = start + grid[start].connections.first()
        var prev = start
        var loopLength = 1
        while (cur != start) {
            val tile = grid[cur]
            if (tile == Tile.Damaged) return true
            val next = tile.connections.map { cur + it }.first { it != prev }
            loopLength++
            prev = cur
            cur = next
        }
        return loopLength == singleLoopLength
    }

    private fun impossibleTile(pos: Position, tile: Tile): Boolean =
        tile !in validTiles || Direction.entries.any { d ->
            if (d in tile.connections) isBlocked(pos, d) else isConnected(pos, d)
        }

    private fun isBlocked(pos: Position, d: Direction): Boolean =
        grid[pos + d].let { tile -> tile != Tile.Damaged && -d !in tile.connections }

    private fun isConnected(pos: Position, d: Direction): Boolean =
        grid[pos + d].let { tile -> tile != Tile.Damaged && -d in tile.connections }

    private fun calculateCost(): Long = grid.nonEmptyCells.sumOf { [pos, tile] ->
        tile.baseCost * costFactor(pos)
    }

    private fun costFactor(pos: Position): Long = 1L + pos.row + (pos.column * 1000)

    private fun fillKnown() {
        do {
            var added = 0
            grid.forEachWithEmpty { pos ->
                if (grid[pos] != Tile.Damaged) return@forEachWithEmpty
                val derived = deriveTile(pos) ?: return@forEachWithEmpty
                grid[pos] = derived
                added++
            }
        } while (added > 0)
    }

    private val blocks =
        validTiles.associateWith { tile -> Direction.entries - tile.connections } + (Tile.Obstruction to Direction.entries)

    private fun deriveTile(pos: Position): Tile? = validTiles.firstOrNull { tile ->
        tile.connections.all { isConnected(pos, it) } || blocks.getValue(tile).all { isBlocked(pos, it) }
    }
}
