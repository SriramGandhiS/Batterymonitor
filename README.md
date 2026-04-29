# VoltWatch ⚡
### Battery Management & Analytics Utility for Android

VoltWatch is a native Android application built with 100% Kotlin and Jetpack Compose, designed to provide deep insights into your device's battery health, custom threshold alerts, and historical tracking.

## 🚀 Features
- **Real-Time Dashboard**: High-fidelity UI with a custom-designed circular gauge that changes color based on battery levels.
- **Advanced Analytics**: Automatic 15-minute battery logging with historical views.
- **Custom Alert System**: Set precise percentage thresholds and receive notifications even when the app is closed.
- **Background Reliability**: Built using WorkManager and Foreground Services to ensure persistence and reliability.
- **Charging Estimator**: Real-time calculation of time remaining until full charge.
- **Haptic Feedback**: Subtle vibration and sound when connecting to power.

## 🛠 Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Architecture**: MVVM
- **Database**: Room (SQLite)
- **Preferences**: Jetpack DataStore
- **Background Processing**: WorkManager & Foreground Services
- **Reactive Programming**: Kotlin Coroutines & Flow

## 📂 Project Structure
- `com.voltwatch.data`: Local database (Room), DAO, and Preferences (DataStore).
- `com.voltwatch.domain`: Core data models.
- `com.voltwatch.service`: Background Workers and Foreground Services.
- `com.voltwatch.receiver`: BroadcastReceivers for hardware events.
- `com.voltwatch.ui`: All Compose UI components, Screens, and ViewModels.

## 🚦 Getting Started
1. Open this project in **Android Studio (Iguana or later)**.
2. Ensure you have the **Android 34 SDK** installed.
3. Build and run on a physical device or emulator.
4. Grant the **Notification Permission** on the first run to enable alerts.
