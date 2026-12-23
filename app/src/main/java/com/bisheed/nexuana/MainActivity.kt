package com.bisheed.nexuana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bisheed.nexuana.core.navigation.NexuanaNavGraph
import com.bisheed.nexuana.core.designsystem.NexuanaTheme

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
