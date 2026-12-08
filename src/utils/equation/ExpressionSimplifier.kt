package utils.equation

object ExpressionSimplifier {
    fun simplify(expression: Expression): Expression = when (expression) {
        is Expression.Add -> expression.simplifyAdd()
        is Expression.Multiply -> expression.simplifyMultiply()
        is Expression.Divide -> expression.simplifyDivide()
        else -> expression
    }

    private fun Expression.Add.simplifyAdd(): Expression {
        val constants = terms.filterIsInstance<Constant>()
        if (constants.size >= 2)
            return simplify(this.removeAll(constants) + constants.sum())
        if (constants.size == 1 && constants.single() == Constant.Zero)
            return simplify(removeAll(constants))
        val flattenedTerms = terms.flatMap { if (it is Expression.Add) it.terms else listOf(it) }
        if (flattenedTerms.size != terms.size)
            return simplify(sum(flattenedTerms))
        val simplifiedTerms = terms.associateWith { simplify(it) }
        if (simplifiedTerms.any { it.key != it.value })
            return simplify(sum(simplifiedTerms.values.toList()))
        val nonConstantParts = terms.groupBy { term -> term.nonConstantPartOfTerm() }
        if (nonConstantParts.any { it.value.size > 1 })
            return simplify(sum(nonConstantParts.map { [nc, parts] ->
                parts.map { it.constantPartOfTerm() }.sum() * nc
            }))
        return this
    }

    private fun List<Constant>.sum(): Constant =
        fold(Constant.Zero) { acc, c -> acc + c }

    private fun sum(terms: List<Expression>): Expression = when {
        terms.isEmpty() -> Constant.Zero
        terms.size == 1 -> terms.single()
        else -> Expression.Add(terms)
    }

    private fun Expression.constantPartOfTerm(): Constant = when (this) {
        Expression.Error -> Constant.Zero
        is Constant -> this
        is Expression.Add -> error("Terms should be flattened")
        is Expression.Divide -> dividend.constantPartOfTerm() / divisor.constantPartOfTerm()
        is Expression.Multiply -> factor1.constantPartOfTerm() * factor2.constantPartOfTerm()
        is Expression.Variable -> Constant.One
    }

    private fun Expression.nonConstantPartOfTerm(): Expression = when (this) {
        Expression.Error -> Constant.One
        is Constant -> Constant.One
        is Expression.Add -> error("Terms should be flattened")
        is Expression.Divide -> simplify(dividend.nonConstantPartOfTerm() / divisor.nonConstantPartOfTerm())
        is Expression.Multiply -> simplify(factor1.nonConstantPartOfTerm() * factor2.nonConstantPartOfTerm())
        is Expression.Variable -> this
    }

    private fun Expression.Multiply.simplifyMultiply(): Expression = when {
        factor1 == Constant.Zero || factor2 == Constant.Zero -> Constant.Zero
        factor1 == Constant.One -> factor2
        factor2 == Constant.One -> factor1
        factor2 is Constant -> simplify(factor2 * factor1)
        factor2 is Expression.Add -> Expression.Add(factor2.terms.map { it * factor1 }).simplifyAdd()
        factor1 is Constant && factor2 is Expression.Multiply -> simplify((factor1 * factor2.factor1) * factor2.factor2)
        else -> this
    }

    private fun Expression.Divide.simplifyDivide(): Expression {
        val sDividend = simplify(dividend)
        val sDivisor = simplify(divisor)
        if (sDivisor == Constant.Zero) return Expression.Error
        return when {
            sDividend != dividend || sDivisor != divisor -> sDividend / sDivisor
            divisor is Constant -> (Constant.One / divisor) * dividend
            else -> this
        }
    }
}
