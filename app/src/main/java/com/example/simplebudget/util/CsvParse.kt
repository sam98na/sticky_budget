package com.example.simplebudget.util

/**
 * Parses a single CSV record line per RFC 4180-style quoting:
 * commas separate fields; fields may be wrapped in `"`; `""` inside quotes is one `"`.
 */
internal fun parseCsvLine(line: String): List<String> {
    val out = mutableListOf<String>()
    val cur = StringBuilder()
    var i = 0
    var inQuotes = false
    while (i < line.length) {
        val c = line[i]
        when {
            inQuotes -> when {
                c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i += 2
                }
                c == '"' -> {
                    inQuotes = false
                    i++
                }
                else -> {
                    cur.append(c)
                    i++
                }
            }
            c == '"' -> {
                inQuotes = true
                i++
            }
            c == ',' -> {
                out.add(cur.toString())
                cur.clear()
                i++
            }
            else -> {
                cur.append(c)
                i++
            }
        }
    }
    out.add(cur.toString())
    return out
}
