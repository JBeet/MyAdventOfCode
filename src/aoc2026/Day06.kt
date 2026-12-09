package aoc2026

import utils.grid.Direction
import utils.grid.Direction8
import utils.grid.OpenGrid
import utils.grid.Position
import utils.ints
import utils.read2026

fun main() {
    val testInput = read2026("Day06_test")
    val testOutput = part1(testInput)
    require(6 == testOutput) { "Answer was $testOutput" }
    val input = read2026("Day06")
    println(part1(input))
    val testOutput2 = part2(testInput, 7, Position(11, 20), Position(10, 22), Position(12, 20))
    require("(12,22)" == testOutput2) { "Answer was $testOutput2" }
    println(part2(input, 2026, Position(47, 30), Position(29, 59), Position(56, 35)))
}

private fun part1(input: String): Int = parse(input).part1()
private fun part2(input: String, target: Int, vararg positions: Position): String =
    parse(input).part2(target, positions.toList())

private fun parse(input: String): Lights {
    val lights = Lights()
    input.lines().forEach {
        val [head, tail] = it.split("-")
        tail.ints().forEach { lights.addConnection(head.toInt(), it) }
    }
    return lights
}

private class Lights {
    private val lights = mutableSetOf<Int>()
    private val connections = mutableMapOf<Int, MutableSet<Int>>()
    var size = 0
    private fun addLight(nr: Int) {
        lights.add(nr)
        if (lights.size > size * size) size++
    }

    fun addConnection(a: Int, b: Int) {
        addLight(a)
        addLight(b)
        connections.getOrPut(a) { mutableSetOf() }.add(b)
        connections.getOrPut(b) { mutableSetOf() }.add(a)
    }

    fun part1(): Int = if (lights.size == 1) lights.single() else inner().part1()

    fun part2(target: Int, list: List<Position>): String {
        require(list.size == 3) { "Need three positions" }
        val positions = findPositions()
        require(lights == positions.keys) { "Not all positions are known: $positions for $lights" }
        var grid = OpenGrid(positions.entries.associate { it.value to it.key }, -1, size, size)
        repeat(4) {
            grid = grid.rotate90()
            val diff = list[0] - grid.find(1)
            if (list[1] - grid.find(2) == diff && list[2] - grid.find(3) == diff)
                return (grid.find(target) + diff).toString()
        }
        grid = grid.transpose()
        repeat(4) {
            grid = grid.rotate90()
            val diff = list[0] - grid.find(1)
            if (list[1] - grid.find(2) == diff && list[2] - grid.find(3) == diff)
                return (grid.find(target) + diff).toString()
        }
        return "fail"
    }

    private fun findPositions(): Map<Int, Position> = PositionFinder().find()

    private inner class PositionFinder {
        private val known: MutableMap<Int, Position> = mutableMapOf()

        fun find(): Map<Int, Position> {
            if (lights.size == 1) return mapOf(lights.single() to Position(0, 0))
            inner().findPositions().forEach { [nr, pos] ->
                known[nr] = pos + Direction8.SE
            }
            findRemainingPositions()
            return known
        }

        private fun findRemainingPositions(): Boolean {
            val remaining = lights - known.keys
            if (remaining.isEmpty()) return true
            val nextToSolve = remaining.firstOrNull { knownConnections(it).isNotEmpty() } ?: return false
            return findPosition(nextToSolve)
        }

        private fun knownConnections(light: Int): List<Int> = connections.getValue(light).filter { it in known.keys }

        private fun findPosition(light: Int): Boolean {
            val knownLight = knownConnections(light).firstOrNull() ?: return true
            val knownPosition = known.getValue(knownLight)
            for (direction in Direction.entries)
                if (tryPosition(light, knownPosition + direction))
                    return true
            return false
        }

        private fun tryPosition(light: Int, newPosition: Position): Boolean {
            if (newPosition !in known.values && knownConnections(light).all { knownLight ->
                    known.getValue(knownLight).manhattanDistanceTo(newPosition) == 1
                }) {
                known[light] = newPosition
                return findRemainingPositions().also { if (!it) known.remove(light) }
            }
            return false
        }
    }

    private fun inner(): Lights {
        val biggest = connections.maxOf { it.value.size }
        val items = connections.filter { it.value.size == biggest }
        return Lights().apply {
            items.forEach { [key, values] ->
                addLight(key)
                values.forEach { value ->
                    if (value in items)
                        addConnection(key, value)
                }
            }
        }
    }
}
