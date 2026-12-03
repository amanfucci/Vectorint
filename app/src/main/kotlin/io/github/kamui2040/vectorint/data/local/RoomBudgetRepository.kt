package io.github.kamui2040.vectorint.data.local

import io.github.kamui2040.vectorint.core.Account
import io.github.kamui2040.vectorint.core.AccountId
import io.github.kamui2040.vectorint.core.ActivityEntry
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.ActivitySource
import io.github.kamui2040.vectorint.core.ActivityState
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.core.BudgetMonthAssignment
import io.github.kamui2040.vectorint.core.CategoryCatalog
import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.CustomCategory
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.core.Money
import io.github.kamui2040.vectorint.core.PredefinedCategory
import io.github.kamui2040.vectorint.core.RecurringItem
import io.github.kamui2040.vectorint.core.RecurringItemId
import io.github.kamui2040.vectorint.core.Tag
import io.github.kamui2040.vectorint.data.BackupData
import io.github.kamui2040.vectorint.data.BackupDataRepository
import io.github.kamui2040.vectorint.data.BudgetRepository
import io.github.kamui2040.vectorint.data.BudgetSnapshot
import io.github.kamui2040.vectorint.data.RecurringOccurrenceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal class RoomBudgetRepository(
    private val database: VectorintDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onDataChanged: suspend () -> Unit = {},
) : BudgetRepository,
    RecurringOccurrenceRepository,
    BackupDataRepository {
    override suspend fun loadBudgetSnapshot(): BudgetSnapshot? = onDatabaseThread { database.budgetSnapshotDao().load() }

    override suspend fun loadAccounts(): List<Account> = onDatabaseThread { database.accountDao().loadAll() }

    override suspend fun createAccount(account: Account) =
        mutate {
            requireCompatibleAccountCurrency(account)
            database.accountDao().create(account)
        }

    override suspend fun updateAccount(account: Account): Boolean =
        mutateIfChanged({ it }) {
            requireCompatibleAccountCurrency(account)
            database.accountDao().update(account)
        }

    override suspend fun deleteAccount(accountId: AccountId): Boolean = mutateIfChanged({ it }) { database.accountDao().delete(accountId) }

    override suspend fun loadActivities(): List<ActivityEntry> = onDatabaseThread { database.activityDao().loadAll() }

    override suspend fun loadAssignedTags(): Set<Tag> =
        onDatabaseThread {
            database
                .tagDao()
                .loadAssignedNames()
                .map(::Tag)
                .toSet()
        }

    override suspend fun loadActivity(activityId: ActivityId): ActivityEntry? = onDatabaseThread { database.activityDao().load(activityId) }

    override suspend fun createActivity(activity: ActivityEntry) =
        mutate {
            requireKnownCategory(activity.categoryId)
            requireKnownAccount(activity.accountId, activity.amount)
            database.activityDao().create(activity)
        }

    override suspend fun saveActivity(activity: ActivityEntry) =
        mutate {
            requireKnownCategory(activity.categoryId)
            requireKnownAccount(activity.accountId, activity.amount)
            database.activityDao().save(activity)
        }

    override suspend fun updateActivity(activity: ActivityEntry): Boolean =
        mutateIfChanged({ it }) {
            requireKnownCategory(activity.categoryId)
            requireKnownAccount(activity.accountId, activity.amount)
            database.activityDao().update(activity)
        }

    override suspend fun updateActivityDetails(
        activityId: ActivityId,
        name: String,
        direction: Direction,
        amount: Money,
        tags: Set<Tag>,
        categoryId: CategoryId?,
    ): ActivityEntry? =
        mutateIfChanged({ it != null }) {
            requireKnownCategory(categoryId)
            requireKnownAccountForActivity(activityId, amount)
            database.activityDao().updateDetails(activityId, name, direction, amount, categoryId, tags)
        }

    override suspend fun updateActivityDateAndDetails(
        activityId: ActivityId,
        name: String,
        direction: Direction,
        amount: Money,
        tags: Set<Tag>,
        categoryId: CategoryId?,
        date: LocalDate,
        dateInstant: Instant,
        confirm: Boolean,
    ): ActivityEntry? =
        mutateIfChanged({ it != null }) {
            val dao = database.activityDao()
            val activity = dao.load(activityId) ?: return@mutateIfChanged null
            requireKnownCategory(categoryId)
            requireKnownAccount(activity.accountId, amount)
            val confirmed = confirm || activity.state == ActivityState.CONFIRMED
            val recurring =
                (activity.source as? ActivitySource.Recurring)?.let {
                    database.recurringItemDao().load(it.itemId)
                }
            val month = YearMonth.from(date)
            val budgetMonth =
                if (recurring?.schedule?.countsToward == BudgetMonthAssignment.FOLLOWING_MONTH) {
                    BudgetMonth(month.plusMonths(1))
                } else {
                    BudgetMonth(month)
                }
            val updated =
                activity.copy(
                    name = name,
                    direction = direction,
                    amount = amount,
                    tags = tags,
                    categoryId = categoryId,
                    budgetMonth = budgetMonth,
                    state = if (confirmed) ActivityState.CONFIRMED else ActivityState.PLANNED,
                    expectedOn = if (activity.state == ActivityState.CONFIRMED) activity.expectedOn else date,
                    bookedAt = dateInstant.takeIf { confirmed },
                )
            check(dao.update(updated)) { "Stored activity disappeared during date update" }
            updated
        }

    override suspend fun confirmActivity(
        activityId: ActivityId,
        bookedAt: Instant,
    ): ActivityEntry? = mutateIfChanged({ it != null }) { database.activityDao().confirm(activityId, bookedAt) }

    override suspend fun updateAndConfirmActivity(
        activityId: ActivityId,
        name: String,
        direction: Direction,
        amount: Money,
        tags: Set<Tag>,
        bookedAt: Instant,
        categoryId: CategoryId?,
    ): ActivityEntry? =
        mutateIfChanged({ it != null }) {
            requireKnownCategory(categoryId)
            requireKnownAccountForActivity(activityId, amount)
            database.activityDao().updateAndConfirm(activityId, name, direction, amount, categoryId, tags, bookedAt)
        }

    override suspend fun deleteActivity(activityId: ActivityId) = mutate { database.activityDao().delete(activityId) }

    override suspend fun loadRecurringItems(): List<RecurringItem> = onDatabaseThread { database.recurringItemDao().loadAll() }

    override suspend fun saveRecurringItem(item: RecurringItem) =
        mutate {
            requireKnownCategory(item.categoryId)
            requireKnownAccount(item.accountId, item.amount)
            database.recurringItemDao().save(item)
        }

    override suspend fun createRecurringItem(item: RecurringItem) =
        mutate {
            requireKnownCategory(item.categoryId)
            requireKnownAccount(item.accountId, item.amount)
            database.recurringItemDao().create(item)
        }

    override suspend fun updateRecurringItem(item: RecurringItem): Boolean =
        mutateIfChanged({ it }) {
            requireKnownCategory(item.categoryId)
            requireKnownAccount(item.accountId, item.amount)
            database.recurringItemDao().update(item)
        }

    override suspend fun deleteRecurringItem(recurringItemId: RecurringItemId) =
        mutate { database.recurringItemDao().delete(recurringItemId) }

    override suspend fun ensureRecurringOccurrences(activities: List<ActivityEntry>): List<ActivityEntry> =
        mutateIfChanged({ it.isNotEmpty() }) {
            activities.forEach {
                requireKnownCategory(it.categoryId)
                requireKnownAccount(it.accountId, it.amount)
            }
            database.activityDao().ensureRecurringOccurrences(activities)
        }

    override suspend fun reconcileRecurringOccurrences(
        activities: List<ActivityEntry>,
        automaticallyConfirmedItems: Set<RecurringItemId>,
        today: LocalDate,
        zone: ZoneId,
    ): List<ActivityEntry> {
        val result =
            mutateIfChanged<Pair<List<ActivityEntry>, Boolean>>({ it.second }) {
                val dao = database.activityDao()
                val definitions = database.recurringItemDao().loadAll().associateBy(RecurringItem::id)
                val due =
                    dao.loadDueRecurringRecords(today.toEpochDay()).map(ActivityRecord::toDomain).filter { entry ->
                        val source = entry.source as ActivitySource.Recurring
                        source.itemId in automaticallyConfirmedItems &&
                            definitions[source.itemId]?.schedule?.requireManualConfirmation == false
                    }
                val posted =
                    due.map { entry ->
                        val bookedAt = checkNotNull(entry.expectedOn).atStartOfDay(zone).toInstant()
                        entry.confirm(bookedAt).also { check(dao.update(it)) }
                    }
                val catalog = CategoryCatalog(database.customCategoryDao().loadAll())
                val validOccurrences =
                    activities.filter { entry ->
                        val source = entry.source as ActivitySource.Recurring
                        source.itemId in definitions && (entry.categoryId == null || entry.categoryId in catalog.ids)
                    }
                validOccurrences.forEach { requireKnownAccount(it.accountId, it.amount) }
                val prior =
                    validOccurrences.map { entry ->
                        val source = entry.source as ActivitySource.Recurring
                        dao.loadRecurringRecord(source.itemId.value, source.occurrenceKey)?.toDomain()
                    }
                val updated = dao.ensureRecurringOccurrences(validOccurrences, today)
                (updated + posted).distinctBy(ActivityEntry::id) to (posted.isNotEmpty() || prior != updated)
            }
        return result.first
    }

    suspend fun materializePreview(preview: ActivityEntry): ActivityEntry =
        mutateIfChanged<Pair<ActivityEntry, Boolean>>({ it.second }) {
            val source = preview.source as ActivitySource.Recurring
            val dao = database.activityDao()
            val prior = dao.loadRecurringRecord(source.itemId.value, source.occurrenceKey)?.toDomain()
            if (prior != null) return@mutateIfChanged prior to false
            require(database.recurringItemDao().loadAll().any { it.id == source.itemId })
            requireKnownCategory(preview.categoryId)
            requireKnownAccount(preview.accountId, preview.amount)
            dao.create(preview)
            preview to true
        }.first

    override suspend fun loadCustomCategories(): List<CustomCategory> = onDatabaseThread { database.customCategoryDao().loadAll() }

    override suspend fun createCustomCategory(category: CustomCategory) =
        mutate {
            val dao = database.customCategoryDao()
            val categories = dao.loadAll()
            require(PredefinedCategory.fromId(category.id) == null && categories.none { it.id == category.id })
            validateCategoryEdit(categories, category)
            dao.create(category)
        }

    override suspend fun editCategory(category: CustomCategory): Boolean =
        mutateIfChanged({ it }) {
            val dao = database.customCategoryDao()
            val categories = dao.loadAll()
            if (category.id !in CategoryCatalog(categories).ids) return@mutateIfChanged false
            validateCategoryEdit(categories, category)
            dao.saveEntity(category.toEntity())
            true
        }

    override suspend fun deleteCustomCategory(categoryId: CategoryId): Boolean =
        mutateIfChanged({ it }) {
            val dao = database.customCategoryDao()
            val catalog = CategoryCatalog(dao.loadAll())
            if (categoryId !in catalog.ids) return@mutateIfChanged false
            val affected = catalog.ids.filter { it == categoryId || catalog.parentId(it) == categoryId }
            affected.forEach { id ->
                val predefined = PredefinedCategory.fromId(id)
                if (predefined == null) {
                    check(dao.delete(id))
                } else {
                    dao.saveEntity(CustomCategory(id, id.value, predefined.icon, predefined.parentId, deleted = true).toEntity())
                    dao.clearAssignments(id)
                }
            }
            true
        }

    private fun validateCategoryEdit(
        categories: List<CustomCategory>,
        category: CustomCategory,
    ) {
        require(!category.deleted)
        val others = categories.filterNot { it.id == category.id }
        require(others.none { !it.deleted && it.name.equals(category.name, ignoreCase = true) })
        CategoryCatalog(others + category).requireValid()
    }

    override suspend fun loadBackupData(): BackupData =
        onDatabaseThread {
            database.runInTransaction<BackupData> {
                BackupData(
                    accounts = database.accountDao().loadAll(),
                    activities = database.activityDao().loadAll(),
                    recurringItems = database.recurringItemDao().loadAll(),
                    customCategories = database.customCategoryDao().loadAll(),
                )
            }
        }

    override suspend fun replaceBackupData(data: BackupData) {
        mutate {
            requireKnownCategoryAssignments(data)
            requireKnownAccountAssignments(data)
            database.runInTransaction {
                database.activityDao().clear()
                database.recurringItemDao().clear()
                database.tagDao().clear()
                database.customCategoryDao().clear()
                database.accountDao().clear()

                data.accounts.forEach(database.accountDao()::create)
                data.customCategories.forEach(database.customCategoryDao()::create)
                data.recurringItems.forEach(database.recurringItemDao()::create)
                data.activities.forEach(database.activityDao()::create)
            }
        }
    }

    private fun requireKnownCategory(categoryId: CategoryId?) {
        if (categoryId == null) return
        require(categoryId in CategoryCatalog(database.customCategoryDao().loadAll()).ids) {
            "Category assignment is unknown"
        }
    }

    private fun requireCompatibleAccountCurrency(account: Account) {
        val stored = database.accountDao().loadAll()
        val otherCurrencies =
            stored
                .asSequence()
                .filter { it.id != account.id }
                .map { it.currentFunds.amount.currency }
                .toSet()
        require(otherCurrencies.isEmpty() || otherCurrencies == setOf(account.currentFunds.amount.currency)) {
            "Account currency must match existing accounts"
        }
    }

    private fun requireKnownAccount(
        accountId: AccountId,
        amount: Money,
    ) {
        val account = requireNotNull(database.accountDao().load(accountId)) { "Account assignment is unknown" }
        require(account.currentFunds.amount.currency == amount.currency) {
            "Entry currency must match its account"
        }
    }

    private fun requireKnownAccountForActivity(
        activityId: ActivityId,
        amount: Money,
    ) {
        val activity = database.activityDao().load(activityId) ?: return
        requireKnownAccount(activity.accountId, amount)
    }

    private fun requireKnownAccountAssignments(data: BackupData) {
        val accountIds = data.accounts.map(Account::id)
        require(accountIds.distinct().size == accountIds.size) { "Account IDs must be unique" }
        val accountCurrency =
            data.accounts
                .firstOrNull()
                ?.currentFunds
                ?.amount
                ?.currency
        require(data.accounts.all { it.currentFunds.amount.currency == accountCurrency }) {
            "Account currencies must match"
        }
        (data.activities.map { it.accountId to it.amount } + data.recurringItems.map { it.accountId to it.amount })
            .forEach { (accountId, amount) ->
                require(accountId in accountIds) { "Account assignment is unknown" }
                require(amount.currency == accountCurrency) { "Entry currency must match its account" }
            }
    }

    private fun requireKnownCategoryAssignments(data: BackupData) {
        val catalog = CategoryCatalog(data.customCategories)
        require(
            data.customCategories
                .map(CustomCategory::id)
                .toSet()
                .size == data.customCategories.size,
        )
        catalog.requireValid()
        val customNames = data.customCategories.filterNot { it.deleted }.map { it.name.lowercase(java.util.Locale.ROOT) }
        require(customNames.distinct().size == customNames.size) { "Category names must be unique" }
        (data.activities.map(ActivityEntry::categoryId) + data.recurringItems.map(RecurringItem::categoryId))
            .filterNotNull()
            .forEach { categoryId ->
                require(categoryId in catalog.ids) {
                    "Category assignment is unknown"
                }
            }
    }

    private suspend fun <T> onDatabaseThread(block: () -> T): T = withContext(ioDispatcher) { block() }

    private suspend fun <T> mutate(block: () -> T): T =
        onDatabaseThread { database.runInTransaction<T> { block() } }.also { onDataChanged() }

    private suspend fun <T> mutateIfChanged(
        changed: (T) -> Boolean,
        block: () -> T,
    ): T = onDatabaseThread { database.runInTransaction<T> { block() } }.also { result -> if (changed(result)) onDataChanged() }
}
