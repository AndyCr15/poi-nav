package com.andycr15.poinav.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andycr15.poinav.BuildConfig
import com.andycr15.poinav.R
import com.andycr15.poinav.ride.PoiNavRide
import com.andycr15.poinav.theme.AppTheme

private val AboutIconBackground = Color(0xFF0D3B45)

@Composable
fun MainScreen(
    onSaveDiagnostics: (() -> Unit)? = null,
    // Preview-only; runtime must read BuildConfig in the composable body so version bumps
    // are not stuck behind Kotlin default-parameter constants after incremental builds.
    previewVersionName: String? = null,
) {
    val versionName = previewVersionName ?: BuildConfig.VERSION_NAME
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(PoiNavRide.store.snapshot()) }
    DisposableEffect(Unit) {
        val removeListener = PoiNavRide.store.addListener { updated ->
            snapshot = updated
        }
        onDispose(removeListener)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AboutIconBackground),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.about_title),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_title),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    color = Color(0xFFBBBBBB),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.about_intro),
            color = Color.White,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        )
        AboutSection(
            title = stringResource(R.string.about_field_title),
            body = stringResource(R.string.about_field_body),
        )
        AboutSection(
            title = stringResource(R.string.about_eta_title),
            body = stringResource(R.string.about_eta_body),
        )
        EtaSettingsSection(
            context = context,
            distanceUnit = snapshot.preferredUnits?.distance,
        )
        AboutSection(
            title = stringResource(R.string.about_tap_title),
            body = stringResource(R.string.about_tap_body),
        )
        AboutSection(
            title = stringResource(R.string.about_dashboard_title),
            body = stringResource(R.string.about_dashboard_body),
        )
        Spacer(modifier = Modifier.height(28.dp))
        AboutSection(
            title = stringResource(R.string.about_more_title),
            body = stringResource(R.string.about_more_body),
        )
        AboutSection(
            title = stringResource(R.string.about_beta_title),
            body = stringResource(R.string.about_beta_body),
        )
        if (onSaveDiagnostics != null) {
            Button(
                onClick = onSaveDiagnostics,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF58C597),
                    contentColor = Color.Black,
                ),
            ) {
                Text(
                    text = stringResource(R.string.about_save_diagnostics),
                    fontSize = 16.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AboutSection(title: String, body: String) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 6.dp),
    )
    Text(
        text = body,
        color = Color(0xFFDDDDDD),
        fontSize = 15.sp,
        lineHeight = 21.sp,
    )
}

@Preview(
    widthDp = 256,
    heightDp = 426,
)
@Composable
fun DefaultPreview() {
    AppTheme {
        MainScreen(previewVersionName = "0.9.7")
    }
}
