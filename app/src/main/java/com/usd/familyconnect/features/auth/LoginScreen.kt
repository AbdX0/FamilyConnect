package com.usd.familyconnect.features.auth

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.usd.familyconnect.ui.components.PrimaryButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

/**
 * Login screen designed for elderly accessibility.
 * Features a single large Google Sign-In button.
 */
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val TAG = "FamilyConnectAuth"
    val authState by viewModel.authState.collectAsState()
    val context = LocalContext.current
    
    val isLoading = authState is AuthState.Loading
    val errorMessage = (authState as? AuthState.Error)?.message

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(AppDimensions.PaddingLarge),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = AppColors.Primary
        )

        Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))

        Text(
            text = "Family Connect",
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(AppDimensions.PaddingSmall))

        Text(
            text = "Keeping Family Close",
            style = MaterialTheme.typography.bodyLarge,
            color = AppColors.TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.weight(1f))

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = AppColors.Error,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = AppDimensions.PaddingMedium)
            )
            Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))
        }

        if (isLoading) {
            CircularProgressIndicator(
                color = AppColors.Primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))
        } else {
            PrimaryButton(
                text = "Continue with Google",
                onClick = { 
                    Log.d(TAG, "LoginScreen: Continue with Google clicked")
                    viewModel.signInWithGoogle(context) 
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(AppDimensions.PaddingExtraLarge))

        Text(
            text = "Connect with your family and stay close.",
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = AppDimensions.PaddingMedium)
        )
    }
}
