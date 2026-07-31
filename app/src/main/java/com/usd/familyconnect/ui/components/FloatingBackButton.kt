package com.usd.familyconnect.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

/**
 * A standard floating back button used across secondary screens.
 * Placed in the bottom-left corner of the screen.
 */
@Composable
fun FloatingBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = AppColors.Success,
        contentColor = Color.White,
        shape = CircleShape,
        modifier = modifier
            .size(AppDimensions.LargeButtonHeight)
    ) {
        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "Go Back",
            modifier = Modifier.size(AppDimensions.IconSizeMedium)
        )
    }
}

/**
 * A wrapper to position the [FloatingBackButton] consistently in the bottom-left.
 */
@Composable
fun BoxScopeWithBackButton(
    onBackClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        
        FloatingBackButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(AppDimensions.PaddingLarge)
        )
    }
}
