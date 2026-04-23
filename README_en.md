# Plant Your Day

Plant Your Day is an interactive and gamified visual schedule designed to facilitate daily routines and promote autonomy and well-being for people with Autism Spectrum Disorder (ASD).

The application uses pictograms and a reward system based on a virtual garden to keep users motivated while following their daily tasks.

## Key Features

### User Experience (Student/User)
- Interactive Visual Schedule: A clear, chronological view of daily tasks with associated pictograms.
- Task Breakdown: Each activity can be divided into smaller, manageable steps to reduce anxiety and improve task completion.
- Gamified Progress (Garden View): As users complete their daily routines, they unlock and grow different types of flowers in a virtual garden. This visual feedback serves as a positive reinforcement and a clear indicator of daily achievements.
- Simplified Navigation: High-contrast UI and intuitive layout designed for accessibility.
- Adaptive View: Support for landscape orientation and various visual aids.

### Tutor Management (Tutor/Parent)
- Student Supervision: Manage multiple students and their individual schedules.
- Schedule Editor: Create and customize daily routines using a library of pictograms.
- ARASAAC Integration: Direct search and integration of the ARASAAC pictogram catalog.
- Templates: Save frequently used schedules or step sequences as templates for quick assignment.
- Visual Statistics: Track progress through completion rates and activity logs.
- Remote Synchronization: Activities can be managed and saved to a centralized server.

### Administrative Control (Admin)
- User Management: Create and manage accounts for tutors and students.
- Assignment: Link students to their respective tutors.
- Avatar Customization: Manage user profile pictures and basic information.

## Technology Stack

- Language: Kotlin
- UI Framework: Jetpack Compose with Material 3
- Networking: Retrofit and OkHttp for REST API communication
- Database: Room for offline-first data caching and persistence
- Image Loading: Coil for asynchronous image and pictogram rendering
- Persistence: DataStore for secure session and token management
- Media: Media3 ExoPlayer for video-based instructions
- Localization: Multi-language support (Catalan, Spanish, English)

## Project Structure

- `app/src/main/java/cat/oscar/plantyourday/data`: Data models, Room entities, and repositories.
- `app/src/main/java/cat/oscar/plantyourday/network`: API clients, interceptors, and network configuration.
- `app/src/main/java/cat/oscar/plantyourday/ui`: UI components, screens, and ViewModels.
- `app/src/main/java/cat/oscar/plantyourday/utils`: Helper classes, extension functions, and UI utilities.
- `app/src/main/res`: App resources including localized strings, colors, and theme definitions.
- `img/`: Screenshots and visual documentation.

## Setup and Requirements

- Android Studio: Iguana (2023.2.1) or newer recommended.
- Android SDK: Minimum API 24 (Android 7.0), Target API 36 (Android 15).
- Backend Server: The application expects a backend API running at the configured address (default: http://172.16.242.154:8000/).

To build the project:
1. Clone the repository.
2. Open the project in Android Studio.
3. Sync Gradle projects.
4. Run the application on an emulator or physical device.

## Localization

The application is localized in the following languages:
- Catalan (Default)
- Spanish
- English

## License

Copyright 2026 Plant Your Day. All rights reserved.
