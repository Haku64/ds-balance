package io.github.haku64.dsbalance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.haku64.dsbalance.ui.DSBalanceRoot
import io.github.haku64.dsbalance.ui.theme.DSBalanceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DSBalanceTheme {
                DSBalanceRoot()
            }
        }
    }
}
