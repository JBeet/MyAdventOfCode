package utils

import java.util.*

private val LongRange.count: Long get() = last - first + 1
private fun LongRange.plus(term: Long): LongRange = LongRange(first + term, last + term)
private operator fun LongRange.unaryMinus(): LongRange = LongRange(-last, -first)

fun main() {
    fun bounds(l: Long, h: Long) = NumberGroups.KnownRange(l, h)
    fun known(vararg nrs: Long) = NumberGroups.KnownSet(nrs.toSortedSet())
    assertEquals(bounds(10, 20), bounds(10, 14).combineWith(bounds(15, 20)))
    assertEquals(bounds(10, 20), bounds(15, 20).combineWith(bounds(10, 14)))
    assertEquals(bounds(10, 20), bounds(10, 16).combineWith(bounds(15, 20)))
    assertEquals(bounds(-20, -10), -bounds(10, 20))
    assertEquals(bounds(10, 20), bounds(10, 20).combineWith(known(15)))
    assertEquals(bounds(10, 21), bounds(10, 20).combineWith(known(21)))
}

sealed interface NumberGroups {
    val count: Long
    operator fun contains(item: Long): Boolean
    operator fun plus(term: Long): NumberGroups
    operator fun unaryMinus(): NumberGroups
    fun atLeast(limit: Long): NumberGroups
    fun atMost(limit: Long): NumberGroups
    fun combineWith(term: NumberGroups): NumberGroups

    companion object {
        fun create(items: Collection<Long>): NumberGroups {
            if (items.isEmpty()) return Empty
            if (items.size == 1) return KnownSet(items.toSortedSet())
            val sortedSet = items.toSortedSet()
            if (sortedSet.first() + sortedSet.size - 1 == sortedSet.last())
                return KnownRange(sortedSet.first(), sortedSet.last())
            return KnownSet(sortedSet)
        }

        fun combineRanges(ranges: List<LongRange>): NumberGroups {
            val sorted = ranges.sortedBy { it.first }
            val filtered = buildList {
                val iterator = sorted.iterator()
                var cur = iterator.next()
                while (iterator.hasNext()) {
                    val next = iterator.next()
                    if (cur.last + 1 < next.first) {
                        add(cur)
                        cur = next
                    } else if (next.last > cur.last)
                        cur = cur.first..next.last
                }
                add(cur)
            }
            return if (filtered.size == 1) KnownRange(filtered.single()) else MultipleRanges(filtered)
        }
    }

    data object Empty : NumberGroups {
        override val count: Long get() = 0L
        override fun contains(item: Long): Boolean = false
        override fun plus(term: Long): NumberGroups = this
        override fun unaryMinus(): NumberGroups = this
        override fun atLeast(limit: Long): NumberGroups = this
        override fun atMost(limit: Long): NumberGroups = this
        override fun combineWith(term: NumberGroups): NumberGroups = term
    }

    data class MultipleRanges(val ranges: List<LongRange>) : NumberGroups {
        init {
            require(ranges.isNotEmpty()) { "No ranges for combination" }
            require(ranges.zipWithNext { a, b -> a.last + 1 < b.first }
                .all { it }) { "Ranges must be sorted and non-overlapping: $this" }
        }

        override val count: Long get() = ranges.sumOf { it.count }
        override fun contains(item: Long) = ranges.any { item in it }
        override fun plus(term: Long) = MultipleRanges(ranges.map { it.plus(term) })
        override fun unaryMinus(): NumberGroups = MultipleRanges(ranges.asReversed().map { -it })

        override fun atLeast(limit: Long): NumberGroups {
            val relevant = ranges.filter { it.last >= limit }
            if (relevant.isEmpty()) return Empty
            (val head, val tail) = relevant
            val newHead = LongRange(head.first.coerceAtLeast(limit), head.last)
            if (tail.isEmpty()) return KnownRange(newHead)
            return MultipleRanges(listOf(newHead) + tail)
        }

        override fun atMost(limit: Long): NumberGroups {
            val relevant = ranges.filter { it.first <= limit }
            if (relevant.isEmpty()) return Empty
            val end = relevant.last()
            val newEnd = LongRange(end.first, end.last.coerceAtMost(limit))
            return if (relevant.size == 1) KnownRange(newEnd) else MultipleRanges(relevant.dropLast(1) + listOf(newEnd))
        }

        override fun combineWith(term: NumberGroups): NumberGroups =
            when (term) {
                is Empty -> this
                is MultipleRanges -> combineRanges(ranges + term.ranges)
                is KnownSet -> this.combineWith(term)
                is KnownRange -> combineRanges(ranges + listOf(term.range))
            }

        fun combineWith(term: KnownSet): NumberGroups =
            combineRanges(ranges + term.items.filter { it !in this }.map { it..it })

        override fun toString(): String =
            if (ranges.size < 20)
                "Combination[" + ranges.joinToString("+") + "]"
            else
                "Combination[" + ranges.size + " ranges, " + count + "]"
    }

    data class KnownRange(val range: LongRange) : NumberGroups {
        constructor(low: Long, high: Long) : this(low..high)

        override val count: Long get() = range.count
        override fun contains(item: Long): Boolean = item in range
        override fun plus(term: Long): KnownRange = KnownRange(range.plus(term))
        override fun unaryMinus(): KnownRange = KnownRange(-range)
        override fun atLeast(limit: Long) = create(range.first.coerceAtLeast(limit), range.last)
        override fun atMost(limit: Long) = create(range.first, range.last.coerceAtMost(limit))

        override fun combineWith(term: NumberGroups): NumberGroups = when (term) {
            Empty -> this
            is KnownRange -> combineRanges(listOf(range, term.range))
            is KnownSet -> combineRanges(term.items.map { it..it } + listOf(range))
            is MultipleRanges -> combineRanges(term.ranges + listOf(range))
        }

        private fun create(low: Long, high: Long): NumberGroups = when {
            low > high -> Empty
            low == high -> KnownSet(low)
            else -> KnownRange(low, high)
        }
    }

    data class KnownSet(val items: SortedSet<Long>) : NumberGroups {
        constructor(item: Long) : this(sortedSetOf(item))

        override val count: Long get() = items.size.toLong()
        override fun contains(item: Long): Boolean = item in items
        override fun plus(term: Long): KnownSet = KnownSet(items.mapTo(sortedSetOf()) { it + term })
        override fun unaryMinus(): KnownSet = KnownSet(items.mapTo(sortedSetOf()) { -it })
        override fun atLeast(limit: Long): NumberGroups = create(items.filter { it >= limit })
        override fun atMost(limit: Long): NumberGroups = create(items.filter { it <= limit })

        override fun combineWith(term: NumberGroups): NumberGroups = when (term) {
            Empty -> this
            is KnownSet -> create(items + term.items)
            is KnownRange -> combineRanges(listOf(term.range) + items.map { it..it })
            is MultipleRanges -> term.combineWith(this)
        }
    }
}
