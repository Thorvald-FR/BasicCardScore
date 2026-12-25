package io.github.thorvald_fr.basiccardscore

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.thorvald_fr.basiccardscore.ui.CardScoreApp
import io.github.thorvald_fr.basiccardscore.ui.theme.BasicCardScoreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BasicCardScoreTheme {
                CardScoreApp()
            }
        }
    }
}
