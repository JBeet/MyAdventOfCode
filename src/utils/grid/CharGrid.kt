package utils.grid

import utils.transpose

interface CharLine : BoundedGridLine<Char> {
    val line: String
    fun findAll(value: Char): Set<Int> = findAll { cell -> cell == value }.keys
}

class CharGrid(private val text: String, private val empty: Char = '.') : AbstractGrid<Char>(text.calculateBounds()) {
    constructor(text: List<String>) : this(text.joinToString("\n"))

    private val linePos = text.indexOf('\n')
    private val lineWidth = linePos + 1
    val height = (text.length + 1) / lineWidth
    val width = linePos
    val size = bounds
    override fun cell(p: Position): Char = cell(p.row, p.column)
    override fun cell(r: Int, c: Int): Char =
        if (r in bounds.rowRange && c in bounds.columnRange) text[indexFromPosition(r, c)] else empty

    override val rows: Sequence<CharLine> get() = (0..<height).asSequence().map { row(it) }
    override val columns: Sequence<CharLine> get() = (0..<width).asSequence().map { column(it) }
    override fun row(r: Int): CharLine = if (r in bounds.rowRange) CharRow(r) else EmptyCharLine(r, width)
    inner class CharRow(override val index: Int) : CharLine {
        private val rowStart = index * lineWidth
        override val isEmpty: Boolean get() = bounds.columnRange.all { cell(it) == empty }
        override fun cell(idx: Int): Char = if (idx in bounds.columnRange) text[rowStart + idx] else empty
        override val cells: Sequence<Char> get() = line.asSequence()
        override val line: String get() = text.substring(rowStart, rowStart + width)
        override fun findAll(predicate: (Char) -> Boolean): Map<Int, Char> = buildMap {
            bounds.columnRange.forEach { c ->
                val cell = cell(c)
                if (predicate(cell)) set(c, cell)
            }
        }
    }

    inner class EmptyCharLine(index: Int, private val length: Int) : EmptyBoundedLine<Char>(index, empty, length),
        CharLine {
        override val line: String get() = String(CharArray(length) { empty })
    }

    override fun column(c: Int): CharLine = if (c in bounds.rowRange) CharCol(c) else EmptyCharLine(c, height)
    inner class CharCol(override val index: Int) : CharLine {
        override val isEmpty: Boolean get() = bounds.rowRange.all { cell(it) == empty }
        override fun cell(idx: Int): Char = if (idx in bounds.rowRange) text[indexFromPosition(idx, index)] else empty
        override val cells: Sequence<Char> get() = bounds.rowRange.asSequence().map { cell(it) }
        override val line: String get() = cells.joinToString("")
        override fun findAll(predicate: (Char) -> Boolean): Map<Int, Char> = buildMap {
            bounds.rowRange.forEach { r ->
                val cell = cell(r)
                if (predicate(cell)) set(r, cell)
            }
        }
    }

    private fun indexFromPosition(r: Int, c: Int) = r * lineWidth + c

    override fun forEachNonEmpty(action: (Position) -> Unit) {
        text.forEachIndexed { index, c ->
            if (indexInGrid(index) && c != empty)
                action(positionFromIndex(index))
        }
    }

    val nonEmptyCells
        get() = sequence {
            text.forEachIndexed { index, c ->
                if (indexInGrid(index) && c != empty)
                    yield(positionFromIndex(index) to c)
            }
        }

    private fun positionFromIndex(index: Int): Position {
        val r = index / lineWidth
        val c = index % lineWidth
        return Position(r, c)
    }

    override fun countNonEmpty(predicate: (Position) -> Boolean): Int =
        text.indices.count { idx ->
            if (indexInGrid(idx)) {
                val ch = text[idx]
                ch != empty && predicate(positionFromIndex(idx))
            } else false
        }

    private fun indexInGrid(idx: Int) = idx % lineWidth < width

    override fun transpose(): CharGrid = CharGrid(text.lines().transpose())

    fun find(value: Char): Position {
        val index = text.indexOf(value)
        require(index >= 0) { "character $value not found in $this" }
        return positionFromIndex(index)
    }

    fun findAll(value: Char): Set<Position> = buildSet {
        var index = text.indexOf(value)
        while (index >= 0) {
            add(positionFromIndex(index))
            index = text.indexOf(value, index + 1)
        }
    }

    override fun findAll(predicate: (Char) -> Boolean): Map<Position, Char> = buildMap {
        text.forEachIndexed { index, c ->
            if (indexInGrid(index) && predicate(c))
                put(positionFromIndex(index), c)
        }
    }

    fun with(position: Position, value: Char): CharGrid {
        val newText = StringBuilder(text)
        newText[indexFromPosition(position.row, position.column)] = value
        return CharGrid(newText.toString(), empty)
    }

    fun clearCells(positions: List<Position>): CharGrid {
        val newText = StringBuilder(text)
        positions.forEach { (val row, val column) -> newText[indexFromPosition(row, column)] = empty }
        return CharGrid(newText.toString(), empty)
    }

    override fun rotate90(): CharGrid {
        return CharGrid(columns.joinToString("\n") { it.line })
    }

    override fun toString() = buildString {
        bounds.rowRange.forEach { rowIndex ->
            bounds.columnRange.forEach { colIndex ->
                val pos = Position(rowIndex, colIndex)
                append(cellAsString(pos, cell(pos)))
            }
            append('\n')
        }
    }
}


fun String.calculateBounds(): ZeroBasedBounds {
    val linePos = indexOf('\n')
    val height = (length + 1) / (linePos + 1)
    return ZeroBasedBounds(height, linePos)
}
