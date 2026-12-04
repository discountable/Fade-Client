package com.fade.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.theme.*

// Shared building blocks. Pages are plain columns on the window background; content is grouped in
// rounded cards with hairline borders, and every card section has a small label above it.

private val CardShape = RoundedCornerShape(16.dp)

/** Large page title ("Overview") with an optional subtitle and trailing actions. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            if (subtitle != null) Text(subtitle, color = FadeDim, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

/** Small label above a card ("License"), optionally with a link on the right ("Details ↗"). */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color(0xFFCFCFD3),
            modifier = Modifier.weight(1f)
        )
        if (action != null && onAction != null) LinkText(action, onAction)
    }
}

/** "Details ↗" style link. */
@Composable
fun LinkText(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = FadeDim, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.NorthEast, null, tint = FadeDim, modifier = Modifier.size(13.dp))
    }
}

/** Rounded panel used for list entries and info blocks. */
@Composable
fun FadeCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.fillMaxWidth().clip(CardShape).background(FadePanel)
            .border(1.dp, if (highlight) Color(0xFF3A3A3E) else FadeBorder, CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(18.dp),
        content = content
    )
}

/**
 * Card holding rows separated by hairlines (the "Status / Expires" block). Put [InfoRow]s or any
 * row content inside; [FadeGroupDivider] goes between them.
 */
@Composable
fun FadeGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(CardShape).background(FadePanel).border(1.dp, FadeBorder, CardShape),
        content = content
    )
}

@Composable
fun FadeGroupDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(FadeBorder))
}

/** Label on the left, value on the right. */
@Composable
fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    valueColor: Color = Color.White
) = InfoRow(label, onClick = onClick) {
    Text(value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun InfoRow(
    label: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 54.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = Color(0xFFB4B4B9), fontSize = 16.sp)
            if (!subtitle.isNullOrEmpty()) Text(subtitle, color = FadeMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

/** Big tappable card: icon tile, title, subtitle and an arrow. */
@Composable
fun LinkCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit
) {
    Row(
        modifier.fillMaxWidth().clip(CardShape).background(FadePanel).border(1.dp, FadeBorder, CardShape)
            .clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = FadeDim, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.NorthEast, null, tint = FadeDim, modifier = Modifier.size(16.dp))
    }
}

/** Compact row (title, subtitle, actions) for lists. */
@Composable
fun FadeRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(FadePanel).border(1.dp, FadeBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) Text(subtitle, color = FadeDim, fontSize = 12.sp, maxLines = 2)
        }
        actions()
    }
}

/** Row with a chevron, for settings that open something. */
@Composable
fun ChevronRow(label: String, subtitle: String? = null, onClick: () -> Unit) =
    InfoRow(label, subtitle, onClick) {
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = FadeMuted, modifier = Modifier.size(14.dp))
    }

private val ButtonShape = RoundedCornerShape(10.dp)
private val ButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

/** Primary button: white on black. */
@Composable
fun FadeButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, icon: ImageVector? = null
) {
    Button(
        onClick = onClick, modifier = modifier.heightIn(min = 40.dp), enabled = enabled, shape = ButtonShape,
        contentPadding = ButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = FadeAccent, contentColor = FadeBg,
            disabledContainerColor = FadePanel2, disabledContentColor = FadeMuted
        )
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/** Secondary button: hairline border, card fill. */
@Composable
fun FadeGhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = 40.dp), enabled = enabled, shape = ButtonShape,
        contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, Color(0xFF2E2E31)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = FadePanel, contentColor = Color.White, disabledContentColor = FadeMuted
        )
    ) { Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp) }
}

/** Small square icon button. */
@Composable
fun IconAction(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = FadeDim) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(38.dp).clip(shape).background(FadePanel2).border(1.dp, FadeBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(19.dp)) }
}

/** Pill badge ("LATEST"). Neutral by default; pass a colour for status badges. */
@Composable
fun Tag(text: String, color: Color = FadeAccent, modifier: Modifier = Modifier) {
    val neutral = color == FadeAccent
    Text(
        text.uppercase(), color = if (neutral) Color(0xFFD4D4D8) else color,
        fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(7.dp))
            .background(if (neutral) FadePanel2 else color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

/** Single-choice segmented control. */
@Composable
fun ChipRow(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val outer = RoundedCornerShape(12.dp)
    Row(
        modifier.clip(outer).background(FadePanel).border(1.dp, FadeBorder, outer).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { opt ->
            val on = selected == opt
            Text(
                opt, color = if (on) Color.White else FadeDim, fontSize = 13.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(9.dp))
                    .background(if (on) FadePanel2 else Color.Transparent)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

/** Switch in the Fade style (white track when on). */
@Composable
fun FadeSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = FadeAccent, checkedThumbColor = FadeBg, checkedBorderColor = FadeAccent,
            uncheckedTrackColor = FadePanel2, uncheckedThumbColor = FadeMuted, uncheckedBorderColor = Color(0xFF2E2E31)
        )
    )
}

@Composable
fun FadeDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    dismissText: String = "Cancel",
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FadePanel,
        shape = RoundedCornerShape(20.dp),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } },
        confirmButton = { FadeButton(confirmText, onConfirm, enabled = confirmEnabled) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText, color = FadeDim) } }
    )
}

@Composable
fun fadeFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF55555B),
    unfocusedBorderColor = FadeBorder,
    focusedContainerColor = FadePanel,
    unfocusedContainerColor = FadePanel,
    focusedLabelColor = FadeDim,
    unfocusedLabelColor = FadeMuted,
    cursorColor = Color.White
)

@Composable
fun FadeField(
    value: String, onChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, singleLine: Boolean = true
) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = singleLine, modifier = modifier,
        shape = RoundedCornerShape(12.dp), colors = fadeFieldColors()
    )
}
