package aoc2026

import utils.grid.Position
import utils.assertEquals
import utils.equation.EquationBuilder
import utils.equation.div
import utils.equation.plus
import utils.equation.solve
import utils.read2026

fun main() {
    val testInput = read2026("Day07_test")
    val testOutput = Day07(testInput).part1()
    assertEquals("10185,13797", testOutput)
    val input = read2026("Day07")
    println()
    val problem = Day07(input)
    println(problem.part1())
    println(problem.part2())
}

private val String.row: String get() = "$this.row"
private val String.col: String get() = "$this.col"

private class Day07(private val instructions: List<Instruction>) {
    constructor(s: String) : this(s.lines().map { Instruction(it) })

    private val solution = solve {
        instructions.forEach { instruction -> instruction.addToSolver(this) }
    }

    fun part1(): String {
        val row = solution["SHOVEL".row]
        val column = solution["SHOVEL".col]
        return "$row,$column"
    }

    fun part2(): String {
        val row = solution["X".row]
        val column = solution["X".col]
        return "$row,$column"
    }
}

private sealed interface Instruction {
    fun addToSolver(builder: EquationBuilder)

    data class FixedPosition(val target: String, val position: Position) : Instruction {
        override fun addToSolver(builder: EquationBuilder) = with(builder) {
            variable(target.row) eq position.row
            variable(target.col) eq position.column
        }
    }

    data class RelativePos(val target: String, val delta: Position, val reference: String) : Instruction {
        override fun addToSolver(builder: EquationBuilder) = with(builder) {
            variable(target.row) eq (variable(reference.row) + delta.row)
            variable(target.col) eq (variable(reference.col) + delta.column)
        }
    }

    data class Middle(val target: String, val referenceA: String, val referenceB: String) : Instruction {
        override fun addToSolver(builder: EquationBuilder) = with(builder) {
            variable(target.row) eq (variable(referenceA.row) + variable(referenceB.row)) / 2
            variable(target.col) eq (variable(referenceA.col) + variable(referenceB.col)) / 2
        }
    }

    companion object {
        operator fun invoke(s: String): Instruction =
            if (s.contains(" is at "))
                FixedPosition(s.substringBefore(" is at "), position(s.substringAfter(" is at ")))
            else if (s.contains(" from "))
                RelativePos(
                    s.substringBefore(" is "),
                    position(s.substringAfter(" is ").substringBefore(" from ")),
                    s.substringAfter(" from ")
                )
            else if (s.contains(" is between "))
                Middle(
                    s.substringBefore(" is between "),
                    s.substringAfter(" is between ").substringBefore(" and "),
                    s.substringAfter(" and ")
                )
            else
                TODO("Cannot parse $s")

        private fun position(s: String): Position {
            val [x, y] = s.split(',')
            return Position(x.toInt(), y.toInt())
        }
    }
}

