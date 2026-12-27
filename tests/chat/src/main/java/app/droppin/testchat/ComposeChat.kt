package app.droppin.testchat

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Compose boxes advertise every type, so the second one claims to accept images but refuses them.
class ComposeChat : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Column(Modifier.systemBarsPadding().padding(top = 60.dp)) {
                Box("Compose accepts", true)
                Box("Compose refuses", false)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Box(name: String, accepts: Boolean) {
    val attached = remember { mutableStateOf("$name: no attachment") }
    val receiver = remember {
        ReceiveContentListener { content ->
            content.consume { item ->
                Log.i("DropPinTestChat", "$name offered ${item.uri}")
                if (accepts && item.uri != null) attached.value = "$name: attached ${item.uri}"
                accepts && item.uri != null
            }
        }
    }
    BasicText(attached.value)
    BasicTextField(
        rememberTextFieldState(),
        Modifier.fillMaxWidth().height(60.dp).border(1.dp, Color.Gray).contentReceiver(receiver),
    )
}
