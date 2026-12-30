<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/ifx-logo-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="assets/ifx-logo-light.png">
    <img src="assets/ifx-logo-light.png" alt="ifx logo" width="130" />
  </picture>

  <h1>ifx</h1>

  <p>
    <strong>If X, then do Y.</strong><br>
    <em>Say it. See it. Test it. Run it.</em><br>
    Turn one sentence into a working Android automation — visualized, tested safely, and running offline on your phone.
  </p>

  <p>
    <a href="docs/term-1"><img src="https://img.shields.io/badge/Term_1-Complete-C6FF3D?style=flat&labelColor=0A0A0A" alt="Term 1 Complete" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-C6FF3D?style=flat&labelColor=0A0A0A" alt="MIT License" /></a>
    <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-0A0A0A?style=flat&logo=kotlin&logoColor=C6FF3D" alt="Kotlin" /></a>
    <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/Jetpack_Compose-0A0A0A?style=flat&logo=jetpackcompose&logoColor=C6FF3D" alt="Jetpack Compose" /></a>
    <a href="https://developer.android.com/"><img src="https://img.shields.io/badge/Android_API_24+-0A0A0A?style=flat&logo=android&logoColor=C6FF3D" alt="Android API 24+" /></a>
    <a href="https://firebase.google.com/docs/ai-logic"><img src="https://img.shields.io/badge/Gemini_Live_API-0A0A0A?style=flat&logo=googlegemini&logoColor=C6FF3D" alt="Gemini Live API" /></a>
    <a href="https://firebase.google.com/"><img src="https://img.shields.io/badge/Firebase_Auth-0A0A0A?style=flat&logo=firebase&logoColor=C6FF3D" alt="Firebase Auth" /></a>
  </p>

  <p>
    <a href="#-overview">Overview</a> ·
    <a href="#-demo">Demo</a> ·
    <a href="#-term-1-documents">Documents</a> ·
    <a href="#-screenshots">Screenshots</a> ·
    <a href="#-key-modules--features">Features</a> ·
    <a href="#%EF%B8%8F-architecture--technology-stack">Tech Stack</a> ·
    <a href="#%EF%B8%8F-roadmap">Roadmap</a> ·
    <a href="#-setup--installation">Setup</a> ·
    <a href="#-license">License</a>
  </p>
</div>

---

## 📌 Overview

**ifx** is a native Android personal automation app built with Kotlin and Jetpack Compose for automation without the learning curve. Describe what you want by typing or speaking, inspect it as a visual workflow, test it safely in Dry-Run mode, and run it on your device — even offline.

Every **Spark** follows one simple model:

```text
Trigger (When) → Condition (If) → Action (Do)
```

> **Example:** When an email arrives containing `"deadline"`, extract the due date, add a Calendar reminder 1 day before, and save a summary to your Offline Notebook.

---

## 🎬 Demo

https://github.com/user-attachments/assets/04d16b68-ee98-46c7-adbd-b0336fbaefbe

---

## 📚 Term 1 Documents

<p>
  <a href="docs/term-1/ifx-graduation-report.pdf"><img src="https://img.shields.io/badge/Graduation_Report-PDF-C6FF3D?style=for-the-badge&labelColor=0A0A0A" alt="Open the graduation report (PDF)" /></a>
  <a href="docs/term-1/ifx-presentation.pdf"><img src="https://img.shields.io/badge/Presentation-PDF-C6FF3D?style=for-the-badge&labelColor=0A0A0A" alt="Open the presentation (PDF)" /></a>
</p>

The report (20 pages) covers the problem, requirements, system design, implementation and tests. The presentation (12 slides) is the short version.

---

## 📱 Screenshots

### Authentication & Onboarding

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <img src="assets/screenshots/12-welcome-auth.png" alt="Welcome to ifx" width="210" /><br />
        <sub><b>Welcome &amp; Auth Options</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="assets/screenshots/13-login.png" alt="Sign in screen" width="210" /><br />
        <sub><b>Sign In (Email, Google &amp; Guest)</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="assets/screenshots/14-register.png" alt="5-Step Registration" width="210" /><br />
        <sub><b>5-Step Validated Registration</b></sub>
      </td>
    </tr>
  </table>
</div>

### Core Automation, Builder & Offline Notebook

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%">
        <img src="assets/screenshots/01-home.png" alt="ifx Home screen" width="195" /><br />
        <sub><b>Home &amp; Sparks</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/02-builder.png" alt="Visual Workflow Builder" width="195" /><br />
        <sub><b>Visual Builder &amp; Dry-Run</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/03-notebook.png" alt="Offline Notebook" width="195" /><br />
        <sub><b>Offline Notebook</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/08-dark-mode.png" alt="ifx Dark Mode" width="195" /><br />
        <sub><b>Dark Mode</b></sub>
      </td>
    </tr>
  </table>
</div>

### ifx AI, Live Voice & Connected Apps

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%">
        <img src="assets/screenshots/04-ifx-ai.png" alt="ifx AI Assistant" width="195" /><br />
        <sub><b>ifx AI &amp; Live Voice</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/05-ai-model-sheet.png" alt="Choose Model sheet" width="195" /><br />
        <sub><b>Model Picker</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/11-ai-voice-picker.png" alt="Choose Voice sheet" width="195" /><br />
        <sub><b>Voice Picker &amp; Preview</b></sub>
      </td>
      <td align="center" width="25%">
        <img src="assets/screenshots/06-connected-apps.png" alt="Connected Apps" width="195" /><br />
        <sub><b>Connected Apps</b></sub>
      </td>
    </tr>
  </table>
</div>

### Profile, Run History & Localization

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <img src="assets/screenshots/07-profile.png" alt="Profile and Preferences" width="210" /><br />
        <sub><b>Profile &amp; Theme Toggle</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="assets/screenshots/10-run-history.png" alt="Run History" width="210" /><br />
        <sub><b>Live &amp; Dry-Run History</b></sub>
      </td>
      <td align="center" width="33%">
        <img src="assets/screenshots/09-language-picker.png" alt="10-Language Picker" width="210" /><br />
        <sub><b>10-Language Selector</b></sub>
      </td>
    </tr>
  </table>
</div>

---

## ✨ Key Modules & Features

- **Interactive Onboarding & App Tour:** Multi-page animated onboarding (`HorizontalPager`) and a replayable guided tour overlay.
- **Authentication & 5-Step Registration:** Email/Password (with verification & password reset), Google Sign-In via Credential Manager, Anonymous Guest Mode with 1-tap upgrade, and strict incomplete-registration protection.
- **ifx AI & Live Voice Assistant:** Real-time Gemini Live API voice conversation with live transcription, selectable modes (`Auto`, `ifx Pulse`, `ifx Flow`), 5 previewable voices, in-app actions, and a draggable floating AI dock.
- **AI Spark Creator:** Draft structured automations from a single spoken or typed sentence.
- **Visual Workflow Builder & Dry-Run Sandbox:** Pan-and-zoom node canvas with editable parameters, workflow validation, and zero-side-effect Dry-Run testing before activation.
- **On-Device Automation Engine:** Exact `AlarmManager` schedules with reboot persistence, native `CalendarContract` event & reminder insertion, and high-priority Android notifications.
- **Connected Apps (Gmail Inbox):** Read-only Gmail OAuth scanning with automatic deadline extraction for Email Sparks; WhatsApp, Telegram, Instagram, and Health Connect previewed for Term 2.
- **Offline Smart Notebook:** Local SQLite notes (auto-saved by Sparks or manual) with search, filters, localized tags, and pin-to-top sorting.
- **Swipe Gestures & Long-Press Menus:** Swipe cards to Favorite, Pin, or Delete with haptic feedback, a 5-second countdown Undo bar, and accessible long-press sheets.
- **Profile, Run History & Personalization:** Filterable Live/Dry-Run execution logs, profile photo & name customization, Light/Dark/Auto themes, and **10 languages** (English, Turkish, Arabic RTL, German, Spanish, French, Italian, Portuguese, Russian, Japanese).
- **Clean Session & Account Deletion:** Wipes local SQLite data, cancels active alarms, clears preferences, and deletes the Firebase account on request.

---

## 🛠️ Architecture & Technology Stack

- **Language:** Kotlin (`2.4.0`) · Android API `24–37`
- **Architecture:** Offline-first Reactive UDF (`StateFlow` / `SharedFlow`), Repository Pattern, `ViewModel`, Sealed UI & Result States
- **UI Layer:** Jetpack Compose (`BOM 2026.02.01`), Material 3, Custom Canvas Icons, Inter Typography, Edge-to-Edge Insets
- **AI & Voice:** Firebase AI Logic (`firebase-ai`), Gemini & Gemini Live API (bidirectional audio + function calling)
- **Authentication:** Firebase Authentication, Android Credential Manager (`googleid`, `play-services-auth`)
- **Local Storage:** On-device SQLite (`SQLiteOpenHelper` WAL mode) & Jetpack DataStore Preferences
- **Native Automation:** `AlarmManager`, `BroadcastReceiver` (`BOOT_COMPLETED`), `CalendarContract`, `NotificationCompat`, Gmail REST API (read-only)

---

## 🗺️ Roadmap

### Term 1: Functional Android MVP ✅
- [x] **Foundation & Auth:** Project setup, Firebase Auth (Email, Google, Guest), 5-step registration, onboarding & app tour
- [x] **AI & Live Voice:** Gemini Spark creator, `ifx AI` assistant with Gemini Live API voice, model & voice pickers
- [x] **Builder & Dry-Run:** Visual flowchart canvas, parameter editing, validation, and Dry-Run sandbox
- [x] **Offline Notebook & Swipe UX:** Local SQLite notes, swipe-to-Favorite/Pin/Delete with 5s Undo & long-press menus
- [x] **Real Actions & Connected Apps:** Exact alarms, reboot persistence, Calendar & notification dispatch, read-only Gmail Inbox triggers
- [x] **Localization & Themes:** 10 languages (including RTL Arabic) and Light / Dark / Auto themes

### Term 2: Advanced Android Capabilities 🔜
- [ ] Sensor triggers such as heart rate and activity via **Health Connect**
- [ ] Multi-app notification triggers (**WhatsApp**, **Telegram**, **Instagram**, and more)
- [ ] `ifx Core` multi-app & sensor reasoning mode
- [ ] Extensible architecture for adding new apps and triggers

---

## 🚀 Setup & Installation

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer) with **JDK 11+**
- **Android SDK** (`compileSdk = 37`, `minSdk = 24`)
- A **Firebase project** with **Authentication** and **Firebase AI Logic (Gemini Developer API)** enabled

### Build & Run Locally

```bash
# 1. Clone the repository
git clone https://github.com/samedTevin/ifx.git
cd ifx

# 2. Add your Firebase config file at:
#    app/google-services.json

# 3. Run tests and build the debug APK
./gradlew testDebugUnitTest assembleDebug
```

Open the project in Android Studio and run the `app` configuration on an emulator or physical Android device (API 24+).

---

## 🎓 About

Graduation project (**SWE497**) by **Samed Tevin**, Department of Software Engineering, **Altınbaş University**.  
Supervised by **Asst. Prof. Dr. Eman Alyasin**.

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

<br>

<div align="center">
  <sub>Built with care · <b>if x, then do y</b></sub>
</div>
