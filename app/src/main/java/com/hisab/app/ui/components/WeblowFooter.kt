package com.hisab.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.TextSecondary

@Composable
fun WeblowFooter(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            Text(
                text = "Developed by ",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = "Weblow",
                style = MaterialTheme.typography.bodySmall,
                color = DarkTeal,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/weblow"))
                    )
                }
            )
        }
        Text(
            text = "© 2026 Weblow. All rights reserved.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
