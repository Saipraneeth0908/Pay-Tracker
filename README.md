# PayTrack Simple (Native Android Kotlin App)

A native Android daily work hours, split shift, pay rate, miscellaneous expenses, and pay receipt tracker written in **Kotlin** and **Jetpack Compose** using local **Room Database** persistence.

---

## 🚀 Key Features Built in This Workspace

1. **Clean Dashboard UI**:
   - High-contrast visual cashflow cards showing remaining balances due, total gross pay, logged payments, and extra expenses.
   - Live metrics summary for the current week and active pay period.
2. **Add Work Entry Screen**:
   - Support for dynamic split shifts (add block shifts in one click).
   - DateTime pickers that automatically populate weekday names and calculate overlapping time differences (supports shifts crossing midnight).
   - Standard ($11) versus Alone ($15) shift toggle which auto-calculates base pays.
   - Real-time gross calculations preview updated live as you type.
3. **Entries Log with Detail Popovers**:
   - Lists of historical entries sorted by date.
   - Dynamic search by notes, descriptions, or days, and month-by-month filters.
   - Expanding toggles showing split shifts, manual rates, notes, and individual expense line items.
4. **Payments Tracker**:
   - Record wages and receipts.
   - Real-time calculations: Total Due - Payments Received = Remaining Outstanding Balance.
5. **Pay Period Summary and Calculator**:
   - Custom start and end date selectors with range-specific calculations of base pay, overtime, and dues.
6. **Smart Pasting Raw Notes Parser**:
   - Paste multi-line text notes in varying formats with names, date numbers, or "alone" keywords.
   - Highlights uncertain rows in red for correction before saving.
7. **Local Room Database Cache**:
   - 100% offline-ready Room schema tracking entries, split shifts, miscellaneous expenses, and user configurations.
8. **Export Suite**:
   - Export range data to custom CSV, Microsoft Excel-compatible CSV (with standard BOM headers), or high-fidelity visual PDF summaries generated natively.

---

## 🛠️ Folder Structure Generated inside `@/app/...`

- **`MainActivity.kt`**: Primary ComponentActivity layout containing the navigation scaffold and bottom selector bar.
- **`data/`**:
  - `entity/`: Database rows representing `SettingsEntity`, `WorkEntryEntity`, `ShiftEntity`, `MiscellaneousEntity`, and `PaymentEntity`.
  - `model/`: Composite `WorkEntryWithDetails` relational join class.
  - `dao/`: `PayTrackDao` interface supporting reactive Flow streams and transactional Room actions.
  - `database/`: `PayTrackDatabase` thread-safe Room SQLite Singleton builder.
  - `repository/`: `PayTrackRepository` coordinating atomic transactions.
- **`ui/`**:
  - `theme/`: Day/Night colors palette (`Theme.kt`).
  - `viewmodel/`: `PayTrackViewModel` handling computational states, filters, search engines, and smart parsers.
  - `screens/`: All individual screens (`DashboardScreen.kt`, `AddWorkEntryScreen.kt`, `WorkEntryListScreen.kt`, `PaymentsScreen.kt`, `PayPeriodSummaryScreen.kt`, `SettingsScreen.kt`, `SmartImportScreen.kt`).
- **`util/`**:
  - `DateTimeUtils.kt`: Midnight-wrap time calculator and rounding methods.
  - `SmartParser.kt`: Text matching tokenization algorithm.
  - `Exporter.kt`: Canvas PDF synthesizer and Excel BOM CSV builder.

---

## 📂 Importing This Project in Android Studio

To compile and execute this project in Android Studio, follow these simple blocks of steps:

### Core Requirements
- **Android Studio Jellyfish / Koala** or newer.
- **JDK 21** configured in JVM preferences.

### Steps to Run
1. **Download/Export Code**:
   - Use the AI Studio top Settings menu to **Export to ZIP** or push to a **GitHub Repository**.
2. **Import inside Android Studio**:
   - Launch Android Studio and click **Open**.
   - Select the root folder containing `settings.gradle.kts`. Android Studio will automatically resolve the Gradle configurations.
3. **Gradle Synchronizing**:
   - Let Android Studio index the Gradle dependencies. 
   - Note: The project is pre-configured with Android SDK 36, Kotlin 2.2.10, AGP 9.1.1, and Gradle 9.3.1.
4. **Run App**:
   - Connect your physical Android phone (with USB debugging active) or boot a Virtual Device Emulator inside Android Studio.
   - Click the green **Run** triangle icon to build and deploy.

---

## 📝 Copy-Paste Sample Data for testing Smart Import

Open the **Smart Notes Parser** (icon inside top bar) and paste the following rough notes to see the instant parser in action:

```text
Thursday, 14th : 6:30 pm - 9:50 pm
Friday, 15th : 9:00 am - 7:15 pm alone
Saturday, 16th : 6 pm - 9pm
8am - 6:30 pm + 8pm - 8:45 pm
```

---

## ⚖️ Standard Calculation Settings Supported

- **Decimal Hours**: Calculated as `minutes / 60`.
- **Rounding methods** selectable in settings:
  - **Exact**: Raw fractional calculations (e.g. `11.6666...`).
  - **Standard 2 Debts**: Rounds to strict 2 decimals (e.g. `11.67`).
  - **Quarter Rounds (15 mins)**: Rounds to nearest quarter hour increment (e.g. `11.75`).
