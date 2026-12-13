package com.andycr15.poinav

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.andycr15.poinav.ride.DiagnosticLog
import com.andycr15.poinav.ride.buildDiagnosticReport
import com.andycr15.poinav.screens.MainScreen
import com.andycr15.poinav.theme.AppTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AppTheme {
                MainScreen(onSaveDiagnostics = ::saveDiagnostics)
            }
        }
    }

    private fun saveDiagnostics() {
        try {
            val report = buildDiagnosticReport(context = applicationContext)
            val directory = getExternalFilesDir(null) ?: filesDir
            val file = File(directory, DIAGNOSTICS_FILE_NAME)
            file.writeText(report)
            DiagnosticLog.i("Diagnostics saved to ${file.absolutePath} (${report.length} chars)")
            Toast.makeText(this, R.string.about_diagnostics_saved, Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            DiagnosticLog.e("Save diagnostics failed", error)
            Toast.makeText(this, R.string.about_diagnostics_save_failed, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val DIAGNOSTICS_FILE_NAME = "poi-nav-diagnostics.txt"
    }
}
