package com.altomedia.altoprint.print.escpr

/** Supplies one ARGB row at a time so a full-page IntArray is never needed. */
interface RowSource {
    val width: Int
    val height: Int
    fun readRow(y: Int, out: IntArray)
}
