
# 📁 App File Logger
A lightweight, plug‑and‑play utility for **logging**, **zipping**, **emailing**, and **managing app log files** inside your Android application.

This library provides:
- File‑based logging
- Encrypted ZIP log export
- One‑tap email sharing
- Automatic log management
- A ready‑made UI dialog (optional)

---
## 🚀 Installation & Setup

### 1️⃣ Add **JitPack** to your `settings.gradle`
```gradle
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### 2️⃣ Add the library dependency in your module's `build.gradle`
```gradle
dependencies {
    implementation "com.github.keshavgupta-mnnit:AppFileLogger:$latestVersion"
}
```
Get the **latest version** from the repository's **Releases** page.

---
## 🛠️ Implement `AppFileLogsDataProvider`
You must implement this interface to provide:
- **Receiver email list**
- **Email subject**
- **Email body**
- **ZIP encryption password (optional)**
- **App context + user/device IDs**

### Example implementation:
```kotlin
class AppFileLogsDataProviderImpl: AppFileLogsDataProvider {
    override fun getApplicationContext(): Context? {
        return MyApplication.getContext()
    }

    override fun enableLogs(): Boolean {
        return true
    }

    override fun getDeviceId(): String? {
        return "z1sad23"
    }

    override fun getUserId(): String?{
        return "123312"
    }

    override fun getEmailDetailsData(): EmailDetailsModel {
        return EmailDetailsModel(
            arrayOf("temp@gmail.com"),
            "App File Logs",
            "Please Find the Attached Log Files",
            "213sd1asd"
        )
    }

    override fun getFileSizeLimit(): Long {
        return 5L
    }

    override fun getOverallSizeLimit(): Long {
        return 50L
    }
}
```
> **Note:** If `zipEncryptionKey` is provided, the ZIP file will be **password protected**.

---
## 🧩 Initialize the Logger Module
Usually inside `Application.onCreate()`:
```kotlin
FileLogsModuleManager.initFileLogModuleManager(
    AppFileLogsDataProviderImpl()
)
```

---
## 🧰 Usage via `FileLogsManager`

### ➤ Add logs
```kotlin
FileLogsManager.addLog("TAG",'D',"My debug log message")
```

### ➤ Print all logs
```kotlin
FileLogsManager.printAllLogFiles()
```

### ➤ Email all log files
```kotlin
FileLogsManager.emailAllFileLogs()
```

### ➤ Clear logs
```kotlin
FileLogsManager.clearAllLogs()
```

### ➤ Show built‑in log actions dialog
```kotlin
FileLogsManager.showLogsActionsDialog(context)
```

---
## ✉️ Emailing Logs (Important)
When emailing logs, the module will:
1. Gather all log files
2. ZIP them
3. Apply **optional AES encryption**
4. Trigger an email intent with:
   - **Receiver list**
   - **Subject**
   - **Body**
   - **Encrypted ZIP attachment**

All of these values come from your `AppFileLogsDataProvider` implementation.

---
## 📦 Features Summary
- **File Logging** with timestamps
- **ZIP Export** of all logs
- **Encrypted ZIP Support**
- **Email Integration**
- **Log Actions Dialog**
- **Simple Integration**

---
## 🤝 Contributions
PRs and issues are welcome.

## ⭐ Support
If this project helps you, consider giving it a **star** on GitHub.
