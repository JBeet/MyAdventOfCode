package utils.grid

class MutableFilledGrid<C : Any>(private val localCells: List<MutableList<C>>, empty: C) :
    FilledGrid<C>(localCells, empty) {
    operator fun set(pos: Position, value: C) {
        val row = localCells[pos.row]
        row[pos.column] = value
    }
}
