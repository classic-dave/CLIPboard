import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Blue) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Red).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CLIPboard (Compose Multiplatform Wasm)", color = Color.White)
                }
            }
        }
    }
}
