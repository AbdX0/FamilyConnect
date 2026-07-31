package com.usd.familyconnect.features.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

/**
 * A reusable Splash Screen component.
 * Designed with high contrast and large elements for elderly accessibility.
 */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null, // Decorative
                modifier = Modifier.size(72.dp),
                tint = AppColors.Primary
            )
            
            Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))
            
            Text(
                text = "Family Connect",
                style = MaterialTheme.typography.headlineLarge,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Keeping Family Close",
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.TextSecondary
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            CircularProgressIndicator(
                color = AppColors.Primary,
                strokeWidth = 4.dp
            )
        }
    }
}
