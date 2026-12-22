package com.nastybaster.pocketcalc.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
 * The small i in a circle at the corner of the screen. One tap opens the privacy
 * policy in the browser, which is the only link the app has and the only time it
 * leaves the phone's own storage.
 *
 * What the app does with your information is one sentence long: it collects
 * nothing. That sentence is the button's accessibility label, so a screen reader
 * says it out loud, and the policy page says it in full for everyone else. It is
 * not drawn on the calculator, because the calculator is for arithmetic.
 *
 * The tap target is a full 48 dp square whatever the glyph looks like, because
 * that is the smallest thing a finger is expected to hit.
 */
@Composable
internal fun PrivacyButton(
    palette: CalcPalette,
    modifier: Modifier = Modifier
) {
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
            .clickable {
                val url = context.getString(R.string.privacy_url)
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            .semantics { contentDescription = label }
            .wrapContentSize(Alignment.Center)
    )
}
