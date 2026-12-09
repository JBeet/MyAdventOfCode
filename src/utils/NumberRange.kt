package utils.equation

import utils.greatestCommonDivisor
import kotlin.math.absoluteValue

sealed class NumberRange {
    abstract fun limit(o: NumberRange): NumberRange
    abstract operator fun contains(value: Long): Boolean
    abstract operator fun plus(term: Long): NumberRange
    abstract operator fun plus(term: NumberRange): NumberRange
    abstract operator fun times(factor: Long): NumberRange
    abstract operator fun div(denominator: Long): NumberRange

    data object Empty : NumberRange() {
        override fun limit(o: NumberRange): NumberRange = this
        override fun contains(value: Long): Boolean = false
        override fun plus(term: Long): NumberRange = this
        override fun plus(term: NumberRange): NumberRange = this
        override fun times(factor: Long): NumberRange = this
        override fun div(denominator: Long): NumberRange = this
    }

    data class Single(val value: Long) : NumberRange() {
        override fun limit(o: NumberRange): NumberRange = if (value in o) this else Empty
        override fun contains(value: Long): Boolean = value == this.value
        override fun plus(term: Long): NumberRange = Single(value + term)
        override fun plus(term: NumberRange): NumberRange = term + value
        override fun times(factor: Long): NumberRange = Single(value * factor)
        override fun div(denominator: Long): NumberRange =
            if (value % denominator == 0L) Single(value / denominator) else Divided(this, denominator)
    }

    data class Divided(val numerator: NumberRange, val denominator: Long) : NumberRange() {
        init {
            check(denominator > 0L) { "Denominator should be positive" }
            check(denominator != 1L) { "Useless divided" }
            check(numerator !is Divided) { "Double divided: $numerator with $denominator" }
            if (numerator is Cycle && numerator.canDivide(denominator))
                error("Useless divided $numerator / $denominator should be cycle")
        }

        override fun limit(o: NumberRange): NumberRange = Divided(numerator.limit(o * denominator), denominator)
        override fun contains(value: Long): Boolean = numerator.contains(value * denominator)
        override fun plus(term: Long): Divided = Divided(numerator + (term * denominator), denominator)
        override fun plus(term: NumberRange): NumberRange {
            val inner = numerator.plus(term * denominator)
            if (inner is Divided)
                return Divided(inner.numerator, inner.denominator * denominator)
            return inner / denominator
        }

        override fun times(factor: Long): NumberRange {
            val gcd = greatestCommonDivisor(factor.absoluteValue, denominator)
            return (numerator * (factor / gcd)) / (denominator / gcd)
        }

        override fun div(denominator: Long): NumberRange =
            Divided(numerator, denominator * this.denominator)
    }

    data class Cycle(val offsets: Set<Long>, val minimum: Long, val maximum: Long, val cycleLength: Long) :
        NumberRange() {
        // all numbers [min, min + cycle, min + 2*cycle, ...]
        init {
            check(offsets.isNotEmpty()) { "No offsets known for $this" }
            check(cycleLength > 0) { "Cycle length must be positive $cycleLength" }
            check(cycleLength < 100_000) { "Cycle length too high $cycleLength" }
            check(offsets.all { it >= 0 }) { "Offsets must be non-negative ($offsets)" }
            check(offsets.all { it < cycleLength }) { "Offsets must be smaller than cycle ($offsets / $cycleLength)" }
            check(cycleLength == 1L || offsets.size < cycleLength) { "Too many offsets for cycle $offsets / $cycleLength" }
            check(minimum + cycleLength < maximum) { "Not a cycle: $this" }
            check(minimum == Long.MIN_VALUE || minimum.mod(cycleLength) in offsets) { "Minimum invalid: $this" }
            check(maximum == Long.MAX_VALUE || maximum.mod(cycleLength) in offsets) { "Maximum invalid: $this" }
        }

        override fun contains(value: Long): Boolean = (value % cycleLength in offsets) && value >= minimum

        override fun limit(o: NumberRange): NumberRange = when (o) {
            Empty -> o
            is Single -> if (o.value in this) o else Empty
            is Cycle -> {
                val gcd = greatestCommonDivisor(cycleLength, o.cycleLength)
                val newCycleLength = (cycleLength * o.cycleLength) / gcd
                val newOffsets =
                    offsets(o.cycleLength / gcd).filterTo(mutableSetOf()) { it.mod(o.cycleLength) in o.offsets }
                if (newOffsets.isEmpty())
                    error("No common offsets for $this and $o")
                val newMinimum = adjustMinimum(maxOf(minimum, o.minimum), newCycleLength, newOffsets)
                val newMaximum = adjustMaximum(minOf(maximum, o.maximum), newCycleLength, newOffsets)
                Cycle(newOffsets, newMinimum, newMaximum, newCycleLength)
            }

            is Divided -> (this * o.denominator).limit(o.numerator) / o.denominator
        }

        private fun adjustMaximum(max: Long, cycleLength: Long, offsets: Set<Long>): Long {
            var result = max
            if (result != Long.MAX_VALUE)
                while (result.mod(cycleLength) !in offsets)
                    result--
            return result
        }

        private fun adjustMinimum(min: Long, cycleLength: Long, offsets: Set<Long>): Long {
            var result = min
            if (result != Long.MIN_VALUE)
                while (result.mod(cycleLength) !in offsets)
                    result++
            return result
        }

        override fun plus(term: Long): Cycle {
            if (term == 0L) return this
            val newOffsets = offsets.map { (it + term).mod(cycleLength) }.toSet()
            val newMinimum =
                adjustMinimum(
                    if (minimum == Long.MIN_VALUE) Long.MIN_VALUE else minimum + term,
                    cycleLength,
                    newOffsets
                )
            val newMaximum =
                adjustMaximum(
                    if (maximum == Long.MAX_VALUE) Long.MAX_VALUE else maximum + term,
                    cycleLength,
                    newOffsets
                )
            return Cycle(newOffsets, newMinimum, newMaximum, cycleLength)
        }

        private fun offsets(cycleCount: Long): Set<Long> = buildSet {
            repeat(cycleCount.toInt()) { idx ->
                val base = idx * cycleLength
                offsets.forEach { add(base + it) }
            }
        }

        override fun plus(term: NumberRange): NumberRange = when (term) {
            Empty -> term
            is Single -> this + term.value
            is Cycle -> {
                val gcd = greatestCommonDivisor(cycleLength, term.cycleLength)
                val newCycleLength = (cycleLength * term.cycleLength) / gcd
                val tOffsets = offsets(term.cycleLength / gcd)
                val oOffsets = term.offsets(cycleLength / gcd)
                val newOffsets = tOffsets.flatMap { to -> oOffsets.map { oo -> (to + oo).mod(newCycleLength) } }.toSet()
                val newMinimum =
                    if (minimum == Long.MIN_VALUE || term.minimum == Long.MIN_VALUE) Long.MIN_VALUE else minimum + term.minimum
                val newMaximum =
                    if (maximum == Long.MAX_VALUE || term.maximum == Long.MAX_VALUE) Long.MAX_VALUE else maximum + term.maximum
                createCycle(newOffsets, newMinimum, newMaximum, newCycleLength)
            }

            is Divided -> term + this
        }

        override fun times(factor: Long): NumberRange {
            if (factor > 0L) {
                val newMinimum = if (minimum == Long.MIN_VALUE) Long.MIN_VALUE else minimum * factor
                val newMaximum = if (maximum == Long.MAX_VALUE) Long.MAX_VALUE else maximum * factor
                return Cycle(offsets.map { to -> to * factor }.toSet(), newMinimum, newMaximum, cycleLength * factor)
            } else {
                require(factor != 0L) { "Factor must be non-zero" }
                val newOffsets = offsets.map { (cycleLength - it).mod(cycleLength) }.toSet()
                val newMinimum = if (maximum == Long.MAX_VALUE) Long.MIN_VALUE else -maximum
                val newMaximum = if (minimum == Long.MIN_VALUE) Long.MAX_VALUE else -minimum
                return Cycle(newOffsets, newMinimum, newMaximum, cycleLength) * factor.absoluteValue
            }
        }

        override fun div(denominator: Long): NumberRange =
            if (denominator == 1L)
                this
            else
                if (canDivide(denominator)) {
                    val newMinimum = if (minimum == Long.MIN_VALUE) Long.MIN_VALUE else minimum / denominator
                    val newMaximum = if (maximum == Long.MAX_VALUE) Long.MAX_VALUE else maximum / denominator
                    createCycle(
                        offsets.mapTo(mutableSetOf()) { it / denominator },
                        newMinimum,
                        newMaximum,
                        cycleLength / denominator
                    )
                } else
                    Divided(this, denominator)

        fun canDivide(d: Long): Boolean = cycleLength % d == 0L && offsets.all { it % d == 0L }

        private fun createCycle(offsets: Set<Long>, minimum: Long, maximum: Long, cycleLength: Long): Cycle =
            if (offsets.size.toLong() == cycleLength)
                Cycle(setOf(0), minimum, maximum, 1L)
            else
                Cycle(offsets, minimum, maximum, cycleLength)
    }
}
