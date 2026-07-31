package com.usd.familyconnect.features.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usd.familyconnect.data.model.CallRequest
import com.usd.familyconnect.data.model.CallType
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

@Composable
fun OutgoingCallScreen(
    callRequest: CallRequest,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(AppDimensions.PaddingLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Receiver Profile Placeholder
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .background(AppColors.Primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = AppColors.Primary
            )
        }

        Spacer(modifier = Modifier.height(AppDimensions.PaddingExtraLarge))

        // Receiver Name
        Text(
            text = callRequest.receiverName,
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        // Status
        Text(
            text = "Calling...",
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.TextSecondary
        )

        val callTypeText = if (callRequest.callType == CallType.VIDEO) "Video Call" else "Audio Call"
        Text(
            text = callTypeText,
            style = MaterialTheme.typography.bodyLarge,
            color = AppColors.TextSecondary.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(80.dp))

        // Cancel Button
        IconButton(
            onClick = onCancel,
            modifier = Modifier
                .size(80.dp)
                .background(AppColors.Error, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = "Cancel",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}
