# Fix Profile Setup Navigation Hang

Address the issue where the app remains stuck on the Profile Setup screen even after clicking "Start Using Family Connect".

## User Review Required

> [!IMPORTANT]
> **Navigation Side Effects**: I am moving the navigation logic from the composable body to a `LaunchedEffect` in `AppNavGraph.kt`. This is the standard way to handle state-driven navigation in Jetpack Compose and will prevent navigation events from being missed during recomposition.
>
> **State Refresh Improvement**: I will enhance the logging and ensure the `authorizedUserFlow` correctly reacts to the `profileRefreshTrigger` by logging every step of the emission.

## Proposed Changes

### Navigation & State

#### [MODIFY] [AppNavGraph.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/navigation/AppNavGraph.kt)
- Wrap the navigation logic in `AppDestination.ProfileSetup.route` inside a `LaunchedEffect(authState)`.
- Add a loading state representation to prevent a blank screen while `getOrCreateProfile` is running.

#### [MODIFY] [AuthViewModel.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/auth/AuthViewModel.kt)
- Add more granular logging to the `authorizedUserFlow` and `completeProfile` methods to track the exact timing of state changes.
- Ensure `profileRefreshTrigger` is emitting correctly.

#### [MODIFY] [ProfileSetupScreen.kt](file:///T:/flutterprojects/FamilyConnect/app/src/main/java/com/usd/familyconnect/features/profile/ProfileSetupScreen.kt)
- Add a loading indicator to the "Start Using" button to show the user that work is in progress.

## Verification Plan

### Manual Verification
- **New User Flow**:
    1. Sign in with Google.
    2. Enter name, click "Start Using".
    3. Verify the button shows a loading state.
    4. Verify immediate navigation to `HomeScreen`.
- **Log Inspection**:
    1. Monitor Logcat for `FamilyConnectNavigation` and `FamilyConnectProfile`.
    2. Expect: `completeProfile: Update Success` -> `AuthState Transition: Loading` -> `AuthState Transition: Authenticated` -> `ProfileSetup -> Home`.
