package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.remote.AdminAccountSummary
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
import com.example.ui.viewmodel.AdminPortalState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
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

@Composable
fun AdminLoginScreen(
    state: AdminPortalState,
    onLogin: (username: String, password: String) -> Unit,
    onBack: () -> Unit,
    onClearMessages: () -> Unit
) {
    BackHandler(onBack = onBack)

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SignalAmber.copy(alpha = 0.12f),
                        ObsidianBg
                    ),
                    radius = 850f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .testTag("admin_login_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver al inicio de sesión",
                tint = TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = SignalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Acceso administrativo",
                            tint = SignalAmber,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Acceso Administrativo",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Área exclusiva para administradores autorizados de FenixTalk",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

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
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                if (state.errorMessage != null) onClearMessages()
                            },
                            label = { Text("Usuario administrador") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = adminFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_login_username_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (state.errorMessage != null) onClearMessages()
                            },
                            label = { Text("Contraseña") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("admin_login_toggle_password")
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
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!state.isLoading) onLogin(username, password)
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = adminFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_login_password_input")
                        )

                        AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DangerCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_login_error_banner")
                            ) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerCoral,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = { onLogin(username, password) },
                            enabled = !state.isLoading,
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
                                .testTag("admin_login_submit_button")
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    color = ObsidianBg,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = "Entrar al panel admin",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class AdminTab(val label: String) {
    GENERAL("General"),
    USERS("Usuarios"),
    CHANNELS("Canales")
}

@Composable
fun AdminPanelScreen(
    state: AdminPortalState,
    onRegisterServerAdmin: (
        username: String,
        password: String,
        confirmPassword: String,
        displayName: String,
        phoneNumber: String
    ) -> Unit,
    onRefreshAdmins: () -> Unit,
    onRefreshOverview: () -> Unit,
    onRefreshUsers: () -> Unit,
    onCreateUser: (username: String, password: String, displayName: String, phone: String, desc: String, isAdmin: Boolean) -> Unit,
    onEditUser: (username: String, displayName: String, phone: String, desc: String, newPassword: String, isAdmin: Boolean) -> Unit,
    onToggleBlockUser: (com.example.data.remote.AdminUserRecord) -> Unit,
    onDeleteUser: (com.example.data.remote.AdminUserRecord) -> Unit,
    onRefreshChannels: () -> Unit,
    onToggleChannelPrivate: (com.example.data.remote.AdminChannelRecord) -> Unit,
    onToggleChannelBlock: (com.example.data.remote.AdminChannelRecord) -> Unit,
    onChangeChannelPin: (com.example.data.remote.AdminChannelRecord, String) -> Unit,
    onDeleteChannel: (com.example.data.remote.AdminChannelRecord) -> Unit,
    onUploadToneClick: (toneName: String) -> Unit,
    onDeleteTone: (com.example.data.remote.ServerToneItem) -> Unit,
    onClosePanel: () -> Unit,
    onClearMessages: () -> Unit
) {
    BackHandler(onBack = onClosePanel)

    var selectedTab by remember { mutableStateOf(AdminTab.GENERAL) }
    var newUsername by remember { mutableStateOf("") }
    var newDisplayName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newConfirmPassword by remember { mutableStateOf("") }
    var showNewPassword by remember { mutableStateOf(false) }

    LaunchedEffect(state.successMessage) {
        if (!state.successMessage.isNullOrBlank()) {
            newUsername = ""
            newDisplayName = ""
            newPhone = ""
            newPassword = ""
            newConfirmPassword = ""
        }
    }

    LaunchedEffect(selectedTab, state.isTempLocalMode) {
        if (!state.isTempLocalMode) {
            when (selectedTab) {
                AdminTab.GENERAL -> onRefreshOverview()
                AdminTab.USERS -> onRefreshUsers()
                AdminTab.CHANNELS -> onRefreshChannels()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SignalAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Panel Administrativo",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Sesión: ${state.adminUsername}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onClosePanel,
                        modifier = Modifier.testTag("admin_panel_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Cerrar panel administrativo",
                            tint = TextSecondary
                        )
                    }
                }

                // Mode Status Banner
                val isTemp = state.isTempLocalMode
                val accent = if (isTemp) SignalAmber else RadioEmerald
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_mode_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isTemp) Icons.Rounded.WarningAmber else Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isTemp) {
                                "Modo temporal local: registra el primer administrador en el servidor."
                            } else {
                                "Conectado como administrador del servidor (sesión en memoria)."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                    }
                }

                // Segmented 3-Tab Switcher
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
                        AdminTab.entries.forEach { tab ->
                            val active = selectedTab == tab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) SignalAmber else ObsidianBg.copy(alpha = 0f),
                                onClick = {
                                    selectedTab = tab
                                    onClearMessages()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_tab_${tab.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) ObsidianBg else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DangerCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_panel_error_banner")
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerCoral,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = !state.successMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RadioEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RadioEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_panel_success_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = RadioEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.successMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = RadioEmerald
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AdminTab.GENERAL -> {
                        AdminGeneralOverviewCards(
                            overview = state.overview,
                            serverTones = state.serverTones,
                            isLoading = state.isLoading,
                            isTempLocalMode = state.isTempLocalMode,
                            onRefreshOverview = onRefreshOverview,
                            onUploadToneClick = onUploadToneClick,
                            onDeleteTone = onDeleteTone
                        )

                        // Register Server Admin Card
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = AnodizedSurface,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = SignalAmber,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Registrar administrador en el servidor",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }

                                OutlinedTextField(
                                    value = newUsername,
                                    onValueChange = {
                                        newUsername = it
                                        if (state.errorMessage != null || state.successMessage != null) onClearMessages()
                                    },
                                    label = { Text("Usuario administrador *") },
                                    placeholder = { Text("ej: director.fenix") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_username_input")
                                )

                                OutlinedTextField(
                                    value = newDisplayName,
                                    onValueChange = { newDisplayName = it },
                                    label = { Text("Nombre visible (opcional)") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_displayname_input")
                                )

                                OutlinedTextField(
                                    value = newPhone,
                                    onValueChange = { newPhone = it },
                                    label = { Text("Teléfono (opcional)") },
                                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_phone_input")
                                )

                                OutlinedTextField(
                                    value = newPassword,
                                    onValueChange = {
                                        newPassword = it
                                        if (state.errorMessage != null) onClearMessages()
                                    },
                                    label = { Text("Contraseña *") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showNewPassword = !showNewPassword },
                                            modifier = Modifier.testTag("admin_register_toggle_password")
                                        ) {
                                            Icon(
                                                imageVector = if (showNewPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showNewPassword) "Ocultar contraseña" else "Ver contraseña",
                                                tint = TextSecondary
                                            )
                                        }
                                    },
                                    visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_password_input")
                                )

                                OutlinedTextField(
                                    value = newConfirmPassword,
                                    onValueChange = {
                                        newConfirmPassword = it
                                        if (state.errorMessage != null) onClearMessages()
                                    },
                                    label = { Text("Repetir contraseña *") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_register_confirm_password_input")
                                )

                                Button(
                                    onClick = {
                                        onRegisterServerAdmin(
                                            newUsername,
                                            newPassword,
                                            newConfirmPassword,
                                            newDisplayName,
                                            newPhone
                                        )
                                    },
                                    enabled = !state.isLoading,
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
                                        .testTag("admin_register_submit_button")
                                ) {
                                    if (state.isLoading) {
                                        CircularProgressIndicator(
                                            color = ObsidianBg,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "Registrar administrador en el servidor",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.isTempLocalMode) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = AnodizedSurface,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Administradores registrados",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = onRefreshAdmins,
                                            enabled = !state.isLoading,
                                            modifier = Modifier.testTag("admin_refresh_list_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Actualizar lista de administradores",
                                                tint = SignalAmber
                                            )
                                        }
                                    }

                                    if (state.adminsList.isEmpty()) {
                                        Text(
                                            text = "No hay administradores cargados todavía.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextTertiary
                                        )
                                    } else {
                                        state.adminsList.forEachIndexed { index, admin ->
                                            AdminRowItem(admin = admin)
                                            if (index < state.adminsList.lastIndex) {
                                                HorizontalDivider(color = HairlineBorder)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.USERS -> {
                        AdminUsersTabContent(
                            users = state.usersList,
                            currentAdminUsername = state.adminUsername,
                            isLoading = state.isLoading,
                            isTempLocalMode = state.isTempLocalMode,
                            onRefresh = onRefreshUsers,
                            onCreateUser = onCreateUser,
                            onEditUser = onEditUser,
                            onToggleBlock = onToggleBlockUser,
                            onDeleteUser = onDeleteUser
                        )
                    }

                    AdminTab.CHANNELS -> {
                        AdminChannelsTabContent(
                            channels = state.channelsList,
                            isLoading = state.isLoading,
                            isTempLocalMode = state.isTempLocalMode,
                            onRefresh = onRefreshChannels,
                            onTogglePrivate = onToggleChannelPrivate,
                            onToggleBlock = onToggleChannelBlock,
                            onChangeChannelPin = onChangeChannelPin,
                            onDeleteChannel = onDeleteChannel
                        )
                    }
                }

                OutlinedButton(
                    onClick = onClosePanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_panel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cerrar panel administrativo",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AdminRowItem(admin: AdminAccountSummary) {
    val dateText = remember(admin.createdAt) {
        if (admin.createdAt > 0L) {
            runCatching {
                SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(admin.createdAt))
            }.getOrDefault("")
        } else {
            ""
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = PanelElevated,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = RadioEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = admin.displayName.ifBlank { admin.username },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            Text(
                text = buildString {
                    append("@${admin.username}")
                    if (admin.phoneRaw.isNotBlank()) append(" · ${admin.phoneRaw}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            if (dateText.isNotBlank()) {
                Text(
                    text = "Alta: $dateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }
    }
}
