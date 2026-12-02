package com.e621.net.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Stable
class NotificationPermissionController(
    private val granted: () -> Boolean,
    private val launch: (onResult: (Boolean) -> Unit) -> Unit
) {

    fun ensureGranted(onResult: (Boolean) -> Unit) {
        if (granted()) onResult(true) else launch(onResult)
    }
}

fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun rememberNotificationPermission(): NotificationPermissionController {
    val context = LocalContext.current
    val granted = remember { mutableStateOf(hasNotificationPermission(context)) }
    val pending = remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result ->
        granted.value = result
        val callback = pending.value
        pending.value = null
        callback?.invoke(result)
    }

    return remember(launcher, granted, pending) {
        NotificationPermissionController(
            granted = { granted.value },
            launch = { onResult ->
                pending.value = onResult
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        )
    }
}
