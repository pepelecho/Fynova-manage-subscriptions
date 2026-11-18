package com.trama.fynova.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Desde Android 13 las notificaciones requieren un permiso que se concede en tiempo de ejecución. */
fun notificationPermissionMissing(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

const val NOTIFICATION_PERMISSION = Manifest.permission.POST_NOTIFICATIONS
