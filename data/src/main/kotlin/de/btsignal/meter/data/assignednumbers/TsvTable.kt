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

    /** @return the entry, or `null` if the line has no tab or no hexadecimal key before it. */
    private fun parseLine(line: String): Pair<Int, String>? {
        val key = line.substringBefore('\t', missingDelimiterValue = "").toIntOrNull(radix = HEX_RADIX) ?: return null
        return key to line.substringAfter('\t')
    }

    private const val HEX_RADIX = 16
}
