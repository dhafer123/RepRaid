package com.dhafer.repraid.camera

import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.OutlinedText
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

/** The front camera on the whole screen, like a mirror. */
@Composable
fun CameraScreen(
    modifier: Modifier = Modifier,
    viewModel: CameraViewModel = cameraViewModel(),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val hasProblem by viewModel.hasProblem.collectAsStateWithLifecycle()

    // Starts with this screen, and is cancelled when the screen goes away.
    LaunchedEffect(lifecycleOwner) {
        viewModel.runCamera(lifecycleOwner)
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Ink)
            .keepScreenOn(), // Nobody touches the phone during a set.
    ) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                contentScale = ContentScale.Crop, // Fills the screen by cutting the edges, never by stretching.
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (hasProblem) CameraProblem()
    }
}

/** Builds the view model with the real camera. Tests pass their own. */
@Composable
private fun cameraViewModel(): CameraViewModel {
    val appContext = LocalContext.current.applicationContext
    return viewModel { CameraViewModel(CameraXFrontCamera(appContext)) }
}

@Composable
private fun CameraProblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ink)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OutlinedText(
            text = stringResource(R.string.camera_problem_title),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = stringResource(R.string.camera_problem_body),
            color = Paper,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun CameraProblemPreview() {
    RepRaidTheme { CameraProblem() }
}
