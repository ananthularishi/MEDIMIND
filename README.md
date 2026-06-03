# MediMind: AI-Powered Medication Manager 💊

MediMind is a modern Android application designed to help users, especially seniors, manage their medications with ease and accuracy. By leveraging Google's Gemini AI, MediMind simplifies prescription entry and provides a robust, accessible reminder system.

## ✨ Key Features

*   **🤖 AI Prescription Scanner**: Take a photo of a prescription or medication bottle, and Gemini AI will automatically extract the medicine name, dosage, and schedule.
*   **⏰ High-Precision Alarms**: Uses `AlarmManager` and `WorkManager` to ensure reminders trigger exactly on time, even when the device is locked or the app is closed.
*   **👴 Senior-Friendly Interface**: 
    *   Large, high-contrast buttons and text for better readability.
    *   **Full-Screen Reminders**: A prominent overlay alert when it's time for a dose.
    *   **Visual Recognition**: Displays a photo of the medication during alerts to prevent errors.
*   **🔊 Voice Assistance**: Text-to-Speech (TTS) announcements for medication names and instructions.
*   **💬 AI Pharmacist**: Chat with a Gemini-powered geriatric pharmacist for information on side effects, interactions, and general guidance.
*   **📊 Adherence Tracking**: View chronological logs of taken, skipped, and snoozed doses.
*   **📉 Stock Management**: Automatic tracking of remaining quantities with refill alerts.

## 🛠 Tech Stack

*   **Language**: Kotlin
*   **UI Framework**: Jetpack Compose (Material 3)
*   **Database**: Room (Local persistence)
*   **AI Engine**: Google Gemini API
*   **Scheduling**: AlarmManager & Broadcast Receivers
*   **Architecture**: MVVM (Model-View-ViewModel)

## 🚀 Getting Started

### Prerequisites

*   [Android Studio Ladybug](https://developer.android.com/studio) or newer.
*   An Android device or emulator running API 24 (Nougat) or higher.
*   A Gemini API Key from [Google AI Studio](https://aistudio.google.com/).

### Installation

1.  **Clone the repository**:
    ```bash
    git clone https://github.com/your-username/medimind.git
    ```
2.  **Configure API Key**:
    *   Create a file named `.env` in the root directory.
    *   Add your Gemini API key: `GEMINI_API_KEY=your_key_here`
3.  **Build & Run**:
    *   Open the project in Android Studio.
    *   Sync Gradle and click the **Run** button.

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---
*Developed with ❤️ for a safer medication experience.*
# MEDIMIND
