package com.example.numberconverter

import java.math.BigInteger

enum class InputType(val label: String, val hint: String) {
    BINARY("Binary", "e.g. 1101 0110"),
    OCTAL("Octal", "e.g. 326"),
    DECIMAL("Decimal", "e.g. 214"),
    HEX("Hexadecimal", "e.g. D6 or 0xD6"),
    BCD("BCD", "e.g. 0010 0001 0100"),
    ASCII("ASCII text", "e.g. Hello"),
    UNICODE("Unicode text", "e.g. Héllo 😀 ₹")
}

data class ConversionResult(
    val rows: List<Pair<String, String>> = emptyList(),
    val error: String? = null
)

object Converter {

    fun convert(type: InputType, raw: String): ConversionResult {
        if (raw.isBlank()) return ConversionResult()
        return try {
            when (type) {
                InputType.ASCII, InputType.UNICODE -> fromText(type, raw)
                else -> fromNumber(parseNumber(type, raw))
            }
        } catch (e: IllegalArgumentException) {
            ConversionResult(error = e.message ?: "Invalid input")
        }
    }

    // ---------- number input ----------

    private fun parseNumber(type: InputType, raw: String): BigInteger {
        var s = raw.filter { !it.isWhitespace() && it != '_' }
        return when (type) {
            InputType.BINARY -> parse(s, 2, "Binary uses only 0 and 1")
            InputType.OCTAL -> parse(s, 8, "Octal uses digits 0-7")
            InputType.DECIMAL -> parse(s, 10, "Decimal uses digits 0-9")
            InputType.HEX -> {
                if (s.startsWith("0x", true)) s = s.substring(2)
                parse(s, 16, "Hex uses 0-9 and A-F")
            }
            InputType.BCD -> {
                require(s.all { it == '0' || it == '1' }) { "BCD input uses only 0 and 1 (groups of 4 bits)" }
                s = s.padStart((s.length + 3) / 4 * 4, '0')
                val digits = StringBuilder()
                for (chunk in s.chunked(4)) {
                    val v = chunk.toInt(2)
                    require(v <= 9) { "Invalid BCD group $chunk (greater than 1001)" }
                    digits.append(v)
                }
                BigInteger(digits.toString())
            }
            else -> throw IllegalArgumentException("Unsupported")
        }
    }

    private fun parse(s: String, radix: Int, msg: String): BigInteger {
        require(s.isNotEmpty()) { "Enter a value" }
        return try {
            BigInteger(s, radix)
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException(msg)
        }
    }

    private fun fromNumber(n: BigInteger): ConversionResult {
        val rows = mutableListOf(
            "Binary" to n.toString(2),
            "Octal" to n.toString(8),
            "Decimal" to n.toString(10),
            "Hexadecimal" to n.toString(16).uppercase(),
            "BCD" to if (n.signum() >= 0) bcd(n.toString()) else "N/A (negative)"
        )
        val cp = if (n.signum() >= 0 && n <= BigInteger.valueOf(0x10FFFF)) n.toInt() else -1
        rows += "ASCII" to if (cp in 0..127) describe(cp) else "N/A (outside 0-127)"
        rows += "Unicode" to if (cp >= 0 && cp !in 0xD800..0xDFFF) {
            "U+%04X  %s".format(cp, describe(cp))
        } else "N/A (not a valid code point)"
        return ConversionResult(rows)
    }

    private fun bcd(decimal: String) =
        decimal.map { Integer.toBinaryString(it - '0').padStart(4, '0') }.joinToString(" ")

    private fun describe(cp: Int): String = when {
        cp < 32 || cp == 127 -> "(control character)"
        cp == 32 -> "(space)"
        else -> String(Character.toChars(cp))
    }

    // ---------- text input ----------

    private fun fromText(type: InputType, text: String): ConversionResult {
        val cps = text.codePoints().toArray()
        if (type == InputType.ASCII) {
            val bad = cps.firstOrNull { it > 127 }
            require(bad == null) {
                "'${String(Character.toChars(bad!!))}' is not ASCII. Use Unicode text instead."
            }
        }
        fun join(f: (Int) -> String) = cps.joinToString(" ") { f(it) }
        val rows = listOf(
            "Characters" to cps.size.toString(),
            "Binary" to join { Integer.toBinaryString(it).padStart(8, '0') },
            "Octal" to join { Integer.toOctalString(it) },
            "Decimal" to join { it.toString() },
            "Hexadecimal" to join { Integer.toHexString(it).uppercase().padStart(2, '0') },
            "BCD" to cps.joinToString("  |  ") { bcd(it.toString()) },
            (if (type == InputType.ASCII) "ASCII codes" else "Unicode (UTF-32)") to
                join { "U+%04X".format(it) },
            "UTF-8 bytes" to text.toByteArray(Charsets.UTF_8)
                .joinToString(" ") { "%02X".format(it) }
        )
        return ConversionResult(rows)
    }
}
