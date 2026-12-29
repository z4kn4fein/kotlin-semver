package io.github.z4kn4fein.semver

import kotlin.math.min

internal class PreRelease private constructor(private val parts: List<String>) : Comparable<PreRelease> {
    val identity: String get() = parts[0]

    fun increment(): PreRelease {
        val newParts = parts.toMutableList()

        val index = newParts.indexOfLast { it.matches(onlyNumberRegex) }
        if (index == -1) {
            newParts.add(DEFAULT_INIT_PART)
        } else {
            newParts[index] = incrementNumber(newParts[index])
        }

        return PreRelease(newParts)
    }

    private fun incrementNumber(number: String): String {
        val digits = number.toCharArray()
        for (index in digits.indices.reversed()) {
            if (digits[index] != '9') {
                digits[index]++
                return digits.concatToString()
            }
            digits[index] = '0'
        }
        return "1" + digits.concatToString()
    }

    override fun compareTo(other: PreRelease): Int {
        val thisSize = parts.size
        val otherSize = other.parts.size

        val count = min(thisSize, otherSize)

        for (i in 0 until count) {
            val partResult = compareParts(parts[i], other.parts[i])
            if (partResult != 0) return partResult
        }

        return thisSize.compareTo(otherSize)
    }

    override fun equals(other: Any?): Boolean {
        val preRelease = other as? PreRelease
        return when {
            preRelease == null -> false
            compareTo(preRelease) == 0 -> true
            else -> false
        }
    }

    override fun hashCode(): Int {
        return toString().hashCode()
    }

    override fun toString(): String = parts.joinToString(".")

    private fun compareParts(
        part1: String,
        part2: String,
    ): Int {
        val firstNumeric = part1.matches(onlyNumberRegex)
        val secondNumeric = part2.matches(onlyNumberRegex)

        return when {
            firstNumeric && !secondNumeric -> -1
            !firstNumeric && secondNumeric -> 1
            // Numeric identifiers have no leading zeroes, so compare digit counts first.
            firstNumeric && part1.length != part2.length -> part1.length.compareTo(part2.length)
            else -> part1.compareTo(part2)
        }
    }

    companion object {
        private const val DEFAULT_INIT_PART = "0"
        private val onlyNumberRegex: Regex = Patterns.ONLY_NUMBER_REGEX.toRegex()
        private val onlyAlphaNumericAndHyphenRegex: Regex = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
        val default: PreRelease = PreRelease(listOf(DEFAULT_INIT_PART))

        operator fun invoke(preReleaseString: String): PreRelease = PreRelease(validate(preReleaseString))

        private fun validate(preReleaseString: String): List<String> {
            if (preReleaseString.isBlank()) {
                return listOf(DEFAULT_INIT_PART)
            }

            val parts = preReleaseString.trim().split('.')
            for (part in parts) {
                val error =
                    when {
                        part.isBlank() -> "Pre-release identity contains an empty part."
                        part.matches(onlyNumberRegex) && part.length > 1 && part[0] == '0' ->
                            "Pre-release part '$part' is numeric but contains a leading zero."
                        !part.matches(onlyAlphaNumericAndHyphenRegex) ->
                            "Pre-release part '$part' contains an invalid character."
                        else -> null
                    }

                error?.let { throw VersionFormatException("$error ($preReleaseString)") } ?: continue
            }

            return parts
        }
    }
}
