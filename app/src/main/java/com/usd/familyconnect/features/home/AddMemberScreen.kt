package com.usd.familyconnect.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.ui.components.FloatingBackButton
import com.usd.familyconnect.ui.components.PrimaryButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberScreen(
    user: FamilyMember,
    viewModel: AddMemberViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inviteCode by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(uiState) {
        if (uiState is AddMemberUiState.Success) {
            // Give the user a moment to see success or just go back
            onBackClick()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Family Member", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppColors.Background,
                    titleContentColor = AppColors.TextPrimary
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(AppColors.Background)
                    .padding(padding)
                    .padding(AppDimensions.PaddingLarge),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Your Code Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = AppColors.Surface)
                ) {
                    Column(
                        modifier = Modifier.padding(AppDimensions.PaddingMedium),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your Family Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(AppDimensions.PaddingSmall))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = user.familyCode,
                                style = MaterialTheme.typography.headlineLarge,
                                color = AppColors.Primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp
                            )
                            Spacer(modifier = Modifier.width(AppDimensions.PaddingSmall))
                            IconButton(onClick = { clipboardManager.setText(AnnotatedString(user.familyCode)) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                            }
                        }
                        Text(
                            text = "Share this code with your family members so they can join you.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                // Join Section
                Text(
                    text = "Join a Family",
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter the 6-character code shared by your family member.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(AppDimensions.PaddingLarge))

                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { if (it.length <= 6) inviteCode = it.uppercase() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Family Code") },
                    placeholder = { Text("ABCDEF") },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        textAlign = TextAlign.Center,
                        letterSpacing = 8.sp,
                        color = Color.Black
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                    enabled = uiState !is AddMemberUiState.Loading
                )

                if (uiState is AddMemberUiState.Error) {
                    Spacer(modifier = Modifier.height(AppDimensions.PaddingMedium))
                    Text(
                        text = (uiState as AddMemberUiState.Error).message,
                        color = AppColors.Error,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(AppDimensions.PaddingExtraLarge))

                if (uiState is AddMemberUiState.Loading) {
                    CircularProgressIndicator(color = AppColors.Primary)
                } else {
                    PrimaryButton(
                        text = "Join Family",
                        enabled = inviteCode.length == 6,
                        onClick = { viewModel.addMemberByCode(user.id, inviteCode) }
                    )
                }
            }

            FloatingBackButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(AppDimensions.PaddingLarge)
            )
        }
    }
}
