package com.bisheed.nexuana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bisheed.nexuana.ui.NexuanaNavGraph
import com.bisheed.nexuana.ui.NexuanaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexuanaTheme {
                NexuanaNavGraph()
            }
        }
    }
}
