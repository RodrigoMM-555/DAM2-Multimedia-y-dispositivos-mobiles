package com.rodrigomm.apptiempo.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

// Solo tiene sentido llamarla justo después de que el sistema devuelva "denegado".
// Si el sistema ya no deja volver a preguntar, el usuario solo puede concederlo en ajustes.
fun isLocationPermissionPermanentlyDenied(context: Context): Boolean {
    val activity = context.findActivity() ?: return false
    return !hasLocationPermission(context) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

// Solo se llama cuando el permiso ya está concedido.
@SuppressLint("MissingPermission")
fun requestApproximateLocation(
    context: Context,
    onSuccess: (latitude: Double, longitude: Double) -> Unit,
    onFailure: () -> Unit
) {
    LocationServices.getFusedLocationProviderClient(context)
        .getCurrentLocation(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            CancellationTokenSource().token
        )
        .addOnSuccessListener { location ->
            // location puede ser null si el móvil no tiene ninguna posición disponible.
            if (location != null) onSuccess(location.latitude, location.longitude) else onFailure()
        }
        .addOnFailureListener { onFailure() }
}