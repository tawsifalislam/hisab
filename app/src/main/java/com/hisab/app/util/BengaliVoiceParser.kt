package com.hisab.app.util

import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.Customer
import java.text.Normalizer

data class ParsedVoiceEntry(
    val rawText: String,
    val name: String,
    val village: String,
    val amount: Double?,
    val type: EntryType
)

enum class DashboardVoiceAction(val bengaliLabel: String) {
    BAKI("বাকি"),
    BAKI_JOMA("বাকি জমা"),
    SALE("বিক্রি"),
    EXPENSE("খরচ")
}

data class DashboardVoiceDraft(
    val rawText: String,
    val action: DashboardVoiceAction?,
    val name: String,
    val village: String,
    val amount: Double?,
    val description: String,
    val product: String = "",
    val matchedCustomerId: Long? = null
)

object BengaliVoiceParser {
    private val UNITS = mapOf(
        "শূন্য" to 0, "এক" to 1, "একা" to 1, "দুই" to 2, "দু" to 2, "তিন" to 3,
        "চার" to 4, "পাঁচ" to 5, "ছয়" to 6, "ছয়" to 6, "সাত" to 7, "আট" to 8,
        "নয়" to 9, "নয়" to 9, "দশ" to 10, "এগারো" to 11, "এগার" to 11,
        "বারো" to 12, "বার" to 12, "তেরো" to 13, "তের" to 13, "চৌদ্দ" to 14,
        "পনেরো" to 15, "পনের" to 15, "ষোলো" to 16, "ষোল" to 16, "সতেরো" to 17,
        "সতের" to 17, "আঠারো" to 18, "আঠার" to 18, "উনিশ" to 19, "বিশ" to 20,
        "কুড়ি" to 20, "একুশ" to 21, "বাইশ" to 22, "তেইশ" to 23, "চব্বিশ" to 24,
        "পঁচিশ" to 25, "ছাব্বিশ" to 26, "সাতাশ" to 27, "আটাশ" to 28, "ঊনত্রিশ" to 29,
        "ত্রিশ" to 30, "একত্রিশ" to 31, "বত্রিশ" to 32, "তেত্রিশ" to 33, "চৌত্রিশ" to 34,
        "পঁয়ত্রিশ" to 35, "পয়ত্রিশ" to 35, "ছত্রিশ" to 36, "সাঁইত্রিশ" to 37, "আটত্রিশ" to 38,
        "ঊনচল্লিশ" to 39, "চল্লিশ" to 40, "একচল্লিশ" to 41, "বিয়াল্লিশ" to 42,
        "তেতাল্লিশ" to 43, "চুয়াল্লিশ" to 44, "পঁয়তাল্লিশ" to 45, "পয়তাল্লিশ" to 45,
        "ছেচল্লিশ" to 46, "সাতচল্লিশ" to 47, "আটচল্লিশ" to 48, "ঊনপঞ্চাশ" to 49,
        "পঞ্চাশ" to 50, "একান্ন" to 51, "বাহান্ন" to 52, "তিপ্পান্ন" to 53,
        "চুয়ান্ন" to 54, "পঞ্চান্ন" to 55, "ছাপ্পান্ন" to 56, "সাতান্ন" to 57,
        "আটান্ন" to 58, "ঊনষাট" to 59, "ষাট" to 60, "একষট্টি" to 61, "বাষট্টি" to 62,
        "তেষট্টি" to 63, "চৌষট্টি" to 64, "পঁয়ষট্টি" to 65, "ছয়ষট্টি" to 66,
        "সাতষট্টি" to 67, "আটষট্টি" to 68, "ঊনসত্তর" to 69, "সত্তর" to 70,
        "একাত্তর" to 71, "বাহাত্তর" to 72, "তিয়াত্তর" to 73, "চুয়াত্তর" to 74,
        "পঁচাত্তর" to 75, "ছিয়াত্তর" to 76, "সাতাত্তর" to 77, "আটাত্তর" to 78,
        "ঊনআশি" to 79, "আশি" to 80, "একাশি" to 81, "বিরাশি" to 82, "তিরাশি" to 83,
        "চুরাশি" to 84, "পঁচাশি" to 85, "ছিয়াশি" to 86, "সাতাশি" to 87,
        "আটাশি" to 88, "ঊননব্বই" to 89, "নব্বই" to 90, "একানব্বই" to 91,
        "বিরানব্বই" to 92, "তিরানব্বই" to 93, "চুরানব্বই" to 94, "পঁচানব্বই" to 95,
        "ছিয়ানব্বই" to 96, "সাতানব্বই" to 97, "আটানব্বই" to 98, "নিরানব্বই" to 99
    )

    private val COMPOUND_HUNDREDS = mapOf(
        "একশো" to 100, "একশ" to 100, "একশত" to 100,
        "দুইশো" to 200, "দুইশ" to 200, "দুশো" to 200, "দুশ" to 200,
        "তিনশো" to 300, "তিনশ" to 300,
        "চারশো" to 400, "চারশ" to 400,
        "পাঁচশো" to 500, "পাঁচশ" to 500,
        "ছয়শো" to 600, "ছয়শো" to 600, "ছয়শ" to 600, "ছয়শ" to 600,
        "সাতশো" to 700, "সাতশ" to 700,
        "আটশো" to 800, "আটশ" to 800,
        "নয়শো" to 900, "নয়শো" to 900, "নয়শ" to 900, "নয়শ" to 900,
        "দেড়শো" to 150, "দেড়শ" to 150, "দেড়শো" to 150, "দেড়শ" to 150,
        "আড়াইশো" to 250, "আড়াইশ" to 250, "আড়াইশো" to 250, "আড়াইশ" to 250
    )

    private val NOISE_WORDS = setOf(
        "নতুন", "যোগ", "টাকা", "টাকার", "বাকি", "বাকিতে", "জমা", "নগদ", "বিক্রি", "বিক্রয়",
        "খরচ", "ব্যয়", "ব্যয়", "আদায়", "আদায়", "পরিশোধ", "দিয়েছে", "দিয়েছে", "নিয়েছে", "নিয়েছে",
        "হিসেবে", "হিসাবে", "পেয়েছি", "পেয়েছি", "দিলাম", "দিয়েছি", "হলো", "হল", "রয়েছে", "আছে"
    )
    private val LABEL_WORDS = setOf(
        "গ্রাম", "গ্রামটি", "গ্রামের", "গ্রামে", "গ্রামার", "এলাকা", "এলাকার", "এলাকায়", "এলাকায়",
        "নাম", "নামের", "নামে", "পণ্য", "পণ্যের", "পন্য", "পণ্যে", "জিনিস", "জিনিসপত্র", "মাল"
    )

    fun parseDashboardCommand(
        rawInput: String,
        knownCustomers: List<Customer> = emptyList(),
        preferredAction: DashboardVoiceAction = DashboardVoiceAction.BAKI,
        knownProducts: List<String> = emptyList()
    ): DashboardVoiceDraft {
        val normalized = normalizeTranscript(rawInput)
        val lower = normalized.lowercase()
        val hasBaki = Regex("(^|\\s)বাকি(\\s|$)").containsMatchIn(lower)
        val hasPayment = Regex("(^|\\s)(জমা|আদায়|আদায়|পরিশোধ)(\\s|$)").containsMatchIn(lower)
        val matchedActions = buildList {
            if (hasBaki) add(DashboardVoiceAction.BAKI)
            if (Regex("(^|\\s)(বিক্রি|বিক্রয়|বেচা)(\\s|$)").containsMatchIn(lower)) add(DashboardVoiceAction.SALE)
            if (Regex("(^|\\s)(খরচ|ব্যয়|ব্যয়)(\\s|$)").containsMatchIn(lower)) add(DashboardVoiceAction.EXPENSE)
        }.distinct()
        val action = if (hasBaki && hasPayment) {
            DashboardVoiceAction.BAKI_JOMA
        } else {
            matchedActions.singleOrNull() ?: preferredAction
        }
        val amountResult = extractAmount(normalized)
        val remaining = removeAmountAndKeywords(normalized, amountResult.matchedTokens)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        val isCustomerCommand = action == DashboardVoiceAction.BAKI ||
            action == DashboardVoiceAction.BAKI_JOMA
        val assigned = assignByLabelsAndKnownValues(
            remaining = remaining,
            knownCustomers = knownCustomers,
            knownProducts = knownProducts
        )
        val matchedCustomer = if (isCustomerCommand) {
            assigned.matchedCustomer ?: findKnownCustomer(assigned.unlabeled + remaining.filterNot { it in assigned.usedValues }, knownCustomers)
        } else null
        var name = assigned.name
        var village = assigned.village
        var product = assigned.product

        if (name.isBlank()) name = matchedCustomer?.name.orEmpty()
        if (village.isBlank()) village = matchedCustomer?.village.orEmpty()

        val leftover = assigned.unlabeled.filterNot { token ->
            token == name || token == village || token == product ||
                (matchedCustomer != null && (matchedCustomer.name.split(" ").contains(token) || matchedCustomer.village.split(" ").contains(token)))
        }.toMutableList()
        if (name.isBlank() && leftover.isNotEmpty()) name = leftover.removeAt(0)
        if (village.isBlank() && leftover.isNotEmpty()) {
            if (isCustomerCommand && amountResult.amount == null) {
                village = leftover.joinToString(" ")
                leftover.clear()
            } else {
                village = leftover.removeAt(0)
            }
        }
        if (product.isBlank() && leftover.isNotEmpty()) {
            product = leftover.joinToString(" ")
        }

        if (name.isNotBlank()) name = matchKnownValue(name, knownCustomers.map { it.name }) ?: name
        if (village.isNotBlank()) village = matchKnownValue(village, knownCustomers.map { it.village }.filter { it.isNotBlank() }) ?: village
        if (product.isBlank() && !isCustomerCommand) product = leftover.joinToString(" ")

        val description = if (isCustomerCommand) "" else remaining.filterNot { it in assigned.usedValues }.joinToString(" ")

        return DashboardVoiceDraft(
            rawText = normalized,
            action = action,
            name = name,
            village = village,
            amount = amountResult.amount,
            description = description,
            product = product,
            matchedCustomerId = matchedCustomer?.id
        )
    }

    fun normalizeTranscript(rawInput: String): String {
        val words = Normalizer.normalize(rawInput, Normalizer.Form.NFKC)
            .replace(Regex("[,।;|!?]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .toMutableList()

        var changed = true
        while (changed) {
            changed = false

            var index = 1
            while (index < words.size) {
                if (words[index] == words[index - 1]) {
                    words.removeAt(index)
                    changed = true
                } else {
                    index++
                }
            }

            var blockSize = words.size / 2
            while (blockSize >= 1) {
                index = 0
                while (index + blockSize * 2 <= words.size) {
                    val first = words.subList(index, index + blockSize)
                    val second = words.subList(index + blockSize, index + blockSize * 2)
                    if (first == second) {
                        repeat(blockSize) { words.removeAt(index + blockSize) }
                        changed = true
                    } else {
                        index++
                    }
                }
                blockSize--
            }
        }
        return words.joinToString(" ").trim()
    }

    private data class CustomerMatch(
        val customer: Customer,
        val score: Double
    )

    private data class AssignedVoiceValues(
        val name: String,
        val village: String,
        val product: String,
        val unlabeled: List<String>,
        val usedValues: Set<String>,
        val matchedCustomer: Customer?
    )

    private fun assignByLabelsAndKnownValues(
        remaining: List<String>,
        knownCustomers: List<Customer>,
        knownProducts: List<String>
    ): AssignedVoiceValues {
        val tokens = remaining
            .map { it.trim(',', '।', ';', '|', '!', '?') }
            .filter { it.isNotBlank() && it != "," }

        var name = ""
        var village = ""
        var product = ""
        val consumed = mutableSetOf<Int>()

        // Product history has priority because it can appear before name or village.
        var productMatch: String? = null
        val productSpan = findKnownSpan(tokens, knownProducts)
        if (productSpan != null) {
            val (start, end, candidate) = productSpan
            productMatch = candidate
            for (index in start until end) consumed.add(index)
        }

        var labelIndex = 0
        while (labelIndex < tokens.size) {
            val label = tokens[labelIndex]
            if (!LABEL_WORDS.contains(label)) {
                labelIndex++
                continue
            }
            consumed.add(labelIndex)
            var end = labelIndex + 1
            while (end < tokens.size &&
                !LABEL_WORDS.contains(tokens[end]) &&
                end !in consumed
            ) {
                end++
            }
            val segment = (labelIndex + 1 until end)
                .filter { it !in consumed }
                .map { tokens[it] }
            if (segment.isNotEmpty()) {
                val value = segment.joinToString(" ")
                when (label) {
                    "গ্রাম", "গ্রামটি", "গ্রামের", "গ্রামে", "গ্রামার",
                    "এলাকা", "এলাকার", "এলাকায়", "এলাকায়" -> if (village.isBlank()) {
                        val knownVillageSpan = findKnownSpan(segment, knownCustomers.map { it.village }.filter { it.isNotBlank() })
                        if (knownVillageSpan != null) {
                            village = knownVillageSpan.candidate
                            val consumedCount = knownVillageSpan.end - knownVillageSpan.start
                            for (index in labelIndex + 1 until labelIndex + 1 + consumedCount) consumed.add(index)
                        } else {
                            village = segment.first()
                            for (index in labelIndex + 1 until labelIndex + 2) consumed.add(index)
                        }
                    }
                    "নাম", "নামের", "নামে" -> if (name.isBlank()) name = value
                    "পণ্য", "পণ্যের", "পন্য", "পণ্যে", "জিনিস", "জিনিসপত্র", "মাল" ->
                        if (product.isBlank()) product = value
                }
                if (label !in setOf("গ্রাম", "গ্রামটি", "গ্রামের", "গ্রামে", "গ্রামার", "এলাকা", "এলাকার", "এলাকায়", "এলাকায়")) {
                    for (index in labelIndex + 1 until end) consumed.add(index)
                }
            }
            labelIndex = end
        }

        if (product.isBlank()) product = productMatch.orEmpty()

        val unlabeled = tokens.indices
            .filter { it !in consumed }
            .map { tokens[it] }

        var matchedCustomer: Customer? = null
        if (knownCustomers.isNotEmpty()) {
            matchedCustomer = findKnownCustomer(unlabeled, knownCustomers)
        }
        if (matchedCustomer != null) {
            if (name.isBlank()) name = matchedCustomer.name
            if (village.isBlank()) village = matchedCustomer.village
        } else {
            for (customer in knownCustomers) {
                val villageMatch = findKnownSpan(unlabeled, listOf(customer.village))
                if (village.isBlank() && villageMatch != null) village = customer.village
            }
        }

        val usedValues = mutableSetOf<String>()
        if (name.isNotBlank()) usedValues += name.split(" ")
        if (village.isNotBlank()) usedValues += village.split(" ")
        if (product.isNotBlank()) usedValues += product.split(" ")

        return AssignedVoiceValues(
            name = name,
            village = village,
            product = product,
            unlabeled = unlabeled,
            usedValues = usedValues,
            matchedCustomer = matchedCustomer
        )
    }

    private data class KnownSpan(
        val start: Int,
        val end: Int,
        val candidate: String
    )

    private fun findKnownSpan(tokens: List<String>, candidates: List<String>): KnownSpan? {
        val matches = mutableListOf<Triple<Int, Int, String>>()
        for (start in tokens.indices) {
            for (end in start + 1..minOf(tokens.size, start + 5)) {
                val heard = tokens.subList(start, end).joinToString(" ")
                val known = matchKnownValue(heard, candidates)
                if (known != null) matches.add(Triple(start, end, known))
            }
        }
        val best = matches.sortedWith(
            compareBy<Triple<Int, Int, String>> { match ->
                val heard = tokens.subList(match.first, match.second).joinToString(" ")
                if (normalizeName(heard) == normalizeName(match.third)) 0 else 1
            }
                .thenBy { it.second - it.first }
                .thenBy { it.first }
        ).firstOrNull() ?: return null
        return KnownSpan(best.first, best.second, best.third)
    }

    private fun findKnownCustomer(words: List<String>, customers: List<Customer>): Customer? {
        if (words.isEmpty() || customers.isEmpty()) return null
        val matches = mutableListOf<CustomerMatch>()
        for (end in 1..minOf(words.size, 5)) {
            val heardName = words.take(end).joinToString(" ")
            val heardVillage = words.drop(end).joinToString(" ")
            customers.forEach { customer ->
                val nameScore = matchScore(heardName, customer.name) ?: return@forEach
                val villageScore = if (heardVillage.isBlank()) {
                    0.0
                } else {
                    matchScore(heardVillage, customer.village) ?: return@forEach
                }
                matches.add(CustomerMatch(customer, nameScore + villageScore))
            }
        }
        val ranked = matches
            .groupBy { it.customer.id }
            .values
            .map { options -> options.minBy { it.score } }
            .sortedBy { it.score }
        val best = ranked.firstOrNull() ?: return null
        val second = ranked.getOrNull(1)
        return if (second != null && second.score - best.score < 0.05) null else best.customer
    }

    private fun findCustomerBoundary(words: List<String>, customer: Customer): Int {
        var bestBoundary = 0
        var bestScore = Double.MAX_VALUE
        for (end in 1..minOf(words.size, 5)) {
            val heardName = words.take(end).joinToString(" ")
            val heardVillage = words.drop(end).joinToString(" ")
            val nameScore = matchScore(heardName, customer.name) ?: continue
            val villageScore = if (heardVillage.isBlank()) {
                0.0
            } else {
                matchScore(heardVillage, customer.village) ?: continue
            }
            val score = nameScore + villageScore
            if (score < bestScore) {
                bestScore = score
                bestBoundary = end
            }
        }
        return bestBoundary
    }

    private fun matchKnownValue(heard: String, candidates: List<String>): String? {
        val cleanHeard = normalizeName(heard)
        if (cleanHeard.isBlank()) return null
        val ranked = candidates
            .distinctBy(::normalizeName)
            .mapNotNull { candidate ->
                matchScore(cleanHeard, candidate)?.let { candidate to it }
            }
            .sortedBy { it.second }
        val best = ranked.firstOrNull() ?: return null
        val second = ranked.getOrNull(1)
        return if (second != null && second.second - best.second < 0.05) null else best.first
    }

    private fun matchScore(heard: String, known: String): Double? {
        val left = normalizeName(heard)
        val right = normalizeName(known)
        if (left.isBlank() || right.isBlank()) return null
        if (left == right) return 0.0

        val shorter = minOf(left.length, right.length)
        val longer = maxOf(left.length, right.length)
        if (shorter >= 3 && shorter * 2 >= longer && (left.contains(right) || right.contains(left))) {
            return 0.08 + (longer - shorter).toDouble() / longer * 0.1
        }

        val distance = editDistance(left, right)
        val maxDistance = maxOf(1, (longer + 3) / 4)
        return if (distance <= maxDistance) distance.toDouble() / longer else null
    }

    private fun normalizeName(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun editDistance(left: String, right: String): Int {
        var previous = IntArray(right.length + 1) { it }
        for (leftIndex in left.indices) {
            val current = IntArray(right.length + 1)
            current[0] = leftIndex + 1
            for (rightIndex in right.indices) {
                val substitutionCost = if (left[leftIndex] == right[rightIndex]) 0 else 1
                current[rightIndex + 1] = minOf(
                    current[rightIndex] + 1,
                    previous[rightIndex + 1] + 1,
                    previous[rightIndex] + substitutionCost
                )
            }
            previous = current
        }
        return previous[right.length]
    }

    fun parse(rawInput: String): ParsedVoiceEntry {
        val normalized = rawInput.trim()
        val lower = normalized.lowercase()

        val type = if (lower.contains("জমা") || lower.contains("পরিশোধ") || lower.contains("আদায়") || lower.contains("আদায়")) {
            EntryType.JOMA
        } else {
            EntryType.BAKI
        }

        val amountResult = extractAmount(normalized)
        val textWithoutAmountAndType = removeAmountAndKeywords(normalized, amountResult.matchedTokens)

        val commaParts = textWithoutAmountAndType
            .split(",", "।", ";", "|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val words = commaParts
            .flatMap { it.split(Regex("\\s+")) }
            .filter { it.isNotBlank() }
        val assigned = assignByLabelsAndKnownValues(words, emptyList(), emptyList())
        var name = assigned.name
        var village = assigned.village
        val leftover = assigned.unlabeled.toMutableList()
        if (name.isBlank() && leftover.isNotEmpty()) name = leftover.removeAt(0)
        if (village.isBlank() && leftover.isNotEmpty()) village = leftover.removeAt(0)

        return ParsedVoiceEntry(
            rawText = normalized,
            name = name,
            village = village,
            amount = amountResult.amount,
            type = type
        )
    }

    private data class AmountParseResult(
        val amount: Double?,
        val matchedTokens: Set<Int>
    )

    private fun extractAmount(text: String): AmountParseResult {
        val tokens = text.split(Regex("[\\s,।]+")).filter { it.isNotBlank() }
        val matched = mutableSetOf<Int>()

        // First look for explicit numeric digits (Bengali or ASCII)
        for ((index, token) in tokens.withIndex()) {
            val cleaned = BengaliFormat.fromBengaliDigits(token)
                .replace(Regex("টাকায়|টাকায়|টাকার|টাকা|৳"), "")
                .trim()
            val num = cleaned.toDoubleOrNull()
            if (num != null && num > 0) {
                matched.add(index)
                // Check if next word is হাজার / লাখ / শত
                val next = tokens.getOrNull(index + 1)
                val multiplier = when (next) {
                    "শো", "শ", "শত" -> 100.0
                    "হাজার" -> 1000.0
                    "লাখ", "লক্ষ" -> 100000.0
                    else -> 1.0
                }
                if (multiplier > 1.0) matched.add(index + 1)
                return AmountParseResult(num * multiplier, matched)
            }
        }

        // Otherwise parse Bengali number words
        var total = 0.0
        var current = 0.0
        var hasHalfPrefix = false
        var foundAny = false

        for ((index, rawToken) in tokens.withIndex()) {
            val token = rawToken.trim()
            when {
                COMPOUND_HUNDREDS.containsKey(token) -> {
                    current += COMPOUND_HUNDREDS.getValue(token)
                    if (hasHalfPrefix) {
                        current += 50.0
                        hasHalfPrefix = false
                    }
                    matched.add(index)
                    foundAny = true
                }
                UNITS.containsKey(token) -> {
                    current += UNITS.getValue(token)
                    matched.add(index)
                    foundAny = true
                }
                token == "দেড়" || token == "দেড়" -> {
                    current += 1.5
                    matched.add(index)
                    foundAny = true
                }
                token == "আড়াই" || token == "আড়াই" -> {
                    current += 2.5
                    matched.add(index)
                    foundAny = true
                }
                token == "সাড়ে" || token == "সাড়ে" -> {
                    hasHalfPrefix = true
                    matched.add(index)
                }
                token == "শো" || token == "শ" || token == "শত" -> {
                    val base = if (current == 0.0) 1.0 else current
                    val adj = if (hasHalfPrefix) base + 0.5 else base
                    current = adj * 100.0
                    hasHalfPrefix = false
                    matched.add(index)
                    foundAny = true
                }
                token == "হাজার" -> {
                    val base = if (current == 0.0) 1.0 else current
                    val adj = if (hasHalfPrefix) base + 0.5 else base
                    total += adj * 1000.0
                    current = 0.0
                    hasHalfPrefix = false
                    matched.add(index)
                    foundAny = true
                }
                token == "লাখ" || token == "লক্ষ" -> {
                    val base = if (current == 0.0) 1.0 else current
                    val adj = if (hasHalfPrefix) base + 0.5 else base
                    total += adj * 100000.0
                    current = 0.0
                    hasHalfPrefix = false
                    matched.add(index)
                    foundAny = true
                }
            }
        }

        val finalAmount = if (foundAny) total + current else null
        return AmountParseResult(finalAmount?.takeIf { it > 0 }, matched)
    }

    private fun removeAmountAndKeywords(text: String, amountTokens: Set<Int>): String {
        val cleaned = StringBuilder()
        val commaSegments = text.split(",", "।", ";", "|")
        val rawTokens = text.split(Regex("[\\s,।;|]+")).filter { it.isNotBlank() }
        val amountWords = amountTokens.mapNotNull { rawTokens.getOrNull(it) }.toSet()

        for ((segIdx, segment) in commaSegments.withIndex()) {
            val words = segment.trim().split(Regex("\\s+"))
                .map { it.trim(',', '।', ';', '|', '!', '?') }
                .filter { word ->
                    word.isNotBlank() &&
                        !NOISE_WORDS.contains(word) &&
                        !amountWords.contains(word) &&
                        BengaliFormat.parseAmount(word.replace("৳", "")) == null
                }
            if (words.isNotEmpty()) {
                if (cleaned.isNotEmpty() && segIdx > 0) cleaned.append(", ")
                cleaned.append(words.joinToString(" "))
            }
        }
        return cleaned.toString().trim()
    }
}
