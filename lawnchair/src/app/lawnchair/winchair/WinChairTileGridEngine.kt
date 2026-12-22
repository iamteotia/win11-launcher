package app.lawnchair.winchair

import kotlin.math.max

/**
 * Deterministic greedy bin-packer for the Windows 10/11 Mobile vertical Start tile grid.
 * Places tiles left-to-right, top-to-bottom with zero overlaps.
 */
object WinChairTileGridEngine {

    data class PlacedTile(
        val tile: WinChairTile,
        val column: Int,
        val row: Int,
        val spanX: Int,
        val spanY: Int,
    )

    data class PackedGrid(
        val placements: List<PlacedTile>,
        val columns: Int,
        val totalRows: Int,
    )

    fun pack(tiles: List<WinChairTile>, columns: Int = 4): PackedGrid {
        val safeCols = max(2, columns)
        val sorted = tiles.sortedBy { it.order }
        // Occupied grid cells tracked as dynamic rows of BooleanArray(safeCols)
        val occupied = mutableListOf<BooleanArray>()

        fun ensureRows(needed: Int) {
            while (occupied.size < needed) {
                occupied.add(BooleanArray(safeCols))
            }
        }

        fun canPlace(col: Int, row: Int, spanX: Int, spanY: Int): Boolean {
            if (col < 0 || col + spanX > safeCols) return false
            ensureRows(row + spanY)
            for (r in row until row + spanY) {
                for (c in col until col + spanX) {
                    if (occupied[r][c]) return false
                }
            }
            return true
        }

        fun markOccupied(col: Int, row: Int, spanX: Int, spanY: Int) {
            ensureRows(row + spanY)
            for (r in row until row + spanY) {
                for (c in col until col + spanX) {
                    occupied[r][c] = true
                }
            }
        }

        val placements = ArrayList<PlacedTile>(sorted.size)
        var maxRow = 0

        for (tile in sorted) {
            val spanX = tile.size.spanX.coerceIn(1, safeCols)
            val spanY = tile.size.spanY.coerceAtLeast(1)

            var placed = false
            var row = 0
            while (!placed) {
                for (col in 0..(safeCols - spanX)) {
                    if (canPlace(col, row, spanX, spanY)) {
                        markOccupied(col, row, spanX, spanY)
                        placements.add(PlacedTile(tile, col, row, spanX, spanY))
                        if (row + spanY > maxRow) maxRow = row + spanY
                        placed = true
                        break
                    }
                }
                row++
            }
        }

        return PackedGrid(
            placements = placements,
            columns = safeCols,
            totalRows = maxRow,
        )
    }
}
