<div align="center">

# 🛡️ Lockeyy

### *Lockeyy — Fast, Beautiful & Secure App Locker for Modern Android*

[![Android Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin%202.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%26%20OneUI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Reverse Engineering](https://img.shields.io/badge/Analyzed%20With-REA%20%26%20JADX-FF6F00?style=for-the-badge&logo=target&logoColor=white)](https://github.com/morluto/rea)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue?style=for-the-badge)](LICENSE)

<br/>

**Lockeyy** locks the apps you choose behind a PIN, pattern, fingerprint or face. It is written from scratch in Kotlin and Jetpack Compose, with a design inspired by Samsung's S Secure, and targets **Android 8.0 to Android 15**.

*An independent learning project, not affiliated with or endorsed by Samsung.*

[Download Pre-Built APK](#-quick-download--installation) • [Key Features](#-features-at-a-glance) • [Reverse Engineering Insights](#-reverse-engineering-insights-rea--jadx) • [Zero Sneak-Peek Architecture](#%EF%B8%8F-zero-sneak-peek-architecture) • [Battery & Efficiency](#-battery--efficiency)

</div>

---

## ✨ Features at a Glance

| Feature | Description |
| :--- | :--- |
| 🎨 **Authentic OneUI Design** | Curated AMOLED black (`#000000`) theme, sleek Lockeyy branding, native SwitchBars, and grouped preference sections. |
| ⚡ **Instant Shield** | As soon as a locked app opens, an accessibility overlay covers it while the lock screen loads, to keep its contents from showing. |
| 👆 **Multi-Factor Unlock** | Native **Fingerprint/Face BiometricPrompt**, authentic OneUI Alphanumeric **4-digit PIN Dialer** (with dialer subtexts), and a sleek 3x3 **Pattern Grid** with tactile haptic feedback. |
| 🔋 **Event-Driven Detection** | The accessibility service reacts to window changes and uses no wake-locks. A fallback service also checks the current app four times a second while protection is on. |
| 🔍 **App Picker** | Searchable list of installed apps with a switch for each one. |
| 🔁 **Automatic Re-lock** | Unlocked apps lock again when the screen turns off, and protection restarts after a reboot. |
| 🌉 **Samsung System Bridge** | On Samsung Galaxy devices, tries to share the lock status with the OneUI launcher. Samsung may block this for ordinary apps. |

---

## 🔍 Reverse Engineering Insights (REA & JADX)

Using the **REA (`rea-agents`)** autonomous framework connected to a headless JADX decompiler, we decompiled and inspected Samsung's official `s_secure-v5.0.10.apk`.

```
s_secure-v5.0.10.apk
 ├── com.samsung.android.app.sprotect.Utils.Constants
 ├── com.samsung.android.app.sprotect.dashboard.DashBoard
 └── com.samsung.android.app.sprotect.service.AppLockService
```

### Key Discoveries:
1. **OEM Framework Interception**:
   In stock Samsung firmware, S Secure does not use polling or accessibility loops. Instead, it toggles system secure database flags (`Settings.Secure.putInt("app_lock_enabled", 1)`). Samsung's OS framework (`services.jar -> ActivityStarter`) intercepts launches at the system level before the window buffer is ever created.
2. **System Launcher Handshake**:
   Samsung S Secure communicates with `com.sec.android.app.launcher` via signature-protected broadcasts (`com.samsung.applock.intent.action.APPLOCK_ENABLE_CHANGED`) to place padlock badges over locked app icons.
3. **Standalone Universal Porting**:
   Because non-Samsung devices (and third-party ROMs) lack Samsung's internal `services.jar` modifications, we engineered a dedicated **Accessibility Event Interception Engine** paired with an **instant hardware window overlay** that reproduces Samsung's instantaneous locking without requiring root or OEM framework privileges.

---

## 🛡️ Zero Sneak-Peek Architecture

Traditional third-party app lockers on Google Play suffer from a notorious flaw: **the target app interface flashes for 300–600ms before the lock screen appears**.

Lockeyy reduces this by showing an overlay as soon as Android reports the new window:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Launcher as Home Launcher
    participant OS as Android WindowManager
    participant Service as AppLockAccessibilityService
    participant Shield as Fail-Safe Hardware Shield
    participant LockUI as LockScreenActivity (OneUI)

    User->>Launcher: Taps Protected App
    Launcher->>OS: startActivity(TargetPackage)
    OS-->>Service: onAccessibilityEvent (TYPE_WINDOW_STATE_CHANGED)
    critical Interception
        Service->>OS: Mount Instant Hardware Shield (TYPE_ACCESSIBILITY_OVERLAY)
        OS->>Shield: Cover the app window
    end
    Service->>LockUI: startActivity(FLAG_ACTIVITY_NO_ANIMATION)
    LockUI->>OS: Render Pin/Pattern/Biometric Screen
    LockUI->>Shield: decorView.post { dismissShield() }
    User->>LockUI: Authenticates (Fingerprint / PIN / Pattern)
    LockUI->>OS: finish(0, 0) -> Target app revealed
```

### Fail-Safe Reliability:
* **Watchdog Timer**: Armed with an automatic 1-second watchdog timer. If an activity is ever interrupted, the shield cleanly auto-dismisses and safely executes `GLOBAL_ACTION_HOME`.
* **Emergency Escape**: Tapping anywhere on the shield or pressing "Cancel" returns the user home immediately.
* **Non-Blocking Flags**: Uses `FLAG_NOT_TOUCH_MODAL` so gesture navigation, notification shade pull-down, and the back gesture are never captured.

---

## 🎨 Human-Crafted OneUI Design System

Unlike generic app lockers with artificial card shadows and loud gradients, Lockeyy strictly follows **Samsung's OneUI Design Guidelines**:

* **AMOLED True Black**: Base palette set to pure `#000000` with `#18181B` grouped surface containers.
* **Ergonomic Thumb Placement**: All interaction elements (PIN keypad, 3x3 pattern dots) are anchored in the **bottom 45%** of the screen for natural one-handed thumb reach.
* **Punch-Hole & Notch Aware**: Every screen utilizes dynamic `statusBarsPadding()` to adapt to any camera cutout.
* **Minimalist Pattern Canvas**: Thick slate-silver dots with solid light grey connecting lines (`#E2E8F0`), clean stroke caps, and zero distracting bubbles.
* **Dialer Subtext**: Authentic numeric dialer buttons featuring international alphanumeric subtext (`2 ABC`, `3 DEF`...).

---

## 🔋 Battery & Efficiency

| | How Lockeyy works |
| :--- | :--- |
| **Main detection** | Window events from `AccessibilityService` |
| **Fallback detection** | Usage Stats, checked every 250 ms while protection is on |
| **Wake-locks** | None |

Battery and memory use have not been measured yet, so no figures are given.

---

## 📂 Project Structure

```
Lockeyy/
 ├── app/
 │    └── src/main/
 │         ├── java/com/ssecure/applock/
 │         │    ├── SSecureApp.kt                    # Application root & lifecycle
 │         │    ├── MainActivity.kt                  # Compose navigation router
 │         │    ├── data/
 │         │    │    ├── AppLockPreferences.kt       # Saved settings, with salted PIN and pattern hashes
 │         │    │    └── UnlockedSessionManager.kt   # Runtime session authentication manager
 │         │    ├── model/
 │         │    │    └── Models.kt                   # LockType & AppInfo data definitions
 │         │    ├── receiver/
 │         │    │    ├── BootReceiver.kt             # Boot completed listener
 │         │    │    ├── ScreenReceiver.kt           # Screen-off session lock trigger
 │         │    │    └── SamsungSystemBridge.kt      # Samsung OEM broadcast dispatcher
 │         │    ├── service/
 │         │    │    ├── AppLockAccessibilityService.kt # Real-time window state interceptor
 │         │    │    └── AppLockForegroundService.kt    # Foreground priority protection service
 │         │    └── ui/
 │         │         ├── apps/AppListScreen.kt       # App selector with search
 │         │         ├── dashboard/DashboardScreen.kt# OneUI hero card & permission status
 │         │         ├── lock/
 │         │         │    ├── LockScreenActivity.kt  # Fullscreen biometric/auth activity
 │         │         │    ├── PatternLockView.kt     # 3x3 Canvas pattern unlocker
 │         │         │    └── PinLockView.kt         # OneUI numeric phone keypad
 │         │         └── settings/
 │         │              ├── LockSettingsScreen.kt  # Master SwitchBar settings
 │         │              └── LockTypeSetupScreen.kt # Credential configuration wizard
 │         └── res/
 │              ├── drawable/                        # Lockeyy branding assets & icons
 │              └── values/themes.xml                # Theme.Lockeyy zero-animation styles
 ├── lockeyy-release.apk                             # Signed release APK (v1.0.0)
 ├── PRIVACY_POLICY.md                               # App store compliant privacy policy
 ├── STORE_SUBMISSION_GUIDE.md                       # Indus Appstore, APKPure & Uptodown guide
 └── build.gradle.kts                                # Modern Android Gradle configuration
```

---

## 🚀 Quick Download & Installation

### Option 1: Direct Release APK Install
Download the compiled, production-signed release APK directly:
👉 **[`lockeyy-release.apk`](lockeyy-release.apk)**

### Option 2: Install via ADB
```bash
git clone https://github.com/JoyalJose54/Lockeyy.git
cd Lockeyy
adb install -r lockeyy-release.apk
```

### Option 3: Build from Source
```bash
git clone https://github.com/JoyalJose54/Lockeyy.git
cd Lockeyy
./gradlew assembleRelease
```

---

## ⚙️ Initial Setup Guide

1. Open **Lockeyy** after installation.
2. Toggle on the master switch: **"Lock apps"**.
3. Set your preferred security credentials (**PIN** or **Pattern**).
4. Tap **"Grant Appear On Top"** (`SYSTEM_ALERT_WINDOW`) to allow instant lock overlays.
5. Tap **"Open Accessibility Settings"** and enable **Lockeyy** under Downloaded Apps.
6. Tap **Locked apps** to select your privacy-sensitive applications.

---

## 🔒 Security & Privacy Notice

* **Zero Cloud Dependence**: Lockeyy runs 100% offline. No internet permissions are used for analytics, tracking, or network communication.
* **Hashed Credentials**: PINs and patterns are stored as salted **PBKDF2** hashes in private app storage.
* **Limited Attempts**: After five wrong entries you must wait 30 seconds. The wait doubles with each further wrong entry, up to one hour.
* **Backup Protected**: `android:allowBackup="false"` is enforced to prevent unauthorized extraction of stored credentials via ADB.
* **Screen Privacy**: `LockScreenActivity` enforces `WindowManager.LayoutParams.FLAG_SECURE`, preventing screenshots, screen recordings, and task switcher preview snooping.

### Known limitations

* **The downloadable APK (v1.0.0) is older than this code.** It has a built-in default PIN and pattern until you set your own, and doesn't limit wrong entries. Build from source to get the fixes.
* Lockeyy's own settings aren't locked. Anyone using your unlocked phone can open Lockeyy and turn it off or change the PIN.
* Someone who can open Android Settings can turn off the accessibility service or uninstall the app. Lock the Settings app too.
* Some phones stop background services. Exclude Lockeyy from battery optimisation if locking becomes unreliable.

---

## 👨‍💻 Author

**Joyal Jose J**
* GitHub: [@JoyalJose54](https://github.com/JoyalJose54)


---

<div align="center">
<sub>Built for learning about Android security and accessibility services.</sub>
</div>
