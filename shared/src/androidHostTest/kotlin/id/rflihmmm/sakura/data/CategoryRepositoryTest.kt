package id.rflihmmm.sakura.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import id.rflihmmm.sakura.db.SakuraDatabase
import id.rflihmmm.sakura.db.SakuraDatabaseFactory
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CategoryRepositoryTest {
    private fun createRepository(): CategoryRepository {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        SakuraDatabase.Schema.create(driver)
        val db = SakuraDatabase(driver)
        SakuraDatabaseFactory.seedDefaultsIfEmpty(db, nowMillis = 1_765_700_000_000L)
        return CategoryRepository(db, nowProvider = { 1_765_700_001_000L })
    }

    @Test
    fun loadsSeededGroupsForExpenseAndIncome() {
        val repo = createRepository()
        val all = repo.categories.value

        val expenseGroups = buildCategoryGroups(all, CategoryType.EXPENSE)
        assertEquals(5, expenseGroups.size)
        val food = expenseGroups.first { it.parent.name == "Food & Coffee" }
        assertEquals(3, food.subCategories.size)

        val incomeGroups = buildCategoryGroups(all, CategoryType.INCOME)
        assertEquals(3, incomeGroups.size)
    }

    @Test
    fun createsParentAndSubCategoryAndRejectsInvalidNames() {
        val repo = createRepository()

        val emptyErr = repo.createCategory("   ", CategoryType.EXPENSE, "home", CategoryColorToken.PRIMARY)
        assertIs<CategoryMutationResult.ValidationError>(emptyErr)
        assertEquals(CategoryValidationError.EMPTY_NAME, emptyErr.reason)

        val dupErr = repo.createCategory("  food & coffee ", CategoryType.EXPENSE, "coffee", CategoryColorToken.SECONDARY)
        assertIs<CategoryMutationResult.ValidationError>(dupErr)
        assertEquals(CategoryValidationError.DUPLICATE_NAME, dupErr.reason)

        val createdParent = repo.createCategory("Health", CategoryType.EXPENSE, "health_and_safety", CategoryColorToken.TERTIARY)
        assertIs<CategoryMutationResult.Success>(createdParent)

        val createdSub = repo.createCategory(
            name = "Pharmacy",
            type = CategoryType.EXPENSE,
            iconKey = "health_and_safety",
            colorToken = CategoryColorToken.TERTIARY,
            parentId = createdParent.categoryId,
        )
        assertIs<CategoryMutationResult.Success>(createdSub)

        val dupSub = repo.createCategory(
            name = "pharmacy",
            type = CategoryType.EXPENSE,
            iconKey = "health_and_safety",
            colorToken = CategoryColorToken.TERTIARY,
            parentId = createdParent.categoryId,
        )
        assertIs<CategoryMutationResult.ValidationError>(dupSub)
        assertEquals(CategoryValidationError.DUPLICATE_NAME, dupSub.reason)

        val groups = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
        val healthGroup = groups.first { it.parent.id == createdParent.categoryId }
        assertEquals(1, healthGroup.subCategories.size)
        assertEquals("Pharmacy", healthGroup.subCategories.first().name)
    }

    @Test
    fun updatesCategoryAndRejectsDuplicateName() {
        val repo = createRepository()
        val groups = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
        val essentials = groups.first { it.parent.name == "Essentials" }.parent

        val dupErr = repo.updateCategory(essentials.id, "Transport", "commute", CategoryColorToken.PRIMARY)
        assertIs<CategoryMutationResult.ValidationError>(dupErr)
        assertEquals(CategoryValidationError.DUPLICATE_NAME, dupErr.reason)

        val updated = repo.updateCategory(essentials.id, "Daily Needs", "home", CategoryColorToken.ERROR)
        assertIs<CategoryMutationResult.Success>(updated)

        val refreshed = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
            .first { it.parent.id == essentials.id }.parent
        assertEquals("Daily Needs", refreshed.name)
        assertEquals("home", refreshed.iconKey)
        assertEquals(CategoryColorToken.ERROR, refreshed.colorToken)
    }

    @Test
    fun archivesParentCascadesSubsAndRestoresCleanly() {
        val repo = createRepository()
        val foodGroup = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
            .first { it.parent.name == "Food & Coffee" }
        val coffeeSub = foodGroup.subCategories.first { it.name == "Coffee & Snacks" }

        // Archive parent -> cascades to its 3 sub-categories
        val archiveRes = repo.archiveCategory(foodGroup.parent.id)
        assertIs<CategoryMutationResult.Success>(archiveRes)

        val activeGroups = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
        assertTrue(activeGroups.none { it.parent.id == foodGroup.parent.id })

        val archived = buildArchivedEntries(repo.categories.value, CategoryType.EXPENSE)
        assertEquals(4, archived.size)
        assertTrue(archived.any { it.category.id == coffeeSub.id && it.parentName == "Food & Coffee" })

        // Restoring a sub-category also restores its archived parent
        val restoreRes = repo.restoreCategory(coffeeSub.id)
        assertIs<CategoryMutationResult.Success>(restoreRes)

        val restoredGroups = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
        val restoredFood = restoredGroups.first { it.parent.id == foodGroup.parent.id }
        assertEquals(1, restoredFood.subCategories.size)
        assertEquals(coffeeSub.id, restoredFood.subCategories.first().id)
    }

    @Test
    fun preventsArchivingLastActiveParentCategory() {
        val repo = createRepository()
        val incomeParents = buildCategoryGroups(repo.categories.value, CategoryType.INCOME).map { it.parent }
        assertEquals(3, incomeParents.size)

        // Archive first two -> succeeds
        assertIs<CategoryMutationResult.Success>(repo.archiveCategory(incomeParents[0].id))
        assertIs<CategoryMutationResult.Success>(repo.archiveCategory(incomeParents[1].id))

        // Archive last one -> blocked
        val lastErr = repo.archiveCategory(incomeParents[2].id)
        assertIs<CategoryMutationResult.ValidationError>(lastErr)
        assertEquals(CategoryValidationError.LAST_ACTIVE_PARENT, lastErr.reason)
    }

    @Test
    fun supportsExtendedColorTokensAndVehicleIcons() {
        val repo = createRepository()
        assertEquals(12, CategoryColorToken.entries.size)
        assertEquals(CategoryColorToken.VIOLET, CategoryColorToken.fromKey("violet"))
        assertEquals(CategoryColorToken.AQUA, CategoryColorToken.fromKey("aqua"))
        assertEquals(CategoryColorToken.SLATE, CategoryColorToken.fromKey("slate"))

        val transportGroup = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
            .first { it.parent.name == "Transport" }

        val motoSub = repo.createCategory(
            name = "Motor",
            type = CategoryType.EXPENSE,
            iconKey = "two_wheeler",
            colorToken = CategoryColorToken.ORANGE,
            parentId = transportGroup.parent.id,
        )
        assertIs<CategoryMutationResult.Success>(motoSub)

        val bikeSub = repo.createCategory(
            name = "Sepeda",
            type = CategoryType.EXPENSE,
            iconKey = "pedal_bike",
            colorToken = CategoryColorToken.AQUA,
            parentId = transportGroup.parent.id,
        )
        assertIs<CategoryMutationResult.Success>(bikeSub)

        val updatedTransport = buildCategoryGroups(repo.categories.value, CategoryType.EXPENSE)
            .first { it.parent.id == transportGroup.parent.id }
        assertTrue(updatedTransport.subCategories.any { it.iconKey == "two_wheeler" && it.colorToken == CategoryColorToken.ORANGE })
        assertTrue(updatedTransport.subCategories.any { it.iconKey == "pedal_bike" && it.colorToken == CategoryColorToken.AQUA })
    }
}
