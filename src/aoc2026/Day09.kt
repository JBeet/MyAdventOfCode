package aoc2026

import utils.assertEquals
import utils.read2026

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

enum class Tile(val ch: Char, val baseCost: Int) {
    Obstruction('#', 0), Damaged('.', 0), Vertical('|', 2), Horizontal('-', 3),
    BelowLeft('7', 7), BelowRight('F', 5), AboveLeft('J', 13), AboveRight('L', 11);

    val hasBelow: Boolean get() = this == Vertical || this == BelowLeft || this == BelowRight
    val hasAbove: Boolean get() = this == Vertical || this == AboveLeft || this == AboveRight
    val hasLeft: Boolean get() = this == Horizontal || this == AboveLeft || this == BelowLeft
    val hasRight: Boolean get() = this == Horizontal || this == AboveRight || this == BelowRight

    val blocksBelow: Boolean get() = this == Obstruction || this == Horizontal || this == AboveLeft || this == AboveRight
    val blocksAbove: Boolean get() = this == Obstruction || this == Horizontal || this == BelowLeft || this == BelowRight
    val blocksLeft: Boolean get() = this == Obstruction || this == Vertical || this == BelowRight || this == AboveRight
    val blocksRight: Boolean get() = this == Obstruction || this == Vertical || this == AboveLeft || this == BelowLeft

    companion object {
        fun parse(ch: Char): Tile = when (ch) {
            '#' -> Obstruction
            '.' -> Damaged
            '|' -> Vertical
            '-' -> Horizontal
            '7' -> BelowLeft
            'F' -> BelowRight
            'J' -> AboveLeft
            'L' -> AboveRight
            else -> throw IllegalArgumentException("Invalid tile: $ch")
        }
    }
}

private class Day09(private val grid: List<MutableList<Tile>>) {
    constructor(s: String) : this(s.lines().map { line ->
        line.mapTo(mutableListOf()) { Tile.parse(it) }
    })

    private val obstructionCount = grid.sumOf { row -> row.count { tile -> tile == Tile.Obstruction } }
    private val singleLoopLength = (grid.size * grid[0].size) - obstructionCount

    fun part1(): Long {
        fillKnown()
//        printGrid()
        return calculateCost()
    }

    private fun printGrid() {
        grid.forEach { row -> println(row.joinToString("") { tile -> tile.ch.toString() }) }
    }

    fun part2(): Long {
        val filled = fillSingleLoopFrom(0, 0)
//        printGrid()
        check(filled) { "Board not filled!!!" }
        return calculateCost()
    }

    private fun fillSingleLoopFrom(r: Int, c: Int): Boolean {
        if (r >= grid.size) return true
        if (c >= grid[r].size) return fillSingleLoopFrom(r + 1, 0)
        if (grid[r][c] != Tile.Damaged) return fillSingleLoopFrom(r, c + 1)
        for (tile in Tile.entries) {
            if (impossibleTile(r, c, tile)) continue
            grid[r][c] = tile
            if (singleLoopPossible(r, c) && fillSingleLoopFrom(r, c + 1)) return true
            grid[r][c] = Tile.Damaged
        }
        return false
    }

    private fun singleLoopPossible(startR: Int, startC: Int): Boolean {
        var curR = when (grid[startR][startC]) {
            Tile.Obstruction -> error("Should not happen")
            Tile.Damaged -> error("Should not happen")
            Tile.Vertical -> startR - 1
            Tile.Horizontal -> startR
            Tile.BelowLeft -> startR + 1
            Tile.BelowRight -> startR + 1
            Tile.AboveLeft -> startR - 1
            Tile.AboveRight -> startR - 1
        }
        var curC = if (grid[startR][startC] == Tile.Horizontal) startC - 1
        else startC
        var prevR = startR
        var prevC = startC
        var loopLength = 1
        while (curR != startR || curC != startC) {
            val [nextR, nextC] = when (grid[curR][curC]) {
                Tile.Obstruction -> error("Should not happen")
                Tile.Damaged -> return true
                Tile.Vertical -> if (prevR == curR + 1) curR - 1 to curC else curR + 1 to curC
                Tile.Horizontal -> if (prevC == curC + 1) curR to curC - 1 else curR to curC + 1
                Tile.BelowLeft -> if (prevR == curR + 1) curR to curC - 1 else curR + 1 to curC
                Tile.BelowRight -> if (prevR == curR + 1) curR to curC + 1 else curR + 1 to curC
                Tile.AboveLeft -> if (prevR == curR - 1) curR to curC - 1 else curR - 1 to curC
                Tile.AboveRight -> if (prevR == curR - 1) curR to curC + 1 else curR - 1 to curC
            }
            loopLength++
            prevR = curR
            prevC = curC
            curR = nextR
            curC = nextC
        }
        return loopLength == singleLoopLength
    }


    private fun impossibleTile(r: Int, c: Int, tile: Tile): Boolean =
        when (tile) {
            Tile.Obstruction -> true
            Tile.Damaged -> true
            Tile.Vertical -> connectLeft(r, c) || connectRight(r, c) || blockedAbove(r, c) || blockedBelow(r, c)
            Tile.Horizontal -> blockedLeft(r, c) || blockedRight(r, c) || connectAbove(r, c) || connectBelow(r, c)
            Tile.BelowLeft -> blockedLeft(r, c) || connectRight(r, c) || connectAbove(r, c) || blockedBelow(r, c)
            Tile.BelowRight -> connectLeft(r, c) || blockedRight(r, c) || connectAbove(r, c) || blockedBelow(r, c)
            Tile.AboveLeft -> blockedLeft(r, c) || connectRight(r, c) || blockedAbove(r, c) || connectBelow(r, c)
            Tile.AboveRight -> connectLeft(r, c) || blockedRight(r, c) || blockedAbove(r, c) || connectBelow(r, c)
        }

    private fun calculateCost(): Long =
        grid.indices.sumOf { r ->
            val row = grid[r]
            row.indices.sumOf { c ->
                val positionFactor = 1L + r + (c * 1000)
                row[c].baseCost * positionFactor
            }
        }

    private fun fillKnown() {
        do {
            var added = 0
            for (r in grid.indices) {
                val row = grid[r]
                for (c in row.indices) {
                    if (row[c] != Tile.Damaged) continue
                    added++
                    if (connectAbove(r, c) && connectBelow(r, c)) row[c] = Tile.Vertical
                    else if (connectLeft(r, c) && connectRight(r, c)) row[c] = Tile.Horizontal
                    else if (connectBelow(r, c) && connectLeft(r, c)) row[c] = Tile.BelowLeft
                    else if (connectBelow(r, c) && connectRight(r, c)) row[c] = Tile.BelowRight
                    else if (connectAbove(r, c) && connectLeft(r, c)) row[c] = Tile.AboveLeft
                    else if (connectAbove(r, c) && connectRight(r, c)) row[c] = Tile.AboveRight
                    else if (blockedLeft(r, c) && blockedRight(r, c)) row[c] = Tile.Vertical
                    else if (blockedAbove(r, c) && blockedBelow(r, c)) row[c] = Tile.Horizontal
                    else if (blockedAbove(r, c) && blockedRight(r, c)) row[c] = Tile.BelowLeft
                    else if (blockedAbove(r, c) && blockedLeft(r, c)) row[c] = Tile.BelowRight
                    else if (blockedBelow(r, c) && blockedRight(r, c)) row[c] = Tile.AboveLeft
                    else if (blockedBelow(r, c) && blockedLeft(r, c)) row[c] = Tile.AboveRight
                    else added--
                }
            }
        } while (added > 0)
    }

    private fun connectBelow(r: Int, c: Int): Boolean = cell(r + 1, c).hasAbove
    private fun connectAbove(r: Int, c: Int): Boolean = cell(r - 1, c).hasBelow
    private fun connectLeft(r: Int, c: Int): Boolean = cell(r, c - 1).hasRight
    private fun connectRight(r: Int, c: Int): Boolean = cell(r, c + 1).hasLeft
    private fun blockedBelow(r: Int, c: Int): Boolean = cell(r + 1, c).blocksAbove
    private fun blockedAbove(r: Int, c: Int): Boolean = cell(r - 1, c).blocksBelow
    private fun blockedLeft(r: Int, c: Int): Boolean = cell(r, c - 1).blocksRight
    private fun blockedRight(r: Int, c: Int): Boolean = cell(r, c + 1).blocksLeft

    private fun cell(r: Int, c: Int): Tile =
        if (r < 0 || r >= grid.size || c < 0 || c >= grid[0].size) Tile.Obstruction else grid[r][c]
}
