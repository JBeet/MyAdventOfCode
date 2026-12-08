package aoc2026

import utils.read2026
import utils.replace

fun main() {
    val testInput = read2026("Day04_test")
    val testOutput = testInput.lines().map { Day04.solve(it) }
    require(listOf(3, 2, 5, 4, 1, 1) == testOutput) { "Answer was $testOutput" }
    val problem = read2026("Day04")
    println(problem.lines().sumOf { Day04.solve(it) })
    println(Day04.solve(problem.replace(Regex("\\s+"), "")))
}

private object Day04 {
    sealed interface Instruction {
        data class Known(val color: Char) : Instruction
        data object Unknown : Instruction
    }

    fun canBuild(s: String, pos: Int, instructions: List<Instruction>): Boolean {
        val ip = pos % instructions.size
        return when {
            pos == s.length -> true
            s[pos] == '?' -> canBuild(s, pos + 1, instructions)
            instructions[ip] == Instruction.Known(s[pos]) -> canBuild(s, pos + 1, instructions)
            instructions[ip] == Instruction.Unknown ->
                canBuild(s, pos + 1, instructions.replace(ip, Instruction.Known(s[pos])))

            else -> false
        }
    }

    fun canBuild(s: String, length: Int): Boolean = canBuild(s, 0, List(length) { Instruction.Unknown })

    fun solve(s: String) = (1..s.length).first { canBuild(s, it) }
}
