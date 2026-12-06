package de.btsignal.meter.data.assignednumbers

import java.io.InputStream

/** Liest Tabellen im Format "HEX-SCHLÜSSEL<TAB>Name" je Zeile. */
internal object TsvTable {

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
