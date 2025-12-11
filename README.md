# ORK ID Solutions - Student ID Management System

A comprehensive, role-based Student ID Card Management System building with **Android (Jetpack Compose)** and **Firebase**. Designed for educational institutions to streamline student data management, ID card generation, and administrative operations.

> **Developed by**: Gooty Mohammed Sameer Khan

## 📱 Features

### 🎓 For Students
- **Digital ID Card**: View complete profile details including photo, admission number, and hierarchy info.
- **Hierarchy Awareness**: Automatically resolves and displays School, Branch, Class, and Section names.
- **Real-time Notifications**: Receive announcements and updates directly from the admin.
- **Support Access**: Integrated support module to view contact details or get help.

### 🛡️ For Admins
- **Hierarchy Management**: Add, edit, or delete Schools, Branches, Classes, and Sections.
- **Student Management**: Register new students, edit existing profiles, and manage approval statuses.
- **Excel Export**: Export student data to Excel (.xlsx) with flexible filtering options (by School, Class, etc.).
- **Announcement System**: specific notifications to all students.
- **Dynamic Settings**: Update support contact information directly from the app.

## 🛠️ Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material3)
- **Backend/Database**: Firebase Firestore
- **Authentication**: Firebase Auth
- **Image Loading**: Coil
- **Asynchronous**: Kotlin Coroutines & Flow
- **Navigation**: Jetpack Compose Navigation

## 🚀 Getting Started

### Prerequisites
- Android Studio Koala or newer.
- JDK 17.
- A Firebase Project with Firestore and Auth enabled.

### Installation
1.  Clone the repository:
    ```bash
    git clone https://github.com/Khans2002/Student-ID-Cards-Android-App.git
    ```
2.  Open the project in Android Studio.
3.  Add your `google-services.json` file to the `app/` directory.
4.  Sync Gradle and Run on an Emulator or Device.

## 🔒 Security

This app uses Firestore Security Rules to ensure data privacy:
- **Students** can only view/edit their own data.
- **Admins** have full access to manage hierarchy and all student records.

## 📄 License
Copyright © 2025 ORK ID Solutions. All Rights Reserved.
