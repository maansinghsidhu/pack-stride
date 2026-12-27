package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import java.util.Locale

data class ParsedCsvGearItem(
    val name: String,
    val category: GearCategory,
    val notes: String,
    val quantity: Int,
    val weightGrams: Double,
    val classification: CarryClassification,
)

data class CsvImportResult(val items: List<ParsedCsvGearItem>, val skippedRows: Int, val warnings: List<String>)

private const val CSV_HEADER = "Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable"

private val CATEGORY_KEYWORDS: List<Pair<GearCategory, List<String>>> =
    listOf(
        GearCategory.SHELTER to listOf("shelter", "tent", "tarp"),
        GearCategory.SLEEP_SYSTEM to listOf("sleep", "quilt", "pad"),
        GearCategory.PACKS_BAGS to listOf("pack", "bag", "luggage"),
        GearCategory.COOKING_WATER to listOf("cook", "kitchen", "water"),
        GearCategory.CLOTHING to listOf("cloth", "apparel", "worn"),
        GearCategory.ELECTRONICS to listOf("electr", "tech", "power"),
        GearCategory.HYGIENE_FIRST_AID to listOf("hygiene", "first", "toilet"),
        GearCategory.NAVIGATION_SAFETY to listOf("nav", "safety", "sos"),
    )

private val HEADER_ALIASES: Map<String, String> =
    mapOf(
        "item name" to "name",
        "name" to "name",
        "item" to "name",
        "category" to "category",
        "cat" to "category",
        "desc" to "desc",
        "description" to "desc",
        "notes" to "desc",
        "note" to "desc",
        "qty" to "qty",
        "quantity" to "qty",
        "count" to "qty",
        "weight" to "weight",
        "wt" to "weight",
        "unit" to "unit",
        "units" to "unit",
        "worn" to "worn",
        "consumable" to "consumable",
        "consumables" to "consumable",
    )

object LighterPackCsvCodec {
    const val MAX_CSV_BYTES: Int = 2 * 1024 * 1024
    const val MAX_CSV_ROWS: Int = 5_000
    const val MAX_WEIGHT_VALUE: Double = 1_000_000.0
    const val MAX_ITEM_QUANTITY: Int = 10_000

    fun exportCsv(items: List<TripItem>, unit: WeightUnit = WeightUnit.GRAMS): String {
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        val unitWord = lighterPackUnitName(unit)
        items.forEach { item ->
            val safeGrams =
                if (item.weightGrams.isFinite()) item.weightGrams.coerceAtLeast(0.0) else 0.0
            val converted = WeightUnitConverter.fromGrams(safeGrams, unit)
            val weightStr =
                if (unit == WeightUnit.GRAMS) {
                    String.format(Locale.US, "%.1f", converted).removeSuffix(".0")
                } else {
                    String.format(Locale.US, "%.2f", converted)
                }
            val wornStr = if (item.classification == CarryClassification.WORN) "Worn" else ""
            val consumableStr = if (item.classification == CarryClassification.CONSUMABLE) "Consumable" else ""
            val fields =
                listOf(
                    item.name,
                    item.category.displayName,
                    item.notes,
                    item.quantity.coerceIn(1, MAX_ITEM_QUANTITY).toString(),
                    weightStr,
                    unitWord,
                    "",
                    "",
                    wornStr,
                    consumableStr,
                )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString().trimEnd()
    }

    fun importCsv(csvText: String): CsvImportResult {
        if (csvText.toByteArray(Charsets.UTF_8).size > MAX_CSV_BYTES) {
            return CsvImportResult(
                items = emptyList(),
                skippedRows = 0,
                warnings = listOf("CSV exceeds maximum size limit (2 MB)"),
            )
        }
        val (rows, parserTruncated) = parseCsvRecords(csvText, maxRecords = MAX_CSV_ROWS + 1)
        return if (rows.isEmpty()) {
            CsvImportResult(items = emptyList(), skippedRows = 0, warnings = listOf("Empty CSV input"))
        } else {
            parseDataRows(rows, parserTruncated)
        }
    }
}

private fun parseDataRows(rows: List<List<String>>, parserTruncated: Boolean): CsvImportResult {
    val firstRowLower = rows.first().map { it.trim().lowercase(Locale.US) }
    val hasHeader = firstRowLower.any { it.contains("name") || it == "category" || it == "weight" }
    val colIndex = buildColumnMap(if (hasHeader) firstRowLower else emptyList())
    val rawDataRows = if (hasHeader) rows.drop(1) else rows
    val cappedBySlice = rawDataRows.size > LighterPackCsvCodec.MAX_CSV_ROWS
    val dataRows = if (cappedBySlice) rawDataRows.take(LighterPackCsvCodec.MAX_CSV_ROWS) else rawDataRows

    val parsed = mutableListOf<ParsedCsvGearItem>()
    val warnings = mutableListOf<String>()
    var skipped = 0

    dataRows.forEachIndexed { idx, row ->
        if (row.all { it.isBlank() }) return@forEachIndexed
        val item = parseRow(row, colIndex)
        if (item == null) {
            skipped++
            warnings += "Skipped row ${idx + 1}: missing name or invalid weight"
        } else {
            parsed += item
        }
    }

    if (parserTruncated || cappedBySlice) {
        warnings += "CSV row limit (${LighterPackCsvCodec.MAX_CSV_ROWS}) reached; remaining rows skipped"
    }

    return CsvImportResult(items = parsed, skippedRows = skipped, warnings = warnings)
}

private fun parseRow(row: List<String>, colIndex: Map<String, Int>): ParsedCsvGearItem? {
    fun field(key: String, fallbackIdx: Int): String = row.getOrNull(colIndex[key] ?: fallbackIdx)?.trim().orEmpty()

    val name = field("name", 0)
    val weightGrams = parseValidWeightGrams(field("weight", 4), field("unit", 5))
    return if (name.isBlank() || weightGrams == null) {
        null
    } else {
        val qty = (field("qty", 3).toIntOrNull() ?: 1).coerceIn(1, LighterPackCsvCodec.MAX_ITEM_QUANTITY)
        val classification =
            when {
                isTruthyFlag(field("worn", 8)) -> CarryClassification.WORN
                isTruthyFlag(field("consumable", 9)) -> CarryClassification.CONSUMABLE
                else -> CarryClassification.BASE
            }
        ParsedCsvGearItem(
            name = name,
            category = parseCategory(field("category", 1)),
            notes = field("desc", 2),
            quantity = qty,
            weightGrams = weightGrams,
            classification = classification,
        )
    }
}

private fun parseValidWeightGrams(rawWeightText: String, rawUnitText: String): Double? {
    val rawWeight =
        rawWeightText
            .replace(",", ".")
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() && it in 0.0..LighterPackCsvCodec.MAX_WEIGHT_VALUE }
            ?: return null
    val unit = WeightUnitConverter.parseUnit(rawUnitText) ?: WeightUnit.GRAMS
    return WeightUnitConverter
        .toGrams(rawWeight, unit)
        .takeIf { it.isFinite() && it in 0.0..WeightUnitConverter.MAX_WEIGHT_GRAMS }
}

private fun buildColumnMap(headers: List<String>): Map<String, Int> {
    val map = mutableMapOf<String, Int>()
    headers.forEachIndexed { index, h ->
        HEADER_ALIASES[h]?.let { canonical -> map[canonical] = index }
    }
    return map
}

private fun parseCategory(raw: String): GearCategory {
    val text = raw.trim().lowercase(Locale.US)
    return CATEGORY_KEYWORDS.firstOrNull { (_, keywords) ->
        keywords.any { text.contains(it) }
    }?.first ?: GearCategory.MISC
}

private fun isTruthyFlag(raw: String): Boolean =
    raw.trim().lowercase(Locale.US) in setOf("true", "1", "yes", "y", "x", "worn", "consumable")

private fun lighterPackUnitName(unit: WeightUnit): String = when (unit) {
    WeightUnit.GRAMS -> "gram"
    WeightUnit.OUNCES -> "ounce"
    WeightUnit.POUNDS -> "pound"
    WeightUnit.KILOGRAMS -> "kilogram"
}

private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

private fun escapeCsv(value: String): String {
    val neutralized =
        if (value.firstOrNull() in FORMULA_PREFIXES || value.trimStart().firstOrNull() in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }
    val needsQuotes = neutralized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    return if (needsQuotes) "\"${neutralized.replace("\"", "\"\"")}\"" else neutralized
}

private fun parseCsvRecords(input: String, maxRecords: Int): Pair<List<List<String>>, Boolean> {
    val state = CsvParserState(maxRecords)
    var i = 0
    while (i < input.length && !state.limitReached) {
        val ch = input[i]
        if (state.inQuotes) {
            i += state.consumeQuoted(ch, input.getOrNull(i + 1))
        } else {
            i += state.consumeUnquoted(ch, input.getOrNull(i + 1))
        }
    }
    val truncated = state.limitReached && i < input.length
    if (!state.limitReached) {
        state.finish()
    }
    return state.records to truncated
}

private class CsvParserState(private val maxRecords: Int) {
    val records = mutableListOf<List<String>>()
    private val currentRow = mutableListOf<String>()
    private val field = StringBuilder()
    var inQuotes: Boolean = false
    val limitReached: Boolean
        get() = records.size >= maxRecords

    fun consumeQuoted(ch: Char, next: Char?): Int {
        if (ch != '"') {
            field.append(ch)
            return 1
        }
        return if (next == '"') {
            field.append('"')
            2
        } else {
            inQuotes = false
            1
        }
    }

    fun consumeUnquoted(ch: Char, next: Char?): Int = when (ch) {
        '"' -> {
            inQuotes = true
            1
        }
        ',' -> {
            currentRow += field.toString()
            field.clear()
            1
        }
        '\r', '\n' -> {
            commitRow()
            if (ch == '\r' && next == '\n') 2 else 1
        }
        else -> {
            field.append(ch)
            1
        }
    }

    fun finish() {
        if (!limitReached && (field.isNotEmpty() || currentRow.isNotEmpty())) commitRow()
    }

    private fun commitRow() {
        if (limitReached) return
        currentRow += field.toString()
        field.clear()
        records += currentRow.toList()
        currentRow.clear()
    }
}
