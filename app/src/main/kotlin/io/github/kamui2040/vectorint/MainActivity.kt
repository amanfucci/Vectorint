package io.github.kamui2040.vectorint

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.kamui2040.vectorint.backup.AndroidBackupDocumentGateway
import io.github.kamui2040.vectorint.backup.AutoBackupTrigger
import io.github.kamui2040.vectorint.backup.BackupCoordinator
import io.github.kamui2040.vectorint.backup.BackupDocumentService
import io.github.kamui2040.vectorint.core.AccountId
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.core.RecurringItemId
import io.github.kamui2040.vectorint.core.Tag
import io.github.kamui2040.vectorint.data.RecurringOccurrenceCoordinator
import io.github.kamui2040.vectorint.data.UserSettings
import io.github.kamui2040.vectorint.presentation.about.AboutDialog
import io.github.kamui2040.vectorint.presentation.account.AccountManagementRoute
import io.github.kamui2040.vectorint.presentation.account.AccountManager
import io.github.kamui2040.vectorint.presentation.activity.ActivityEditRoute
import io.github.kamui2040.vectorint.presentation.activity.ActivityEditor
import io.github.kamui2040.vectorint.presentation.activity.ActivityHistoryLoader
import io.github.kamui2040.vectorint.presentation.activity.ActivityHistoryRoute
import io.github.kamui2040.vectorint.presentation.activity.ExpenseFilterControls
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import io.github.kamui2040.vectorint.presentation.activity.RegionalActivityDisplayFormatter
import io.github.kamui2040.vectorint.presentation.category.CategoryManagementDialog
import io.github.kamui2040.vectorint.presentation.category.CategoryManager
import io.github.kamui2040.vectorint.presentation.entry.OneOffActivityDraft
import io.github.kamui2040.vectorint.presentation.entry.OneOffActivityEditor
import io.github.kamui2040.vectorint.presentation.entry.OneOffActivityRoute
import io.github.kamui2040.vectorint.presentation.entry.RegionalEntryMoneyAdapter
import io.github.kamui2040.vectorint.presentation.home.HomeScreen
import io.github.kamui2040.vectorint.presentation.home.HomeStateLoader
import io.github.kamui2040.vectorint.presentation.home.HomeUiState
import io.github.kamui2040.vectorint.presentation.home.RegionalHomeValueFormatter
import io.github.kamui2040.vectorint.presentation.navigation.MainView
import io.github.kamui2040.vectorint.presentation.navigation.MainViewScaffold
import io.github.kamui2040.vectorint.presentation.overview.ExpenseFilterOptions
import io.github.kamui2040.vectorint.presentation.overview.ExpenseTrendScreen
import io.github.kamui2040.vectorint.presentation.overview.OverviewPdfExport
import io.github.kamui2040.vectorint.presentation.overview.OverviewScreen
import io.github.kamui2040.vectorint.presentation.overview.OverviewStateLoader
import io.github.kamui2040.vectorint.presentation.overview.OverviewUiState
import io.github.kamui2040.vectorint.presentation.overview.RegionalOverviewValueFormatter
import io.github.kamui2040.vectorint.presentation.recurring.RecurringItemEditor
import io.github.kamui2040.vectorint.presentation.recurring.RecurringItemRoute
import io.github.kamui2040.vectorint.presentation.recurring.RecurringListLoader
import io.github.kamui2040.vectorint.presentation.recurring.RecurringListRoute
import io.github.kamui2040.vectorint.presentation.recurring.RegionalRecurringMoneyFormatter
import io.github.kamui2040.vectorint.presentation.recurring.RegionalRecurringScheduleInputAdapter
import io.github.kamui2040.vectorint.presentation.settings.AutoBackupSettingsEditor
import io.github.kamui2040.vectorint.presentation.settings.SettingsEditor
import io.github.kamui2040.vectorint.presentation.settings.SettingsRoute
import io.github.kamui2040.vectorint.presentation.settings.applyAppLanguage
import io.github.kamui2040.vectorint.presentation.settings.currentAppLanguage
import io.github.kamui2040.vectorint.presentation.theme.VectorintTheme
import io.github.kamui2040.vectorint.reminder.REMINDER_INTENT_ACTION
import io.github.kamui2040.vectorint.reminder.REMINDER_ITEM_ID_EXTRA
import io.github.kamui2040.vectorint.widget.QUICK_ADD_INTENT_ACTION
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity() {
    private var notificationsAvailable by mutableStateOf(false)
    private var pendingReminderItemId by mutableStateOf<String?>(null)
    private var pendingQuickAddRequest by mutableStateOf(false)
    private var resumeGeneration by mutableIntStateOf(0)
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            val vectorintApplication = application as VectorintApplication
            notificationsAvailable = vectorintApplication.notificationsAllowed()
            vectorintApplication.refreshReminders()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val vectorintApplication = application as VectorintApplication
        val categoryManager = CategoryManager(vectorintApplication.budgetRepository)
        notificationsAvailable = vectorintApplication.notificationsAllowed()
        pendingReminderItemId = reminderItemIdFrom(intent)
        pendingQuickAddRequest = consumeQuickAddRequestFrom(intent)
        val recurringOccurrenceCoordinator =
            RecurringOccurrenceCoordinator(vectorintApplication.budgetRepository)
        val homeStateLoader =
            HomeStateLoader(
                budgetRepository = vectorintApplication.budgetRepository,
                settingsRepository = vectorintApplication.settingsRepository,
                formatter = RegionalHomeValueFormatter(),
                occurrenceUpdater = recurringOccurrenceCoordinator,
            )
        val overviewStateLoader =
            OverviewStateLoader(
                budgetRepository = vectorintApplication.budgetRepository,
                formatter = RegionalOverviewValueFormatter(),
                occurrenceUpdater = recurringOccurrenceCoordinator,
            )
        val entryMoneyAdapter = RegionalEntryMoneyAdapter()
        val accountManager =
            AccountManager(
                budgetRepository = vectorintApplication.budgetRepository,
                moneyAdapter = entryMoneyAdapter,
            )
        val oneOffActivityEditor =
            OneOffActivityEditor(
                budgetRepository = vectorintApplication.budgetRepository,
                moneyAdapter = entryMoneyAdapter,
            )
        val activityDisplayFormatter = RegionalActivityDisplayFormatter()
        val activityHistoryLoader =
            ActivityHistoryLoader(
                budgetRepository = vectorintApplication.budgetRepository,
                formatter = activityDisplayFormatter,
                occurrenceUpdater = recurringOccurrenceCoordinator,
            )
        val activityEditor =
            ActivityEditor(
                budgetRepository = vectorintApplication.budgetRepository,
                moneyAdapter = entryMoneyAdapter,
                formatter = activityDisplayFormatter,
            )
        val recurringListLoader =
            RecurringListLoader(
                budgetRepository = vectorintApplication.budgetRepository,
                formatter = RegionalRecurringMoneyFormatter(),
            )
        val recurringScheduleAdapter = RegionalRecurringScheduleInputAdapter()
        val recurringItemEditor =
            RecurringItemEditor(
                budgetRepository = vectorintApplication.budgetRepository,
                moneyAdapter = entryMoneyAdapter,
                scheduleAdapter = recurringScheduleAdapter,
            )
        val settingsEditor = SettingsEditor(vectorintApplication.settingsRepository)
        val autoBackupSettingsEditor =
            AutoBackupSettingsEditor(
                repository = vectorintApplication.autoBackupSettingsRepository,
                scheduler = vectorintApplication.autoBackupScheduler,
            )
        val backupDocumentService =
            BackupDocumentService(
                coordinator =
                    BackupCoordinator(
                        dataRepository = vectorintApplication.budgetRepository,
                        settingsRepository = vectorintApplication.settingsRepository,
                    ),
                documents = AndroidBackupDocumentGateway(contentResolver),
            )
        setContent {
            val userSettings by
                vectorintApplication.settingsRepository.settings.collectAsState(
                    initial = UserSettings(),
                )
            var reloadKey by remember { mutableIntStateOf(0) }
            var selectedHomeMonthOffset by rememberSaveable { mutableIntStateOf(0) }
            var selectedOverviewMonthOffset by rememberSaveable { mutableIntStateOf(0) }
            var destination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
            var activityReturnDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
            var editReturnDestination by rememberSaveable { mutableStateOf(AppDestination.ACTIVITY_HISTORY) }
            var accountReturnDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
            var monthlyDraft by rememberSaveable { mutableStateOf<Bundle?>(null) }
            var overviewAccount by rememberSaveable { mutableStateOf<String?>(null) }
            var overviewTags by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
            var trendAccount by rememberSaveable { mutableStateOf<String?>(null) }
            var trendCategory by rememberSaveable { mutableStateOf<String?>(null) }
            var trendTags by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
            val reportFilters = HistoryFilters(accountKey = overviewAccount, tags = overviewTags.toSet())
            val trendFilters = HistoryFilters(accountKey = trendAccount, categoryKey = trendCategory, tags = trendTags.toSet())
            val screenState = rememberSaveableStateHolder()

            fun addActivity(returnTo: AppDestination) {
                screenState.removeState(AppDestination.ADD_ACTIVITY.name)
                activityReturnDestination = returnTo
                monthlyDraft = null
                destination = AppDestination.ADD_ACTIVITY
            }

            fun manageAccounts(returnTo: AppDestination) {
                accountReturnDestination = returnTo
                destination = AppDestination.ACCOUNTS
            }

            var selectedActivityId by rememberSaveable { mutableStateOf<String?>(null) }
            var selectedRecurringItemId by rememberSaveable { mutableStateOf<String?>(null) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showCategories by rememberSaveable { mutableStateOf(false) }
            var showAbout by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(pendingQuickAddRequest) {
                if (pendingQuickAddRequest) {
                    selectedHomeMonthOffset = 0
                    addActivity(AppDestination.HOME)
                    showSettings = false
                    showAbout = false
                    pendingQuickAddRequest = false
                }
            }

            LaunchedEffect(pendingReminderItemId) {
                pendingReminderItemId?.let { reminderItemId ->
                    monthlyDraft = null
                    selectedRecurringItemId = reminderItemId
                    destination = AppDestination.EDIT_RECURRING_ITEM
                    pendingReminderItemId = null
                }
            }

            VectorintTheme(
                themeMode = userSettings.themeMode,
                colorPalette = userSettings.colorPalette,
            ) {
                val destinationContent: @Composable () -> Unit = {
                    when (destination) {
                        AppDestination.HOME -> {
                            val selectedMonth =
                                BudgetMonth(
                                    homeStateLoader.currentMonth().value.plusMonths(selectedHomeMonthOffset.toLong()),
                                )
                            val selectedMonthLabel = homeStateLoader.formatMonth(selectedMonth)
                            if (userSettings.expensesOnly) {
                                val expenses by produceState<OverviewUiState>(
                                    OverviewUiState.Loading(selectedMonthLabel),
                                    reloadKey,
                                    resumeGeneration,
                                    selectedHomeMonthOffset,
                                ) {
                                    value = OverviewUiState.Loading(selectedMonthLabel)
                                    value = overviewStateLoader.load(selectedMonth, showZero = true)
                                }
                                OverviewScreen(
                                    state = expenses,
                                    onRetry = { reloadKey++ },
                                    onSetCurrentFunds = { manageAccounts(AppDestination.HOME) },
                                    selectedMonthIsCurrent = selectedHomeMonthOffset == 0,
                                    onPreviousMonth = { selectedHomeMonthOffset-- },
                                    onNextMonth = { selectedHomeMonthOffset++ },
                                    onCurrentMonth = { selectedHomeMonthOffset = 0 },
                                    expensesOnly = true,
                                    summaryOnly = true,
                                    topActions = {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (expenses is OverviewUiState.Ready || expenses is OverviewUiState.Empty) {
                                                Button(onClick = { addActivity(AppDestination.HOME) }, modifier = Modifier.fillMaxWidth()) {
                                                    Text(stringResource(R.string.home_add_activity))
                                                }
                                                OutlinedButton(
                                                    onClick = { destination = AppDestination.RECURRING_ITEMS },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(stringResource(R.string.recurring_title))
                                                }
                                                OutlinedButton(
                                                    onClick = { manageAccounts(AppDestination.HOME) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(stringResource(R.string.accounts_title))
                                                }
                                            }
                                        }
                                    },
                                )
                            } else {
                                val homeState by
                                    produceState<HomeUiState>(
                                        initialValue = HomeUiState.Loading(selectedMonthLabel),
                                        key1 = reloadKey,
                                        key2 = resumeGeneration,
                                        key3 = selectedHomeMonthOffset,
                                    ) {
                                        value = HomeUiState.Loading(selectedMonthLabel)
                                        value = homeStateLoader.load(selectedMonth)
                                    }
                                HomeScreen(
                                    state = homeState,
                                    onRetry = { reloadKey++ },
                                    onSetCurrentFunds = { manageAccounts(AppDestination.HOME) },
                                    onEditCurrentFunds = { manageAccounts(AppDestination.HOME) },
                                    onAddActivity = { addActivity(AppDestination.HOME) },
                                    onViewRecurringItems = { destination = AppDestination.RECURRING_ITEMS },
                                    selectedMonthIsCurrent = selectedHomeMonthOffset == 0,
                                    onPreviousMonth = { selectedHomeMonthOffset-- },
                                    onNextMonth = { selectedHomeMonthOffset++ },
                                    onCurrentMonth = { selectedHomeMonthOffset = 0 },
                                )
                            }
                        }

                        AppDestination.OVERVIEW -> {
                            val selectedMonth =
                                BudgetMonth(
                                    overviewStateLoader
                                        .currentMonth()
                                        .value
                                        .plusMonths(selectedOverviewMonthOffset.toLong()),
                                )
                            val selectedMonthLabel = overviewStateLoader.formatMonth(selectedMonth)
                            val overviewState =
                                key(selectedMonth, reportFilters, reloadKey, resumeGeneration) {
                                    val state by produceState<OverviewUiState>(OverviewUiState.Loading(selectedMonthLabel)) {
                                        value = overviewStateLoader.load(selectedMonth, reportFilters, showZero = true)
                                    }
                                    state
                                }
                            val options = reportFilterOptions(overviewStateLoader, reloadKey, resumeGeneration)
                            val scope = rememberCoroutineScope()
                            var openingPreview by remember { mutableStateOf(false) }
                            var previewFailed by remember { mutableStateOf(false) }

                            fun editFromOverview(activityId: ActivityId) {
                                selectedActivityId = activityId.value
                                editReturnDestination = AppDestination.OVERVIEW
                                destination = AppDestination.EDIT_ACTIVITY
                            }

                            if (previewFailed) {
                                AlertDialog(
                                    onDismissRequest = { previewFailed = false },
                                    title = { Text(stringResource(R.string.activity_edit_load_failed)) },
                                    confirmButton = {
                                        TextButton(onClick = { previewFailed = false }) {
                                            Text(stringResource(R.string.settings_close))
                                        }
                                    },
                                )
                            }

                            OverviewScreen(
                                state = overviewState,
                                onRetry = { reloadKey++ },
                                onSetCurrentFunds = { manageAccounts(AppDestination.OVERVIEW) },
                                selectedMonthIsCurrent = selectedOverviewMonthOffset == 0,
                                onPreviousMonth = { selectedOverviewMonthOffset-- },
                                onNextMonth = { selectedOverviewMonthOffset++ },
                                onCurrentMonth = { selectedOverviewMonthOffset = 0 },
                                expensesOnly = userSettings.expensesOnly,
                                filtersApplied = reportFilters != HistoryFilters(),
                                onActivitySelected = ::editFromOverview,
                                onPreviewSelected = { preview ->
                                    if (!openingPreview) {
                                        openingPreview = true
                                        scope.launch {
                                            try {
                                                val activity = vectorintApplication.budgetRepository.materializePreview(preview)
                                                editFromOverview(activity.id)
                                            } catch (cancellation: CancellationException) {
                                                throw cancellation
                                            } catch (_: Exception) {
                                                previewFailed = true
                                            } finally {
                                                openingPreview = false
                                            }
                                        }
                                    }
                                },
                                topActions = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OverviewPdfExport(
                                            state = overviewState,
                                            month = selectedMonth,
                                            filters = reportFilters,
                                            expensesOnly = userSettings.expensesOnly,
                                        )
                                        OutlinedButton(
                                            onClick = { destination = AppDestination.TRENDS },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(stringResource(R.string.expense_trend_title))
                                        }
                                        ExpenseFilterControls(
                                            filters = reportFilters,
                                            accounts = options.accounts,
                                            tags = options.tags,
                                            customCategories = options.customCategories,
                                            showCategories = false,
                                            onChange = {
                                                overviewAccount = it.accountKey
                                                overviewTags = ArrayList(it.tags)
                                            },
                                        )
                                    }
                                },
                            )
                        }

                        AppDestination.TRENDS ->
                            ExpenseTrendScreen(
                                loader = overviewStateLoader,
                                filters = trendFilters,
                                options = reportFilterOptions(overviewStateLoader, reloadKey, resumeGeneration),
                                onFiltersChange = {
                                    trendAccount = it.accountKey
                                    trendCategory = it.categoryKey
                                    trendTags = ArrayList(it.tags)
                                },
                                onBack = { destination = AppDestination.OVERVIEW },
                            )

                        AppDestination.ACCOUNTS ->
                            AccountManagementRoute(
                                manager = accountManager,
                                expensesOnly = userSettings.expensesOnly,
                                onChanged = {
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                },
                                onBack = { destination = accountReturnDestination },
                            )

                        AppDestination.ADD_ACTIVITY ->
                            OneOffActivityRoute(
                                editor = oneOffActivityEditor,
                                categoryManager = categoryManager,
                                expensesOnly = userSettings.expensesOnly,
                                onSetUpAccount = { manageAccounts(AppDestination.ADD_ACTIVITY) },
                                onMonthlyRecurrence = {
                                    monthlyDraft = it.toBundle()
                                    selectedRecurringItemId = null
                                    destination = AppDestination.ADD_RECURRING_ITEM
                                },
                                onSaved = {
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                    destination = activityReturnDestination
                                },
                                onBack = { destination = activityReturnDestination },
                            )

                        AppDestination.ACTIVITY_HISTORY ->
                            ActivityHistoryRoute(
                                loader = activityHistoryLoader,
                                expensesOnly = userSettings.expensesOnly,
                                onActivitySelected = { activityId ->
                                    editReturnDestination = AppDestination.ACTIVITY_HISTORY
                                    selectedActivityId = activityId.value
                                    destination = AppDestination.EDIT_ACTIVITY
                                },
                                onAddActivity = { addActivity(AppDestination.ACTIVITY_HISTORY) },
                                onBack = { destination = AppDestination.HOME },
                            )

                        AppDestination.EDIT_ACTIVITY ->
                            ActivityEditRoute(
                                editor = activityEditor,
                                categoryManager = categoryManager,
                                activityId = ActivityId(checkNotNull(selectedActivityId)),
                                expensesOnly = userSettings.expensesOnly,
                                onChanged = {
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                    destination = editReturnDestination
                                },
                                onBack = { destination = editReturnDestination },
                            )

                        AppDestination.RECURRING_ITEMS ->
                            RecurringListRoute(
                                loader = recurringListLoader,
                                expensesOnly = userSettings.expensesOnly,
                                onItemSelected = { recurringItemId ->
                                    monthlyDraft = null
                                    selectedRecurringItemId = recurringItemId.value
                                    destination = AppDestination.EDIT_RECURRING_ITEM
                                },
                                onAdd = {
                                    monthlyDraft = null
                                    selectedRecurringItemId = null
                                    destination = AppDestination.ADD_RECURRING_ITEM
                                },
                                onBack = { destination = AppDestination.HOME },
                            )

                        AppDestination.ADD_RECURRING_ITEM,
                        AppDestination.EDIT_RECURRING_ITEM,
                        ->
                            RecurringItemRoute(
                                editor = recurringItemEditor,
                                categoryManager = categoryManager,
                                scheduleAdapter = recurringScheduleAdapter,
                                recurringItemId = selectedRecurringItemId?.let(::RecurringItemId),
                                expensesOnly = userSettings.expensesOnly,
                                monthlyDraft = monthlyDraft?.toActivityDraft(),
                                notificationsAvailable = notificationsAvailable,
                                onEnableNotifications = ::enableNotifications,
                                onOpenNotificationSettings = ::openNotificationSettings,
                                onChanged = {
                                    vectorintApplication.refreshReminders()
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                    destination = if (monthlyDraft == null) AppDestination.RECURRING_ITEMS else activityReturnDestination
                                    monthlyDraft = null
                                },
                                onBack = {
                                    destination = if (monthlyDraft == null) AppDestination.RECURRING_ITEMS else AppDestination.ADD_ACTIVITY
                                    monthlyDraft = null
                                },
                            )
                    }
                }
                MainViewScaffold(
                    selectedView =
                        when {
                            destination == AppDestination.EDIT_ACTIVITY -> editReturnDestination.mainView(activityReturnDestination)
                            monthlyDraft != null && destination == AppDestination.ADD_RECURRING_ITEM ->
                                activityReturnDestination.mainView(activityReturnDestination)
                            else -> destination.mainView(activityReturnDestination)
                        },
                    onViewSelected = { selectedView ->
                        showSettings = false
                        monthlyDraft = null
                        if (selectedView == MainView.HOME) selectedHomeMonthOffset = 0
                        destination = selectedView.toAppDestination()
                    },
                    onOpenAbout = { showAbout = true },
                    onOpenSettings = { showSettings = true },
                    content = {
                        if (showSettings) {
                            SettingsRoute(
                                editor = settingsEditor,
                                autoBackupEditor = autoBackupSettingsEditor,
                                backupDocumentService = backupDocumentService,
                                language = currentAppLanguage(),
                                onLanguageChange = { language ->
                                    applyAppLanguage(language)
                                    vectorintApplication.refreshWidgets()
                                },
                                onSaved = {
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                },
                                onRestored = {
                                    vectorintApplication.refreshReminders()
                                    vectorintApplication.refreshWidgets()
                                    reloadKey++
                                    selectedHomeMonthOffset = 0
                                    selectedOverviewMonthOffset = 0
                                    (listOf(AppDestination.ACTIVITY_HISTORY, AppDestination.OVERVIEW, AppDestination.TRENDS)).forEach {
                                        screenState.removeState(it.name)
                                    }
                                    overviewAccount = null
                                    overviewTags = arrayListOf()
                                    trendAccount = null
                                    trendCategory = null
                                    trendTags = arrayListOf()
                                    monthlyDraft = null
                                    destination = AppDestination.HOME
                                    showSettings = false
                                },
                                onOpenAbout = { showAbout = true },
                                onOpenCategories = { showCategories = true },
                                onBack = { showSettings = false },
                            )
                        } else {
                            screenState.SaveableStateProvider(destination.name) { destinationContent() }
                        }
                    },
                )
                if (showCategories) {
                    CategoryManagementDialog(categoryManager) {
                        showCategories = false
                        reloadKey++
                    }
                }
                if (showAbout) {
                    AboutDialog(onDismiss = { showAbout = false })
                }
            }
        }
        vectorintApplication.requestAutomaticBackup(AutoBackupTrigger.APP_START)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingReminderItemId = reminderItemIdFrom(intent)
        pendingQuickAddRequest = consumeQuickAddRequestFrom(intent)
    }

    override fun onResume() {
        super.onResume()
        resumeGeneration++
        val vectorintApplication = application as VectorintApplication
        notificationsAvailable = vectorintApplication.notificationsAllowed()
        vectorintApplication.refreshReminders()
        vectorintApplication.refreshWidgets()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            (application as VectorintApplication).requestAutomaticBackup(AutoBackupTrigger.APP_BACKGROUND)
        }
    }

    private fun enableNotifications() {
        val vectorintApplication = application as VectorintApplication
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            vectorintApplication.notificationPermissionGateway.runtimePermissionRequired()
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsAvailable = vectorintApplication.notificationsAllowed()
            vectorintApplication.refreshReminders()
        }
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            },
        )
    }
}

internal fun reminderItemIdFrom(intent: Intent?): String? =
    intent
        ?.takeIf { it.action == REMINDER_INTENT_ACTION }
        ?.getStringExtra(REMINDER_ITEM_ID_EXTRA)
        ?.trim()
        ?.takeIf(String::isNotEmpty)

internal fun quickAddRequestedFrom(intent: Intent?): Boolean = intent?.action == QUICK_ADD_INTENT_ACTION

internal fun consumeQuickAddRequestFrom(intent: Intent?): Boolean {
    if (!quickAddRequestedFrom(intent)) return false
    intent?.action = null
    return true
}

private enum class AppDestination {
    HOME,
    OVERVIEW,
    TRENDS,
    ACCOUNTS,
    ADD_ACTIVITY,
    ACTIVITY_HISTORY,
    EDIT_ACTIVITY,
    RECURRING_ITEMS,
    ADD_RECURRING_ITEM,
    EDIT_RECURRING_ITEM,
}

private fun AppDestination.mainView(activityReturnDestination: AppDestination): MainView =
    when (this) {
        AppDestination.HOME,
        AppDestination.ACCOUNTS,
        AppDestination.RECURRING_ITEMS,
        AppDestination.ADD_RECURRING_ITEM,
        AppDestination.EDIT_RECURRING_ITEM,
        -> MainView.HOME

        AppDestination.ACTIVITY_HISTORY,
        AppDestination.EDIT_ACTIVITY,
        -> MainView.HISTORY

        AppDestination.OVERVIEW, AppDestination.TRENDS -> MainView.OVERVIEW

        AppDestination.ADD_ACTIVITY ->
            if (activityReturnDestination == AppDestination.ACTIVITY_HISTORY) MainView.HISTORY else MainView.HOME
    }

private fun MainView.toAppDestination(): AppDestination =
    when (this) {
        MainView.HOME -> AppDestination.HOME
        MainView.HISTORY -> AppDestination.ACTIVITY_HISTORY
        MainView.OVERVIEW -> AppDestination.OVERVIEW
    }

@Composable
private fun reportFilterOptions(
    loader: OverviewStateLoader,
    reloadKey: Int,
    resumeGeneration: Int,
): ExpenseFilterOptions {
    val options by produceState(ExpenseFilterOptions(), reloadKey, resumeGeneration) {
        value =
            try {
                loader.loadFilterOptions()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                ExpenseFilterOptions()
            }
    }
    return options
}

private fun OneOffActivityDraft.toBundle(): Bundle =
    Bundle().apply {
        putString("name", name)
        putString("amount", amount)
        putString("account", accountId.value)
        putString("direction", direction.name)
        putString("date", date.toString())
        putString("category", categoryId?.value)
        putStringArrayList("tags", ArrayList(tags.map(Tag::value)))
    }

private fun Bundle.toActivityDraft(): OneOffActivityDraft =
    OneOffActivityDraft(
        name = checkNotNull(getString("name")),
        amount = checkNotNull(getString("amount")),
        accountId = AccountId(checkNotNull(getString("account"))),
        direction = Direction.valueOf(checkNotNull(getString("direction"))),
        date = LocalDate.parse(checkNotNull(getString("date"))),
        categoryId = getString("category")?.let(::CategoryId),
        tags = getStringArrayList("tags").orEmpty().map(::Tag).toSet(),
    )
