# TrackApp — Improvements & Implementation Guide

This document outlines planned enhancements across data/visualizations, productivity features, UI/style, and architecture. Each item includes concrete implementation steps.

---

## 1. Data & Visualizations

### 1.1 Weekly / Monthly Trend Charts

Show usage over the past 7 or 30 days per app on the Insights screen as a line or area chart.

**Steps:**

1. Add `TimeFrame` chip selectors (1W, 2W, 1M) to the Insights screen above the bar chart
2. In `InsightsActivity`, query `UsageStatsRepository.getUsageStats(startTime, endTime)` for the selected range
3. Aggregate foreground time per day using `Calendar` day buckets
4. Use the existing MPAndroidChart `LineChart` with `LineDataSet` and cubic bezier mode, replacing the current `BarChart`
5. Add a second `LineChart` below the bar chart or replace it conditionally based on the selected time frame
6. Style with gradient fill (`setDrawFilled(true)`, `Fill` with alpha) and smooth corners

**Files to modify:** `InsightsActivity.kt`, `activity_insights.xml`, `UsageStatsRepository.kt`

---

### 1.2 Category Breakdown (Donut / Pie Chart)

Split total screen time by app category (Social, Productivity, Entertainment, etc.) as a donut chart.

**Steps:**

1. Create `AppCategory` enum and a `category_mapping.xml` resource that maps package name prefixes to categories
2. Add a `getCategory(packageName)` method in `InstalledAppsRepository` that checks the mapping (fallback to "Other")
3. In `InsightsActivity`, group tracked apps by category and sum their `foregroundMs`
4. Add MPAndroidChart `PieChart` to `activity_insights.xml` below the "Highlights" section
5. Create `PieDataSet` with category totals, assign per-category colors from a `category_colors` resource array
6. Style as a donut (set `holeRadius`, `transparentCircleRadius`) with a center label showing total time

**Files to create:** `AppCategory.kt`, `category_colors.xml`  
**Files to modify:** `InsightsActivity.kt`, `activity_insights.xml`, `InstalledAppsRepository.kt`

---

### 1.3 Usage Heatmap (Calendar-Style Grid)

A contribution-graph style calendar showing daily usage intensity, like GitHub's contribution graph.

**Steps:**

1. Create a custom `HeatmapView` extending `View` that draws a 7-row (Mon–Sun) × N-column (weeks) grid
2. Each cell color intensity maps to total foreground time for that day (green scale: light = low, dark = high)
3. Query 90–180 days of data via `UsageStatsRepository.getUsageStats()` aggregated by day
4. Add horizontal scrolling or pinch-to-zoom for the week columns
5. Place it in a `NestedScrollView` on the Insights screen below the donut chart
6. Tapping a cell navigates to that day's usage breakdown (future enhancement)

**Files to create:** `HeatmapView.kt`, `attrs_heatmap.xml`  
**Files to modify:** `InsightsActivity.kt`, `activity_insights.xml`

---

### 1.4 Streaks & Goals

Track consecutive days meeting configurable usage goals (e.g., "under 2h total screen time").

**Steps:**

1. Add a `goals` and `streaks` table to `AppDatabase`:
   - `goals(id, type, targetMinutes, isDaily)`
   - `streaks(id, goalId, currentStreak, longestStreak, lastDate)`
2. Create `GoalDao` and `StreakDao` with CRUD operations
3. After each `loadUsageData()` in `MainActivity`, check if daily goals are met and update streaks
4. Add a "Goals" section at the top of the Insights screen showing current streak with a fire emoji and number
5. Add a "Set Goal" dialog (similar to time-limit dialog) on the Insights screen
6. Display streak history in a small horizontal week indicator (7 circles, filled if goal was met that day)

**Files to create:** `Goal.kt`, `GoalDao.kt`, `Streak.kt`, `StreakDao.kt`, `dialog_set_goal.xml`  
**Files to modify:** `AppDatabase.kt`, `InsightsActivity.kt`, `activity_insights.xml`, `strings.xml`

---

### 1.5 Usage Comparison (Week-over-Week)

Show percentage change arrows for each metric compared to the previous week.

**Steps:**

1. In `UsageStatsRepository`, add `getComparisoData(periodDays: Int)` that returns two buckets: current period and previous period
2. In `InsightsActivity`, calculate delta percentages for each metric: total time, most used app time, launch count
3. Add a `ComparisonCardView` layout with up/down arrows (green for decrease = good, red for increase = bad) and percentage text
4. Place it between the bar chart and the highlights section
5. Add a chip toggle for "vs last week" / "vs yesterday"

**Files to create:** `activity_comparison_card.xml`  
**Files to modify:** `UsageStatsRepository.kt`, `InsightsActivity.kt`, `activity_insights.xml`

---

### 1.6 Focus Score (0–100)

A composite daily score based on time limits met, screen time vs goal, and app switching frequency.

**Steps:**

1. Define the score formula:
   - `timeLimitsMet` = % of apps with limits that stayed under their limit
   - `productivityRatio` = time in productive apps / total screen time
   - `switchPenalty` = min(switches × 0.5, 10) subtracted
   - `score = (timeLimitsMet × 40) + (productivityRatio × 50) - switchPenalty`, clamped 0–100
2. Add a `FocusScoreView` custom view that draws an animated circular arc (similar to a donut progress) with the score number in the center
3. Compute the score in `InsightsActivity` using data from `UsageStatsRepository` and `SharedPrefsManager` time limits
4. Place it as the hero element at the top of the Insights screen
5. Animate the arc on entry using `ValueAnimator`

**Files to create:** `FocusScoreView.kt`, `attrs_focus_score.xml`  
**Files to modify:** `InsightsActivity.kt`, `activity_insights.xml`

---

## 2. Productivity Features

### 2.1 Focus Mode / DND Shortcut

One-tap button to start a focus session that suppresses notifications from selected apps for a set duration.

**Steps:**

1. Create `FocusModeActivity` with a duration picker (15/30/45/60 min) and app selection checklist
2. Use `NotificationManager`'s `NotificationPolicy` and `DND_MODE` to suppress visual interruptions (requires `ACCESS_NOTIFICATION_POLICY` permission)
3. Start a foreground `Service` with a countdown timer and ongoing notification showing remaining time
4. In `UsageTrackerService`, if focus mode is active, skip limit-notified notifications for the selected apps until focus mode ends
5. Add a floating "Focus" button on the home screen (next to the FAB) or in the drawer menu
6. Save focus sessions in a `focus_sessions` table for future analytics

**Files to create:** `FocusModeActivity.kt`, `FocusModeService.kt`, `FocusSession.kt`, `FocusSessionDao.kt`  
**Files to modify:** `AndroidManifest.xml`, `MainActivity.kt`, `drawer_menu.xml`, `strings.xml`

---

### 2.2 App Groups

Group apps into user-defined categories (Work, Social, Entertainment) for aggregate view and group-level limits.

**Steps:**

1. Add an `app_groups` table: `id, groupName, colorHex, createdAt`
2. Add a join table `app_group_mapping`: `groupId, packageName`
3. Create `AppGroupDao` with CRUD and `getAppsForGroup(groupId)`
4. Add a "Groups" tab or section on the home screen (below the app list) showing group cards with total time and limit status
5. Allow creating groups from a long-press on an app or from the drawer menu
6. In `SharedPrefsManager`, store group-level time limits similar to per-app limits
7. Extend `UsageTrackerService` to check group limits alongside per-app limits

**Files to create:** `AppGroup.kt`, `AppGroupDao.kt`, `activity_app_groups.xml`, `dialog_create_group.xml`  
**Files to modify:** `AppDatabase.kt`, `MainActivity.kt`, `UsageTrackerService.kt`, `SharedPrefsManager.kt`

---

### 2.3 In-App Reminders (Threshold Alerts)

Configurable "you've used X for 30 min" reminders before hitting the hard limit.

**Steps:**

1. Add a `reminders_enabled` boolean and `reminder_interval_minutes` per app in `SharedPrefsManager` (default: remind at 50% of limit)
2. In `UsageTrackerService.checkTimeLimits()`, after checking if a limit is exceeded, also check if usage has crossed the reminder threshold
3. If threshold crossed and not yet notified for this threshold, send a softer "reminder" notification with a different channel (`CHANNEL_REMINDERS`) and lower priority
4. Track `reminded_threshold` in `SharedPrefsManager` keyed by `packageName + thresholdPercent`
5. Reset the reminder flag daily alongside the limit flag

**Files to modify:** `UsageTrackerService.kt`, `SharedPrefsManager.kt`, `NotificationHelper.kt`, `AppDetailActivity.kt` (add reminder toggle in limit dialog), `strings.xml`  
**Files to create:** `dialog_set_limit.xml` update with reminder toggle

---

### 2.4 Weekly Digest Notification

Push a summary notification every Sunday evening with key stats.

**Steps:**

1. Use `AlarmManager` or `WorkManager` to schedule a weekly task at Sunday 20:00 local time
2. Add `WORKMANAGER` dependency to `build.gradle.kts`
3. Create `WeeklyDigestWorker` that queries weekly stats from `UsageStatsRepository`
4. Build a summary: total screen time, most used app, goals met/not, focus score
5. Post a `NotificationCompat.BigTextStyle` notification via `NotificationHelper`
6. Add a toggle in `SettingsActivity` for "Weekly digest" enabled/disabled, stored in `SharedPrefsManager`
7. Register the `WorkManager` periodic task in `TrackApp.onCreate()` (the Application class)

**Files to create:** `WeeklyDigestWorker.kt`  
**Files to modify:** `build.gradle.kts`, `SettingsActivity.kt`, `activity_settings.xml`, `SharedPrefsManager.kt`, `strings.xml`, `AndroidManifest.xml`

---

### 2.5 Export Data (CSV/PDF)

Allow users to export their usage history and task completion data.

**Steps:**

1. Add an "Export" option in the drawer menu or Settings screen
2. Create `ExportActivity` with format picker (CSV/PDF) and date range selector
3. For CSV: use `StringBuilder` to format rows (date, app, foreground_time, category) and write to `getExternalFilesDir()` / `Downloads/`
4. For PDF: use the Android `PdfDocument` API or add `iTextPDF` dependency
5. Request `WRITE_EXTERNAL_STORAGE` for Android 9 and below; use `MediaStore` for Android 10+
6. Share the file via `Intent.ACTION_SEND` using `FileProvider`
7. Add a `FileProvider` declaration in `AndroidManifest.xml`

**Files to create:** `ExportActivity.kt`, `activity_export.xml`, `file_paths.xml`  
**Files to modify:** `drawer_menu.xml`, `AndroidManifest.xml`, `strings.xml`

---

### 2.6 Task ↔ App Linking

Link a task to an app group so productive time in that app counts toward task progress.

**Steps:**

1. Add a `linkedPackageName` (nullable) column to the `tasks` table
2. In the Add/Edit task dialog, add an "App" chip selector showing tracked apps
3. When a task has a linked app, show a progress bar on the task item showing time used vs a target
4. Compute progress in `TaskDao.getAll()` by joining with usage data (or compute in `TaskActivity` after loading tasks)
5. When a linked task's progress reaches 100%, auto-mark it as complete and send a congratulations notification

**Files to modify:** `Task.kt`, `TaskDao.kt`, `TaskActivity.kt`, `TaskAdapter.kt`, `AppDatabase.kt`, `dialog_add_task.xml`, `item_task.xml`, `strings.xml`

---

### 2.7 Pomodoro Timer

Built-in 25-minute focus timer that pauses tracking for leisure apps during the session.

**Steps:**

1. Create `PomodoroActivity` with start/pause/reset controls and a circular countdown view
2. Use `CountDownTimer` in a foreground `Service` (`PomodoroService`) so the timer survives app backgrounding
3. Show ongoing notification with remaining time
4. In `UsageTrackerService`, check `SharedPrefsManager.isPomodoroActive()` and skip limit checks for apps in the "productive" group
5. After 25 min, play a notification sound and show "Take a 5-minute break" notification
6. Log completed pomodoros in a `pomodoro_sessions` table and show a daily count on the home screen

**Files to create:** `PomodoroActivity.kt`, `PomodoroService.kt`, `activity_pomodoro.xml`, `PomodoroSession.kt`, `PomodoroSessionDao.kt`  
**Files to modify:** `drawer_menu.xml`, `AndroidManifest.xml`, `UsageTrackerService.kt`, `SharedPrefsManager.kt`, `strings.xml`

---

## 3. UI & Style Improvements

### 3.1 Per-Category Color Coding

Assign colors to app categories that flow through charts, task chips, and limit cards.

**Steps:**

1. Define a `category_colors` string-array resource with hex colors: Work=#2196F3, Social=#F44336, Entertainment=#FF9800, etc.
2. In `InstalledAppsRepository`, add `getCategoryColor(packageName)` that maps apps to categories and returns the color
3. In `AppAdapter`, tint the app icon background or add a colored left border using `categoryColor`
4. In the Insights bar chart, use per-bar colors matching the app's category
5. In `TaskAdapter`, tint the category chip background with the category's color
6. In the daily limit card on `AppDetailActivity`, tint the progress/remaining text with the app's category color

**Files to modify:** `AppAdapter.kt`, `TaskAdapter.kt`, `InsightsActivity.kt`, `AppDetailActivity.kt`, `InstalledAppsRepository.kt`  
**Files to create:** `category_colors.xml`

---

### 3.2 Home Screen — Card-Based Layout with Sparklines & Limit Rings

Replace the flat list with cards showing mini charts and circular limit progress.

**Steps:**

1. Create a new layout `item_app_usage_card.xml` with a `MaterialCardView` containing:
   - App icon + name
   - A tiny `LineChart` (sparkline) showing last 7 data points
   - A `ProgressBar` or custom `RingView` showing % of daily limit used
2. Add `sp_compact_chart` styling to MPAndroidChart: no axes, no legend, tiny height (40dp), transparent background
3. Create `RingView` custom view that draws an arc proportional to limit usage (green < 70%, yellow 70–90%, red > 90%)
4. Update `AppAdapter` to bind sparkline data (7 hourly buckets from today) and limit ring
5. Change `RecyclerView` item animation to `DefaultItemAnimator` with crossfade for smooth updates

**Files to create:** `item_app_usage_card.xml`, `RingView.kt`, `attrs_ring_view.xml`  
**Files to modify:** `AppAdapter.kt`, `MainActivity.kt`, `activity_main.xml`

---

### 3.3 Animations & Micro-Interactions

Add Lottie or motion-based animations for key moments.

**Steps:**

1. Add Lottie dependency: `implementation("com.airbnb.android:lottie:6.x.x")` in `build.gradle.kts`
2. Download free Lottie animations (checkmark.json, fire.json for streaks, confetti.json for task completion)
3. Place `.json` files in `res/raw/`
4. In `TaskAdapter`, show `LottieAnimationView` briefly when a task is checked complete (scale-in + checkmark)
5. In `InsightsActivity`, animate the focus score arc with `ValueAnimator.ofInt(0, score)`
6. When a daily limit is hit, show a full-screen `LottieAnimationView` overlay for 1.5 seconds before the notification
7. Add `layoutAnimation` to the RecyclerView in `activity_main.xml` for a staggered entrance effect

**Files to create:** Lottie JSONs in `res/raw/`  
**Files to modify:** `build.gradle.kts`, `TaskAdapter.kt`, `InsightsActivity.kt`, `NotificationHelper.kt`, `activity_main.xml`

---

### 3.4 Illustrated Empty States

Replace text-only empty states with SVG illustrations.

**Steps:**

1. Create or source 3 vector drawables: `ic_empty_apps.xml` (phone with magnifying glass), `ic_empty_tasks.xml` (clipboard), `ic_empty_insights.xml` (bar chart with question mark)
2. In each empty state layout, replace the `ImageView` `src` from `@android:drawable/ic_menu_*` to the custom drawable
3. Set `app:tint="?attr/colorPrimary"` for theme-aware coloring
4. Add a subtle scale animation on the illustration using `ObjectAnimator` in the Activity's `onCreate` when the empty state is visible

**Files to create:** `ic_empty_apps.xml`, `ic_empty_tasks.xml`, `ic_empty_insights.xml` in `res/drawable/`  
**Files to modify:** `activity_main.xml`, `activity_tasks.xml`, `activity_insights.xml`

---

### 3.5 Typography Hierarchy

Establish consistent font scale across the app.

**Steps:**

1. In `res/values/typography.xml`, define text appearances:
   ```xml
   <style name="TextAppearance.TrackApp.Headline" parent="TextAppearance.MaterialComponents.Headline6">
   <style name="TextAppearance.TrackApp.Subtitle" parent="TextAppearance.MaterialComponents.Subtitle1">
   <style name="TextAppearance.TrackApp.Body" parent="TextAppearance.MaterialComponents.Body2">
   <style name="TextAppearance.TrackApp.Caption" parent="TextAppearance.MaterialComponents.Caption">
   ```
2. Replace all hardcoded `textSize`/`textStyle` attributes in layouts with `textAppearance="@style/TextAppearance.TrackApp.*"`
3. In the dark theme style, override these text appearances with lighter text colors
4. Ensure consistent spacing: 24dp between sections, 16dp within sections, 8dp between related items

**Files to create:** `typography.xml`  
**Files to modify:** All layout XML files, `themes.xml`

---

### 3.6 Bottom Navigation

Replace the hamburger drawer with a bottom nav bar for faster access to Home, Insights, and Tasks.

**Steps:**

1. Create `res/menu/bottom_nav_menu.xml` with `nav_home`, `nav_insights`, `nav_tasks` items
2. Add `BottomNavigationView` to `activity_main.xml` at the bottom of the `CoordinatorLayout`
3. Create a `NavHostFragment` setup or simple fragment transaction pattern:
   - `HomeFragment` (existing `MainActivity` content)
   - `InsightsFragment` (existing `InsightsActivity` content)
   - `TasksFragment` (existing `TaskActivity` content)
4. Remove the `DrawerLayout` and `NavigationView` from `activity_main.xml`
5. Move Settings to a toolbar menu item or keep it as a separate screen accessible from a gear icon on the toolbar
6. Animate fragment transitions with `setCustomAnimations()`

**Files to create:** `bottom_nav_menu.xml`, `HomeFragment.kt`, `InsightsFragment.kt`, `TasksFragment.kt`  
**Files to modify:** `activity_main.xml`, `MainActivity.kt`  
**Files to remove/replace:** `drawer_menu.xml`, `nav_header.xml`

---

### 3.7 Progress Rings on Home Screen

Circular progress ring per app showing % of daily limit used.

**Steps:**

1. Create `ProgressRingView` custom view that takes `progress: Float` (0.0–1.0) and `max: Float`:
   - Override `onDraw()` to draw an arc from `startAngle = -90°` sweeping `progress * 360°`
   - Color: green < 0.7, yellow 0.7–0.9, red > 0.9
   - Draw the percentage text in the center
2. Add it to `item_app_usage.xml` (or `item_app_usage_card.xml` from step 3.2) as a 40×40dp view
3. In `AppAdapter.onBindViewHolder()`, calculate progress from `AppUsage.timeSpentMs` / `SharedPrefsManager.getTimeLimitMs()`
4. If no limit is set, show a gray ring at 0%

**Files to create:** `ProgressRingView.kt`, `attrs_progress_ring.xml`  
**Files to modify:** `AppAdapter.kt`, `item_app_usage.xml`

---

### 3.8 Charts — Gradient Fills & Rounded Bars

Enhance chart visuals with gradients and rounded corners.

**Steps:**

1. In `AppDetailActivity.setupChart()`, add gradient fill to the line data set:
   ```kotlin
   val fillDrawable = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
       intArrayOf(getColor(R.color.chart_neon_teal), 0x00ffffff.toInt()))
   fgDataSet.fillDrawable = fillDrawable
   fgDataSet.setDrawFilled(true)
   ```
2. In `InsightsActivity`, enable rounded bars:
   ```kotlin
   dataSet.setRoundedBarRadius(4f)
   ```
3. Match chart background to the surface color instead of hardcoded dark:
   ```kotlin
   lineChart.setBackgroundColor(getColor(if (isDark) R.color.card_background_dark else R.color.window_background_light))
   ```
4. Add entry animations to charts:
   ```kotlin
   lineChart.animateXY(800, 800)
   barChart.animateXY(800, 800)
   ```

**Files to modify:** `AppDetailActivity.kt`, `InsightsActivity.kt`

---

### 3.9 Task Swipe Actions

Swipe left to delete, swipe right to mark complete — more tactile than icon buttons.

**Steps:**

1. Add `implementation("it.xabaras:RecyclerViewSwipeDecorator:1.4")` to `build.gradle.kts` or implement custom `ItemTouchHelper`
2. Create a `TaskSwipeCallback` extending `ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT)`
3. Override `onSwiped()`:
   - Left swipe → delete with undo via Snackbar
   - Right swipe → toggle `isCompleted`
4. In `onChildDraw()`, use `RecyclerViewSwipeDecorator` to draw red delete background + trash icon on left, green check background on right
5. Attach to RecyclerView in `TaskActivity.onCreate()`:
   ```kotlin
   ItemTouchHelper(TaskSwipeCallback(taskAdapter, taskDao)).attachToRecyclerView(recyclerView)
   ```

**Files to create:** `TaskSwipeCallback.kt`  
**Files to modify:** `TaskActivity.kt`, `build.gradle.kts`

---

### 3.10 Onboarding Flow

3-screen walkthrough explaining app purpose before requesting permissions.

**Steps:**

1. Create `OnboardingActivity` with a `ViewPager2` and 3 pages:
   - Page 1: "Track your screen time" — illustration + short text
   - Page 2: "Set limits & get reminders" — illustration
   - Page 3: "Stay organized with tasks" — illustration + "Get Started" button
2. Create `OnboardingPagerAdapter` extending `FragmentStateAdapter`
3. Create 3 fragment layouts (`fragment_onboarding_1.xml`, etc.) with `LottieAnimationView` or static illustrations
4. In `MainActivity.onCreate()`, check `SharedPrefsManager.isOnboarded(context)` — if false, launch `OnboardingActivity` and finish
5. After the last page, set `isOnboarded = true` and launch `MainActivity` with the permission request flow
6. Add a tab indicator (dots) at the bottom of each page

**Files to create:** `OnboardingActivity.kt`, `OnboardingPagerAdapter.kt`, `OnboardingFragment1.kt` (×3), `fragment_onboarding_1.xml` (×3)  
**Files to modify:** `SharedPrefsManager.kt` (add `isOnboarded`), `MainActivity.kt`, `AndroidManifest.xml`, `strings.xml`

---

## 4. Architecture & Technical

### 4.1 Async Data Loading

Move all DB and usage queries off the main thread to prevent jank.

**Steps:**

1. In `MainActivity.loadUsageData()`, `InsightsActivity.loadInsights()`, and `TaskActivity.loadTasks()`, wrap queries in `lifecycleScope.launch { withContext(Dispatchers.IO) { ... } }`
2. Add shimmer placeholder layouts (`ShimmerFrameLayout` from `com.facebook.shimmer:shimmer:0.5.0`) that show while data loads
3. In each layout XML, wrap the RecyclerView in a `ShimmerFrameLayout` with placeholder items
4. Hide shimmer and show real data in `withContext(Dispatchers.Main)` after the IO block
5. Add error handling with a `try/catch` that shows an error state with retry button

**Files to modify:** `MainActivity.kt`, `InsightsActivity.kt`, `TaskActivity.kt`, `AppDetailActivity.kt`, all activity layouts  
**Files to add:** `build.gradle.kts` (shimmer dependency), placeholder layout files

---

### 4.2 ViewModel Pattern

Migrate state from Activities to ViewModels to survive configuration changes.

**Steps:**

1. Add `implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")` and `implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")`
2. For each screen, create a `ViewModel`:
   - `HomeViewModel` — holds app list, loading state, error state
   - `DetailViewModel` — holds app detail stats, selected time frame
   - `InsightsViewModel` — holds insights data, bar chart data
   - `TasksViewModel` — holds task list, filter/sort state
3. Move all repository calls into the ViewModel, expose results as `StateFlow` or `LiveData`
4. In Activities, observe the flows and update UI reactively
5. This automatically handles rotation — the ViewModel survives

**Files to create:** `HomeViewModel.kt`, `DetailViewModel.kt`, `InsightsViewModel.kt`, `TasksViewModel.kt`  
**Files to modify:** All Activity classes (slim down to just UI binding + observation)

---

### 4.3 Room Database

Replace raw SQLite with Room for type safety, migrations, and Flow support.

**Steps:**

1. Add Room dependencies:
   ```
   implementation("androidx.room:room-runtime:2.6.1")
   implementation("androidx.room:room-ktx:2.6.1")
   ksp("androidx.room:room-compiler:2.6.1")
   ```
2. Annotate `Session` and `Task` entities with `@Entity`, `@PrimaryKey`
3. Create `@Dao` interfaces: `SessionDao`, `TaskDao` with `@Query`, `@Insert`, `@Update`, `@Delete`
4. Create `TrackAppDatabase` extending `RoomDatabase` with `@Database(entities = [...], version = 3)`
5. Add an auto-migration from version 2 to 3 or provide a `Migration` object
6. Replace all `SQLiteDatabase` calls in Activities/Repositories with Room DAO calls
7. Return `Flow<List<Task>>` from `TaskDao.getAll()` for reactive UI updates

**Files to create:** `TrackAppDatabase.kt`, Room entity/DAO interfaces  
**Files to modify:** `AppDatabase.kt` (replace), `SessionDao.kt` (convert), `TaskDao.kt` (convert), `build.gradle.kts` (add KSP plugin + Room deps)

---

### 4.4 WorkManager for Limit Checks

Replace the polling `UsageTrackerService` with battery-efficient `WorkManager`.

**Steps:**

1. Add `implementation("androidx.work:work-runtime-ktx:2.9.0")` to `build.gradle.kts`
2. Create `LimitCheckWorker` extending `CoroutineWorker`:
   - Override `doWork()` to call the same logic as `UsageTrackerService.checkTimeLimits()`
3. Schedule a periodic work request every 15 minutes:
   ```kotlin
   val request = PeriodicWorkRequestBuilder<LimitCheckWorker>(15, TimeUnit.MINUTES)
       .setConstraints(Constraints.Builder().setRequiresDeviceIdle(false).build())
       .build()
   WorkManager.getInstance(context).enqueueUniquePeriodicWork(
       "limit_check", ExistingPeriodicWorkPolicy.KEEP, request)
   ```
4. Remove `UsageTrackerService` and its foreground service logic
5. Schedule the work in `TrackApp.onCreate()` and after boot via a `BroadcastReceiver` for `BOOT_COMPLETED`

**Files to create:** `LimitCheckWorker.kt`, `BootReceiver.kt`  
**Files to modify:** `AndroidManifest.xml` (remove service, add receiver), `MainActivity.kt` (remove service start), `build.gradle.kts`

---

### 4.5 Home Screen Widget

Show today's top 3 apps + total screen time on a home screen widget.

**Steps:**

1. Create `AppWidgetProvider` subclass: `TrackAppWidget`
2. Define `track_app_widget_info.xml` in `res/xml/` with resize mode, update period (1 hour), preview image
3. Create `track_app_widget.xml` in `res/layout/` with 3 `TextView` rows for app names + times + a total time header
4. In `onUpdate()`, query `UsageStatsRepository.getTodayUsageStats()`, take the top 3, and populate `RemoteViews`
5. Add clickable items that open `MainActivity` via `PendingIntent`
6. Register the widget in `AndroidManifest.xml` with `<receiver>` and `<intent-filter>` for `APPWIDGET_UPDATE`
7. Add a "Add widget" hint in the app's onboarding or settings

**Files to create:** `TrackAppWidget.kt`, `track_app_widget_info.xml`, `track_app_widget.xml`  
**Files to modify:** `AndroidManifest.xml`, `strings.xml`