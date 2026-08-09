# ⚡ Dayforge — Build Better Days

> **Plan ➔ Do ➔ Track ➔ Reflect ➔ Improve**

Dayforge is a lightweight, privacy-first, 100% offline habit-tracking system for Android. Built with modern Android standards, it helps users build true consistency without AI bloat, subscriptions, accounts, cloud sync, or privacy invasion.

---

## ✨ Features

- 📅 **Interactive Calendar & Daily History**: Visual status indicators (Completed, Missed, Rest) with local relative date resilience.
- 🎯 **Flexible Habit Frequencies**:
  - **Daily**: Standard daily habits.
  - **Specific Days**: Choose exact days of the week.
  - **Interval**: Repeat every $N$ days.
  - **Weekly Consistency**: Set target occurrences per week (e.g., 4×/week) with consecutive weekly consistency streaks.
- ⚡ **Habit Stacking**: Link habits together (*"After Morning Coffee ➔ Do 10 Min Meditation"*).
- 🔋 **Daily Energy & Sleep Tracking**: Optional local daily check-ins to correlate energy and sleep with performance.
- 📓 **Daily Journal**: Integrated lightweight daily journaling with autosave.
- 📊 **Discipline Score & Insights**: 50/30/20 recency-weighted discipline engine with data-driven pattern analysis.
- 📦 **Quick-Start Templates**: Pre-curated habit stacks for Morning Routines, Fitness, Student, Reading, Mindfulness, & Sleep Hygiene.
- 🏷️ **Categories & Search**: Organize by Health, Fitness, Study, Mindfulness, & Personal with instant real-time filtering.
- 💾 **Local Backup & Restore**: Full JSON export/import — your data never leaves your device.

---

## 🔒 Privacy Philosophy

- 🚫 **100% Offline / Local-First**: No servers, APIs, or internet required.
- 🔒 **Zero Tracking**: No telemetry, analytics, Firebase, or third-party SDKs.
- 👤 **No Accounts**: No logins, email sign-ups, or passwords.
- 💸 **No Ads / No Subscriptions**: Clean, local-first open code.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose + Material 3 (Dynamic Theme support)
- **Architecture**: MVVM + Clean Architecture principles
- **Database**: Room Database (with safe, non-destructive schema migrations)
- **Dependency Injection**: Dagger Hilt
- **Asynchrony**: Kotlin Coroutines + StateFlow / Flow
- **Compatibility**: Android 9.0+ (API Level 28+) with Java 8+ desugaring

---

## ⚙️ Building Locally

### Prerequisites

- Java JDK 17+
- Android SDK (API 34)

### Commands

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease

# Run tests
./gradlew testDebugUnitTest
```

---

## 📄 License

Distributed under the MIT License. Built with discipline.
