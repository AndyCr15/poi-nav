package com.andycr15.poinav.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andycr15.poinav.R
import com.andycr15.poinav.ride.EtaLearnedProfileStore
import com.andycr15.poinav.ride.EtaUserSettingsStore
import com.andycr15.poinav.ride.UnitSystem
import com.andycr15.poinav.ride.climbGroundSpeedDisplayFromVam
import com.andycr15.poinav.ride.flatSpeedDisplayValue
import com.andycr15.poinav.ride.learnedClimbSummary
import com.andycr15.poinav.ride.parseClimbGroundSpeedInput
import com.andycr15.poinav.ride.parseFlatSpeedInput

@Composable
fun EtaSettingsSection(
    context: Context,
    distanceUnit: UnitSystem?,
) {
    val metric = distanceUnit != UnitSystem.IMPERIAL
    val learned = remember { EtaLearnedProfileStore.load(context) }
    val initialUser = remember { EtaUserSettingsStore.load(context) }
    var flatText by remember {
        mutableStateOf(flatSpeedDisplayValue(initialUser.flatSpeedMetersPerSecond, metric))
    }
    var climbText by remember {
        mutableStateOf(climbGroundSpeedDisplayFromVam(initialUser.climbVamMetersPerHour, metric))
    }

    val flatLabel = if (metric) {
        stringResource(R.string.eta_setting_flat_kmh)
    } else {
        stringResource(R.string.eta_setting_flat_mph)
    }
    val climbLabel = if (metric) {
        stringResource(R.string.eta_setting_climb_kmh_at_grade)
    } else {
        stringResource(R.string.eta_setting_climb_mph_at_grade)
    }
    val learnedFlatDisplay = formatLearnedFlat(learned.flatSpeedMetersPerSecond, metric)
    val hasLearnedFlat = learned.flatSpeedMetersPerSecond != null

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.eta_settings_title),
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 6.dp),
        )
        Text(
            text = stringResource(R.string.eta_settings_body),
            color = Color(0xFFDDDDDD),
            fontSize = 15.sp,
            lineHeight = 21.sp,
        )
        Text(
            text = stringResource(
                R.string.eta_learned_summary,
                learned.ridesContributed,
                learnedFlatDisplay,
                learned.flatSampleCount,
                learnedClimbSummary(learned.moderateClimbVamMetersPerHour, metric).ifEmpty { "—" },
            ),
            color = Color(0xFFBBBBBB),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = if (hasLearnedFlat) {
                stringResource(R.string.eta_learned_flat_hint, learnedFlatDisplay)
            } else {
                stringResource(R.string.eta_learned_flat_none)
            },
            color = Color(0xFF58C597),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (hasLearnedFlat) {
            TextButton(
                onClick = {
                    flatText = flatSpeedDisplayValue(learned.flatSpeedMetersPerSecond, metric)
                },
                modifier = Modifier.padding(top = 0.dp),
            ) {
                Text(stringResource(R.string.eta_settings_use_learned_flat), color = Color(0xFF58C597))
            }
        }
        OutlinedTextField(
            value = flatText,
            onValueChange = { flatText = it },
            label = { Text(flatLabel) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = outlinedFieldColors(),
            singleLine = true,
        )
        OutlinedTextField(
            value = climbText,
            onValueChange = { climbText = it },
            label = { Text(climbLabel) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = outlinedFieldColors(),
            singleLine = true,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = {
                    flatText = ""
                    climbText = ""
                    EtaUserSettingsStore.saveFlatSpeed(context, null)
                    EtaUserSettingsStore.saveClimbVam(context, null)
                },
            ) {
                Text(stringResource(R.string.eta_settings_clear), color = Color(0xFF58C597))
            }
            TextButton(
                onClick = {
                    val flatMps = flatText.trim().let { if (it.isEmpty()) null else parseFlatSpeedInput(it, metric) }
                    val climbVam = climbText.trim().let { if (it.isEmpty()) null else parseClimbGroundSpeedInput(it, metric) }
                    EtaUserSettingsStore.saveFlatSpeed(context, flatMps)
                    EtaUserSettingsStore.saveClimbVam(context, climbVam)
                },
            ) {
                Text(stringResource(R.string.eta_settings_save), color = Color(0xFF58C597))
            }
        }
    }
}

private fun formatLearnedFlat(metersPerSecond: Double?, metric: Boolean): String {
    val speed = flatSpeedDisplayValue(metersPerSecond, metric)
    if (speed.isEmpty()) return "—"
    val unit = if (metric) "km/h" else "mph"
    return "$speed $unit"
}

@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFF58C597),
    unfocusedBorderColor = Color(0xFF555555),
    focusedLabelColor = Color(0xFF58C597),
    unfocusedLabelColor = Color(0xFFAAAAAA),
    cursorColor = Color(0xFF58C597),
)