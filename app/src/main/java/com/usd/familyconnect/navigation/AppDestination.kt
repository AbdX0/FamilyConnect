package com.usd.familyconnect.navigation

/**
 * Sealed class representing all destinations in the application.
 * Routes are defined as strings to be used with Navigation Compose.
 */
sealed class AppDestination(val route: String) {
    data object Splash : AppDestination("splash")
    data object Login : AppDestination("login")
    data object Home : AppDestination("home")
    data object Files : AppDestination("files")
    data object Settings : AppDestination("settings")
    data object AddMember : AppDestination("add_member")
    data object ProfileSetup : AppDestination("profile_setup")
    data object Profile : AppDestination("profile")
    data object FamilyMembers : AppDestination("family_members")
    data object MemberDetail : AppDestination("member_detail/{memberId}") {
        fun createRoute(memberId: String) = "member_detail/$memberId"
    }
    
    // Calling destinations
    data object IncomingCall : AppDestination("incoming_call")
    data object OutgoingCall : AppDestination("outgoing_call")
    data object ActiveCall : AppDestination("active_call")
    
    // Older destinations with arguments (kept for compatibility or future use)
    data object AudioCall : AppDestination("audioCall/{memberId}") {
        fun createRoute(memberId: String) = "audioCall/$memberId"
    }
    
    data object VideoCall : AppDestination("videoCall/{memberId}") {
        fun createRoute(memberId: String) = "videoCall/$memberId"
    }
}
