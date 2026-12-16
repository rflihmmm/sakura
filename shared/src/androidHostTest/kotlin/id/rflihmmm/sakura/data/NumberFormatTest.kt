package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.PreferenceKeys
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import id.rflihmmm.sakura.i18n.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberFormatTest {

    private fun createInMemoryDb(): SakuraDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_700_000_000_000L)
        return db
    }

    @Test
    fun resolveDefault_usesLanguageOrSystemLocale() {
        assertEquals(NumberFormatStyle.INDONESIA, NumberFormatStyle.resolveDefault(AppLanguage.ID, "en"))
        assertEquals(NumberFormatStyle.INDONESIA, NumberFormatStyle.resolveDefault(AppLanguage.EN, "id"))
        assertEquals(NumberFormatStyle.INDONESIA, NumberFormatStyle.resolveDefault(AppLanguage.EN, "in_ID"))
        assertEquals(NumberFormatStyle.US, NumberFormatStyle.resolveDefault(AppLanguage.EN, "en"))
    }

    @Test
    fun preferencesRepository_defaultsFromSystemAndPersistsExplicitChoice() {
        val db = createInMemoryDb()
        val repoIdSystem = PreferencesRepository(db, systemLanguageProvider = { "id" })
        assertEquals(NumberFormatStyle.INDONESIA, repoIdSystem.state.value.numberFormat)

        val repoEnSystem = PreferencesRepository(db, systemLanguageProvider = { "en" })
        assertEquals(NumberFormatStyle.US, repoEnSystem.state.value.numberFormat)

        // Changing language updates numberFormat when not explicitly persisted
        repoEnSystem.setLanguage(AppLanguage.ID)
        assertEquals(NumberFormatStyle.INDONESIA, repoEnSystem.state.value.numberFormat)

        // Once explicitly set, changing language no longer overrides numberFormat
        repoEnSystem.setNumberFormat(NumberFormatStyle.US)
        repoEnSystem.setLanguage(AppLanguage.EN)
        assertEquals(NumberFormatStyle.US, repoEnSystem.state.value.numberFormat)
        repoEnSystem.setLanguage(AppLanguage.ID)
        assertEquals(NumberFormatStyle.US, repoEnSystem.state.value.numberFormat)
        assertEquals("us", db.sakuraDatabaseQueries.selectPreference(PreferenceKeys.NUMBER_FORMAT).executeAsOneOrNull())
    }

    @Test
    fun format_respectsNumberFormatStyleAndMinorUnits() {
        assertEquals("Rp 2.000.000", SakuraCurrencyFormatter.format(2_000_000L, "IDR", NumberFormatStyle.INDONESIA))
        assertEquals("Rp 2,000,000", SakuraCurrencyFormatter.format(2_000_000L, "IDR", NumberFormatStyle.US))

        // USD has scale 100: whole omits .00, fractional shows 2 digits
        assertEquals("$12", SakuraCurrencyFormatter.format(1_200L, "USD", NumberFormatStyle.US))
        assertEquals("$12.50", SakuraCurrencyFormatter.format(1_250L, "USD", NumberFormatStyle.US))
        assertEquals("$1.234,50", SakuraCurrencyFormatter.format(123_450L, "USD", NumberFormatStyle.INDONESIA))
        assertEquals("$1,234.50", SakuraCurrencyFormatter.format(123_450L, "USD", NumberFormatStyle.US))
    }

    @Test
    fun formatCompact_usesChosenDecimalSeparatorAndMinorUnits() {
        assertEquals(
            "Rp 1,5jt",
            SakuraCurrencyFormatter.formatCompact(1_500_000L, "IDR", SummaryNumberFormat.RB_JT_M, NumberFormatStyle.INDONESIA),
        )
        assertEquals(
            "Rp 1.5M",
            SakuraCurrencyFormatter.formatCompact(1_500_000L, "IDR", SummaryNumberFormat.K_M_B, NumberFormatStyle.US),
        )
        // $1,500.00 stored as 150_000 minor units
        assertEquals(
            "$1.5K",
            SakuraCurrencyFormatter.formatCompact(150_000L, "USD", SummaryNumberFormat.K_M_B, NumberFormatStyle.US),
        )
        assertEquals(
            "$1,5rb",
            SakuraCurrencyFormatter.formatCompact(150_000L, "USD", SummaryNumberFormat.RB_JT_M, NumberFormatStyle.INDONESIA),
        )
    }

    @Test
    fun nominalInput_smartNormalizationAndMinorUnitParsing() {
        // IDR ignores decimals
        assertEquals(
            "2000000",
            SakuraCurrencyFormatter.normalizeNominalInput("", "2.000.000", "IDR", NumberFormatStyle.INDONESIA),
        )
        assertEquals(2_000_000L, SakuraCurrencyFormatter.parseNominalInputToMinorUnits("2000000", "IDR"))

        // USD accepts either '.' or ',' as decimal separator and caps to 2 decimals
        assertEquals(
            "12.50",
            SakuraCurrencyFormatter.normalizeNominalInput("12", "12,509", "USD", NumberFormatStyle.INDONESIA),
        )
        assertEquals(
            "12.5",
            SakuraCurrencyFormatter.normalizeNominalInput("12.5", "12.5,", "USD", NumberFormatStyle.INDONESIA),
        )
        assertEquals(
            "2000000.50",
            SakuraCurrencyFormatter.normalizeNominalInput("", "2.000.000,50", "USD", NumberFormatStyle.INDONESIA),
        )
        assertEquals(1250L, SakuraCurrencyFormatter.parseNominalInputToMinorUnits("12.5", "USD"))
        assertEquals(1250L, SakuraCurrencyFormatter.parseNominalInputToMinorUnits("12.50", "USD"))
        assertEquals(1200L, SakuraCurrencyFormatter.parseNominalInputToMinorUnits("12", "USD"))
        assertNull(SakuraCurrencyFormatter.parseNominalInputToMinorUnits("", "USD"))

        // Format for editing
        assertEquals("12", SakuraCurrencyFormatter.formatMinorUnitsForInput(1200L, "USD"))
        assertEquals("12.50", SakuraCurrencyFormatter.formatMinorUnitsForInput(1250L, "USD"))
        assertEquals("2000000", SakuraCurrencyFormatter.formatMinorUnitsForInput(2_000_000L, "IDR"))
    }

    @Test
    fun convertCurrencyAmount_convertsAcrossMinorUnitScales() {
        // Rp 160.000 -> USD at rate 0.0000625 => $10.00 => 1000 minor units
        assertEquals(1000L, convertCurrencyAmount(160_000L, 0.0000625, "IDR", "USD"))
        // $12.50 (1250 minor units) -> IDR at rate 16000.0 => Rp 200.000 => 200_000 minor units
        assertEquals(200_000L, convertCurrencyAmount(1250L, 16_000.0, "USD", "IDR"))
    }
}
