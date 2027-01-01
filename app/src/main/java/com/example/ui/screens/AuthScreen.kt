package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.util.DetectedSimLine
import com.example.util.SimPhoneReader
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.AuthUiState

private enum class AuthTab {
    REGISTER,
    LOGIN
}

@Composable
fun AuthScreen(
    authState: AuthUiState,
    onRegister: (username: String, phone: String, password: String, confirmPassword: String) -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onClearError: () -> Unit,
    onOpenAdminLogin: () -> Unit = {}
) {
    var selectedTab by remember(authState.noticeMessage) {
        mutableStateOf(
            if (!authState.noticeMessage.isNullOrBlank()) AuthTab.LOGIN else AuthTab.REGISTER
        )
    }
    var username by remember(authState.username) { mutableStateOf(authState.username) }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val context = LocalContext.current
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var detectedSims by remember { mutableStateOf<List<DetectedSimLine>>(emptyList()) }
    var showSimDropdown by remember { mutableStateOf(false) }
    var simFeedback by remember { mutableStateOf<String?>(null) }
    val silentScope = rememberCoroutineScope()

    fun loadSimNumbers() {
        val lines = SimPhoneReader.readActiveSimNumbers(context)
        detectedSims = lines
        when {
            lines.isEmpty() -> {
                showSimDropdown = false
                simFeedback = "Tu SIM no comparte el número automáticamente. Puedes escribirlo o dejarlo vacío."
            }
            lines.size == 1 -> {
                phone = lines.first().phoneNumber
                showSimDropdown = false
                simFeedback = "Número detectado de ${lines.first().displayLabel}."
            }
            else -> {
                showSimDropdown = true
                simFeedback = "Se detectaron ${lines.size} líneas. Elige cuál usar."
            }
        }
    }

    val simPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            loadSimNumbers()
        } else {
            simFeedback = "Permiso denegado. Puedes escribir tu número o registrarte sin él."
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SignalAmber,
        unfocusedBorderColor = HairlineBorder,
        focusedLabelColor = SignalAmber,
        unfocusedLabelColor = TextSecondary,
        focusedLeadingIconColor = SignalAmber,
        unfocusedLeadingIconColor = TextTertiary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = SignalAmber,
        focusedContainerColor = PanelElevated,
        unfocusedContainerColor = PanelElevated
    )

    fun submitForm() {
        if (authState.isLoading) return
        if (selectedTab == AuthTab.REGISTER) {
            onRegister(username, phone, password, confirmPassword)
        } else {
            onLogin(username, password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SignalAmber.copy(alpha = 0.14f),
                        ObsidianBg
                    ),
                    radius = 900f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // FenixTalk Logo
                Image(
                    painter = painterResource(R.drawable.fenixtalk_logo),
                    contentDescription = "FenixTalk",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(104.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val timerJob = silentScope.launch {
                                    delay(3_000L)
                                    onOpenAdminLogin()
                                }
                                waitForUpOrCancellation()
                                timerJob.cancel()
                            }
                        }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "FenixTalk",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Radio y mensajería directa vinculada a este dispositivo",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                // Notice banner (e.g., kicked out because account logged in on another device)
                AnimatedVisibility(
                    visible = !authState.noticeMessage.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DangerCoral.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                            .testTag("auth_notice_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = DangerCoral,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = authState.noticeMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Main Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = AnodizedSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Segmented switcher
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PanelElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthTabButton(
                                    label = "Registrarme",
                                    selected = selectedTab == AuthTab.REGISTER,
                                    onClick = {
                                        selectedTab = AuthTab.REGISTER
                                        onClearError()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_tab_register")
                                )
                                AuthTabButton(
                                    label = "Iniciar sesión",
                                    selected = selectedTab == AuthTab.LOGIN,
                                    onClick = {
                                        selectedTab = AuthTab.LOGIN
                                        onClearError()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_tab_login")
                                )
                            }
                        }

                        // Username
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                if (authState.errorMessage != null) onClearError()
                            },
                            label = { Text("Usuario") },
                            placeholder = { Text("ej: juan.radio") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input")
                        )

                        // Phone (Registration only — optional, with SIM / Dual-SIM auto-sync)
                        AnimatedVisibility(
                            visible = selectedTab == AuthTab.REGISTER,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = {
                                        phone = it
                                        if (authState.errorMessage != null) onClearError()
                                    },
                                    label = { Text("Número de teléfono (opcional)") },
                                    placeholder = { Text("+52 55 0000 0000") },
                                    supportingText = {
                                        Text(
                                            text = simFeedback ?: "Si no lo pones, igual podrás registrarte y actualizarte.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (detectedSims.isNotEmpty()) RadioEmerald else TextTertiary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Phone, contentDescription = null)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_phone_input")
                                )

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            if (SimPhoneReader.hasPermission(context)) {
                                                loadSimNumbers()
                                            } else {
                                                simPermissionLauncher.launch(SimPhoneReader.requiredPermissions())
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("auth_sync_sim_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SimCard,
                                            contentDescription = null,
                                            tint = SignalAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (detectedSims.size >= 2) {
                                                "Elegir línea (${detectedSims.size} SIM)"
                                            } else {
                                                "Sincronizar teléfono de mi SIM"
                                            },
                                            color = SignalAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (detectedSims.size >= 2) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = null,
                                                tint = SignalAmber,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showSimDropdown && detectedSims.size >= 2,
                                        onDismissRequest = { showSimDropdown = false },
                                        modifier = Modifier.testTag("auth_sim_dropdown")
                                    ) {
                                        detectedSims.forEach { sim ->
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SimCard,
                                                        contentDescription = null,
                                                        tint = SignalAmber
                                                    )
                                                },
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = sim.displayLabel,
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                            color = TextPrimary
                                                        )
                                                        Text(
                                                            text = sim.phoneNumber,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    phone = sim.phoneNumber
                                                    showSimDropdown = false
                                                    simFeedback = "Seleccionada ${sim.displayLabel}."
                                                    if (authState.errorMessage != null) onClearError()
                                                },
                                                modifier = Modifier.testTag("auth_sim_option_${sim.slotNumber}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Password
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (authState.errorMessage != null) onClearError()
                            },
                            label = { Text("Contraseña") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("auth_toggle_password")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Ocultar contraseña" else "Ver contraseña",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (selectedTab == AuthTab.REGISTER) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (selectedTab == AuthTab.LOGIN) submitForm()
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        // Repeat password (Registration only)
                        AnimatedVisibility(
                            visible = selectedTab == AuthTab.REGISTER,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    if (authState.errorMessage != null) onClearError()
                                },
                                label = { Text("Repetir contraseña") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Lock, contentDescription = null)
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showConfirmPassword = !showConfirmPassword },
                                        modifier = Modifier.testTag("auth_toggle_confirm_password")
                                    ) {
                                        Icon(
                                            imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showConfirmPassword) "Ocultar contraseña" else "Ver contraseña",
                                            tint = TextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitForm() }),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_confirm_password_input")
                            )
                        }

                        // Error feedback
                        AnimatedVisibility(visible = !authState.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DangerCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                            ) {
                                Text(
                                    text = authState.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerCoral,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = ::submitForm,
                            enabled = !authState.isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = ObsidianBg,
                                disabledContainerColor = SignalAmber.copy(alpha = 0.5f),
                                disabledContentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button")
                        ) {
                            if (authState.isLoading) {
                                CircularProgressIndicator(
                                    color = ObsidianBg,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (selectedTab == AuthTab.REGISTER) {
                                        "Crear cuenta y entrar"
                                    } else {
                                        "Iniciar sesión"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Device binding pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PanelElevated.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = RadioEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ID · ${authState.androidIdPreview}  ·  1 cuenta por dispositivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SignalAmber else ObsidianBg.copy(alpha = 0f),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) ObsidianBg else TextSecondary
            )
        }
    }
}
