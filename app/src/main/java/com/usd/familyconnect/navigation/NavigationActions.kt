package com.usd.familyconnect.navigation

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

/**
 * Helper class to manage navigation actions across the app.
 * Encapsulates the NavController logic to keep UI code clean.
 */
class NavigationActions(private val navController: NavHostController) {

    fun navigateToLogin() {
        navController.navigate(AppDestination.Login.route) {
            // Pop up to the start destination to avoid building up a large stack
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
            }
        }
    }

    fun navigateToHome() {
        navController.navigate(AppDestination.Home.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
            }
        }
    }

    fun navigateToFiles() {
        navController.navigate(AppDestination.Files.route)
    }

    fun navigateToAddMember() {
        navController.navigate(AppDestination.AddMember.route)
    }

    fun navigateToSettings() {
        navController.navigate(AppDestination.Settings.route)
    }

    fun navigateToProfile() {
        navController.navigate(AppDestination.Profile.route)
    }

    fun navigateToFamilyMembers() {
        navController.navigate(AppDestination.FamilyMembers.route)
    }

    fun navigateToMemberDetail(memberId: String) {
        navController.navigate(AppDestination.MemberDetail.createRoute(memberId))
    }

    fun navigateToAudioCall(memberId: String) {
        navController.navigate(AppDestination.AudioCall.createRoute(memberId))
    }

    fun navigateToVideoCall(memberId: String) {
        navController.navigate(AppDestination.VideoCall.createRoute(memberId))
    }
    
    fun navigateBack() {
        navController.popBackStack()
    }
}
