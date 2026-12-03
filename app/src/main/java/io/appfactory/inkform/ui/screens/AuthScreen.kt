package io.appfactory.inkform.ui.screens

import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.R
import io.appfactory.inkform.ui.SettingsUiState
import io.appfactory.inkform.ui.components.RuledVellumDivider
import io.appfactory.inkform.ui.theme.TabularSpecTextStyle
import io.appfactory.inkform.ui.theme.highContrastBrassInk

@Composable
fun AuthScreen(
    settingsState: SettingsUiState,
    onBack: () -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onEmailSignUp: (displayName: String, email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    fun submitEmailForm() {
        focusManager.clearFocus()
        val trimmedEmail = email.trim()
        val errRes = validateAuthFields(trimmedEmail, password, isCreateMode)
        validationError = errRes?.let { context.getString(it) }
        if (errRes != null) return
        if (isCreateMode) {
            onEmailSignUp(displayName.trim(), trimmedEmail, password)
        } else {
            onEmailSignIn(trimmedEmail, password)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize().testTag("auth_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        AuthScrollContent(
            settingsState = settingsState,
            isCreateMode = isCreateMode,
            displayName = displayName,
            email = email,
            password = password,
            showPassword = showPassword,
            validationError = validationError,
            onBack = onBack,
            onGoogleSignIn = { onGoogleSignIn(activity) },
            onSelectCreateMode = { create ->
                isCreateMode = create
                validationError = null
            },
            onDisplayNameChange = { if (it.length <= 60) displayName = it },
            onEmailChange = {
                email = it
                validationError = null
            },
            onPasswordChange = {
                password = it
                validationError = null
            },
            onToggleShowPassword = { showPassword = !showPassword },
            onSubmit = ::submitEmailForm,
            onOpenForgotPassword = { showResetDialog = true },
        )
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email.trim(),
            isBusy = settingsState.isAuthBusy,
            onDismiss = { showResetDialog = false },
            onSendReset = { resetAddr ->
                onSendPasswordReset(resetAddr)
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun AuthScrollContent(
    settingsState: SettingsUiState,
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    validationError: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSelectCreateMode: (Boolean) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleShowPassword: () -> Unit,
    onSubmit: () -> Unit,
    onOpenForgotPassword: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AuthTopBar(onBack = onBack)
        AuthHeroCard(isCreateMode = isCreateMode)
        GoogleSignInPrimaryButton(
            isBusy = settingsState.isAuthBusy,
            onClick = onGoogleSignIn,
        )
        EmailDividerRow()
        AuthModeToggleRow(
            isCreateMode = isCreateMode,
            onSelectCreateMode = onSelectCreateMode,
        )
        AuthEmailPasswordForm(
            isCreateMode = isCreateMode,
            displayName = displayName,
            onDisplayNameChange = onDisplayNameChange,
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = onPasswordChange,
            showPassword = showPassword,
            onToggleShowPassword = onToggleShowPassword,
            isBusy = settingsState.isAuthBusy,
            onSubmit = onSubmit,
            onOpenForgotPassword = onOpenForgotPassword,
        )
        AuthFeedbackBanners(
            validationError = validationError,
            serverError = settingsState.authError,
            notice = settingsState.authNotice,
        )
        OutlinedButton(
            onClick = onBack,
            enabled = !settingsState.isAuthBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth_continue_offline_btn"),
        ) {
            Text(
                stringResource(R.string.auth_btn_continue_offline),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.auth_cd_back))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.auth_overline),
                style = TabularSpecTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = highContrastBrassInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthHeroCard(isCreateMode: Boolean) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InkFormFolioEmblem(modifier = Modifier.size(56.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                        stringResource(
                            if (isCreateMode) R.string.auth_hero_create else R.string.auth_hero_signin,
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.auth_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.auth_offline_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun InkFormFolioEmblem(modifier: Modifier = Modifier) {
    val paperBg = MaterialTheme.colorScheme.surfaceContainer
    val border = MaterialTheme.colorScheme.outlineVariant
    val primaryInk = MaterialTheme.colorScheme.primary
    val brassSeal = MaterialTheme.colorScheme.tertiary
    val verdigris = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = paperBg,
            topLeft = Offset(w * 0.1f, h * 0.08f),
            size = Size(w * 0.78f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        )
        drawRoundRect(
            color = border,
            topLeft = Offset(w * 0.1f, h * 0.08f),
            size = Size(w * 0.78f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        for (i in 1..3) {
            val y = h * (0.24f + i * 0.14f)
            drawLine(
                color = border,
                start = Offset(w * 0.22f, y),
                end = Offset(w * 0.72f, y),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val sigPath =
            Path().apply {
                moveTo(w * 0.22f, h * 0.74f)
                quadraticTo(w * 0.34f, h * 0.56f, w * 0.44f, h * 0.72f)
                quadraticTo(w * 0.54f, h * 0.82f, w * 0.66f, h * 0.66f)
            }
        drawPath(
            path = sigPath,
            color = primaryInk,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(
            color = brassSeal,
            radius = w * 0.15f,
            center = Offset(w * 0.80f, h * 0.78f),
        )
        drawCircle(
            color = verdigris,
            radius = w * 0.065f,
            center = Offset(w * 0.80f, h * 0.78f),
        )
    }
}

@Composable
private fun GoogleSignInPrimaryButton(
    isBusy: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("auth_google_btn"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            GoogleMonogramBadge(modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(stringResource(R.string.auth_btn_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GoogleMonogramBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = Color.White)
        val stroke = size.minDimension * 0.18f
        val inset = stroke * 0.75f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), -145f, 110f, false, topLeft, arcSize, style = Stroke(stroke))
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, topLeft, arcSize, style = Stroke(stroke))
        drawArc(Color(0xFF34A853), 45f, 100f, false, topLeft, arcSize, style = Stroke(stroke))
        drawArc(Color(0xFF4285F4), -35f, 80f, false, topLeft, arcSize, style = Stroke(stroke))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.86f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
    }
}

@Composable
private fun EmailDividerRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) { RuledVellumDivider() }
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(modifier = Modifier.weight(1f)) { RuledVellumDivider() }
    }
}

@Composable
private fun AuthModeToggleRow(
    isCreateMode: Boolean,
    onSelectCreateMode: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = !isCreateMode,
            onClick = { onSelectCreateMode(false) },
            label = { Text(stringResource(R.string.auth_tab_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        )
        FilterChip(
            selected = isCreateMode,
            onClick = { onSelectCreateMode(true) },
            label = {
                Text(
                    stringResource(R.string.auth_tab_create_account),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        )
    }
}

@Composable
private fun AuthEmailPasswordForm(
    isCreateMode: Boolean,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    isBusy: Boolean,
    onSubmit: () -> Unit,
    onOpenForgotPassword: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isCreateMode) {
            OutlinedTextField(
                value = displayName,
                onValueChange = onDisplayNameChange,
                label = { Text(stringResource(R.string.auth_field_name_optional)) },
                singleLine = true,
                enabled = !isBusy,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.auth_field_email)) },
            singleLine = true,
            enabled = !isBusy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth_email_field"),
        )
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = {
                Text(
                    stringResource(
                        if (isCreateMode) R.string.auth_field_password_create else R.string.auth_field_password,
                    ),
                )
            },
            singleLine = true,
            enabled = !isBusy,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleShowPassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription =
                        stringResource(
                            if (showPassword) R.string.cd_hide_password else R.string.cd_show_password,
                        ),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.fillMaxWidth().testTag("auth_password_field"),
        )
        if (!isCreateMode) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onOpenForgotPassword,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.auth_btn_forgot_password))
                }
            }
        }
        Button(
            onClick = onSubmit,
            enabled = !isBusy && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth_submit_btn"),
        ) {
            Text(
                text =
                stringResource(
                    if (isCreateMode) R.string.auth_tab_create_account else R.string.auth_btn_sign_in_email,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthFeedbackBanners(
    validationError: String?,
    serverError: String?,
    notice: String?,
) {
    val activeError = validationError ?: serverError
    if (activeError != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Text(
                text = activeError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
    }
    if (notice != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit,
) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    val valid = EMAIL_REGEX.matches(resetEmail.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_field_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            Button(
                onClick = { onSendReset(resetEmail.trim()) },
                enabled = !isBusy && valid,
            ) {
                Text(stringResource(R.string.auth_reset_btn_send))
            }
        },
    )
}

@StringRes
private fun validateAuthFields(
    email: String,
    password: String,
    isCreateMode: Boolean,
): Int? = when {
    !EMAIL_REGEX.matches(email) -> R.string.auth_err_invalid_email
    isCreateMode && password.length < 8 -> R.string.auth_err_password_8
    !isCreateMode && password.length < 6 -> R.string.auth_err_password_6
    else -> null
}

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
