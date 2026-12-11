package aoc2026

import utils.NumberGroups
import utils.assertEquals
import utils.read2026

fun main() {
    val testInput = read2026("Day11_test")
    val testProblem = Day11(testInput)
    assertEquals(3545, testProblem.part1())
    val input = read2026("Day11")
    println()
    val problem = Day11(input)
    println(problem.part1())
    assertEquals(40L, testProblem.part2())
    println(problem.part2())
}

private class Day11(val instructions: List<Instruction>) {
    constructor(input: String) : this(input.lines().map { Instruction(it) })

    fun part1(): Long = calculate(2026L)

    private fun calculate(initial: Long): Long =
        instructions.fold(initial) { current, instruction -> instruction(current) }

    fun part2(): Long {
        val result =
            instructions.asReversed().fold(NumberGroups.KnownSet(2026L)) { acc: NumberGroups, instruction ->
                instruction.reversed(acc)
            }
        (result as NumberGroups.MultipleRanges).ranges.forEach {
            assertEquals(2026L, calculate(it.first))
            assertEquals(2026L, calculate(it.last))
        }
        return result.count
    }

    data class Instruction(val operation: Operation, val condition: Condition) {
        operator fun invoke(acc: Long): Long = if (condition(acc)) operation(acc) else acc
        fun reversed(output: NumberGroups): NumberGroups =
            operation.reversed(output).filter(condition).combineWith(output.filter(!condition))

        fun NumberGroups.filter(condition: Condition): NumberGroups = when (condition) {
            Condition.Never -> NumberGroups.Empty
            Condition.Always -> this
            is Condition.Below -> atMost(condition.value - 1)
            is Condition.Above -> atLeast(condition.value + 1)
        }

        companion object {
            operator fun invoke(input: String): Instruction {
                val op = input.substringBefore(" if ")
                return Instruction(parseOperation(op), parseCondition(input.drop(op.length).trim()))
            }

            private fun parseCondition(cond: String): Condition {
                if (cond == "") return Condition.Always
                if (cond.startsWith("if acc < "))
                    return Condition.Below(cond.drop(9).toLong())
                check(cond.startsWith("if acc > ")) { "Unexpected condition `$cond`" }
                return Condition.Above(cond.drop(9).toLong())
            }

            private fun parseOperation(op: String): Operation {
                if (op.startsWith("acc = acc + ")) {
                    return Operation.AddTo(op.drop(12).toLong())
                } else {
                    check(op.startsWith("acc = ")) { "Unexpected operator $op" }
                    check(op.endsWith(" - acc")) { "Unexpected operator $op" }
                    return Operation.SubtractFrom(op.drop(6).dropLast(6).toLong())
                }
            }
        }
    }

    sealed interface Condition {
        operator fun invoke(acc: Long): Boolean
        operator fun not(): Condition

        data object Always : Condition {
            override fun invoke(acc: Long): Boolean = true
            override fun not(): Condition = Never
        }

        data object Never : Condition {
            override fun invoke(acc: Long): Boolean = false
            override fun not(): Condition = Always
        }

        data class Above(val value: Long) : Condition {
            override fun invoke(acc: Long): Boolean = acc > value
            override fun not(): Condition = Below(value + 1)
        }

        data class Below(val value: Long) : Condition {
            override fun invoke(acc: Long): Boolean = acc < value
            override fun not(): Condition = Above(value - 1)
        }
    }

    sealed interface Operation {
        operator fun invoke(acc: Long): Long
        fun reversed(output: NumberGroups): NumberGroups

        data class AddTo(val value: Long) : Operation {
            override fun invoke(acc: Long): Long = acc + value
            override fun reversed(output: NumberGroups): NumberGroups = output.plus(-this.value)
        }

        data class SubtractFrom(val value: Long) : Operation {
            override fun invoke(acc: Long): Long = value - acc
            override fun reversed(output: NumberGroups): NumberGroups = (-output).plus(this.value)
        }
    }
}
