# Family Connect: Detailed Project Audit & Issue Investigation

This document provides an exhaustive file-by-file breakdown of the project and a deep-dive investigation into existing bugs, technical debt, and architectural risks.

---

## 📂 Exhaustive File-by-File Audit

### 🏗 Core & Navigation
- **[MainActivity.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/MainActivity.kt)**: Entry point. Manages high-level presence (`setOnline`/`setOffline`) and initializes the global `AuthViewModel` and `CallViewModel`.
- **[AppNavGraph.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/navigation/AppNavGraph.kt)**: The "Central Nervous System". Defines all screen routes and handles critical state-driven redirections (Login -> Profile Setup -> Home).
- **[AppDestination.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/navigation/AppDestination.kt)**: Type-safe route definitions.
- **[NavigationActions.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/navigation/NavigationActions.kt)**: Decouples navigation logic from UI components.

### 🔐 Authentication & Onboarding
- **[AuthViewModel.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/auth/AuthViewModel.kt)**: Orchestrates auth state. Uses `profileRefreshTrigger` to solve the Firestore/Auth sync delay.
- **[AuthState.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/auth/AuthState.kt)**: Defines states including `ProfileIncomplete`.
- **[ProfileSetupScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/profile/ProfileSetupScreen.kt)**: Jetpack Compose onboarding screen for Name and Photo.
- **[LoginScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/auth/LoginScreen.kt)**: Google Sign-In UI.

### 👨‍👩‍👧 Family & Home
- **[HomeScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/home/HomeScreen.kt)**: Main dashboard with large touch targets for elderly accessibility.
- **[FamilyMembersScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/home/FamilyMembersScreen.kt)**: Displays linked members with real-time status indicators.
- **[AddMemberScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/home/AddMemberScreen.kt)**: Family code entry/sharing UI.
- **[MemberDetailScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/home/MemberDetailScreen.kt)**: Combined profile and real-time chat view.

### 📞 Communications (WebRTC)
- **[CallViewModel.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/call/CallViewModel.kt)**: Manages call lifecycle and UI states (Ringing, Connected, Duration).
- **[WebRTCManager.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/media/WebRTCManager.kt)**: Low-level SDK wrapper for peer connections and media tracks.
- **[MediaCallManager.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/media/MediaCallManager.kt)**: Orchestrates signaling between WebRTC and Firestore.
- **[CallTimeoutManager.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/utils/CallTimeoutManager.kt)**: Safety logic to kill orphaned "Ringing" calls.

### 📊 Data & Repositories
- **[FirebaseFamilyRepository.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/data/repository/firebase/FirebaseFamilyRepository.kt)**: Handles two-way transactions for linking members.
- **[FirebaseChatRepository.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/data/repository/firebase/FirebaseChatRepository.kt)**: Real-time messaging using sorted-UID chatId logic.
- **[FirebasePresenceRepository.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/data/repository/firebase/FirebasePresenceRepository.kt)**: Manages `isOnline` and `isCalling` flags in Firestore.
- **[FirebaseCallRepository.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/data/repository/firebase/FirebaseCallRepository.kt)**: Firestore signaling implementation (Offers/Answers/ICE).

---

## 🔍 Investigation: Critical Issues & Architectural Risks

### 1. WebRTC Signaling "Zombie" Calls
> [!CAUTION]
> **Issue**: If the app is force-killed during a call, the signaling document in Firestore remains in the `ACCEPTED` or `RINGING` state indefinitely.
> **Risk**: The other peer might see a frozen video or remain in a "Connecting" state forever.
> **Potential Fix**: Implement a Firestore "Last Updated" timestamp for call documents and have peers auto-terminate if the timestamp is older than 10 seconds.

### 2. Incomplete Chat Seen/Delivered Logic
> [!WARNING]
> **Issue**: `FirebaseChatRepository.markAsSeen` is currently a placeholder.
> **Impact**: Message delivery status (Seen/Delivered) is not updated in the UI, which is confusing for users.
> **Risk**: Elderly users might think their message wasn't received.

### 3. Dual-Presence Collision
> [!NOTE]
> **Issue**: Presence is managed via `MainActivity` lifecycle (`onStart`/`onDestroy`).
> **Risk**: If the user navigates between activities (though currently single-activity), or if a crash occurs, `setOffline` might not be called.
> **Better Approach**: Use Firestore "onDisconnect" functionality (if supported by client SDK) or a Cloud Function to clean up stale online statuses.

### 4. Media Chat Placeholders
> [!IMPORTANT]
> **Issue**: "Send Photo" and "Send Video" buttons in `MemberDetailScreen` are currently `TODO` blocks.
> **Impact**: Major feature gap in the "Gallery & Communication" core requirement.

### 5. Add Member: Concurrency Edge Case
> [!NOTE]
> **Issue**: In `FirebaseFamilyRepository.addMemberByCode`, the transaction updates both users.
> **Risk**: If User A and User B enter each other's codes at the exact same millisecond, the transaction might fail or create duplicate entries.
> **Status**: Current implementation uses `arrayUnion`, which is idempotent and safe, but requires careful monitoring of the 30-member array limit in Firestore.

---

## 🛠 Manual Testing Priorities
1. **The "Relaunch" Test**: Sign in -> Complete Profile -> Kill App -> Open App. Ensure it lands on Home, not Login or Profile Setup.
2. **The "Ghost Call" Test**: Start a call -> Force close app on Caller device. Verify Receiver device handles the disconnection gracefully within 30 seconds.
3. **The "Bad Code" Test**: Enter an invalid Family Code. Verify the error message is clear and the UI doesn't hang.
4. **The "Accessibility" Test**: Verify all buttons on the `MemberDetailScreen` are at least 64dp high and text is readable by users with low vision.
