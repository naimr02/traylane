package com.naimr02.traylane.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.naimr02.traylane.R
import com.naimr02.traylane.data.MAX_WEB_PASSWORD_LENGTH
import com.naimr02.traylane.ui.theme.LocalKanbanShapes

val WebPasswordInputTransformation: InputTransformation = InputTransformation {
    if (length > MAX_WEB_PASSWORD_LENGTH) {
        replace(MAX_WEB_PASSWORD_LENGTH, length, "")
    }
}

/** Filled tonal password field with visibility and regenerate actions. */
@Composable
fun ExpressivePasswordField(
    state: TextFieldState,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onRegenerate: () -> Unit,
    label: String,
    supportingText: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    SecureTextField(
        state = state,
        modifier = modifier,
        label = { Text(label) },
        supportingText = { Text(supportingText) },
        isError = isError,
        inputTransformation = WebPasswordInputTransformation,
        textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        shape = LocalKanbanShapes.current.textField,
        colors = expressiveTextFieldColors(),
        trailingIcon = {
            Row {
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier.testTag("web_server_regenerate_password"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.web_server_cd_new_password),
                    )
                }
                IconButton(
                    onClick = { onRevealedChange(!revealed) },
                    modifier = Modifier.testTag("web_server_reveal_password"),
                ) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = stringResource(
                            if (revealed) R.string.web_server_cd_hide_password else R.string.web_server_cd_show_password,
                        ),
                    )
                }
            }
        },
    )
}
