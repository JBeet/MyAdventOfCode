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
            val queue = mutableMapOf(robot to emptyList<Direction>())
            while (queue.isNotEmpty()) {
                val [position, path] = queue.entries.takeMin(compareBy { it.value.size })
                if (position == shelter) return Path.Found(path)
                if (!visited.add(position)) continue
                Direction.entries.forEach { d ->
                    val next = position + d
                    if (region[next] != '#' && next !in visited)
                        queue.putIfAbsent(position + d, path + d)
                }
            }
            return Path.Impossible
        }

        private data class Step(val distanceTravelled: Int, val minimalRemainingDistance: Int) : Comparable<Step> {
            val minimalTotalDistance: Int get() = distanceTravelled + minimalRemainingDistance
            override fun compareTo(other: Step): Int = minimalTotalDistance.compareTo(other.minimalTotalDistance)
        }

        fun solvePart2(): Int {
            // Initially Dijkstra, now A*
            val sheltersInOrder = robots.map { robot ->
                shelters.single { shelter -> findPath(robot, shelter) is Path.Found }
            }

            val remainingPaths = mutableMapOf<Pair<Int, Position>, Map<Direction, Int>>()
            fun remainingPath(index: Int, position: Position): Map<Direction, Int> =
                remainingPaths.getOrPut(index to position) {
                    (findPath(position, sheltersInOrder[index]) as Path.Found).path.groupingBy { it }.eachCount()
                }

            fun minimalRemainingDistance(nextPositions: List<Position>): Int =
                nextPositions.flatMapIndexed { index, position -> remainingPath(index, position).entries }
                    .groupingBy { it.key }
                    .reduce { _, a, b -> if (a.value > b.value) a else b }
                    .values.sumOf { e -> e.value }

            val visited = mutableSetOf<List<Position>>()
            val queue = mutableMapOf(robots to Step(0, 0))
            while (queue.isNotEmpty()) {
                val [positions, step] = queue.entries.takeMin(compareBy { it.value })
                if (positions == sheltersInOrder) return step.distanceTravelled
                if (!visited.add(positions)) continue
                Direction.entries.forEach { d ->
                    val nextPositions = positions.map { pos ->
                        (pos + d).takeUnless { region[it] == '#' } ?: pos
                    }
                    if (nextPositions !in visited)
                        queue.compute(nextPositions) { _, oldValue ->
                            val newDistance = step.distanceTravelled + 1
                            if (oldValue == null || oldValue.distanceTravelled > newDistance)
                                Step(newDistance, minimalRemainingDistance(nextPositions))
                            else
                                oldValue
                        }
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

private fun <E> MutableCollection<E>.takeMin(comparator: Comparator<E>): E = minWith(comparator).also { remove(it) }
