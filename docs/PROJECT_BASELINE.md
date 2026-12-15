# Lembara — Project Baseline (Phase 0 Inspection)

> **Status**: Phase 0 Inspection Complete  
> **Date**: 2026-12-14  
> **Scope**: Inspection of the current workspace prior to the greenfield Kotlin + Android Views (XML) rebuild.

---

## 1. Current Workspace Observation

Although the rebuild specification targets a clean Android Studio **Basic Activity (Views/XML)** template, the current workspace contains the imported Jetpack Compose codebase from `kakangmaswildan-pixel/Lembara-Book-Journal` adapted for AI Studio Gradle builds:

- No `res/layout/` directory or XML screen layouts exist.
- No `Fragment` classes exist.
- `MainActivity.kt` extends `androidx.activity.ComponentActivity` and hosts Jetpack Compose screens via `setContent`.
- `app/build.gradle.kts` enables `buildFeatures { compose = true }` and includes Jetpack Compose BOM dependencies, without `appcompat`, `material` (Views), `constraintlayout`, `recyclerview`, `fragment-ktx`, or `navigation-fragment-ktx`.
- No `.git` repository is initialized in the workspace root.
- No `app/google-services.json` is present (`googleServices.missing.passthrough=true` in `gradle.properties`).

---

## 2. Project Configuration

| Property | Current Value | Source |
|---|---|---|
| Project Name | `Lembara` | `settings.gradle.kts` |
| Module Structure | Single module (`:app`) | `settings.gradle.kts` |
| Namespace | `com.example` | `app/build.gradle.kts` |
| Application ID | `com.aistudio.lembara.readjr` | `app/build.gradle.kts` |
| `minSdk` | `24` | `app/build.gradle.kts` |
| `targetSdk` | `36` | `app/build.gradle.kts` |
| `compileSdk` | `36` (minorApiLevel `1`) | `app/build.gradle.kts` |
| Version Code / Name | `1` / `1.0` | `app/build.gradle.kts` |
| Java Compatibility | `JavaVersion.VERSION_11` | `app/build.gradle.kts` |
| Gradle Version | `9.3.1` | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin (AGP) | `9.1.1` | `gradle/libs.versions.toml` |
| Kotlin Version | `2.4.21` | `gradle/libs.versions.toml` |
| KSP Version | `2.3.14` | `gradle/libs.versions.toml` |
| Signing Configs | `debugConfig` (`debug.keystore`) & `release` (`KEYSTORE_PATH`) | `app/build.gradle.kts` (must be preserved for AI Studio builds) |

---

## 3. Existing Activity, Fragment, and XML Structure

### Activities & Fragments
- `app/src/main/java/com/example/MainActivity.kt`: Single `ComponentActivity` using Jetpack Compose (`LembaraTheme`, `AnimatedContent`, `Scaffold`, and manual `when (uiState.currentScreen)` screen switching).
- **Fragments**: None.

### Existing XML Resources (`app/src/main/res/`)
- `drawable/`: `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `lembara_icon.jpg`, and 8 royal icon vector drawables (`ic_royal_*.xml`).
- `mipmap-*`: Adaptive and legacy launcher icons (`ic_launcher`, `ic_launcher_round`).
- `values/`:
  - `colors.xml` (only `black` and `white`)
  - `strings.xml` (`app_name`, `default_web_client_id`, 5 welcome strings)
  - `themes.xml` (`Theme.Lembara` parent `android:Theme.DeviceDefault.NoActionBar`)
  - `firebase_applet_config.xml` (`firestore_database_id`)
- `xml/`: `backup_rules.xml`, `data_extraction_rules.xml`
- `layout/`, `menu/`, `navigation/`: **Absent**

---

## 4. Dependency Inventory

### Active Dependencies in `app/build.gradle.kts`
- **UI (Compose)**: `androidx.compose:compose-bom:2024.09.00`, `activity-compose:1.10.1`, `material3`, `material-icons-core`, `material-icons-extended`, `ui`, `ui-graphics`, `ui-tooling-preview`
- **Core & Lifecycle**: `core-ktx:1.18.0`, `lifecycle-runtime-ktx:2.8.7`, `lifecycle-runtime-compose:2.8.7`, `lifecycle-viewmodel-compose:2.8.7`
- **Persistence**: `room-runtime:2.7.0`, `room-ktx:2.7.0`, `room-compiler:2.7.0` (KSP), `datastore-preferences:1.1.7`
- **Auth & Identity**: `firebase-bom:35.1.0`, `firebase-auth`, `androidx.credentials:1.5.0`, `credentials-play-services-auth:1.5.0`, `googleid:1.1.1`
- **Coroutines**: `kotlinx-coroutines-android:1.10.2`, `kotlinx-coroutines-core:1.10.2`
- **Testing**: `junit:4.13.2`, `robolectric:4.16.1`, `kotlinx-coroutines-test:1.10.2`, `androidx.test:core:1.6.1`, `androidx.test.ext:junit:1.3.0`, `espresso-core:3.7.0`

### Missing Dependencies Required for Views / XML Rebuild
- `androidx.appcompat:appcompat`
- `com.google.android.material:material` (Material Components for Android: `BottomNavigationView`, `TextInputLayout`, `MaterialButton`, `MaterialCardView`, `ChipGroup`, M3 Views theming)
- `androidx.constraintlayout:constraintlayout`
- `androidx.recyclerview:recyclerview`
- `androidx.fragment:fragment-ktx`
- `androidx.navigation:navigation-fragment-ktx` & `androidx.navigation:navigation-ui-ktx`
- `androidx.lifecycle:lifecycle-viewmodel-ktx` & `androidx.lifecycle:lifecycle-livedata-ktx` (if needed)
- `io.coil-kt:coil` (View-compatible Coil 2.7.0 for `ImageView` cover/profile loading)
- `androidx.work:work-runtime-ktx` (for reliable reading reminder scheduling)
- `androidx.room:room-testing` (for Room migration and DAO JVM tests)
- `viewBinding = true` in `android.buildFeatures`

---

## 5. Proposed Package Structure (Keeping `namespace = "com.example"`)

```text
app/src/main/java/com/example/
├── LembaraApplication.kt
├── MainActivity.kt                  # AppCompatActivity + NavHostFragment + BottomNavigationView
├── data/
│   ├── local/
│   │   ├── database/
│   │   │   ├── LembaraDatabase.kt
│   │   │   └── DatabaseMigrations.kt
│   │   ├── converter/
│   │   │   └── Converters.kt
│   │   ├── dao/
│   │   │   ├── UserProfileDao.kt
│   │   │   ├── BookDao.kt
│   │   │   ├── JournalEntryDao.kt
│   │   │   ├── ReadingSessionDao.kt
│   │   │   ├── CategoryDao.kt
│   │   │   ├── ReminderDao.kt
│   │   │   └── UserSettingsDao.kt
│   │   ├── entity/
│   │   │   ├── UserProfileEntity.kt
│   │   │   ├── BookEntity.kt
│   │   │   ├── JournalEntryEntity.kt
│   │   │   ├── ReadingSessionEntity.kt
│   │   │   ├── CategoryEntity.kt
│   │   │   ├── ReminderEntity.kt
│   │   │   └── UserSettingsEntity.kt
│   │   └── datastore/
│   │       └── SessionPreferences.kt
│   └── repository/
│       ├── AuthRepository.kt
│       ├── BookRepository.kt
│       ├── JournalRepository.kt
│       ├── ReadingSessionRepository.kt
│       ├── ReminderRepository.kt
│       └── UserRepository.kt
├── domain/
│   ├── model/
│   │   ├── ReadingStatus.kt
│   │   ├── JournalEntryType.kt
│   │   ├── LibraryStats.kt
│   │   └── RoyalAchievement.kt
│   └── usecase/
│       ├── CalculateReadingStatsUseCase.kt
│       ├── EvaluateAchievementsUseCase.kt
│       └── ValidateInputsUseCase.kt
├── presentation/
│   ├── auth/                        # LoginFragment, RegisterFragment, AuthViewModel
│   ├── home/                        # HomeFragment, HomeViewModel
│   ├── collection/                  # CollectionFragment, BookListAdapter, BookFormBottomSheet/Fragment, CollectionViewModel
│   ├── bookdetail/                  # BookDetailFragment, BookDetailViewModel
│   ├── journal/                     # JournalFragment, JournalListAdapter, JournalEditorFragment, JournalDetailFragment, JournalViewModel
│   ├── calendar/                    # ReadingCalendarFragment, CalendarViewModel
│   ├── profile/                     # ProfileFragment, ProfileViewModel
│   ├── achievements/                # AchievementAdapter
│   └── common/                      # ViewModelFactory, UiState, DateUtils
└── notification/
    ├── ReadingReminderScheduler.kt
    ├── ReadingReminderReceiver.kt
    └── NotificationHelper.kt
```

---

## 6. Identified Risks & Constraints

1. **Compose-to-Views Template Difference**: The existing workspace uses Jetpack Compose instead of the Android Studio Basic Activity Views template. Replacing Compose with XML Views requires updating `themes.xml`, `app/build.gradle.kts`, `MainActivity.kt`, and creating all `res/layout/`, `res/menu/`, and `res/navigation/` XML files from scratch.
2. **AI Studio Build Constraints**: `namespace = "com.example"`, `applicationId = "com.aistudio.lembara.readjr"`, and `signingConfigs` (`debugConfig`, `release`) in `app/build.gradle.kts` must be preserved so AI Studio APK builds and preview updates continue working.
3. **Firebase Configuration**: `app/google-services.json` is not present. Firebase Authentication integration can be built cleanly against `FirebaseAuth`, but real end-to-end Firebase Auth execution requires either provisioning Firebase or supplying `app/google-services.json`.
4. **No Emulator / ADB in Build Container**: Instrumented `androidTest` Espresso suites cannot be executed here; verification will be performed using `./gradlew assembleDebug` and local JVM/Robolectric + Room tests.
5. **GitHub Remote & Release**: The workspace has no `.git` directory or remote credentials configured; local Git history can be prepared, while remote repository creation/pushing and release publishing require user credentials/remote URL.
