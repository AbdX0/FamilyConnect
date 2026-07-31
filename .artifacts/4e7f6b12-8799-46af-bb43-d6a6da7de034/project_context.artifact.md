# Family Connect: Comprehensive Project Report (Complete Context)

This report provides a full technical overview of the **Family Connect** Android application. It is designed to give AI systems (like ChatGPT) immediate, high-fidelity context on every major system in the project.

---

## 🏗 Architecture & Tech Stack
- **Architecture**: Clean Architecture + MVVM.
- **UI**: 100% Jetpack Compose (Material 3). Optimized for elderly users (Accessibility focus).
- **Backend**: Firebase (Firestore, Auth, Storage, Cloud Messaging).
- **Real-time Comms**: WebRTC for Audio/Video calling.
- **Dependency Injection**: Manual/Constructor-based (ViewModels use explicit Repository parameters).
- **Asynchrony**: Kotlin Coroutines & Flow (heavy use of `callbackFlow` for real-time Firestore updates).

---

## 📂 Deep Dive: File Structure & Logic

### 1. The Communications Engine (`com.usd.familyconnect.media` & `.features.call`)
This is the most complex part of the app.
- **`WebRTCManager.kt`**: Low-level wrapper around the WebRTC SDK. Handles `PeerConnectionFactory`, `SdpObserver`, `IceCandidates`, and camera/audio track management.
- **`MediaCallManager.kt`**: Bridges the low-level WebRTC logic with the app's high-level signaling.
- **`CallViewModel.kt`**: Manages the UI state of a call (Ringing, Connected, Muted, Duration). Listens for incoming calls globally via `authRepository`.
- **`CallRepository.kt` / `FirebaseCallRepository.kt`**: Uses Firestore as a signaling server to exchange SDP offers/answers and ICE candidates.

### 2. The Private Family Network (`com.usd.familyconnect.features.home`)
Recently redesigned to replace phone contacts.
- **`FamilyRepository.kt`**: Central logic for linking users. Each user has a `familyCode`. Linking is a two-way transaction in Firestore.
- **`PresenceRepository.kt`**: Uses Firestore to track `isOnline` and `isCalling` flags. `MainActivity` sets these on start/stop.
- **`ChatRepository.kt`**: Manages a sub-collection of `messages` between two users. Derived `chatId` is a sorted UID pair (e.g., `uid1_uid2`).

### 3. Authentication & Onboarding (`com.usd.familyconnect.features.auth`)
Strict state-driven flow.
- **`AuthState.kt`**: Includes `ProfileIncomplete` state.
- **`AuthViewModel.kt`**: The "Brain" of navigation. It uses a `profileRefreshTrigger` (SharedFlow) to force the app to re-evaluate Firestore data once a user saves their profile.
- **`AppNavGraph.kt`**: Uses `LaunchedEffect(authState)` to handle high-level redirects (Login -> Profile Setup -> Home).

### 4. Shared Utilities & UI Components
- **`PermissionHandler.kt`**: Centralized logic for requesting Camera/Mic permissions specifically for elderly-friendly flows.
- **`CallTimeoutManager.kt`**: Automatically ends calls if no answer is received within 30 seconds.
- **`FamilyCard.kt` / `PrimaryButton.kt`**: Custom components with specific padding, shapes, and high-contrast colors.

---

## 🚀 Key Redesign Logic: Contact-Free System
The app no longer reads Android Contacts.
1. **Invite**: User A shares their 6-digit code.
2. **Join**: User B enters the code.
3. **Link**: Firestore transaction adds User B to User A's `linkedMembers` array and vice-versa.
4. **Display**: `FamilyMembersScreen` only shows users in the `linkedMembers` array, allowing for a strictly private family network.

---

## ⚠️ Known Issues & Technical Debt

- **Navigation Sensitivity**: The `AppNavGraph` is highly sensitive to `AuthState` changes. Changes to `AuthViewModel` must be done carefully to avoid "Login Hangs".
- **Media Support**: Chat currently supports `IMAGE` and `VIDEO` types in the model, but the `MemberDetailScreen` UI buttons are currently placeholders (`TODO`).
- **Notification Integration**: `FamilyFirebaseMessagingService` needs to be linked to `ChatRepository` to show "New Message" banners when the app is in the background.
- **WebRTC Cleanup**: If a user kills the app during a call, the signaling state in Firestore might remain "Ringing" or "Connected" until a timeout or manual reset.

---

## 🤖 GPT Context Instructions
1. **State First**: When fixing navigation, always look at `AuthViewModel` and `AppNavGraph`.
2. **Repository Pattern**: Do not add Firebase code to ViewModels. Add it to the Repository implementations.
3. **Accessibility**: Maintain high contrast and large touch targets (64dp height for main buttons).
4. **Real-time**: Use `Flow` and `collectAsState` for anything involving other family members (Status, Chat, Gallery).
