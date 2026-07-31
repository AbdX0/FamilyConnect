package com.usd.familyconnect.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usd.familyconnect.ui.components.PrimaryButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

/**
 * The main dashboard for the application.
 */
@Composable
fun HomeScreen(
    userName: String,
    onFamilyMembersClick: () -> Unit,
    onAddMemberClick: () -> Unit,
    onFilesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(AppDimensions.PaddingLarge)
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Greeting Header
        Text(
            text = "👨‍👩‍👧 Family Connect",
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Primary
        )
        Text(
            text = "Hello $userName 👋",
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Large Cards
        HomeActionCard(
            title = "Family Members",
            subtitle = "View your connected family members.",
            icon = Icons.Default.Groups,
            iconColor = Color(0xFF4CAF50), // Colorful Green
            onClick = onFamilyMembersClick
        )

        Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))

        HomeActionCard(
            title = "Add Member",
            subtitle = "Invite or join family.",
            icon = Icons.Default.PersonAdd,
            iconColor = Color(0xFF2196F3), // Colorful Blue
            onClick = onAddMemberClick
        )

        Spacer(modifier = Modifier.weight(1f))

        // Footer Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.PaddingMedium)
        ) {
            PrimaryButton(
                text = "Files",
                icon = Icons.Default.FolderOpen,
                onClick = onFilesClick,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = "Settings",
                icon = Icons.Default.Settings,
                onClick = onSettingsClick,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(AppDimensions.PaddingMedium))
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppDimensions.PaddingLarge),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.TextSecondary
                )
            }
            
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = iconColor
            )
        }
    }
}
