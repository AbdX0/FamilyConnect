package com.usd.familyconnect

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.usd.familyconnect.data.repository.PresenceRepository
import com.usd.familyconnect.data.repository.firebase.FirebasePresenceRepository
import com.usd.familyconnect.features.auth.AuthViewModel
import com.usd.familyconnect.features.call.CallViewModel
import com.usd.familyconnect.navigation.AppNavGraph
import com.usd.familyconnect.ui.theme.FamilyConnectTheme
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    
    private val TAG_NAV = "FamilyConnectNavigation"
    private val presenceRepository: PresenceRepository by lazy { FirebasePresenceRepository() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_NAV, "MainActivity: onCreate")
        enableEdgeToEdge()
        
        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        val callViewModel = ViewModelProvider(this)[CallViewModel::class.java]
        
        handlePresenceOnStart()

        setContent {
            FamilyConnectTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    AppNavGraph(
                        navController = navController,
                        authViewModel = authViewModel,
                        callViewModel = callViewModel
                    )
                }
            }
        }
    }

    private fun handlePresenceOnStart() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        lifecycleScope.launch {
            presenceRepository.setOnline(userId)
            
            val presence = presenceRepository.observePresence(userId).firstOrNull()
            if (presence?.isCalling == true) {
                presenceRepository.clearCallingStatus(userId)
            }
        }
    }

    override fun onDestroy() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            lifecycleScope.launch {
                presenceRepository.setOffline(userId)
            }
        }
        super.onDestroy()
    }
}
