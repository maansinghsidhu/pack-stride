package io.appfactory.packstride.ui.screens.auth

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.R
import io.appfactory.packstride.ui.common.UiText

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onContinueOffline: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }
    var resetPrefillEmail by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            viewModel.resetSuccessFlag()
            onAuthSuccess()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(msg.asString(context))
        } finally {
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { AuthTopBar(supportsCloud = state.supportsCloudAccount, onBack = onContinueOffline) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        AuthScreenBody(
            state = state,
            viewModel = viewModel,
            onContinueOffline = onContinueOffline,
            onRequestForgotPassword = { currentEmail ->
                resetPrefillEmail = currentEmail
                showForgotDialog = true
            },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = resetPrefillEmail,
            onDismiss = { showForgotDialog = false },
            onSendReset = { resetEmail ->
                viewModel.sendPasswordReset(resetEmail)
                showForgotDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTopBar(supportsCloud: Boolean, onBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(if (supportsCloud) R.string.auth_topbar_cloud else R.string.auth_topbar_offline),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("btn_auth_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun AuthScreenBody(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onContinueOffline: () -> Unit,
    onRequestForgotPassword: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mode = state.mode
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
        modifier
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AlpineAuthHeroBanner(supportsCloud = state.supportsCloudAccount)

        if (!state.supportsCloudAccount) {
            FossOfflineOnlyCard(onContinueOffline = onContinueOffline)
            return
        }

        if (!state.isFirebaseConfigured) {
            PreviewModeNoticePill()
        }

        AuthModeSelector(
            mode = mode,
            onSelectMode = { viewModel.selectMode(it) },
        )
        GoogleSignInButton(
            isLoading = state.isLoading,
            onClick = { viewModel.signInWithGoogle(context as? Activity) },
        )
        AuthOrDivider()
        AuthEmailForm(
            mode = mode,
            displayName = displayName,
            email = email,
            password = password,
            confirmPassword = confirmPassword,
            passwordVisible = passwordVisible,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onDisplayNameChange = { displayName = it },
            onEmailChange = { email = it },
            onPasswordChange = { password = it },
            onConfirmPasswordChange = { confirmPassword = it },
            onTogglePasswordVisible = { passwordVisible = !passwordVisible },
            onForgotPassword = { onRequestForgotPassword(email) },
            onSubmit = {
                viewModel.submitEmailAuth(
                    mode = mode,
                    displayName = displayName,
                    email = email,
                    password = password,
                    confirmPassword = confirmPassword,
                )
            },
        )
        OutlinedButton(
            onClick = onContinueOffline,
            modifier = Modifier.fillMaxWidth().testTag("btn_auth_continue_offline"),
        ) {
            Text(
                stringResource(R.string.auth_btn_continue_offline),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PreviewModeNoticePill() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.auth_preview_mode_pill),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun AuthOrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_with_email),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AlpineAuthHeroBanner(supportsCloud: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AlpineRidgesCanvas(
                primary = MaterialTheme.colorScheme.primary,
                tertiary = MaterialTheme.colorScheme.tertiary,
                secondary = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.matchParentSize(),
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.auth_banner_kicker),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text =
                    stringResource(
                        if (supportsCloud) R.string.auth_banner_title_cloud else R.string.auth_banner_title_offline,
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text =
                    stringResource(
                        if (supportsCloud) R.string.auth_banner_body_cloud else R.string.auth_banner_body_offline,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AlpineRidgesCanvas(primary: Color, tertiary: Color, secondary: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val farRidge =
            Path().apply {
                moveTo(0f, h * 0.78f)
                lineTo(w * 0.28f, h * 0.42f)
                lineTo(w * 0.52f, h * 0.64f)
                lineTo(w * 0.78f, h * 0.25f)
                lineTo(w, h * 0.58f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
        drawPath(farRidge, color = tertiary.copy(alpha = 0.14f))

        val nearRidge =
            Path().apply {
                moveTo(0f, h * 0.88f)
                lineTo(w * 0.22f, h * 0.62f)
                lineTo(w * 0.46f, h * 0.78f)
                lineTo(w * 0.72f, h * 0.48f)
                lineTo(w, h * 0.76f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
        drawPath(nearRidge, color = primary.copy(alpha = 0.18f))

        for (ring in 1..3) {
            drawCircle(
                color = primary.copy(alpha = 0.16f),
                radius = (ring * 24).dp.toPx(),
                center = Offset(w * 0.84f, h * 0.28f),
                style = Stroke(width = 1.6f),
            )
        }
        drawCircle(color = secondary, radius = 6.dp.toPx(), center = Offset(w * 0.84f, h * 0.28f))
    }
}

@Composable
private fun FossOfflineOnlyCard(onContinueOffline: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.auth_foss_no_account), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(R.string.auth_foss_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onContinueOffline, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.auth_btn_return_settings))
            }
        }
    }
}

@Composable
private fun AuthModeSelector(mode: AuthMode, onSelectMode: (AuthMode) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = mode == AuthMode.SIGN_IN,
            onClick = { onSelectMode(AuthMode.SIGN_IN) },
            label = {
                Text(
                    stringResource(R.string.auth_mode_sign_in),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.weight(1f).testTag("auth_mode_signin"),
        )
        FilterChip(
            selected = mode == AuthMode.CREATE_ACCOUNT,
            onClick = { onSelectMode(AuthMode.CREATE_ACCOUNT) },
            label = {
                Text(
                    stringResource(R.string.auth_mode_create_account),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.weight(1f).testTag("auth_mode_signup"),
        )
    }
}

@Composable
private fun GoogleSignInButton(isLoading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        colors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("btn_auth_google"),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(22.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "G",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(stringResource(R.string.auth_btn_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AuthEmailForm(
    mode: AuthMode,
    displayName: String,
    email: String,
    password: String,
    confirmPassword: String,
    passwordVisible: Boolean,
    isLoading: Boolean,
    errorMessage: UiText?,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (mode == AuthMode.CREATE_ACCOUNT) {
            OutlinedTextField(
                value = displayName,
                onValueChange = onDisplayNameChange,
                label = { Text(stringResource(R.string.auth_label_trail_name)) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.auth_label_email)) },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
        )
        AuthPasswordInput(
            password = password,
            passwordVisible = passwordVisible,
            imeAction = if (mode == AuthMode.CREATE_ACCOUNT) ImeAction.Next else ImeAction.Done,
            onPasswordChange = onPasswordChange,
            onTogglePasswordVisible = onTogglePasswordVisible,
            onDone = { if (mode == AuthMode.SIGN_IN) onSubmit() },
        )
        AuthSecondaryFields(
            mode = mode,
            confirmPassword = confirmPassword,
            passwordVisible = passwordVisible,
            onConfirmPasswordChange = onConfirmPasswordChange,
            onForgotPassword = onForgotPassword,
            onSubmit = onSubmit,
        )
        AuthErrorBanner(errorMessage = errorMessage)
        Button(
            onClick = onSubmit,
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("btn_auth_submit"),
        ) {
            Text(
                text =
                stringResource(
                    if (mode == AuthMode.SIGN_IN) {
                        R.string.auth_btn_sign_in_email
                    } else {
                        R.string.auth_btn_create_account
                    },
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthPasswordInput(
    password: String,
    passwordVisible: Boolean,
    imeAction: ImeAction,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_label_password)) },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisible, modifier = Modifier.testTag("btn_toggle_password")) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription =
                    stringResource(
                        if (passwordVisible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
                )
            }
        },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
}

@Composable
private fun AuthSecondaryFields(
    mode: AuthMode,
    confirmPassword: String,
    passwordVisible: Boolean,
    onConfirmPasswordChange: (String) -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    if (mode == AuthMode.CREATE_ACCOUNT) {
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text(stringResource(R.string.auth_label_confirm_password)) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth().testTag("input_auth_confirm_password"),
        )
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("btn_forgot_password")) {
                Text(stringResource(R.string.auth_btn_forgot_password), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(errorMessage: UiText?) {
    val text = errorMessage?.asString()
    if (text.isNullOrBlank()) return
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(10.dp),
        )
    }
}

@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSendReset: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.auth_reset_dialog_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_label_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("input_reset_email"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendReset(resetEmail) },
                enabled = resetEmail.contains("@"),
                modifier = Modifier.testTag("btn_confirm_reset"),
            ) {
                Text(stringResource(R.string.auth_btn_send_reset))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
