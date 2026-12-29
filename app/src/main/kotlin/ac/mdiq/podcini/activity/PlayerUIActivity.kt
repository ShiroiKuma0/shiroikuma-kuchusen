package ac.mdiq.podcini.activity

import ac.mdiq.podcini.config.AppConfig.initialize
import ac.mdiq.podcini.sourcing.AppGatewayRegistry
import ac.mdiq.podcini.ui.compose.AppTheme
import ac.mdiq.podcini.ui.compose.PodciniTheme
import ac.mdiq.podcini.ui.screens.AVPlayerVM
import ac.mdiq.podcini.ui.house.PlayerBar
import androidx.compose.foundation.layout.padding
import ac.mdiq.podcini.utils.Logd
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

private const val TAG = "PlayerUIActivity"
class PlayerUIActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(ac.mdiq.podcini.ui.sk.SkLanguage.wrap(newBase))

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        initialize()
        AppGatewayRegistry.ensureSourceClients()

        setContent {
            PodciniTheme(AppTheme.BLACK) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(onDismissRequest = { finish() }, dragHandle = null, sheetGesturesEnabled = false, shape = MaterialTheme.shapes.small, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                    val vm: AVPlayerVM = viewModel(key = "0", factory = viewModelFactory { initializer { AVPlayerVM(playerId = 0) } })
                    DisposableEffect(vm) {
                        vm.start()
                        onDispose { vm.stop() }
                    }
                    PlayerBar(vm, Modifier.padding(bottom = 8.dp)) {
                        startActivity(android.content.Intent(this@PlayerUIActivity, MainActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Logd(TAG) { "onDestroy called" }
    }
}