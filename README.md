# VocabLoop (واژه‌یار) — Android Application

**VocabLoop (واژه‌یار)** is an offline-first, Persian-interface (RTL) Android application for Persian-speaking beginners learning English vocabulary through **FSRS-4.5** spaced repetition, active recall quizzes, Android TTS pronunciation, and structured AI-generated JSON vocabulary imports.

## Architecture & Tech Stack
- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3 (Light / Dark / System themes, full Persian RTL + English LTR isolation)
- **Architecture:** MVVM + Clean Architecture (`domain`, `data`, `ui`, `di`, `worker`)
- **Local Storage:** Room 2.6.1 (7 normalized entities, foreign keys, unique indices, non-destructive migration strategy)
- **Preferences:** Jetpack DataStore
- **Background Reminders:** WorkManager (`DailyReminderWorker`)
- **Serialization:** Kotlinx Serialization JSON (strict schema v1 validation)
- **Pronunciation:** Android `TextToSpeech` (`en-US` and `en-GB`)
- **Spaced Repetition:** Documented **FSRS-4.5** (`FsrsScheduler.kt`) with 17 official default parameters and 4 independent study directions (`EN_TO_FA`, `FA_TO_EN`, `CLOZE`, `LISTENING`)

## Building the APK via GitHub Actions (No Android Studio Required)
This project includes `.github/workflows/build-apk.yml`, which automatically runs unit tests (`testDebugUnitTest`) and builds the Debug APK (`assembleDebug`) on GitHub.

### Windows PowerShell Steps
```powershell
# 1. Extract VocabLoop_Android.zip and enter the project folder
cd VocabLoop

# 2. Initialize Git and push to a new GitHub repository
git init
git add .
git commit -m "Initial VocabLoop Android app"
git branch -M main
git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
git push -u origin main
```
> **Note:** Pushing via Git (rather than dragging files in the GitHub web UI) preserves the hidden `.github/workflows/build-apk.yml` folder.

Once pushed, open the **Actions** tab in your GitHub repository, wait for **Build VocabLoop APK & Run Tests** to finish, and download **VocabLoop-Debug-APK** from Artifacts.

## Testing JSON Import
A sample schema-v1 pack is provided in `sample_data/sample_pack_day1.json` (kept outside production code so no fake data appears in the app). Open **ورود بسته JSON** inside the app and paste or select that file.
