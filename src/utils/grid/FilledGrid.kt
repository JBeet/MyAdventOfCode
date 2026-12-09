package utils.grid

import utils.AnsiColor
import utils.transpose

fun <E> List<List<E>>.with(position: Position, value: E): List<List<E>> {
    val result = mutableListOf<List<E>>()
    result.addAll(subList(0, position.row))
    result.add(get(position.row).with(position.column, value))
    result.addAll(subList(position.row + 1, size))
    return result
}

fun <E> List<E>.with(position: Int, value: E): List<E> {
    val result = mutableListOf<E>()
    result.addAll(subList(0, position))
    result.add(value)
    result.addAll(subList(position + 1, size))
    return result
}

fun <C> toFilled(src: Map<Position, C>, empty: C, width: Int, height: Int): List<List<C>> =
    List(height) { r -> List(width) { c -> src[Position(r, c)] ?: empty } }

open class FilledGrid<C : Any>(
    protected val cells: List<List<C>>,
    protected val empty: C,
    final override val bounds: ZeroBasedBounds = ZeroBasedBounds(cells.size, cells[0].size),
) : AbstractGrid<C>(bounds) {
    constructor(cells: Map<Position, C>, empty: C, width: Int, height: Int) :
            this(toFilled(cells, empty, width, height), empty)

    val height = bounds.height
    val width = bounds.width

    init {
        check(cells.all { it.size == width }) { "expected length $width" }
    }

    override val rows: Sequence<BoundedGridLine<C>> get() = bounds.rowRange.asSequence().map { row(it) }
    override val columns: Sequence<BoundedGridLine<C>> get() = bounds.columnRange.asSequence().map { column(it) }
    val nonEmptyCells
        get() = cells.asSequence().flatMapIndexed { rowIndex, row ->
            row.asSequence().mapIndexedNotNull { colIndex, c ->
                if (c == empty) null else (Position(rowIndex, colIndex) to c)
            }
        }

    override fun row(r: Int): BoundedGridLine<C> =
        if (bounds.hasRow(r)) GridList(r, cells[r], empty) else EmptyBoundedLine(r, empty, width)

    override fun column(c: Int): BoundedGridLine<C> =
        if (bounds.hasColumn(c)) ColumnGridLine(c) else EmptyBoundedLine(c, empty, height)

    override fun cell(p: Position) = cell(p.row, p.column)
    override fun cell(r: Int, c: Int) = if (r in bounds.rowRange && c in bounds.columnRange) cells[r][c] else empty

    private inner class ColumnGridLine(private val columnIndex: Int) : BoundedGridLine<C> {
        private val size: Int = height
        private val rowRange = 0..<size
        override val index: Int = columnIndex
        override val isEmpty: Boolean by lazy { rowRange.all { cell(it) == empty } }
        override fun cell(idx: Int): C = if (idx in rowRange) get(idx, columnIndex) else empty
        override val cells: Sequence<C> get() = rowRange.asSequence().map { get(it, columnIndex) }
        override fun findAll(predicate: (C) -> Boolean): Map<Int, C> = rowRange.mapNotNull { row ->
            val cell = get(row, columnIndex)
            if (predicate(cell)) (row to cell) else null
        }.toMap()
    }

    override fun countAll(value: Any): Int =
        cells.sumOf { row -> row.count { cell -> cell == value } }

    override fun findAll(predicate: (C) -> Boolean): Map<Position, C> = buildMap {
        cells.forEachIndexed { rowIndex, rowData ->
            rowData.forEachIndexed { colIndex, cell ->
                if (predicate(cell)) put(Position(rowIndex, colIndex), cell)
            }
        }
    }

    override fun forEachNonEmpty(action: (Position) -> Unit) =
        forEachWithEmpty { if (cell(it) != empty) action(it) }

    override fun countNonEmpty(predicate: (Position) -> Boolean) =
        countWithEmpty { cell(it) != empty && predicate(it) }

    override fun transpose() = FilledGrid(cells.transpose(), empty)
    override fun rotate90() = FilledGrid(rotateCells90(), empty, bounds.swap())
    fun rotateCells90() = columns.mapTo(mutableListOf()) { it.toList(height).reversed() }

    open fun bgColor(pos: Position): AnsiColor = AnsiColor.DEFAULT
    open fun fgColor(pos: Position): AnsiColor = AnsiColor.DEFAULT
    override fun toString() = buildString {
        bounds.rowRange.forEach { rowIndex ->
            bounds.columnRange.forEach { colIndex ->
                val pos = Position(rowIndex, colIndex)
                val fgColor = fgColor(pos)
                val bgColor = bgColor(pos)
                if (fgColor != AnsiColor.DEFAULT) append(fgColor.fgCode())
                if (bgColor != AnsiColor.DEFAULT) append(bgColor.bgCode())
                append(cellAsString(pos, cell(pos)))
                if (fgColor != AnsiColor.DEFAULT) append(AnsiColor.DEFAULT.fgCode())
                if (bgColor != AnsiColor.DEFAULT) append(AnsiColor.DEFAULT.bgCode())
            }
            append('\n')
        }
    }
}

private data class GridList<C : Any>(
    override val index: Int,
    private val cellList: List<C>,
    private val empty: C,
) : BoundedGridLine<C> {
    private val size: Int = cellList.size
    override val cells: Sequence<C> get() = cellList.asSequence()
    private val columnRange = 0..<size
    override val isEmpty: Boolean get() = cells.all { it == empty }
    override fun cell(idx: Int): C = if (idx in columnRange) cellList[idx] else empty
    override fun findAll(predicate: (C) -> Boolean): Map<Int, C> =
        cells.mapIndexedNotNull { idx, cell -> if (predicate(cell)) (idx to cell) else null }.toMap()

    override fun toString(): String = cells.joinToString("")
}
