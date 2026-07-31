package com.usd.familyconnect.features.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usd.familyconnect.data.model.CallRequest
import com.usd.familyconnect.data.model.CallType
import com.usd.familyconnect.ui.components.PrimaryButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

/**
 * Full-screen incoming call UI designed for high visibility and elderly accessibility.
 */
@Composable
fun IncomingCallScreen(
    callRequest: CallRequest,
    onAccept: () -> Unit,
    onReject: () -> Unit,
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
        // Caller Profile Placeholder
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

        // Caller Name
        Text(
            text = callRequest.callerName,
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        // Call Type
        val callTypeText = if (callRequest.callType == CallType.VIDEO) "Incoming Video Call" else "Incoming Audio Call"
        Text(
            text = callTypeText,
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(64.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.PaddingMedium)
        ) {
            // Reject Button
            PrimaryButton(
                text = "Reject",
                onClick = onReject,
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp), // Extra large for emergency/clarity
                enabled = true
            )
            
            // Accept Button
            // Using custom styling here to ensure Green color for Accept
            androidx.compose.material3.Button(
                onClick = onAccept,
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = AppColors.Success,
                    contentColor = Color.White
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Default.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Accept",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
