package com.gexetr.eavehomemaintenance.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportParserV2Test {

    @Test
    fun invalidRowsProduceTypedCodesWithRowAndRawDetail() {
        val csv = listOf(
            "# Assets",
            "home,asset,type,make,model,serial,installDate,warrantyEnd",
            "Maple,Furnace,HVAC,,,,not-a-date,",
            ",Washer,Appliance,,,,2024-01-01,also-bad",
            "Maple,Boiler,Heat,Acme,B2,SER,2024-02-02,2027-02-02",
            "# Service entries",
            "asset,date,kind,cost,vendor,note,receiptPhoto",
            "Boiler,bad-date,SERVICE,,,,,",
            "Boiler,2025-02-02,REPAIR,not-money,Vendor,ok,",
            "Boiler,2025-02-03,REPAIR,10,Vendor,ok,../escape.jpg",
            "Ghost,2025-02-04,SERVICE,,,,,",
        ).joinToString("\n")

        val result = ImportParser.parseCsv(csv, "Maple St")

        assertEquals(1, result.assets.size)
        assertEquals("Boiler", result.assets.single().name)
        // The invalid-cost row is skipped; the traversal-receipt row is kept without the unsafe ref.
        assertEquals(1, result.entries.size)
        assertNull(result.entries.single().receiptPhotoRef)

        val codes = result.errors.map { it.code }
        assertTrue(ImportIssueCode.INVALID_INSTALL_DATE in codes)
        assertTrue(ImportIssueCode.INVALID_WARRANTY_END in codes)
        assertTrue(ImportIssueCode.INVALID_SERVICE_DATE in codes)
        assertTrue(ImportIssueCode.INVALID_COST in codes)
        assertTrue(ImportIssueCode.UNKNOWN_ASSET in codes)
        val installIssue = result.errors.first { it.code == ImportIssueCode.INVALID_INSTALL_DATE }
        assertEquals(3, installIssue.row)
        assertEquals("not-a-date", installIssue.detail)
        assertTrue(result.warnings.any { it.code == ImportIssueCode.UNSAFE_PHOTO_REF && it.row == 10 })

        // No English prose is emitted: compatibility tokens are machine codes only (no spaces,
        // no localized sentence, uppercase code prefix).
        assertTrue(result.skippedReasons.all { it.matches(Regex("^[A-Z0-9_]+(:.*)?$")) })
        assertTrue(result.skippedReasons.none { it.contains(' ') })
    }

    @Test
    fun decimalCommaCostIsLocaleNeutral() {
        val csv = listOf(
            "# Assets",
            "asset,type",
            "Boiler,Heat",
            "# Service entries",
            "asset,date,kind,cost,vendor,note,receiptPhoto",
            "\"Boiler\",\"2025-03-04\",\"SERVICE\",\"12,50\",\"Master\",\"ok\",",
        ).joinToString("\n")
        val result = ImportParser.parseCsv(csv, "Maple St")
        assertEquals(0, result.skipped)
        assertEquals(12.5, result.entries.single().cost!!, 0.0001)

        val dot = ImportParser.parseCsv(
            "# Assets\nasset,type\nBoiler,Heat\n# Service entries\nasset,date,kind,cost\nBoiler,2025-03-04,SERVICE,12.50",
            "Maple St",
        )
        assertEquals(12.5, dot.entries.single().cost!!, 0.0001)
    }

    @Test
    fun russianSectionAliasesAndHeadersAreAccepted() {
        val csv = listOf(
            "\uFEFF# Активы",
            "дом,актив,тип,марка,модель,серийный номер,дата установки,конец гарантии,расположение,заметки,архив",
            "Квартира,Котёл,Отопление,Аква,Б2,СН-1,2024-02-02,2027-02-02,Кухня,Проверено,нет",
            "# Напоминания",
            "актив,задача,интервал,последнее обслуживание,следующая дата,включено",
            "Котёл,Чистка,6,2025-01-15,2025-07-20,да",
            "# Обслуживание",
            "актив,дата,вид,стоимость,исполнитель,заметка,чек",
            "Котёл,2025-02-02,ремонт,\"1 250,50\",Мастер,ok,photo_1.jpg",
        ).joinToString("\n")

        val result = ImportParser.parseCsv(csv, "Квартира")
        assertEquals(emptyList<ImportIssue>(), result.errors)
        val asset = result.assets.single()
        assertEquals("Котёл", asset.name)
        assertEquals("Отопление", asset.typeLabel)
        assertEquals("Аква", asset.make)
        assertEquals("Б2", asset.model)
        assertEquals("СН-1", asset.serial)
        assertEquals("2024-02-02", asset.installDate)
        assertEquals("2027-02-02", asset.warrantyEnd)
        assertEquals("Кухня", asset.location)
        assertEquals("Проверено", asset.notes)
        assertNull(asset.archivedAt)
        val interval = asset.intervals.single()
        assertEquals("Чистка", interval.taskLabel)
        assertEquals(6, interval.intervalMonths)
        assertEquals("2025-01-15", interval.lastDoneDate)
        assertEquals("2025-07-20", interval.nextDueDate)
        assertTrue(interval.enabled)
        val entry = result.entries.single()
        assertEquals(ServiceKind.REPAIR, entry.kind)
        assertEquals(1250.5, entry.cost!!, 0.0001)
        assertEquals("Мастер", entry.vendor)
        assertEquals("photo_1.jpg", entry.receiptPhotoRef)
    }

    @Test
    fun duplicatesAndMissingRequiredColumnsAreReported() {
        val duplicates = ImportParser.parseCsv(
            "# Assets\nasset,type\nBoiler,Heat\nboiler,Other\n",
            "Maple",
        )
        assertEquals(1, duplicates.assets.size)
        assertEquals(1, duplicates.skipped)
        assertEquals(ImportIssueCode.DUPLICATE_ASSET, duplicates.errors.single().code)
        assertEquals(4, duplicates.errors.single().row)

        val missingAssetColumn = ImportParser.parseCsv(
            "# Assets\nhome,type\nMaple,Heat\n",
            "Maple",
        )
        assertTrue(missingAssetColumn.assets.isEmpty())
        assertNull(missingAssetColumn.home)
        assertEquals(ImportIssueCode.MISSING_REQUIRED_COLUMN, missingAssetColumn.errors.single().code)
        assertEquals("asset", missingAssetColumn.errors.single().detail)
        assertEquals(2, missingAssetColumn.errors.single().row)

        val missingDateColumn = ImportParser.parseCsv(
            "# Service entries\nasset,kind\nBoiler,SERVICE\n",
            "Maple",
        )
        assertEquals(ImportIssueCode.MISSING_REQUIRED_COLUMN, missingDateColumn.errors.single().code)
        assertEquals("date", missingDateColumn.errors.single().detail)

        val unknownColumn = ImportParser.parseCsv(
            "# Assets\nasset,type,mystery\nBoiler,Heat,x\n",
            "Maple",
        )
        assertEquals(1, unknownColumn.assets.size)
        assertTrue(unknownColumn.warnings.any {
            it.code == ImportIssueCode.UNKNOWN_COLUMN && it.detail == "mystery"
        })
    }

    @Test
    fun remindersValidateReferencesDatesAndFlags() {
        val csv = listOf(
            "# Assets",
            "asset,type,archived",
            "Boiler,Heat,true",
            "# Reminders",
            "asset,taskLabel,intervalMonths,lastDoneDate,nextDueDate,enabled",
            "Boiler,Filter,6,2025-01-01,2025-07-01,false",
            "Ghost,Filter,6,,,",
            "Boiler,BadMonths,0,,,",
            "Boiler,BadLast,6,bad-date,,",
            "Boiler,BadNext,6,,bad-date,",
            "Boiler,BadFlag,6,,,maybe",
        ).joinToString("\n")

        val result = ImportParser.parseCsv(csv, "Maple")
        val asset = result.assets.single()
        assertNotNull(asset.archivedAt)
        assertEquals(2, asset.intervals.size)
        val interval = asset.intervals.first { it.taskLabel == "Filter" }
        assertEquals(6, interval.intervalMonths)
        assertEquals("2025-01-01", interval.lastDoneDate)
        assertEquals("2025-07-01", interval.nextDueDate)
        assertFalse(interval.enabled)
        val badFlag = asset.intervals.first { it.taskLabel == "BadFlag" }
        assertTrue(badFlag.enabled)

        val codes = result.issues.map { it.code }
        assertTrue(ImportIssueCode.UNKNOWN_ASSET in codes)
        assertTrue(ImportIssueCode.INVALID_REMINDER_INTERVAL in codes)
        assertTrue(ImportIssueCode.INVALID_LAST_DONE_DATE in codes)
        assertTrue(ImportIssueCode.INVALID_NEXT_DUE_DATE in codes)
        assertTrue(ImportIssueCode.INVALID_ENABLED_VALUE in result.warnings.map { it.code })
    }

    @Test
    fun emptyOversizedAndTooManyRowsAreCappedWithTypedIssues() {
        val empty = ImportParser.parseCsv("  ", "Maple")
        assertNull(empty.home)
        assertEquals(ImportIssueCode.EMPTY_FILE, empty.issues.single().code)

        val hugeText = "a".repeat(ImportParser.MAX_TEXT_CHARS + 1)
        val tooBig = ImportParser.parseCsv(hugeText, "Maple")
        assertEquals(ImportIssueCode.FILE_TOO_LARGE, tooBig.issues.single().code)
        assertNull(tooBig.home)

        val tooManyRows = buildString {
            append("# Assets\nasset,type\n")
            repeat(ImportParser.MAX_CSV_ROWS + 1) { index ->
                append("Asset$index,Heat\n")
            }
        }
        val capped = ImportParser.parseCsv(tooManyRows, "Maple")
        assertEquals(ImportIssueCode.TOO_MANY_ROWS, capped.issues.single().code)
        assertTrue(capped.assets.isEmpty())

        val tooManyLines = buildString {
            repeat(ImportParser.MAX_PASTED_LINES + 1) { index -> append("Asset$index\n") }
        }
        val pastedCapped = ImportParser.parsePastedText(tooManyLines, "Maple")
        assertEquals(ImportIssueCode.TOO_MANY_ROWS, pastedCapped.issues.single().code)
    }
}
