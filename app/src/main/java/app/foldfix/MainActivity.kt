package app.foldfix

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.foldfix.ui.FoldScreen
import app.foldfix.ui.FoldTheme

class MainActivity : ComponentActivity() {
    private var showUpdate by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        showUpdate = intent.getBooleanExtra(Updater.EXTRA_SHOW_UPDATE, false)
        setContent { FoldTheme { FoldScreen(showUpdate) { showUpdate = false } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Updater.EXTRA_SHOW_UPDATE, false)) showUpdate = true
    }
}
