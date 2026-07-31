package com.usd.familyconnect.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.usd.familyconnect.data.model.*
import com.usd.familyconnect.features.auth.AuthState
import com.usd.familyconnect.features.auth.AuthViewModel
import com.usd.familyconnect.features.auth.LoginScreen
import com.usd.familyconnect.features.call.*
import com.usd.familyconnect.features.home.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.features.profile.ProfileSetupScreen
import com.usd.familyconnect.features.profile.ProfileScreen
import com.usd.familyconnect.features.profile.ProfileViewModel
import com.usd.familyconnect.features.settings.SettingsScreen
import com.usd.familyconnect.features.files.FilesScreen
import com.usd.familyconnect.features.files.FilesViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.usd.familyconnect.features.splash.SplashScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import com.usd.familyconnect.media.MediaCallManager
import com.usd.familyconnect.utils.HandleCallPermissions

/**
 * The main Navigation Graph for the application.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    callViewModel: CallViewModel,
    startDestination: String = AppDestination.Splash.route
) {
    val TAG_NAV = "FamilyConnectNavigation"
    val authState by authViewModel.authState.collectAsState()
    val incomingCall by callViewModel.incomingCall.collectAsState()
    val navActions = remember(navController) { NavigationActions(navController) }
    val context = LocalContext.current
    val mediaManager = remember { MediaCallManager(context) }

    // Global listener for incoming calls
    LaunchedEffect(incomingCall) {
        incomingCall?.let {
            Log.d(TAG_NAV, "Navigating to Incoming Call Screen")
            navController.navigate(AppDestination.IncomingCall.route)
        }
    }

    // Initialize Media Repository once
    LaunchedEffect(Unit) {
        callViewModel.initMediaRepository(mediaManager)
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            )
        }
    ) {
        composable(AppDestination.Splash.route) {
            LaunchedEffect(authState) {
                Log.d(TAG_NAV, "AppNavGraph: Splash observed AuthState: $authState")
                kotlinx.coroutines.delay(2000)
                
                when (authState) {
                    is AuthState.Authenticated -> {
                        Log.d(TAG_NAV, "Splash -> Home")
                        navController.navigate(AppDestination.Home.route) {
                            popUpTo(AppDestination.Splash.route) { inclusive = true }
                        }
                    }
                    is AuthState.ProfileIncomplete -> {
                        Log.d(TAG_NAV, "Splash -> Profile Setup")
                        navController.navigate(AppDestination.ProfileSetup.route) {
                            popUpTo(AppDestination.Splash.route) { inclusive = true }
                        }
                    }
                    is AuthState.Unauthenticated, is AuthState.Error -> {
                        Log.d(TAG_NAV, "Splash -> Login")
                        navController.navigate(AppDestination.Login.route) {
                            popUpTo(AppDestination.Splash.route) { inclusive = true }
                        }
                    }
                    else -> {}
                }
            }
            SplashScreen()
        }

        composable(AppDestination.Login.route) {
            LaunchedEffect(authState) {
                Log.d(TAG_NAV, "AppNavGraph: Login observed AuthState: $authState")
                if (authState is AuthState.Authenticated) {
                    Log.d(TAG_NAV, "Login -> Home")
                    navController.navigate(AppDestination.Home.route) {
                        popUpTo(AppDestination.Login.route) { inclusive = true }
                    }
                } else if (authState is AuthState.ProfileIncomplete) {
                    Log.d(TAG_NAV, "Login -> Profile Setup")
                    navController.navigate(AppDestination.ProfileSetup.route) {
                        popUpTo(AppDestination.Login.route) { inclusive = true }
                    }
                }
            }
            LoginScreen(viewModel = authViewModel)
        }

        composable(AppDestination.ProfileSetup.route) {
            LaunchedEffect(authState) {
                Log.d(TAG_NAV, "ProfileSetupScreen observed AuthState: $authState")
                if (authState is AuthState.Authenticated) {
                    Log.d(TAG_NAV, "ProfileSetup -> Home")
                    navController.navigate(AppDestination.Home.route) {
                        popUpTo(AppDestination.ProfileSetup.route) { inclusive = true }
                    }
                }
            }

            val user = (authState as? AuthState.ProfileIncomplete)?.user
            if (user != null) {
                ProfileSetupScreen(
                    initialName = user.fullName,
                    initialPhotoUrl = user.profilePhotoUrl,
                    onComplete = { name, photoUrl ->
                        authViewModel.completeProfile(name, photoUrl)
                    }
                )
            } else if (authState is AuthState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary)
                }
            }
        }

        composable(AppDestination.Home.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                HomeScreen(
                    userName = user.fullName,
                    onFamilyMembersClick = { navActions.navigateToFamilyMembers() },
                    onAddMemberClick = { navActions.navigateToAddMember() },
                    onFilesClick = { navActions.navigateToFiles() },
                    onSettingsClick = { navActions.navigateToSettings() }
                )
            }
        }

        composable(AppDestination.FamilyMembers.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                val homeViewModel: HomeViewModel = viewModel()
                val familyMembers by homeViewModel.familyMembers.collectAsState()
                val isLoading by homeViewModel.isLoading.collectAsState()
                
                LaunchedEffect(user.id) {
                    homeViewModel.init(user.id)
                }

                FamilyMembersScreen(
                    members = familyMembers,
                    isLoading = isLoading,
                    onMemberClick = { member -> 
                        navActions.navigateToMemberDetail(member.id)
                    },
                    onBackClick = { navActions.navigateBack() }
                )
            }
        }

        composable(
            route = AppDestination.MemberDetail.route,
            arguments = listOf(navArgument("memberId") { type = NavType.StringType })
        ) { backStackEntry ->
            val memberId = backStackEntry.arguments?.getString("memberId")
            val user = (authState as? AuthState.Authenticated)?.user
            
            if (user != null && memberId != null) {
                val homeViewModel: HomeViewModel = viewModel()
                val detailViewModel: MemberDetailViewModel = viewModel()
                
                val member by homeViewModel.familyRepository.getFamilyMemberById(memberId)
                    .collectAsState(initial = null)
                val messages by detailViewModel.messages.collectAsState()

                LaunchedEffect(memberId) {
                    detailViewModel.init(user.id, memberId)
                }

                member?.let {
                    MemberDetailScreen(
                        member = it,
                        messages = messages,
                        onSendMessage = { text -> detailViewModel.sendMessage(text) },
                        onVideoCall = { 
                            callViewModel.initiateCall(it, CallType.VIDEO)
                            navController.navigate(AppDestination.OutgoingCall.route)
                        },
                        onAudioCall = { 
                            callViewModel.initiateCall(it, CallType.AUDIO)
                            navController.navigate(AppDestination.OutgoingCall.route)
                        },
                        onSendPhoto = { /* TODO */ },
                        onSendVideo = { /* TODO */ },
                        onBackClick = { navActions.navigateBack() }
                    )
                }
            }
        }

        composable(AppDestination.AddMember.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                val addMemberViewModel: AddMemberViewModel = viewModel()
                AddMemberScreen(
                    user = user,
                    viewModel = addMemberViewModel,
                    onBackClick = { navActions.navigateBack() }
                )
            }
        }

        composable(AppDestination.IncomingCall.route) {
            // Auto-dismiss if call is canceled
            LaunchedEffect(incomingCall) {
                if (incomingCall == null) {
                    Log.d(TAG_NAV, "Incoming call canceled by caller, dismissing...")
                    navController.popBackStack()
                }
            }

            HandleCallPermissions(
                isVideo = incomingCall?.callType == CallType.VIDEO,
                onPermissionGranted = {},
                onPermissionDenied = { navController.popBackStack() }
            )
            incomingCall?.let { request ->
                IncomingCallScreen(
                    callRequest = request,
                    onAccept = { 
                        callViewModel.acceptCall(request)
                        navController.navigate(AppDestination.ActiveCall.route) {
                            popUpTo(AppDestination.IncomingCall.route) { inclusive = true }
                        }
                    },
                    onReject = { 
                        callViewModel.rejectCall(request.callId)
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(AppDestination.OutgoingCall.route) {
            val currentCall by callViewModel.currentCall.collectAsState()
            val callState by callViewModel.callState.collectAsState()
            
            HandleCallPermissions(
                isVideo = currentCall?.callType == CallType.VIDEO,
                onPermissionGranted = {},
                onPermissionDenied = { navController.popBackStack() }
            )
            
            LaunchedEffect(callState) {
                if (callState == CallStatus.ACCEPTED) {
                    navController.navigate(AppDestination.ActiveCall.route) {
                        popUpTo(AppDestination.OutgoingCall.route) { inclusive = true }
                    }
                } else if (callState == CallStatus.CANCELLED || callState == CallStatus.REJECTED || callState == CallStatus.TIMEOUT) {
                    navController.popBackStack()
                }
            }

            currentCall?.let { request ->
                OutgoingCallScreen(
                    callRequest = request,
                    onCancel = { 
                        callViewModel.endCall()
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(AppDestination.ActiveCall.route) {
            val currentCall by callViewModel.currentCall.collectAsState()
            currentCall?.let { request ->
                CallScreen(
                    callRequest = request,
                    viewModel = callViewModel,
                    eglContext = mediaManager.eglContext,
                    onCallEnded = { navController.popBackStack() }
                )
            }
        }

        composable(AppDestination.Files.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                val filesViewModel: FilesViewModel = viewModel()
                FilesScreen(
                    user = user,
                    viewModel = filesViewModel,
                    onBackClick = { navActions.navigateBack() }
                )
            }
        }

        composable(AppDestination.Settings.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                SettingsScreen(
                    onProfileClick = { navActions.navigateToProfile() },
                    onSignOut = { context -> authViewModel.signOut(context) },
                    onBackClick = { navActions.navigateBack() }
                )
            }
        }

        composable(AppDestination.Profile.route) {
            val user = (authState as? AuthState.Authenticated)?.user
            if (user != null) {
                val profileViewModel: ProfileViewModel = viewModel()
                ProfileScreen(
                    user = user,
                    viewModel = profileViewModel,
                    onBackClick = { navActions.navigateBack() }
                )
            }
        }
    }
}
