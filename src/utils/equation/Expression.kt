package utils.equation

import kotlin.math.absoluteValue

private typealias ValueHandler = (Constant) -> Unit

sealed interface Expression {
    class Variable(val name: String) : Expression {
        var isResolved = false
        private var value: Constant? = null
        private val listeners = mutableListOf<ValueHandler>()
        fun notify(handler: ValueHandler) {
            val v = value
            if (v == null)
                listeners.add(handler)
            else
                handler(v)
        }

        fun resolved(v: Constant) {
            this.isResolved = true
            this.value = v
            while (listeners.isNotEmpty())
                listeners.removeFirst()(v)
        }

        fun requireValue() = requireNotNull(value) { "Value for $name not known yet" }

        override fun toString(): String = if (isResolved) "var[$name = $value]" else "`$name`"
    }

    data class Add(val terms: List<Expression>) : Expression {
        constructor(term1: Expression, term2: Expression) : this(listOf(term1, term2))

        init {
            check(terms.size > 1) { "not enough terms in $terms" }
        }

        operator fun plus(term: Expression) = Add(terms + term)

        fun removeAll(termsToRemove: Iterable<Expression>): Expression {
            check(termsToRemove.all { it in terms }) { "$termsToRemove should all be in $terms" }
            val newTerms = terms - termsToRemove.toSet()
            return when (newTerms.size) {
                0 -> Constant.Zero
                1 -> newTerms.single()
                else -> Add(newTerms)
            }
        }

        override fun toString(): String = terms.joinToString(" + ", "(", ")")
    }

    data class Multiply(val factor1: Expression, val factor2: Expression) : Expression {
        override fun toString(): String = "($factor1 * $factor2)"
    }

    data class Divide(val dividend: Expression, val divisor: Expression) : Expression {
        override fun toString(): String = "($dividend / $divisor)"
    }

    data object Error : Expression
}

data class Constant(val numerator: Long, val denominator: Long) : Expression {
    constructor(value: Int) : this(value.toLong(), 1L)
    constructor(value: Long) : this(value, 1L)

    init {
        check(denominator != 0L) { "Cannot divide by zero" }
    }

    companion object {
        val Zero = Constant(0)
        val One = Constant(1)
        val MinusOne = Constant(-1)
    }

    operator fun plus(o: Constant): Constant =
        Constant(numerator * o.denominator + o.numerator * denominator, denominator * o.denominator).simplify()

    operator fun minus(o: Constant): Constant =
        Constant(numerator * o.denominator - o.numerator * denominator, denominator * o.denominator).simplify()

    operator fun times(o: Constant): Constant =
        Constant(numerator * o.numerator, denominator * o.denominator).simplify()

    operator fun div(o: Constant): Constant =
        Constant(numerator * o.denominator, denominator * o.numerator).simplify()

    private fun simplify(): Constant {
        val gcd = greatestCommonDivisor(numerator.absoluteValue, denominator.absoluteValue)
        return if (denominator < 0)
            Constant(-numerator / gcd, -denominator / gcd)
        else if (gcd == 1L)
            this
        else
            Constant(numerator / gcd, denominator / gcd)
    }

    fun toInt(): Int {
        check(denominator == 1L) { "no int value for $numerator / $denominator" }
        return numerator.toInt()
    }

    fun asLong(): Long? = if (denominator == 1L) numerator else null

    fun toLong(): Long {
        check(denominator == 1L) { "no long value for $numerator / $denominator" }
        return numerator
    }

    fun toDouble(): Double = numerator.toDouble() / denominator.toDouble()

    override fun toString(): String = if (denominator == 1L) numerator.toString() else
        "$numerator / $denominator"
}

private tailrec fun greatestCommonDivisor(a: Long, b: Long): Long {
    check(b > 0L) { "No GCD for $a, $b" }
    val mod = a % b
    return if (mod == 0L) b else greatestCommonDivisor(b, mod)
}

private fun value(value: Int) = Constant(value.toLong())
private fun value(value: Long) = Constant(value)

operator fun Int.plus(term: Expression): Expression = value(this) + term
operator fun Int.minus(term: Expression): Expression = value(this) - term
operator fun Int.times(factor: Expression): Expression = value(this) * factor
operator fun Int.div(divisor: Expression): Expression = value(this) / divisor

operator fun Long.plus(term: Expression): Expression = value(this) + term
operator fun Long.minus(term: Expression): Expression = value(this) - term
operator fun Long.times(factor: Expression): Expression = value(this) * factor
operator fun Long.div(divisor: Expression): Expression = value(this) / divisor

operator fun Expression.plus(term: Int) = this + value(term)
operator fun Expression.minus(term: Int) = this + value(-term)
operator fun Expression.times(factor: Int) = this * value(factor)
operator fun Expression.div(factor: Int) = this / value(factor)

operator fun Expression.plus(term: Long) = this + value(term)
operator fun Expression.minus(term: Long) = this + value(-term)
operator fun Expression.times(factor: Long) = this * value(factor)
operator fun Expression.div(factor: Long) = this / value(factor)

operator fun Expression.plus(term: Expression): Expression =
    if (this is Constant && term is Constant)
        this + term
    else if (this is Expression.Add)
        this + term
    else
        Expression.Add(this, term)

operator fun Expression.minus(term: Expression): Expression =
    if (this is Constant && term is Constant)
        this - term
    else
        Expression.Add(this, -term)

operator fun Expression.times(factor: Expression): Expression =
    if (this is Constant && factor is Constant)
        this * factor
    else
        Expression.Multiply(this, factor)

operator fun Expression.div(divisor: Expression): Expression =
    if (this is Constant && divisor is Constant)
        this / divisor
    else
        Expression.Divide(this, divisor)

operator fun Expression.unaryMinus() = Constant.MinusOne * this
