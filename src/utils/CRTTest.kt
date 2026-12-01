package utils

fun main() {
    println(PrimeFactors(2 * 3 * 3 * 131))
    println(PrimeFactors(2 * 2 * 3 * 5))
    println(PrimeFactors(2 pow 8))
    println(GCDWithCoefficients.from(55, 80))
    println(crt {
        3 mod 5
        1 mod 4
        2 mod 3
    })
    println(crt {
        2 mod 3
        3 mod 5
        2 mod 7
    })
    println(crt {
        1 mod 4
        2 mod 6
    })
    println(crt {
        5 mod 8
        1 mod 4
    })
    println(crt {
        1 mod 4
        5 mod 8
    })
    println(crt {
        3 mod 10
        5 mod 12
    })
    println(crt {
        5 mod 12
        3 mod 10
    })
}

fun crt(block: CRTBuilder.() -> Unit): Congruence? =
    CRTBuilder().apply { block() }.solve()

class CRTBuilder {
    private var impossible = false
    private val lines = mutableListOf<Congruence>()

    infix fun Int.mod(m: Int) = this.toLong() mod m.toLong()
    infix fun Long.mod(m: Long) {
        PrimeFactors(m).forEach { (p, c) ->
            addLine(Congruence(this, p pow c))
        }
    }

    private fun addLine(line: Congruence) {
        val knownLarger = lines.find { it.m % line.m == 0L }
        if (knownLarger != null) {
            if (knownLarger.a % line.m == line.a) return
            impossible = true
        }
        val knownSmaller = lines.find { line.m % it.m == 0L }
        if (knownSmaller != null) {
            if (knownSmaller.a != line.a % knownSmaller.m) impossible = true
            lines.remove(knownSmaller)
        }
        lines.add(line)
    }

    fun solve(): Congruence? =
        if (impossible) null else lines.reduce { a, b -> a + b }

    override fun toString(): String =
        if (impossible) "CRTBuilder(impossible:$lines)" else "CRTBuilder($lines)"
}

infix fun Int.pow(c: Int): Long = toLong() pow c
infix fun Long.pow(c: Int): Long =
    when {
        c == 0 -> 1
        c % 2 == 0 -> pow(c / 2) * pow(c / 2)
        else -> this * pow(c - 1)
    }

@ConsistentCopyVisibility
data class PrimeFactors private constructor(private val factors: Map<Long, Int>) {
    fun forEach(block: (Pair<Long, Int>) -> Unit) {
        factors.forEach { (p, c) -> block(p to c) }
    }

    companion object {
        operator fun invoke(n: Long): PrimeFactors {
            val factors = mutableMapOf<Long, Int>()
            var c = 2L
            var target = n
            while (c * c <= target) {
                if (target % c == 0L) {
                    target /= c
                    factors[c] = 1 + (factors[c] ?: 0)
                } else {
                    c++
                }
            }
            if (target != 1L)
                factors[target] = 1 + (factors[target] ?: 0)
            check(factors.entries.fold(1L) { acc, (p, c) -> acc * p.pow(c) } == n) {
                "Multiple does not hold for $factors and $n"
            }
            return PrimeFactors(factors)
        }
    }
}

@ConsistentCopyVisibility
data class Congruence private constructor(val a: Long, val m: Long) {
    init {
        require(m != 0L) { "Modulo $m must be non-zero" }
        require(a >= 0L) { "Constant $a must be non-negative" }
        require(a < m) { "Constant $a must be less than modulo $m" }
    }

    operator fun plus(term: Congruence): Congruence {
        val coefficients = GCDWithCoefficients.from(this.m, term.m)
        check(coefficients.gcd == 1L) { "GCD of $this and $term is not 1: $coefficients" }
        return invoke(this.a * coefficients.y * term.m + term.a * coefficients.x * this.m, this.m * term.m)
    }

    companion object {
        operator fun invoke(a: Long, m: Long): Congruence =
            if (a < 0)
                Congruence(m + a % m, m)
            else
                Congruence(a % m, m)
    }
}

/**
 * https://cp-algorithms.com/algebra/extended-euclid-algorithm.html
 */
data class GCDWithCoefficients(val gcd: Long, val x: Long, val y: Long) {
    companion object {
        fun from(a: Long, b: Long): GCDWithCoefficients =
            if (b == 0L)
                GCDWithCoefficients(a, 1, 0)
            else
                from(b, a % b).updateCoefficients(a / b)
    }

    private fun updateCoefficients(factor: Long): GCDWithCoefficients =
        GCDWithCoefficients(gcd, y, x - factor * y)
}
