package com.nastybaster.pocketcalc.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nastybaster.pocketcalc.R

/**
 * The small i in a circle at the corner of the screen, and the sheet it opens.
 *
 * The app has one link and one thing to say about itself: it collects nothing,
 * asks for no permissions and never goes near the network. Both live here and
 * not only in the store listing, so the person holding the phone can read the
 * privacy policy without going back to a shop page.
 *
 * The tap target is a full 48 dp square whatever the glyph looks like, because
 * that is the smallest thing a finger is expected to hit.
 */
@Composable
internal fun PrivacyButton(
    palette: CalcPalette,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val label = stringResource(R.string.about_and_privacy)

    Text(
        text = "\u24D8",
        color = palette.inkDim,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { open = true }
            .semantics { contentDescription = label }
            .wrapContentSize(Alignment.Center)
    )

    if (!open) return

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.app_name)) },
        text = { Text(stringResource(R.string.privacy_body)) },
        confirmButton = {
            TextButton(onClick = {
                open = false
                val url = context.getString(R.string.privacy_url)
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }) {
                Text(stringResource(R.string.privacy_policy))
            }
        },
        dismissButton = {
            TextButton(onClick = { open = false }) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
