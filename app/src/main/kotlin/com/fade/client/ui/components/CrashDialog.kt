package com.fade.client.ui.components

import android.content.Intent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.theme.FadeDim

/** Shows a saved crash log and lets the user share it. */
@Composable
fun CrashDialog(text: String, onClose: () -> Unit, title: String = "Crash log") {
    val ctx = LocalContext.current
    FadeDialog(
        title, onClose, "Share",
        {
            ctx.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                    "Share crash log"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            onClose()
        },
        dismissText = "Close"
    ) {
        Text(
            text.take(3000), color = FadeDim, fontSize = 11.sp,
            modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())
        )
    }
}
