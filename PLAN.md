# Usage Tracker App - Implementation Plan

## Project Structure
```
app/
├── src/
│   ├── main/
│   │   ├── java/com/example/usageapp/
│   │   │   ├── MainActivity.kt
│   │   │   ├── UsageTrackerService.kt
│   │   │   ├── AppAdapter.kt
│   │   │   ├── UsageStatsRepository.kt
│   │   │   └── AppUsage.kt (data class)
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   ├── activity_main.xml
│   │   │   │   ├── item_app_usage.xml
│   │   │   │   └── permission_dialog.xml
│   │   │   ├── values/
│   │   │   │   ├── strings.xml
│   │   │   │   ├── colors.xml
│   │   │   │   └── themes.xml
│   │   │   └── drawable/
│   │   └── AndroidManifest.xml
│   └── test/
└── build.gradle (Module: app)
```

## Key Components

### 1. MainActivity.kt
- Entry point of the application
- Handles permission requests for Usage Access
- Displays list of tracked apps with usage statistics
- Launches UsageTrackerService when permission granted
- Shows guidance dialog when permission is missing

### 2. UsageTrackerService.kt
- Background service that monitors app usage
- Uses UsageStatsManager to get app usage data
- Periodically collects usage statistics
- Stores data in SharedPreferences or Room database
- Starts when MainActivity confirms permission

### 3. UsageStatsRepository.kt
- Wrapper around UsageStatsManager
- Methods to query app usage stats
- Handles conversion of raw usage data to AppUsage objects
- Provides daily/weekly aggregation methods

### 4. AppAdapter.kt
- RecyclerView adapter for displaying app usage data
- Binds AppUsage data to item layouts
- Handles click events (optional)

### 5. AppUsage.kt (Data Class)
- Represents usage data for a single app
- Properties: packageName, appName, icon, timeSpentMs, launchCount, lastUsed

## Implementation Steps

### Step 1: Setup Project
- Create new Android Studio project with Empty Activity
- Set minimum SDK to 21 (Android 5.0)
- Add necessary dependencies (RecyclerView, Material Components)

### Step 2: Configure Manifest
- Add PACKAGE_USAGE_STATS permission
- Declare MainActivity and UsageTrackerService
- Configure application attributes

### Step 3: Implement Permission Handling
- Create method to check if Usage Access is granted
- Create intent to navigate to Usage Access settings
- Show educational dialog explaining why permission is needed

### Step 4: Build Usage Tracking Logic
- Implement UsageTrackerService to collect usage data
- Use UsageStatsManager.queryUsageStats() method
- Schedule periodic updates using AlarmManager or WorkManager

### Step 5: Design UI
- Main screen with RecyclerView showing tracked apps
- Each item shows app icon, name, time spent today, launch count
- Floating action button to add/remove apps from tracking list
- Settings option to adjust tracking preferences

### Step 6: Data Persistence
- Store usage data using SharedPreferences or Room database
- Implement data retention policies (e.g., keep 30 days of data)
- Provide export/import functionality (optional)

## Permission Guidance Flow
1. App launches MainActivity
2. Check if Usage Access permission is granted
3. If not granted:
   - Show explanation dialog with "Go to Settings" button
   - Button launches ACTION_USAGE_ACCESS_SETTINGS intent
   - User manually enables permission for our app
   - Return to app and verify permission
4. Once granted:
   - Start UsageTrackerService
   - Display usage statistics

## Usage Statistics Collection
- Query UsageStatsManager for INTERVAL_DAILY or INTERVAL_WEEKLY
- Aggregate data by package name
- Calculate foreground time and launch counts
- Update UI periodically (every 15-30 minutes)

## Limitations & Considerations
- Usage stats may have delays (up to several hours for some data)
- Requires explicit user permission (cannot be granted programmatically)
- Battery optimization services may affect background tracking
- Some manufacturers restrict background services

## Testing Approach
- Unit tests for UsageStatsRepository logic
- Instrumented tests for permission handling
- Manual testing on physical devices (emulators have limited usage stats)
- Test with various apps including Instagram, Facebook, etc.

## Future Enhancements
- App usage limits with notifications
- Export data to CSV/JSON
- Charts and graphs for usage trends
- Focus mode to block distracting apps
- Cross-device synchronization (with user consent)