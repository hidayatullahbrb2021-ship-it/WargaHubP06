package id.antasari.p06.wargahub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.antasari.p06.wargahub.ui.*
import id.antasari.p06.wargahub.ui.theme.WargaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WargaHubApp
        val vm = ViewModelProvider(this, SimpleFactory { AppViewModel(app) })[AppViewModel::class.java]
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !settings.dark
                    isAppearanceLightNavigationBars = !settings.dark
                }
            }
            WargaTheme(settings.dark) { WargaRoot(vm, app) }
        }
    }
}
