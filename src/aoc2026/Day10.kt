package aoc2026

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import utils.assertEquals
import utils.grid.CharGrid
import utils.grid.Direction
import utils.grid.Position
import utils.read2026
import java.util.*

fun main() {
    val testInput = read2026("Day10_test")
    val testProblem = Day10(testInput)
    assertEquals(48384, testProblem.part1())
    val input = read2026("Day10")
    println()
    val problem = Day10(input)
    println(problem.part1())
    assertEquals(21L * 16L * 34L, testProblem.part2())
    println(problem.part2())
}

private class Day10(val regions: List<CharGrid>) {
    constructor(input: String) : this(input.split("\n\n").map { CharGrid(it) })

    sealed interface Path {
        data object Impossible : Path
        data class Found(val path: List<Direction>) : Path {
            val length: Int get() = path.size
        }
    }

    data class Connection(val robot: Position, val shelter: Position, val path: Path)

    class RegionSolver(val region: CharGrid) {
        val shelters: Set<Position> = region.findAll('S')
        val robots: List<Position> = region.findAll('@').toList()

        init {
            check(shelters.size >= robots.size) { "Not enough shelters" }
        }

        fun solvePart1(): Int {
            val paths = robots.flatMap { robot ->
                shelters.map { shelter ->
                    Connection(robot, shelter, findPath(robot, shelter))
                }
            }
            val knownPaths = paths.filter { it.path is Path.Found }.map { it.path as Path.Found }
            if (knownPaths.size == robots.size)
                return knownPaths.sumOf { it.length }
            TODO("")
        }

        private fun findPath(robot: Position, shelter: Position): Path {
            val visited = mutableSetOf<Position>()
            val queue = PriorityQueue<Pair<Position, List<Direction>>>(compareBy { it.second.size })
            queue.add(robot to emptyList())
            while (queue.isNotEmpty()) {
                val [position, path] = queue.remove()
                if (position == shelter) return Path.Found(path)
                if (!visited.add(position)) continue
                Direction.entries.forEach { d ->
                    val next = position + d
                    if (region[next] != '#' && next !in visited)
                        queue.add(position + d to path + d)
                }
            }
            return Path.Impossible
        }

        private data class Step(val positions: List<Position>, val currentLength: Int, val minimalRemaining: Int) {
            val minimalTotalLength: Int get() = currentLength + minimalRemaining
        }

        fun solvePart2(): Int {
            // Initially Dijkstra, now A*
            val sheltersInOrder = robots.map { robot ->
                shelters.single { shelter -> findPath(robot, shelter) is Path.Found }
            }

            val remainingDistances = mutableMapOf<Pair<Int, Position>, Int>()
            fun minimalRemainingDistance(nextPositions: List<Position>): Int =
                nextPositions.withIndex().maxOf { [index, value] ->
                    remainingDistances.getOrPut(index to value) {
                        (findPath(value, sheltersInOrder[index]) as Path.Found).length
                    }
                }

            val visited = mutableSetOf<List<Position>>()
            val queue = PriorityQueue<Step>(compareBy { it.minimalTotalLength })
            queue.add(Step(robots, 0, 0))
            while (queue.isNotEmpty()) {
                (val positions, val currentLength) = queue.remove()
                if (positions == sheltersInOrder) return currentLength
                if (!visited.add(positions)) continue
                Direction.entries.forEach { d ->
                    val nextPositions = positions.map { pos ->
                        (pos + d).takeUnless { region[it] == '#' } ?: pos
                    }
                    if (nextPositions !in visited)
                        queue.add(Step(nextPositions, currentLength + 1, minimalRemainingDistance(nextPositions)))
                }
            }
            error("No solution")
        }
    }

    fun part1(): Long = runBlocking {
        regions.map { async(Dispatchers.Default) { RegionSolver(it).solvePart1().toLong() } }.awaitAll()
            .reduce { a, b -> a * b }
    }

    fun part2(): Long = runBlocking {
        regions.map { async(Dispatchers.Default) { RegionSolver(it).solvePart2().toLong() } }.awaitAll()
            .reduce { a, b -> a * b }
    }
}
