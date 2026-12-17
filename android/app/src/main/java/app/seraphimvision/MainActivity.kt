package app.seraphimvision

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.seraphimvision.ui.SeraphimNavHost
import app.seraphimvision.ui.theme.SeraphimTheme

/** AppCompatActivity para que el menú de idioma (AppCompatDelegate) recree la pantalla. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SeraphimTheme {
                SeraphimNavHost(application as SeraphimApp)
            }
        }
    }
}
