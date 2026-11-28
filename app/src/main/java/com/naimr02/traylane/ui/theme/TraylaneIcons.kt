package com.naimr02.traylane.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Central cache of the ImageVectors reused across repeated board / card / sheet composables.
 *
 * Compose 1.13 shares the underlying vector data by identity, so holding a single top-level `val`
 * per icon lets every TaskCard, column header and sheet reuse the same cached ImageVector instead
 * of re-resolving `Icons.X.Y` accessors on each composition.
 */
object TraylaneIcons {
    val Add: ImageVector = Icons.Filled.Add
    val Check: ImageVector = Icons.Filled.Check
    val CheckCircle: ImageVector = Icons.Filled.CheckCircle
    val Close: ImageVector = Icons.Filled.Close
    val RoundedClose: ImageVector = Icons.Rounded.Close
    val Search: ImageVector = Icons.Rounded.Search
    val GridView: ImageVector = Icons.Rounded.GridView
    val KeyboardArrowDown: ImageVector = Icons.Filled.KeyboardArrowDown
    val KeyboardArrowRight: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight
    val ArrowBack: ImageVector = Icons.AutoMirrored.Filled.ArrowBack
    val ArrowForward: ImageVector = Icons.AutoMirrored.Filled.ArrowForward
    val CalendarToday: ImageVector = Icons.Outlined.CalendarToday
    val Inbox: ImageVector = Icons.Outlined.Inbox
    val SearchOff: ImageVector = Icons.Outlined.SearchOff
    val WarningAmber: ImageVector = Icons.Outlined.WarningAmber
    val DeleteSweep: ImageVector = Icons.Outlined.DeleteSweep
}
