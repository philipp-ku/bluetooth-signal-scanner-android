package de.btsignal.meter.data.assignednumbers

import java.io.InputStream

/** Reads tables with one "HEX-KEY<TAB>name" entry per line. */
internal object TsvTable {

    /**
     * @param input the table content; not closed by this function.
     * @return the entries by key; malformed lines are skipped.
     */
    fun read(input: InputStream): Map<Int, String> = input.bufferedReader().useLines { lines ->
        lines.mapNotNull(::parseLine).toMap()
    }

    private fun parseLine(line: String): Pair<Int, String>? {
        val tab = line.indexOf('\t')
        if (tab <= 0) return null
        val key = line.substring(0, tab).toIntOrNull(radix = 16) ?: return null
        return key to line.substring(tab + 1)
    }
}
