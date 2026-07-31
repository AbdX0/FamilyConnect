package com.usd.familyconnect.features.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.usd.familyconnect.data.model.FamilyMember
import com.usd.familyconnect.ui.components.FloatingBackButton
import com.usd.familyconnect.ui.components.PrimaryButton
import com.usd.familyconnect.ui.theme.AppColors
import com.usd.familyconnect.ui.theme.AppDimensions
import kotlinx.coroutines.flow.collectLatest
import java.io.InputStream

@Composable
fun ProfileScreen(
    user: FamilyMember,
    viewModel: ProfileViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    
    val userState by viewModel.userState.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    
    var name by remember(userState) { mutableStateOf(userState?.fullName ?: "") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val currentPhotoUrl = userState?.profilePhotoUrl
    
    LaunchedEffect(Unit) {
        viewModel.init(user)
    }
    
    LaunchedEffect(viewModel.uiEffect) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                is ProfileUiEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> photoUri = uri }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppDimensions.PaddingLarge),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingBackButton(onClick = onBackClick)
                
                Button(
                    onClick = {
                        val bytes = photoUri?.let {
                            val inputStream: InputStream? = context.contentResolver.openInputStream(it)
                            val byteData = inputStream?.readBytes()
                            inputStream?.close()
                            byteData
                        }
                        viewModel.updateProfile(name, bytes)
                    },
                    modifier = Modifier
                        .height(AppDimensions.LargeButtonHeight)
                        .widthIn(min = 160.dp),
                    shape = MaterialTheme.shapes.medium,
                    enabled = name.length in 3..30 && !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF4511E), // Orange
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSaving) "Saving..." else "Save",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background)
                .padding(padding)
                .padding(AppDimensions.PaddingLarge),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

                Box(
                    modifier = Modifier
                        .size(200.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    // Profile Picture
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(AppColors.Surface)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (currentPhotoUrl != null) {
                            AsyncImage(
                                model = currentPhotoUrl,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(100.dp),
                                tint = AppColors.Divider
                            )
                        }
                    }

                    // Floating Action Button Style Edit Icon
                    SmallFloatingActionButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        containerColor = AppColors.Primary,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Change Photo",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

            Spacer(modifier = Modifier.height(48.dp))

            // Name Field
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 30) name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name", color = AppColors.Primary) },
                placeholder = { Text("Enter your name", color = Color.Gray) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                textStyle = TextStyle(
                    fontSize = 20.sp,
                    color = Color.Black
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Primary,
                    unfocusedBorderColor = AppColors.Divider,
                    focusedLabelColor = AppColors.Primary,
                    cursorColor = AppColors.Primary
                )
            )
            
            if (name.isNotEmpty() && name.length < 3) {
                Text(
                    text = "Name must be at least 3 characters",
                    color = AppColors.Error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start).padding(start = 8.dp, top = 4.dp)
                )
            }
        }
    }
}
