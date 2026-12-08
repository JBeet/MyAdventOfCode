package utils.equation

interface Solution {
    val isPossible: Boolean

    fun getLong(name: String): Long
    fun getConstant(name: String): Constant
    fun isKnown(name: String): Boolean
    operator fun get(name: String): Constant = getConstant(name)
    fun extract(name: String): Expression.Variable
    fun equations(name: String): Collection<Expression>
}

interface EquationBuilder {
    fun variable(name: String): Expression
    infix fun Expression.eq(c: Int)
    infix fun Expression.eq(c: Long)
    infix fun Expression.eq(o: Expression)
}

fun solve(builder: EquationBuilder.() -> Unit): Solution =
    SimpleEquations().apply(builder)

fun Expression.variables(): Set<Expression.Variable> = when (this) {
    Expression.Error -> emptySet()
    is Constant -> emptySet()
    is Expression.Variable -> setOf(this)
    is Expression.Add -> terms.flatMapTo(mutableSetOf()) { it.variables() }
    is Expression.Multiply -> factor1.variables() + factor2.variables()
    is Expression.Divide -> dividend.variables() + divisor.variables()
}

private sealed interface ResolveResult {
    data class VariableExtracted(val expression: Expression) : ResolveResult
    data class Resolved(val variable: Expression.Variable, val value: Constant) : ResolveResult
    data object Impossible : ResolveResult
    data object Identity : ResolveResult
}

private class SimpleEquations : EquationBuilder, Solution {
    data class Equation(val left: Expression, val right: Expression) {
        val variables by lazy { left.variables() + right.variables() }

        init {
            check(isIdentity() || !isConstant())
        }

        fun isIdentity(): Boolean = left == right
        fun isConstant(): Boolean = variables.isEmpty()
        override fun toString(): String = "Equation($left eq $right" + (if (isIdentity()) ",identity)" else ")")
    }

    val knownVariables = mutableMapOf<String, Expression.Variable>()
    val equations = mutableListOf<Equation>()

    override fun toString(): String = "SimpleEquations(equations=$equations)"

    override val isPossible: Boolean
        get() {
            solve()
            return knownVariables.values.filter { !it.isResolved }.none { variable ->
                val resolved = equations
                    .filter { variable in it.variables }
                    .map { it.resolveFor(variable) }
                resolved.any { it == ResolveResult.Impossible || it is ResolveResult.Resolved }
            }
        }

    override fun isKnown(name: String): Boolean {
        solve()
        val variable = knownVariable(name)
        return variable.isResolved
    }

    override fun getConstant(name: String): Constant {
        val variable = extract(name)
        if (variable.isResolved)
            return requireNotNull(variable.requireValue())
        error("$name was not resolved yet using $equations")
    }

    private fun knownVariable(name: String): Expression.Variable = knownVariables.getValue(name)

    override fun getLong(name: String): Long = getConstant(name).toLong()

    override fun extract(name: String): Expression.Variable {
        val variable = knownVariable(name)
        solve { variable.isResolved }
        return variable
    }

    override fun equations(name: String): Collection<Expression> {
        val variable = knownVariable(name)
        return equations.filter { variable in it.variables }.mapNotNull {
            when (val resolved = it.resolveFor(variable)) {
                is ResolveResult.VariableExtracted -> resolved.expression
                ResolveResult.Identity -> null
                ResolveResult.Impossible -> Expression.Error
                is ResolveResult.Resolved -> resolved.value
            }
        }
    }

    private fun solve(terminate: () -> Boolean = { false }) {
        val solved = solveGroup(equations.distinct())
        updateEquations()
        if (terminate()) return
        if (solved) solve(terminate)
    }

    private fun solveGroup(equations: List<SimpleEquations.Equation>): Boolean {
        if (equations.isEmpty()) return false
        val vars = equations.map { it.variables }.filter { it.isNotEmpty() }.minByOrNull { it.size } ?: return false
        val target = vars.first()
        return solveGroupFor(equations, target)
    }

    private fun solveGroupFor(equations: List<SimpleEquations.Equation>, target: Expression.Variable): Boolean {
        val [withTarget, withoutTarget] = equations.partition { target in it.variables }
        val shortcut = withTarget.firstOrNull { it.variables.size == 1 }
        if (shortcut != null) {
            val resolved = shortcut.resolveFor(target)
            if (resolved is ResolveResult.Impossible) return false
            if (resolved is ResolveResult.Resolved) {
                target.resolved(resolved.value)
                return true
            }
        }
        val resolved = withTarget.map { equation -> equation.resolveFor(target) }
        if (resolved.any { it is ResolveResult.Impossible }) return false
        if (resolved.isEmpty()) return false
        val targetExtracted = resolved.filterIsInstance<ResolveResult.VariableExtracted>().map { it.expression }
        val newExpressions = targetExtracted.zipWithNext { a, b -> (a - b).simplify() }.filter { it != Constant.Zero }
        if (newExpressions.any { it is Constant })
            return false
        val values = resolved.filterIsInstance<ResolveResult.Resolved>().map { it.value }.distinct()
        if (values.size == 1) {
            target.resolved(values.single())
            return true
        } else if (values.isNotEmpty())
            return false
        return solveGroup(newExpressions.map { Equation(it, Constant.Zero) } + withoutTarget)
    }

    private fun Equation.resolveFor(target: Expression.Variable): ResolveResult =
        VariableResolver(target).resolve(this)

    private fun Expression.simplify(): Expression =
        ExpressionSimplifier.simplify(this)

    inner class VariableResolver(private val target: Expression.Variable) {
        fun resolve(eq: Equation) = solveForTarget(eq.left.simplify(), eq.right.simplify())

        fun solveForTarget(left: Expression, right: Expression): ResolveResult {
            if (target in right.variables())
                return if (target in left.variables())
                    solveForTarget((left - right).simplify(), Constant.Zero as Expression)
                else
                    solveForTarget(right, left)
            if (left == Constant.Zero && right == Constant.Zero)
                return ResolveResult.Identity
            if (target !in left.variables()) {
                if (left.variables().isEmpty() && right.variables().isEmpty())
                    return ResolveResult.Impossible
                return ResolveResult.Identity
            }
            return when {
                right is Constant && left.variables() == setOf(target) -> solveForTarget(left, right)
                left == target -> ResolveResult.VariableExtracted(right)
                left is Expression.Multiply && target in left.factor2.variables() ->
                    solveForTarget(left.factor2, (right / left.factor1).simplify())

                left is Expression.Multiply && target in left.factor1.variables() ->
                    solveForTarget(left.factor1, (right / left.factor2).simplify())

                left is Expression.Add && left.terms.any { target !in it.variables() } -> {
                    val [withTarget, withoutTarget] = left.terms.partition { target in it.variables() }
                    solveForTarget(
                        sum(withTarget),
                        (right - sum(withoutTarget)).simplify()
                    )
                }

                left is Expression.Divide ->
                    if (left.dividend is Constant)
                        solveForTarget(left.divisor, left.dividend / right)
                    else if (left.divisor is Constant)
                        solveForTarget(left.dividend, right * left.divisor)
                    else
                        TODO("solveForTarget $left = [C] $right / target: $target")

                else -> TODO("solveForTarget [$target] $left = $right")
            }
        }

        private fun sum(terms: List<Expression>): Expression =
            if (terms.size == 1) terms.single() else Expression.Add(terms).simplify()

        private fun solveForTarget(left: Expression, right: Constant): ResolveResult = when {
            left is Constant -> error("No variable found! ($left eq $right)")
            left is Expression.Variable -> ResolveResult.Resolved(left, right)
            left.isMultipleOfTarget() -> solveForTarget(target, (right / left.divideByTarget()).simplify())
            left is Expression.Add -> solveForTarget(left, right)
            left is Expression.Divide ->
                if (left.dividend is Constant)
                    solveForTarget(left.divisor, left.dividend / right)
                else if (left.divisor is Constant)
                    solveForTarget(left.dividend, right * left.divisor)
                else
                    TODO("simplify $left = [C] $right / target: $target [ / ${left.dividend.javaClass.simpleName}")

            else -> TODO("simplify $left = [C] $right / target: $target [${left.javaClass.simpleName}")
        }

        private fun solveForTarget(left: Expression.Add, right: Constant): ResolveResult {
            val constants = left.terms.filterIsInstance<Constant>()
            if (constants.isNotEmpty()) {
                val sum = constants.reduce { acc, c -> acc + c }
                return solveForTarget(left.removeAll(constants), right - sum)
            }
            TODO("simplify [+] $left = [C] $right  / target: $target")
        }

        private fun Expression.isMultipleOfTarget(): Boolean = when (this) {
            Expression.Error -> false
            is Expression.Variable -> this == target
            is Constant -> false
            is Expression.Add -> terms.all { it.isMultipleOfTarget() }
            is Expression.Multiply -> factor1.isMultipleOfTarget() || factor2.isMultipleOfTarget()
            is Expression.Divide -> dividend.isMultipleOfTarget() && target !in divisor.variables()
        }

        private fun Expression.divideByTarget(): Expression = when (this) {
            Expression.Error -> this
            is Expression.Variable -> Constant.One
            is Constant -> error("Cannot simplify $this by dividing by $target")
            is Expression.Add -> Expression.Add(terms.map { it.divideByTarget() })
            is Expression.Multiply -> when {
                factor1.isMultipleOfTarget() -> factor1.divideByTarget() * factor2
                factor2.isMultipleOfTarget() -> factor1 * factor2.divideByTarget()
                else -> error("Cannot simplify $this by dividing by $target")
            }

            is Expression.Divide -> {
                check(target !in divisor.variables()) { "Cannot simplify $this by dividing by $target" }
                dividend.divideByTarget() / divisor
            }
        }
    }

    override fun variable(name: String): Expression =
        knownVariables.getOrPut(name) { Expression.Variable(name) }

    private fun updateEquations() {
        equations.replaceAll { updateEquation(it) }
        equations.removeIf { it.isIdentity() }
    }

    private fun updateEquation(e: Equation): Equation {
        if (!isAnyResolved(e))
            return e
        val leftResolved = e.left.resolveValues().simplify()
        val rightResolved = e.right.resolveValues().simplify()
        return Equation(leftResolved, rightResolved)
    }

    private fun isAnyResolved(e: Equation): Boolean = isAnyResolved(e.left) || isAnyResolved(e.right)

    private fun isAnyResolved(e: Expression): Boolean = when (e) {
        is Constant -> false
        is Expression.Add -> e.terms.any { isAnyResolved(it) }
        is Expression.Divide -> isAnyResolved(e.dividend) || isAnyResolved(e.divisor)
        is Expression.Multiply -> isAnyResolved(e.factor1) || isAnyResolved(e.factor2)
        is Expression.Variable -> e.isResolved
        Expression.Error -> false
    }

    private fun Expression.resolveValues(): Expression = when (this) {
        Expression.Error -> this
        is Expression.Variable -> if (isResolved) requireValue() else this
        is Constant -> this
        is Expression.Add -> Expression.Add(terms.map { it.resolveValues() })
        is Expression.Multiply -> factor1.resolveValues() * factor2.resolveValues()
        is Expression.Divide -> dividend.resolveValues() / divisor.resolveValues()
    }

    private fun value(value: Int) = Constant(value)
    private fun value(value: Long) = Constant(value)


    override fun Expression.eq(c: Int) {
        this eq value(c)
    }

    override fun Expression.eq(c: Long) {
        this eq value(c)
    }

    override fun Expression.eq(o: Expression) {
        equations.add(Equation(this, o))
    }
}
