package utils.grid

interface Grid<out C : Any> {
    operator fun get(p: Position) = cell(p)
    operator fun get(r: Int, c: Int) = cell(r, c)
    fun cell(p: Position): C
    fun cell(r: Int, c: Int): C
    fun row(r: Int): GridLine<C>
    fun column(c: Int): GridLine<C>
    fun forEachNonEmpty(action: (Position) -> Unit)
    fun countNonEmpty(predicate: (Position) -> Boolean): Int
    fun countAll(value: Any): Int = findAll(value).size
    fun findAll(value: Any): Set<Position> = findAll { cell -> cell == value }.keys
    fun findAll(predicate: (C) -> Boolean): Map<Position, C>
    fun find(value: Any): Position = findAll(value).single()
    fun transpose(): Grid<C>
    fun rotate90(): Grid<C>
    operator fun contains(pos: Position): Boolean
}

interface BoundedGrid<out C : Any> : Grid<C> {
    val bounds: Bounds
    val rows: Sequence<BoundedGridLine<C>>
    override fun row(r: Int): BoundedGridLine<C>
    val columns: Sequence<BoundedGridLine<C>>
    override fun column(c: Int): BoundedGridLine<C>
    val cellCount: Int get() = bounds.cellCount
}

interface GridCell {
    val directions: Set<Delta> get() = emptySet()
}

interface GridLine<out C : Any> {
    val index: Int
    val isEmpty: Boolean
    fun cell(idx: Int): C
    operator fun get(idx: Int): C = cell(idx)
    fun toList(size: Int) = (0..<size).map { cell(it) }
    fun findAll(predicate: (C) -> Boolean): Map<Int, C>
}

interface BoundedGridLine<out C : Any> : GridLine<C> {
    val cells: Sequence<C>
}

open class EmptyLine<out C : Any>(override val index: Int, protected val empty: C) : GridLine<C> {
    override val isEmpty: Boolean get() = true
    override fun cell(idx: Int): C = empty

    override fun findAll(predicate: (C) -> Boolean): Map<Int, C> = emptyMap()
}

open class EmptyBoundedLine<out C : Any>(index: Int, empty: C, private val size: Int) : EmptyLine<C>(index, empty),
    BoundedGridLine<C> {
    override val cells get() = generateSequence { empty }.take(size)
}
