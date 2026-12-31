package com.dhafer.repraid.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dhafer.repraid.R
import com.dhafer.repraid.hero.Hero
import com.dhafer.repraid.sound.withTapSound
import com.dhafer.repraid.ui.From
import com.dhafer.repraid.ui.LocalEntrance
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.SlantedButton
import com.dhafer.repraid.ui.Sprite
import com.dhafer.repraid.ui.glideIn
import com.dhafer.repraid.ui.slash
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** Why the app needs the camera. [hero] is the chosen one, or null for both when the player hasn't chosen yet. */
@Composable
fun CameraPermissionScreen(
    step: PermissionStep,
    hero: Hero?,
    onAllow: () -> Unit,
    onNotNow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entrance = LocalEntrance.current
    Box(modifier.fillMaxSize()) {
        PermissionBackground()
        Column(Modifier.fillMaxSize()) {
            // The words are measured first. The heroes get the space that is left.
            Heroes(
                hero = hero,
                modifier = Modifier
                    .weight(1f)
                    .zIndex(1f) // Their feet stand in front of the dark ground.
                    .statusBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 32.dp),
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawBehind { glideIn(entrance.line(3)) { inkFloor() } }
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 16.dp),
            ) {
                Column(Modifier.glideIn(entrance, From.Left, order = 1)) { Words(step) }
                Spacer(Modifier.height(20.dp))
                Column(Modifier.glideIn(entrance, From.Below, order = 2)) {
                    Buttons(step, onAllow, onNotNow, onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun Words(step: PermissionStep) {
    val firstTime = step == PermissionStep.Ask

    OutlinedText(
        text = stringResource(if (firstTime) R.string.permission_title else R.string.refused_title),
        style = MaterialTheme.typography.displaySmall,
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(if (firstTime) R.string.permission_body else R.string.refused_body),
        color = Paper,
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.permission_promise),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleMedium,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(
            if (step == PermissionStep.Blocked) R.string.blocked_steps else R.string.permission_promise_detail,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun Buttons(
    step: PermissionStep,
    onAllow: () -> Unit,
    onNotNow: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (step == PermissionStep.Blocked) {
        SlantedButton(
            text = stringResource(R.string.refused_open_settings),
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }

    SlantedButton(
        text = stringResource(R.string.permission_allow),
        onClick = onAllow,
        icon = painterResource(R.drawable.ic_camera),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = withTapSound(if (step == PermissionStep.Ask) onNotNow else onOpenSettings),
        colors = ButtonDefaults.textButtonColors(contentColor = Paper),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text(
            text = stringResource(
                if (step == PermissionStep.Ask) R.string.permission_not_now else R.string.refused_open_settings,
            ),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun Heroes(hero: Hero?, modifier: Modifier = Modifier) {
    val entrance = LocalEntrance.current
    if (hero != null) {
        Sprite(
            hero.idle,
            modifier
                .fillMaxWidth()
                .glideIn(entrance, From.Left),
        )
        return
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        // The weights are the widths of the pictures, so both heroes get equally big pixels.
        Sprite(
            Hero.Male.idle,
            Modifier
                .weight(55f)
                .fillMaxHeight()
                .glideIn(entrance, From.Left),
        )
        Spacer(Modifier.weight(8f))
        // A small delay, so they don't move like one person.
        Sprite(
            Hero.Female.idle,
            Modifier
                .weight(71f)
                .fillMaxHeight()
                .glideIn(entrance, From.Right),
            startDelayMillis = 900,
        )
    }
}

@Composable
private fun PermissionBackground() {
    val hero = LocalHeroColors.current
    val entrance = LocalEntrance.current
    Canvas(Modifier.fillMaxSize()) {
        glideIn(entrance.line(0)) { drawRect(hero.base) }
        glideIn(entrance.line(1)) {
            slash(hero.light, leftTop = 0.19f, leftBottom = 0.35f, rightTop = 0.01f, rightBottom = 0.13f)
        }
        glideIn(entrance.line(2)) {
            slash(Paper, leftTop = 0.34f, leftBottom = 0.56f, rightTop = 0.13f, rightBottom = 0.33f)
        }
    }
}

/** The dark ground under the words. It belongs to them, so white text never ends up on a white slash. */
private fun DrawScope.inkFloor() {
    val left = 33.dp.toPx()
    val climb = size.width * 0.34f
    val path = Path().apply {
        moveTo(0f, left)
        lineTo(size.width, left - climb)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, Ink)
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun AskPreview() = PreviewStep(PermissionStep.Ask)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun RefusedPreview() = PreviewStep(PermissionStep.Refused)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun BlockedPreview() = PreviewStep(PermissionStep.Blocked)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun TakenAwayPreview() = PreviewStep(PermissionStep.Ask, Hero.Female)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun TakenAwayBlockedPreview() = PreviewStep(PermissionStep.Blocked, Hero.Male)

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.5f)
@Composable
private fun SmallScreenBigTextPreview() = PreviewStep(PermissionStep.Ask)

@Composable
private fun PreviewStep(step: PermissionStep, hero: Hero? = null) {
    RepRaidTheme(hero?.colors ?: LocalHeroColors.current) {
        CameraPermissionScreen(step, hero, onAllow = {}, onNotNow = {}, onOpenSettings = {})
    }
}
