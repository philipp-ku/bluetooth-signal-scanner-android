package de.btsignal.meter.domain.policy

/** Shortens official company names for display by removing legal form suffixes. */
object CompanyNames {

    private val legalSuffix = Regex(
        """[,.]?\s+(Inc\.?|LLC|L\.L\.C\.|Ltd\.?|Co\.?,?\s*Ltd\.?|Co\.|Company|Corporation|Corp\.?|Limited|""" +
            """GmbH(\s*&\s*Co\.?\s*KG)?|AG|KG|SE|SA|S\.A\.|SAS|S\.A\.S\.|B\.V\.|BV|N\.V\.|AB|A/S|AS|ASA|Oy|""" +
            """S\.p\.A\.|S\.r\.l\.|Pty\.?\s*Ltd\.?|PLC|Sp\.\s*z\s*o\.o\.)$""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Removes trailing legal form suffixes, repeatedly if several are chained.
     *
     * Examples: `"Samsung Electronics Co. Ltd."` → `"Samsung Electronics"`, `"Apple, Inc."` → `"Apple"`.
     *
     * @param officialName the company name as registered with the Bluetooth SIG.
     * @return the shortened name; the original name if nothing would remain.
     */
    fun shorten(officialName: String): String {
        var name = officialName.trim()
        while (true) {
            val shorter = legalSuffix.replace(name, "").trim().trimEnd(',')
            if (shorter == name || shorter.isEmpty()) return name
            name = shorter
        }
    }
}
