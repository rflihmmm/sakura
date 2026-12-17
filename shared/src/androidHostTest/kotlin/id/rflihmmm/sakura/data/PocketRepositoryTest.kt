package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PocketRepositoryTest {
    private fun createEnv(): Pair<SakuraDatabase, PocketRepository> {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_765_700_000_000L)
        return db to PocketRepository(db, nowProvider = { 1_765_700_001_000L })
    }

    @Test
    fun seedsDefaultPocketsWithWalletTypesAndPrimaryFlag() {
        val (_, repo) = createEnv()
        val pockets = repo.pockets.value
        assertEquals(3, pockets.size)
        val daily = pockets.first { it.name == "Monthly Pocket" }
        assertTrue(daily.isPrimary)
        assertEquals(PocketWalletType.BANK, daily.walletType)
        assertEquals(PocketWalletType.EWALLET, pockets.first { it.name == "Sakura Savings" }.walletType)
        assertEquals(PocketWalletType.CASH, pockets.first { it.name == "Emergency Fund" }.walletType)
    }

    @Test
    fun createAndEditPocketBalanceDoesNotInsertTransactions() {
        val (db, repo) = createEnv()
        val created = repo.createPocket(
            name = "USD Travel",
            description = "Wise USD",
            initialBalance = 500L,
            targetAmount = 1000L,
            colorToken = CategoryColorToken.BLUE,
            iconKey = "flight",
            walletType = PocketWalletType.VALAS,
            currencyCode = "USD",
            isPrimary = false,
        )
        assertIs<PocketMutationResult.Success>(created)

        val updated = repo.updatePocket(
            id = created.pocketId,
            name = "USD Travel",
            description = "Wise USD",
            balance = 750L,
            targetAmount = 1200L,
            colorToken = CategoryColorToken.AQUA,
            iconKey = "flight",
            walletType = PocketWalletType.VALAS,
            currencyCode = "USD",
            isPrimary = false,
        )
        assertIs<PocketMutationResult.Success>(updated)

        val txCount = db.sakuraDatabaseQueries.selectRecentTransactions(100L).executeAsList().size
        assertEquals(0, txCount)

        val usdPocket = repo.pockets.value.first { it.id == created.pocketId }
        assertEquals(750L, usdPocket.balance)
        assertEquals("USD", usdPocket.effectiveCurrencyCode(SakuraCurrency.IDR))
    }

    @Test
    fun summarySeparatesPrimaryCurrencyAndValasPockets() {
        val (_, repo) = createEnv()
        val daily = repo.pockets.value.first { it.name == "Monthly Pocket" }
        repo.updatePocket(
            id = daily.id,
            name = daily.name,
            description = daily.description,
            balance = 5_000_000L,
            targetAmount = daily.targetAmount,
            colorToken = daily.colorToken,
            iconKey = daily.iconKey,
            walletType = daily.walletType,
            currencyCode = null,
            isPrimary = true,
        )
        repo.createPocket(
            name = "USD Valas",
            description = "Jenius",
            initialBalance = 300L,
            targetAmount = null,
            colorToken = CategoryColorToken.BLUE,
            iconKey = "wallet",
            walletType = PocketWalletType.VALAS,
            currencyCode = "USD",
            isPrimary = false,
        )

        val summary = computePocketSummary(repo.pockets.value, SakuraCurrency.IDR)
        assertEquals(5_000_000L, summary.primaryCurrencyTotal)
        assertEquals(3, summary.primaryCurrencyPocketCount)
        assertEquals(4, summary.totalActivePockets)
        assertEquals(listOf("USD" to 300L), summary.valasPockets)
    }

    @Test
    fun enforcesPrimaryAndLastActivePocketArchiveGuards() {
        val (_, repo) = createEnv()
        val daily = repo.pockets.value.first { it.isPrimary }
        val nonPrimary = repo.pockets.value.filter { !it.isPrimary }

        val primaryErr = repo.archivePocket(daily.id)
        assertIs<PocketMutationResult.ValidationError>(primaryErr)
        assertEquals(PocketValidationError.PRIMARY_POCKET_CANNOT_ARCHIVE, primaryErr.reason)

        assertIs<PocketMutationResult.Success>(repo.archivePocket(nonPrimary[0].id))
        assertIs<PocketMutationResult.Success>(repo.archivePocket(nonPrimary[1].id))

        // Restore one, move primary to it, then archive daily
        assertIs<PocketMutationResult.Success>(repo.restorePocket(nonPrimary[0].id))
        val target = repo.pockets.value.first { it.id == nonPrimary[0].id }
        assertIs<PocketMutationResult.Success>(
            repo.updatePocket(
                id = target.id,
                name = target.name,
                description = target.description,
                balance = target.balance,
                targetAmount = target.targetAmount,
                colorToken = target.colorToken,
                iconKey = target.iconKey,
                walletType = target.walletType,
                currencyCode = target.currencyCode,
                isPrimary = true,
            ),
        )
        assertIs<PocketMutationResult.Success>(repo.archivePocket(daily.id))

        // Now only `target` is active & primary; archiving it is blocked
        val lastOrPrimaryErr = repo.archivePocket(target.id)
        assertIs<PocketMutationResult.ValidationError>(lastOrPrimaryErr)
    }

    @Test
    fun transfersBetweenSameAndValasPocketsWithValidation() {
        val (db, repo) = createEnv()
        val daily = repo.pockets.value.first { it.name == "Monthly Pocket" }
        repo.updatePocket(
            id = daily.id,
            name = daily.name,
            description = daily.description,
            balance = 2_000_000L,
            targetAmount = null,
            colorToken = daily.colorToken,
            iconKey = daily.iconKey,
            walletType = daily.walletType,
            currencyCode = null,
            isPrimary = true,
        )
        val usdRes = repo.createPocket(
            name = "USD Wallet",
            description = "Valas",
            initialBalance = 0L,
            targetAmount = null,
            colorToken = CategoryColorToken.AQUA,
            iconKey = "wallet",
            walletType = PocketWalletType.VALAS,
            currencyCode = "USD",
            isPrimary = false,
        ) as PocketMutationResult.Success

        // Overdraft blocked
        val overdraft = repo.transferBetweenPockets(
            fromPocketId = daily.id,
            toPocketId = usdRes.pocketId,
            sourceAmount = 3_000_000L,
            convertedTargetAmount = 180L,
        )
        assertIs<PocketMutationResult.ValidationError>(overdraft)
        assertEquals(PocketValidationError.INSUFFICIENT_BALANCE, overdraft.reason)

        // Same pocket blocked
        val sameErr = repo.transferBetweenPockets(daily.id, daily.id, 100_000L)
        assertIs<PocketMutationResult.ValidationError>(sameErr)
        assertEquals(PocketValidationError.SAME_POCKET_TRANSFER, sameErr.reason)

        // Valid cross-currency transfer
        val ok = repo.transferBetweenPockets(
            fromPocketId = daily.id,
            toPocketId = usdRes.pocketId,
            sourceAmount = 1_600_000L,
            convertedTargetAmount = 100L,
            note = "[IDR -> USD @ 0.0000625]",
        )
        assertIs<PocketMutationResult.Success>(ok)

        val updatedDaily = repo.pockets.value.first { it.id == daily.id }
        val updatedUsd = repo.pockets.value.first { it.id == usdRes.pocketId }
        assertEquals(400_000L, updatedDaily.balance)
        assertEquals(100L, updatedUsd.balance)

        val txs = db.sakuraDatabaseQueries.selectRecentTransactions(10L).executeAsList()
        assertEquals(1, txs.size)
        assertEquals("TRANSFER", txs.first().type)
        assertEquals(1_600_000L, txs.first().amount)
    }

    @Test
    fun parsesFrankfurterJsonAndFormatsCurrencies() {
        assertEquals("https://api.frankfurter.dev/v2/rate/idr/usd", frankfurterRateUrl("IDR", "USD"))

        val v2Json = """{"date":"2026-12-11","base":"IDR","quote":"USD","rate":0.0000625}"""
        val quote = parseFrankfurterResponse(v2Json, "IDR", "USD")
        assertNotNull(quote)
        assertEquals(0.0000625, quote.rate)
        assertEquals("2026-12-11", quote.date)
        assertEquals(10_000L, convertCurrencyAmount(1_600_000L, quote.rate, "IDR", "USD"))

        assertEquals("Rp 14.850.000", SakuraCurrencyFormatter.format(14_850_000L, "IDR"))
        assertEquals("$1,250", SakuraCurrencyFormatter.format(125_000L, "USD"))
        assertEquals("-$50", SakuraCurrencyFormatter.format(-5_000L, "USD"))
        assertEquals("$12.50", SakuraCurrencyFormatter.format(1_250L, "USD"))
    }
}
