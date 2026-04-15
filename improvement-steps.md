# TrackApp — Detailed Improvement Steps

This document contains the full implementation plan for all 22 improvements from `improvements.md`,
organized into phases with architecture-first priority and Compose migration strategy.

---

## Critical Bugs to Fix First (Pre-Phase)

Before any improvements, these must be addressed:

1. **Missing Service declaration** — `UsageTrackerService` is started with `startForegroundService()` but has no `<service>` entry in `AndroidManifest.xml`. This will crash on Android 8+.
2. **Missing foreground notification** — `UsageTrackerService` never calls `startForeground()`, causing `ForegroundServiceDidNotStartInTimeException`.
3. **Double `setContentView`** in `TaskActivity.kt` (called on lines 39 and 42).

---

## Phase 0: Project Foundation

**Goal:** Set up Compose, Room, ViewModel, and WorkManager foundations so all subsequent features build on solid architecture.

### 0.1 — Compose Setup & Theme System

| Aspect | Detail |
|---|---|
| **What** | Add Compose dependencies, create a unified theme (`TrackAppTheme`), define the color/typography system |
| **Why first** | Every screen migration and every new UI feature depends on having a Compose theme in place |
| **Steps** | 1. Add Compose BOM, Material3, Compose Navigation dependencies to `composeApp/build.gradle.kts` 2. Create `TrackAppTheme` with light/dark `ColorScheme` matching existing `colors.xml` 3. Create `Type.kt` with the typography hierarchy from improvement 3.5 (Headline, Subtitle, Body, Caption) 4. Create `Theme.kt` that reads `isDarkTheme` from `SharedPrefsManager` and applies the right scheme 5. Add `ComposeView` interop helper for gradual migration 6. Set up `NavController` skeleton for Compose Navigation |
| **Files create** | `Theme.kt`, `Color.kt`, `Type.kt`, `TrackAppTheme.kt`, `Navigation.kt` |
| **Files modify** | `composeApp/build.gradle.kts`, all Activity `onCreate()` to wrap in `setContent { TrackAppTheme { ... } }` |

### 0.2 — Room Database Migration

| Aspect | Detail |
|---|---|
| **What** | Replace `SQLiteOpenHelper` with Room (improvement 4.3) |
| **Why first** | ViewModels, WorkManager, and all feature DAOs depend on Room |
| **Steps** | 1. Add Room dependencies (runtime, ktx, KSP compiler) to `build.gradle.kts` 2. Annotate `Session` and `Task` as `@Entity` with `@PrimaryKey` 3. Convert `SessionDao` and `TaskDao` from raw SQLite to Room `@Dao` interfaces with `@Query`, `@Insert`, `@Update`, `@Delete` 4. Create `TrackAppDatabase` extending `RoomDatabase` with `@Database(entities = [Session::class, Task::class], version = 3)` 5. Add migration from v2 → v3 (or use `fallbackToDestructiveMigration` during development) 6. Replace all `SQLiteDatabase` calls in DAOs and Repositories with Room DAO calls 7. Return `Flow<List<Task>>` from `TaskDao.getAll()` for reactive UI |
| **Files create** | `TrackAppDatabase.kt`, `SessionEntity.kt` (Room-annotated), `TaskEntity.kt` (Room-annotated), Room DAO interfaces |
| **Files modify** | `AppDatabase.kt` → replace, `SessionDao.kt` → convert, `TaskDao.kt` → convert, all Repositories, `build.gradle.kts` |
| **Note** | Keep existing table schemas identical to avoid data loss. New tables (goals, streaks, app_groups, etc.) will be added in later phases. |

### 0.3 — ViewModel Pattern

| Aspect | Detail |
|---|---|
| **What** | Migrate state from Activities to ViewModels (improvement 4.2) |
| **Why first** | Compose UI state management requires ViewModels; also fixes rotation bugs |
| **Steps** | 1. Add `lifecycle-viewmodel-compose` dependency 2. Create `HomeViewModel` — holds app list (`StateFlow<List<AppUsage>>`), loading/error state 3. Create `DetailViewModel` — holds app detail stats, selected time frame 4. Create `InsightsViewModel` — holds insights data, chart data, time frame selection 5. Create `TasksViewModel` — holds task list (`StateFlow<List<Task>>`), filter/sort state 6. Move all repository calls into ViewModels, expose results as `StateFlow` 7. In Compose screens, collect state via `collectAsStateWithLifecycle()` |
| **Files create** | `HomeViewModel.kt`, `DetailViewModel.kt`, `InsightsViewModel.kt`, `TasksViewModel.kt` |
| **Files modify** | All Activity classes (slim down to just Compose `setContent { }` + navigation) |

### 0.4 — WorkManager for Limit Checks

| Aspect | Detail |
|---|---|
| **What** | Replace `UsageTrackerService` polling with WorkManager (improvement 4.4) |
| **Why first** | Fixes the service crash bug and is required before Focus Mode and Reminders can work reliably |
| **Steps** | 1. Add `work-runtime-ktx` dependency 2. Create `LimitCheckWorker` extending `CoroutineWorker` — replicates `UsageTrackerService.checkTimeLimits()` logic 3. Schedule `PeriodicWorkRequest` every 15 minutes with `ExistingPeriodicWorkPolicy.KEEP` 4. Create `BootReceiver` for `BOOT_COMPLETED` to reschedule after reboot 5. Remove `UsageTrackerService` and its foreground service logic 6. Remove `startForegroundService()` calls from `MainActivity` 7. Register `BootReceiver` in manifest, remove old service declaration (which is missing anyway) |
| **Files create** | `LimitCheckWorker.kt`, `BootReceiver.kt` |
| **Files modify** | `AndroidManifest.xml`, `MainActivity.kt`, `build.gradle.kts`, remove `UsageTrackerService.kt` |

### 0.5 — Async Data Loading with Shimmer

| Aspect | Detail |
|---|---|
| **What** | Move all DB and usage queries off the main thread + add shimmer placeholders (improvement 4.1) |
| **Depends on** | 0.2 (Room), 0.3 (ViewModel) |
| **Steps** | 1. All ViewModel methods already run in `viewModelScope` with `Dispatchers.IO` — verify every repo call is dispatched 2. In Compose screens, show `shimmer` placeholder UI while `isLoading == true` 3. Use custom `Modifier.shimmer()` for Compose shimmer effect 4. Add error state UI with retry button in each screen 5. Wrap `UsageStatsManager` queries (which must run on main thread) in `withContext(Dispatchers.IO)` by copying data first |
| **Files create** | `ShimmerModifier.kt`, Compose placeholder composables |
| **Files modify** | All ViewModels, all Compose screens |

---

## Phase 1: Compose Screen Migration

**Goal:** Migrate every screen from XML to Compose, one at a time, with minimal behavioral changes. This creates the canvas for all UI improvements.

### 1.1 — Navigation Scaffold

| Aspect | Detail |
|---|---|
| **What** | Set up Compose Navigation with bottom nav bar (improvement 3.6) as the top-level shell |
| **Steps** | 1. Create `bottom_nav_menu.xml` with Home, Insights, Tasks items (and Settings accessible from toolbar) 2. Create `MainActivity` Compose shell with `Scaffold` + `BottomNavigation` + `NavController` 3. Create `HomeScreen`, `InsightsScreen`, `TasksScreen` as `@Composable` destinations 4. Remove `DrawerLayout` and `NavigationView` from `activity_main.xml` 5. Settings accessible via toolbar gear icon → `SettingsScreen` 6. Animate transitions with `AnimatedNavHost` |
| **Files create** | `Navigation.kt`, `BottomNavBar.kt`, `HomeScreen.kt`, `InsightsScreen.kt`, `TasksScreen.kt`, `SettingsScreen.kt` |
| **Files modify** | `MainActivity.kt` (replace XML inflation with Compose) |
| **Files remove** | `drawer_menu.xml`, `nav_header.xml` |

### 1.2 — Home Screen (Compose + Card-Based Layout)

| Aspect | Detail |
|---|---|
| **What** | Migrate home screen to Compose and add card-based layout (combines migration + improvement 3.2) |
| **Steps** | 1. Create `HomeScreen` composable consuming `HomeViewModel.uiState` 2. Create `AppUsageCard` composable with Material3 Card — app icon, name, time, sparkline (mini LineChart), progress ring 3. Create `ProgressRingView` composable (improvement 3.7) — circular progress for limit % — green < 70%, yellow 70-90%, red > 90% 4. Compose `LazyColumn` with `AppUsageCard` items, `pullToRefresh` support 5. Empty state with illustration (improvement 3.4) 6. Staggered entrance animation via `LazyListScope.item` + `AnimatedVisibility` 7. Wire `HomeViewModel` data loading with `collectAsStateWithLifecycle()` |
| **Files create** | `HomeScreen.kt`, `AppUsageCard.kt`, `ProgressRing.kt`, `EmptyState.kt` |

### 1.3 — Insights Screen (Compose)

| Aspect | Detail |
|---|---|
| **What** | Migrate insights to Compose |
| **Steps** | 1. Create `InsightsScreen` consuming `InsightsViewModel.uiState` 2. Compose `BarChart` card using MPAndroidChart wrapped in `AndroidView` (or use Vico/Y Charts Compose library) 3. Highlight cards as Compose `Row` of `StatCard` composables 4. Empty state illustration |
| **Files create** | `InsightsScreen.kt`, `StatCard.kt` |

### 1.4 — Tasks Screen (Compose + Swipe Actions)

| Aspect | Detail |
|---|---|
| **What** | Migrate tasks to Compose with swipe actions (combines migration + improvement 3.9) |
| **Steps** | 1. Create `TasksScreen` consuming `TasksViewModel.uiState` 2. Create `TaskItem` composable with `SwipeToDismiss` (built-in Compose Material3) — left = delete with Snackbar undo, right = toggle complete 3. Category filter chips (`FilterChip` row), sort chips 4. Add task dialog as `AlertDialog` composable 5. Empty state illustration |
| **Files create** | `TasksScreen.kt`, `TaskItem.kt`, `AddTaskDialog.kt` |

### 1.5 — App Detail Screen (Compose)

| Aspect | Detail |
|---|---|
| **What** | Migrate app detail to Compose |
| **Steps** | 1. Create `DetailScreen` consuming `DetailViewModel.uiState` 2. Line chart in `AndroidView` wrapper or Compose chart library 3. Time cards, limit cards, session list as Compose composables 4. Time limit dialog as Compose `AlertDialog` |
| **Files create** | `DetailScreen.kt`, `LimitCard.kt`, `TimeCard.kt`, `SetLimitDialog.kt` |

### 1.6 — Settings & App Selection Screens (Compose)

| Aspect | Detail |
|---|---|
| **What** | Migrate remaining screens |
| **Steps** | 1. `SettingsScreen` — dark theme toggle, future settings 2. `AppSelectionScreen` — search bar + `LazyColumn` of selectable apps |
| **Files create** | `SettingsScreen.kt`, `AppSelectionScreen.kt` |

---

## Phase 2: Data & Visualization Features (Improvements 1.1-1.6)

All built on Compose + Room + ViewModel foundation.

### 2.1 — Weekly/Monthly Trend Charts (Improvement 1.1)

| Aspect | Detail |
|---|---|
| **What** | Line/area chart with time frame selectors |
| **Compose approach** | Use Vico or YCharts Compose library for `LineChart`, or wrap MPAndroidChart in `AndroidView` |
| **Steps** | 1. Add `TimeFrame` chip selectors (1W, 2W, 1M) to `InsightsScreen` 2. In `InsightsViewModel`, add `getUsageStats(startTime, endTime)` query for selected range 3. Aggregate foreground time per day using `Calendar` day buckets 4. Create `TrendChart` composable with gradient fill and cubic bezier 5. Let users toggle between bar chart and line chart based on time frame |
| **Files create** | `TrendChart.kt`, `TimeFrameSelector.kt` |
| **Files modify** | `InsightsViewModel.kt`, `InsightsScreen.kt`, `UsageStatsRepository.kt` |

### 2.2 — Category Breakdown Donut Chart (Improvement 1.2)

| Aspect | Detail |
|---|---|
| **What** | Donut chart showing app categories |
| **Steps** | 1. Create `AppCategory` enum (`SOCIAL`, `PRODUCTIVITY`, `ENTERTAINMENT`, `NEWS`, `GAMES`, `OTHER`) 2. Create `category_mapping.xml` mapping package name prefixes to categories 3. Add `getCategory(packageName)` to `InstalledAppsRepository` 4. In `InsightsViewModel`, group apps by category and sum `foregroundMs` 5. Create `CategoryDonutChart` composable (use Compose Canvas `drawArc` or a chart library) 6. Center label showing total time |
| **Files create** | `AppCategory.kt`, `CategoryDonutChart.kt`, `category_mapping.xml`, `category_colors.xml` |
| **Files modify** | `InstalledAppsRepository.kt`, `InsightsViewModel.kt`, `InsightsScreen.kt` |

### 2.3 — Usage Heatmap (Improvement 1.3)

| Aspect | Detail |
|---|---|
| **What** | GitHub-style contribution heatmap for daily usage intensity |
| **Steps** | 1. Create `HeatmapComposable` using Compose Canvas — draws 7-row x N-week grid 2. Each cell colored by total foreground time that day (green scale) 3. `InsightsViewModel` queries 90-180 days of aggregated data 4. Horizontal scroll via `Modifier.horizontalScroll()` 5. Tap on cell -> navigation to day breakdown (future) |
| **Files create** | `UsageHeatmap.kt` |
| **Files modify** | `InsightsViewModel.kt`, `InsightsScreen.kt` |

### 2.4 — Streaks & Goals (Improvement 1.4)

| Aspect | Detail |
|---|---|
| **What** | Daily usage goals and streak tracking |
| **Depends on** | Phase 0.2 (Room) |
| **Steps** | 1. Add `goals` and `streaks` tables to Room: `Goal(id, type, targetMinutes, isDaily)`, `Streak(id, goalId, currentStreak, longestStreak, lastDate)` 2. Create `GoalDao` and `StreakDao` with CRUD + reactive `Flow` 3. `LimitCheckWorker` now also checks if daily goals are met and updates streaks 4. Create `GoalsSection` composable at top of Insights — current streak with fire icon, 7-day circle indicator 5. Create `SetGoalDialog` composable (similar to set-time-limit dialog) 6. Database migration v3 -> v4 |
| **Files create** | `Goal.kt`, `GoalDao.kt`, `Streak.kt`, `StreakDao.kt`, `GoalsSection.kt`, `SetGoalDialog.kt` |
| **Files modify** | `TrackAppDatabase.kt` (add entities, bump version), `LimitCheckWorker.kt`, `InsightsScreen.kt` |

### 2.5 — Week-over-Week Comparison (Improvement 1.5)

| Aspect | Detail |
|---|---|
| **What** | Percentage change arrows for each metric |
| **Steps** | 1. Add `getComparisonData(periodDays: Int)` to `UsageStatsRepository` returning current vs previous period buckets 2. In `InsightsViewModel`, calculate delta percentages for total time, most-used-app time, launch count 3. Create `ComparisonCard` composable with up/down arrows (green down = decrease = good, red up = increase = bad) and percentage 4. Place between chart and highlights section 5. Chip toggle for "vs last week" / "vs yesterday" |
| **Files create** | `ComparisonCard.kt` |
| **Files modify** | `UsageStatsRepository.kt`, `InsightsViewModel.kt`, `InsightsScreen.kt` |

### 2.6 — Focus Score (Improvement 1.6)

| Aspect | Detail |
|---|---|
| **What** | 0-100 composite daily focus score |
| **Depends on** | 2.2 (categories needed for productivity ratio), 2.4 (goals needed for limits-met calculation) |
| **Steps** | 1. Define score formula in `FocusScoreCalculator`: `(timeLimitsMet x 40) + (productivityRatio x 50) - min(switches x 0.5, 10)`, clamped 0-100 2. Create `FocusScoreRing` composable that draws an animated arc using Compose Canvas + `rememberInfiniteTransition` / `animateFloatAsState` 3. Compute score in `InsightsViewModel` 4. Hero element at top of `InsightsScreen` 5. Animate entry with `animateFloatAsState` |
| **Files create** | `FocusScoreCalculator.kt`, `FocusScoreRing.kt` |
| **Files modify** | `InsightsViewModel.kt`, `InsightsScreen.kt` |

---

## Phase 3: Productivity Features (Improvements 2.1-2.7)

### 3.1 — Focus Mode / DND (Improvement 2.1)

| Aspect | Detail |
|---|---|
| **What** | One-tap focus session that suppresses notifications from selected apps |
| **Steps** | 1. Create `FocusModeScreen` composable with duration picker (15/30/45/60 min) and app selection checklist 2. Start a foreground `FocusModeService` with countdown timer + ongoing notification 3. Request `ACCESS_NOTIFICATION_POLICY` permission for DND 4. `LimitCheckWorker` skips limit notifications for focus-selected apps while focus is active 5. Add "Focus" FAB on home screen 6. Save focus sessions in Room `focus_sessions` table |
| **Files create** | `FocusModeScreen.kt`, `FocusModeService.kt`, `FocusSession.kt`, `FocusSessionDao.kt` |
| **Files modify** | `HomeScreen.kt`, `AndroidManifest.xml`, `LimitCheckWorker.kt`, `TrackAppDatabase.kt` |

### 3.2 — App Groups (Improvement 2.2)

| Aspect | Detail |
|---|---|
| **What** | User-defined app groups with aggregate view and group-level limits |
| **Depends on** | Room (Phase 0.2) |
| **Steps** | 1. Add `app_groups` and `app_group_mapping` tables to Room 2. Create `AppGroupDao` with CRUD + `getAppsForGroup(groupId)` 3. Create `GroupsSection` composable on home screen — group cards with total time, limit status 4. Create `CreateGroupDialog` composable for creating groups with color picker 5. Long-press on app -> "Add to group" context menu 6. Store group-level limits in `SharedPrefsManager` (or Room) 7. `LimitCheckWorker` checks group limits alongside per-app limits |
| **Files create** | `AppGroup.kt`, `AppGroupDao.kt`, `GroupsSection.kt`, `CreateGroupDialog.kt` |
| **Files modify** | `HomeScreen.kt`, `LimitCheckWorker.kt`, `SharedPrefsManager.kt`, `TrackAppDatabase.kt` |

### 3.3 — In-App Reminders / Threshold Alerts (Improvement 2.3)

| Aspect | Detail |
|---|---|
| **What** | "You've used X for 30 min" reminders before hitting hard limit |
| **Steps** | 1. Add `reminders_enabled` and `reminder_interval_minutes` to per-app settings in `SharedPrefsManager` 2. In `LimitCheckWorker`, after checking hard limit, also check if usage has crossed reminder threshold (default 50% of limit) 3. Send softer "reminder" notification via separate `CHANNEL_REMINDERS` with lower priority 4. Track which threshold has been reminded via `SharedPrefsManager` 5. Reset reminder flags daily alongside limit flags 6. Add reminder toggle in set-limit dialog |
| **Files create** | None (modify existing) |
| **Files modify** | `LimitCheckWorker.kt`, `NotificationHelper.kt`, `SharedPrefsManager.kt`, `SetLimitDialog.kt`, `strings.xml` |

### 3.4 — Weekly Digest Notification (Improvement 2.4)

| Aspect | Detail |
|---|---|
| **What** | Sunday evening summary notification |
| **Depends on** | Phase 0.4 (WorkManager already set up) |
| **Steps** | 1. Create `WeeklyDigestWorker` extending `CoroutineWorker` that queries weekly stats 2. Build summary: total screen time, most used app, goals met, focus score 3. Post `BigTextStyle` notification via `NotificationHelper` 4. Schedule as `PeriodicWorkRequest` weekly at Sunday 20:00 5. Add toggle in `SettingsScreen` for "Weekly digest" 6. Register in `TrackApp.onCreate()` |
| **Files create** | `WeeklyDigestWorker.kt` |
| **Files modify** | `SettingsScreen.kt`, `SharedPrefsManager.kt`, `TrackApp.kt`, `strings.xml`, `AndroidManifest.xml` |

### 3.5 — Export Data (CSV/PDF) (Improvement 2.5)

| Aspect | Detail |
|---|---|
| **What** | Export usage history to CSV or PDF |
| **Steps** | 1. Create `ExportScreen` composable with format picker (CSV/PDF) and date range selector 2. CSV: `StringBuilder` format rows, write to `Downloads/` via `MediaStore` (Android 10+) or `getExternalFilesDir()` (older) 3. PDF: Use Android `PdfDocument` API 4. Share via `Intent.ACTION_SEND` + `FileProvider` 5. Declare `FileProvider` in manifest 6. Access from Settings or navigation menu |
| **Files create** | `ExportScreen.kt`, `file_paths.xml` |
| **Files modify** | `Navigation.kt`, `AndroidManifest.xml`, `strings.xml` |

### 3.6 — Task <-> App Linking (Improvement 2.6)

| Aspect | Detail |
|---|---|
| **What** | Link a task to an app; productive time counts as task progress |
| **Depends on** | Room (Phase 0.2) |
| **Steps** | 1. Add `linkedPackageName` column to `tasks` table (Room migration v4 -> v5) 2. Add "App" chip selector in `AddTaskDialog` showing tracked apps 3. On `TasksScreen`, show progress bar on linked tasks (time used / target) 4. When progress reaches 100%, auto-mark task complete + congratulations notification 5. Compute progress in `TasksViewModel` by joining with usage data |
| **Files modify** | `Task.kt`, `TaskDao.kt`, `TasksViewModel.kt`, `TasksScreen.kt`, `AddTaskDialog.kt`, `TrackAppDatabase.kt` |

### 3.7 — Pomodoro Timer (Improvement 2.7)

| Aspect | Detail |
|---|---|
| **What** | 25-min focus timer that pauses tracking for leisure apps |
| **Steps** | 1. Create `PomodoroScreen` composable with circular countdown animation, start/pause/reset 2. Create `PomodoroService` foreground service with `CountDownTimer` 3. Ongoing notification showing remaining time 4. `LimitCheckWorker` checks `isPomodoroActive()` and skips leisure app limits 5. After 25 min: notification sound + "Take a 5-min break" notification 6. Store sessions in Room `pomodoro_sessions` table 7. Daily count badge on home screen |
| **Files create** | `PomodoroScreen.kt`, `PomodoroService.kt`, `PomodoroSession.kt`, `PomodoroSessionDao.kt` |
| **Files modify** | `Navigation.kt`, `HomeScreen.kt`, `LimitCheckWorker.kt`, `SharedPrefsManager.kt`, `TrackAppDatabase.kt`, `AndroidManifest.xml` |

---

## Phase 4: UI & Style Polish (Improvements 3.1, 3.3-3.10)

Note: 3.2 (card layout), 3.5 (typography), 3.6 (bottom nav), 3.7 (progress rings), and 3.9 (swipe actions) are already implemented during Phase 1 Compose migration.

### 4.1 — Per-Category Color Coding (Improvement 3.1)

| Aspect | Detail |
|---|---|
| **What** | Consistent category colors across charts, cards, and chips |
| **Depends on** | 2.2 (AppCategory enum already created) |
| **Steps** | 1. Define `category_colors.xml` string-array with hex colors 2. In Compose theme, create `CategoryColors` map from `AppCategory -> Color` 3. In `AppUsageCard`, tint icon background or add colored left border using `categoryColor` 4. In insights charts, use per-bar colors matching category 5. In `TaskItem`, tint category chip with category color 6. In limit card, tint progress/remaining text with category color |
| **Files create** | `CategoryColors.kt` |
| **Files modify** | `AppUsageCard.kt`, `InsightsScreen.kt` (chart), `TaskItem.kt`, `LimitCard.kt` |

### 4.2 — Animations & Micro-Interactions (Improvement 3.3)

| Aspect | Detail |
|---|---|
| **What** | Lottie animations + Compose animations for key moments |
| **Steps** | 1. Add Lottie Compose dependency (`com.airbnb.android:lottie-compose`) 2. Add Lottie JSONs to `res/raw/`: checkmark, fire, confetti 3. In `TaskItem`, play `LottieAnimation` on task completion 4. In `FocusScoreRing`, animate arc entry with `animateFloatAsState` 5. When daily limit hit, show full-screen `LottieAnimation` overlay for 1.5s 6. Add `LayoutAnimation` equivalent: `LazyColumn` staggered entrance via `AnimatedVisibility` + `fadeIn()` + `slideInVertically()` |
| **Files create** | Lottie JSONs in `res/raw/` |
| **Files modify** | `build.gradle.kts`, `TaskItem.kt`, `FocusScoreRing.kt`, `LimitCheckWorker.kt` (or notification flow), `HomeScreen.kt` |

### 4.3 — Illustrated Empty States (Improvement 3.4)

| Aspect | Detail |
|---|---|
| **What** | SVG illustrations for empty states |
| **Steps** | 1. Create 3 vector drawables: `ic_empty_apps.xml`, `ic_empty_tasks.xml`, `ic_empty_insights.xml` 2. Use in Compose `EmptyState` composable with `Image(painter = vectorResource(...))` 3. Tint with `MaterialTheme.colorScheme.primary` 4. Add subtle `scale` animation via `rememberInfiniteTransition` when visible |
| **Files create** | `ic_empty_apps.xml`, `ic_empty_tasks.xml`, `ic_empty_insights.xml` in `res/drawable/` |
| **Files modify** | `EmptyState.kt` |

### 4.4 — Charts — Gradient Fills & Rounded Bars (Improvement 3.8)

| Aspect | Detail |
|---|---|
| **What** | Gradient fills and rounded corners on charts |
| **Steps** | 1. In `TrendChart` composable (or `AndroidView` MPAndroidChart wrapper), add gradient fill to line data set 2. Enable rounded bar corners in bar chart via `setRoundedBarRadius(4f)` 3. Match chart background to surface color instead of hardcoded dark 4. Add entry animations: `animateXY(800, 800)` |
| **Files modify** | `InsightsScreen.kt` (chart composables), `DetailScreen.kt` (chart composable) |

### 4.5 — Onboarding Flow (Improvement 3.10)

| Aspect | Detail |
|---|---|
| **What** | 3-screen walkthrough before permission request |
| **Steps** | 1. Create `OnboardingScreen` composable with `HorizontalPager` and 3 pages 2. Page 1: "Track your screen time" + illustration 3. Page 2: "Set limits & get reminders" + illustration 4. Page 3: "Stay organized with tasks" + "Get Started" button 5. Page indicators (dots) at bottom 6. In `MainActivity.onCreate()`, check `SharedPrefsManager.isOnboarded()` — if false, navigate to onboarding 7. After last page, set `isOnboarded = true` and request permissions |
| **Files create** | `OnboardingScreen.kt`, `OnboardingPage.kt` |
| **Files modify** | `SharedPrefsManager.kt` (add `isOnboarded`), `Navigation.kt`, `strings.xml` |

---

## Phase 5: Home Screen Widget (Improvement 4.5)

### 5.1 — Home Screen Widget

| Aspect | Detail |
|---|---|
| **What** | Widget showing today's top 3 apps + total screen time |
| **Steps** | 1. Create `TrackAppWidget` extending `AppWidgetProvider` 2. Define `track_app_widget_info.xml` in `res/xml/` 3. Create `track_app_widget.xml` layout with 3 rows for app names + times + total header 4. In `onUpdate()`, query `UsageStatsRepository.getTodayUsageStats()`, take top 3 5. Populate `RemoteViews` and `updateAppWidget()` 6. Add clickable items that open `MainActivity` via `PendingIntent` 7. Register in `AndroidManifest.xml` 8. Add "Add widget" hint in onboarding |
| **Files create** | `TrackAppWidget.kt`, `track_app_widget_info.xml`, `track_app_widget.xml` |
| **Files modify** | `AndroidManifest.xml`, `strings.xml` |

---

## Dependency Graph

```
Phase 0.1 (Compose Theme) ──────────────────────────────┐
Phase 0.2 (Room) ────────────────────────────────────────┤
Phase 0.3 (ViewModel) ── depends on 0.2 ────────────────┤
Phase 0.4 (WorkManager) ── independent ─────────────────┤
Phase 0.5 (Async/Shimmer) ── depends on 0.2, 0.3 ──────┤
                                                          │
Phase 1 (Screen Migration) ── depends on 0.1-0.5 ───────┤
                                                          │
Phase 2.1-2.3 (Charts) ── depends on Phase 1 ───────────┤
Phase 2.4 (Streaks/Goals) ── depends on 0.2, 1.1 ──────┤
Phase 2.5 (Comparison) ── depends on 1.3 ───────────────┤
Phase 2.6 (Focus Score) ── depends on 2.2, 2.4 ─────────┤
                                                          │
Phase 3.1 (Focus Mode) ── depends on 0.4, 1.2 ──────────┤
Phase 3.2 (App Groups) ── depends on 0.2 ───────────────┤
Phase 3.3 (Reminders) ── depends on 0.4 ────────────────┤
Phase 3.4 (Weekly Digest) ── depends on 0.4 ────────────┤
Phase 3.5 (Export) ── depends on 1.6 ───────────────────┤
Phase 3.6 (Task<->App) ── depends on 0.2 ───────────────┤
Phase 3.7 (Pomodoro) ── depends on 0.4, 1.2 ───────────┤
                                                          │
Phase 4 (UI Polish) ── depends on Phase 1, 2.2 ──────────┤
Phase 5 (Widget) ── depends on Phase 0.2 ────────────────┘
```

---

## Implementation Priority Summary

| Priority | Phase | Estimated Effort |
|---|---|---|
| **P0** | Critical bug fixes (service crash, double setContentView) | 0.5 day |
| **P0** | Phase 0.1-0.4: Compose, Room, ViewModel, WorkManager | 5-7 days |
| **P0** | Phase 0.5: Async/shimmer | 1-2 days |
| **P1** | Phase 1: Screen migration to Compose | 5-7 days |
| **P1** | Phase 2: Data & Viz features | 7-10 days |
| **P2** | Phase 3: Productivity features | 7-10 days |
| **P2** | Phase 4: UI polish | 3-5 days |
| **P3** | Phase 5: Widget | 1-2 days |

**Total estimated effort: 30-45 days of development**