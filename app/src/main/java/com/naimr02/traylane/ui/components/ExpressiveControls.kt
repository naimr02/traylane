package com.naimr02.traylane.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naimr02.traylane.R
import com.naimr02.traylane.data.ThemeMode
import com.naimr02.traylane.ui.theme.ExpressiveMotion
import com.naimr02.traylane.ui.theme.LocalKanbanShapes
import com.naimr02.traylane.ui.theme.doneCookieBadgeShape
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected

/** Maximum number of characters accepted by a stage (column) title input. */
const val MAX_STAGE_TITLE_LENGTH = 40

/**
 * Deterministically normalizes a tags CSV draft as it is typed.
 *
 * Rules (deletions only, so nothing the user types becomes undeletable):
 *  - leading whitespace is stripped,
 *  - whitespace runs collapse to a single space,
 *  - whitespace sitting in front of a comma is removed,
 *  - duplicate comma separators are collapsed into one.
 * Commit-time duplicate-tag prevention (distinct after trim) is unchanged.
 */
fun normalizeTagInput(raw: CharSequence): String {
    val out = StringBuilder(raw.length)
    for (element in raw) {
        when {
            element == ',' -> {
                while (out.isNotEmpty() && out.last() == ' ') {
                    out.setLength(out.length - 1)
                }
                if (out.isNotEmpty() && out.last() != ',') out.append(',')
            }
            element.isWhitespace() -> {
                if (out.isNotEmpty() && out.last() != ' ') out.append(' ')
            }
            else -> out.append(element)
        }
    }
    return out.toString()
}

/**
 * Declarative tag-entry rule: every edit is normalized through [normalizeTagInput] before it lands
 * in the [TextFieldState], replacing ad-hoc slicing in onValueChange callbacks.
 */
val TagCsvInputTransformation: InputTransformation = InputTransformation {
    val current = asCharSequence().toString()
    val normalized = normalizeTagInput(current)
    if (normalized != current) {
        replace(0, length, normalized)
    }
}

/** Declarative stage-title rule: hard cap on buffer length, non-blank validation stays in the caller. */
val StageTitleInputTransformation: InputTransformation = InputTransformation {
    if (length > MAX_STAGE_TITLE_LENGTH) {
        replace(MAX_STAGE_TITLE_LENGTH, length, "")
    }
}

/** Port numbers: digits only, five at most. The valid range is checked by the screen. */
val PortInputTransformation: InputTransformation = InputTransformation {
    val current = asCharSequence().toString()
    val digits = current.filter { it in '0'..'9' }.take(MAX_PORT_DIGITS)
    if (digits != current) {
        replace(0, length, digits)
    }
}

private const val MAX_PORT_DIGITS = 5

/** Tonal, indicator-free colors shared by Traylane's filled text fields. */
@Composable
fun expressiveTextFieldColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = containerColor,
    unfocusedContainerColor = containerColor,
    disabledContainerColor = containerColor.copy(alpha = 0.55f),
    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
)

/**
 * Borderless Material 3 Expressive filled tonal text field.
 * Replaces hairline-bordered wireframe inputs with rich tonal depth.
 *
 * Backed by a single [TextFieldState] so the editable buffer is owned by the field itself instead of
 * being rebuilt from parallel `mutableStateOf` copies on every Room re-emission.
 */
@Composable
fun ExpressiveTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    inputTransformation: InputTransformation? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    shape: Shape = LocalKanbanShapes.current.textField,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val labelContent: @Composable TextFieldLabelScope.() -> Unit = { Text(label.orEmpty()) }

    TextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = if (label == null) null else labelContent,
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        keyboardOptions = keyboardOptions,
        lineLimits = lineLimits,
        onKeyboardAction = onKeyboardAction,
        inputTransformation = inputTransformation,
        shape = shape,
        colors = expressiveTextFieldColors(containerColor),
    )
}

/**
 * Material 3 Expressive Connected Button Group:
 * Adjacent items share tight 6dp inner corners and full 24dp outer corners,
 * while the active segment morphs with a spring animation into a prominent full pill.
 */
@Composable
fun <T> ExpressiveConnectedButtonGroup(
    items: List<T>,
    selectedItem: T?,
    onSelect: (T) -> Unit,
    labelProvider: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> ImageVector)? = null,
    verticalLayout: Boolean = false,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    testTagPrefix: String = "connected_segment",
    role: Role = Role.Tab,
) {
    val shapes = LocalKanbanShapes.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items.forEachIndexed { index, item ->
            val selected = item == selectedItem
            val isFirst = index == 0
            val isLast = index == items.lastIndex

            val targetStartRadius = when {
                selected -> shapes.connectedSelectedRadius
                isFirst -> shapes.connectedOuterRadius
                else -> shapes.connectedInnerRadius
            }
            val targetEndRadius = when {
                selected -> shapes.connectedSelectedRadius
                isLast -> shapes.connectedOuterRadius
                else -> shapes.connectedInnerRadius
            }

            val startRadius by animateDpAsState(
                targetValue = targetStartRadius,
                animationSpec = ExpressiveMotion.spatialFast(),
                label = "connected_start_$index",
            )
            val endRadius by animateDpAsState(
                targetValue = targetEndRadius,
                animationSpec = ExpressiveMotion.spatialFast(),
                label = "connected_end_$index",
            )

            val bgColor by animateColorAsState(
                targetValue = if (selected) selectedContainerColor else unselectedContainerColor,
                animationSpec = ExpressiveMotion.effectsDefault(),
                label = "connected_bg_$index",
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = ExpressiveMotion.effectsDefault(),
                label = "connected_fg_$index",
            )

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = ExpressiveMotion.spatialFast(),
                label = "connected_scale_$index",
            )

            Surface(
                shape = RoundedCornerShape(
                    topStart = startRadius,
                    bottomStart = startRadius,
                    topEnd = endRadius,
                    bottomEnd = endRadius,
                ),
                color = bgColor,
                contentColor = fgColor,
                modifier = Modifier
                    .weight(1f)
                    .scale(scale)
                    .heightIn(min = if (verticalLayout) 68.dp else 48.dp)
                    .insetFocusRing(
                        shape = RoundedCornerShape(
                            topStart = startRadius,
                            bottomStart = startRadius,
                            topEnd = endRadius,
                            bottomEnd = endRadius,
                        ),
                    )
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = role,
                        onClick = { onSelect(item) },
                    )
                    .testTag("${testTagPrefix}_${index}"),
            ) {
                val label = labelProvider(item)
                val icon = iconProvider?.invoke(item)
                if (verticalLayout) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(
                            horizontal = if (items.size >= 4) 4.dp else 6.dp,
                            vertical = 10.dp,
                        ),
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Borderless full-pill Material 3 Expressive tonal chip with spring feedback.
 */
@Composable
fun ExpressiveTonalPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    showCheckmarkWhenSelected: Boolean = true,
    role: Role = Role.Checkbox,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else unselectedContainerColor,
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "pill_chip_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effectsDefault(),
        label = "pill_chip_fg",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.spatialFast(),
        label = "pill_chip_scale",
    )

    Surface(
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = role,
                onClick = onClick,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (selected && showCheckmarkWhenSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ThemeModeSelectorCard(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "theme_mode",
    shape: Shape = LocalKanbanShapes.current.sectionCard,
) {
    val shapes = LocalKanbanShapes.current
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_theme_mode_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))

            ExpressiveConnectedButtonGroup(
                items = ThemeMode.entries,
                selectedItem = themeMode,
                onSelect = onSelectThemeMode,
                labelProvider = { mode ->
                    when (mode) {
                        ThemeMode.AUTO -> stringResource(R.string.settings_theme_auto)
                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                    }
                },
                iconProvider = { mode ->
                    when (mode) {
                        ThemeMode.AUTO -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                },
                verticalLayout = true,
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                testTagPrefix = testTagPrefix,
            )
        }
    }
}

@Composable
fun DynamicColorToggleCard(
    useDynamicColor: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    dynamicSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    rowTestTag: String = "settings_dynamic_color_row",
    switchTestTag: String = "settings_dynamic_color_switch",
    shape: Shape = LocalKanbanShapes.current.sectionCard,
) {
    val shapes = LocalKanbanShapes.current
    Surface(
        onClick = {
            if (dynamicSupported) onToggleDynamicColor(!useDynamicColor)
        },
        enabled = dynamicSupported,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .testTag(rowTestTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Surface(
                shape = doneCookieBadgeShape(),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_dynamic_color_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (dynamicSupported) {
                            R.string.settings_dynamic_color_desc
                        } else {
                            R.string.settings_dynamic_color_unavailable
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Switch(
                checked = dynamicSupported && useDynamicColor,
                onCheckedChange = onToggleDynamicColor,
                enabled = dynamicSupported,
                modifier = Modifier.testTag(switchTestTag),
            )
        }
    }
}
