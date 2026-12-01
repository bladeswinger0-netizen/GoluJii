package com.yadavjii.vidplus.network

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun NetworkStatusIndicator(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val monitor = remember(context) {
        VidPlayNetwork.monitor(context)
    }
    val state by monitor.observe()
        .collectAsState(initial = ConnectionState.OFFLINE)

    val label = when (state) {
        ConnectionState.OFFLINE -> "● Offline"
        ConnectionState.WIFI -> "● Wi-Fi"
        ConnectionState.MOBILE -> "● Mobile data"
        ConnectionState.ETHERNET -> "● Ethernet"
        ConnectionState.OTHER -> "● Connected"
    }

    Text(
        text = label,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = if (state == ConnectionState.OFFLINE) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )
}
