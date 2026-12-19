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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
private val PrimaryGreen = Color(0xFF58C597)

@Composable
fun MainScreen(
    onSaveDiagnostics: (() -> Unit)? = null,
    // Preview-only; runtime must read BuildConfig in the composable body so version bumps
    // are not stuck behind Kotlin default-parameter constants after incremental builds.
    previewVersionName: String? = null,
) {
    val versionName = previewVersionName ?: BuildConfig.VERSION_NAME
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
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
            .background(Color.Black),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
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
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    color = Color(0xFFBBBBBB),
                    fontSize = 12.sp,
                )
            }
        }

        // Tabs
        val tabs = listOf(
            stringResource(R.string.tab_guide),
            stringResource(R.string.tab_pacing),
            stringResource(R.string.tab_about),
        )
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Black,
            contentColor = PrimaryGreen,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = PrimaryGreen,
                    )
                }
            },
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) PrimaryGreen else Color(0xFFAAAAAA),
                            fontSize = 15.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                )
            }
        }

        // Tab Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            when (selectedTab) {
                0 -> GuideTab()
                1 -> PacingTab(context = context, distanceUnit = snapshot.preferredUnits?.distance)
                2 -> AboutTab(onSaveDiagnostics = onSaveDiagnostics)
            }
        }
    }
}

@Composable
private fun GuideTab() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.about_intro),
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        AboutSection(
            title = stringResource(R.string.about_field_title),
            body = stringResource(R.string.about_field_body),
        )
        AboutSection(
            title = stringResource(R.string.about_eta_title),
            body = stringResource(R.string.about_eta_body),
        )
        AboutSection(
            title = stringResource(R.string.about_dashboard_title),
            body = stringResource(R.string.about_dashboard_body),
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PacingTab(context: android.content.Context, distanceUnit: com.andycr15.poinav.ride.UnitSystem?) {
    EtaSettingsSection(
        context = context,
        distanceUnit = distanceUnit,
    )
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun AboutTab(onSaveDiagnostics: (() -> Unit)?) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
                    .padding(top = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    contentColor = Color.Black,
                ),
            ) {
                Text(
                    text = stringResource(R.string.about_save_diagnostics),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AboutSection(title: String, body: String) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
    )
    Text(
        text = body,
        color = Color(0xFFDDDDDD),
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
}

@Preview(
    widthDp = 256,
    heightDp = 426,
)
@Composable
fun DefaultPreview() {
    AppTheme {
        MainScreen(previewVersionName = "0.9.13")
    }
}
