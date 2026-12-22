package com.example.antigaspi

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale

val CATS = listOf("Plat", "Pain", "Fruits/Légumes", "Pâtisserie")
val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())

fun hasLoc(c: Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
fun lastLocation(c: Context): Pair<Double, Double>? {
    if (!hasLoc(c)) return null
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val l = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { try { lm.getLastKnownLocation(it) } catch (_: Exception) { null } }
        .maxByOrNull { it.time }
    return l?.let { it.latitude to it.longitude }
}

fun distM(loc: Pair<Double, Double>?, lat: Double, lng: Double): Float? {
    if (loc == null || (lat == 0.0 && lng == 0.0)) return null
    val r = FloatArray(1)
    Location.distanceBetween(loc.first, loc.second, lat, lng, r)
    return r[0]
}

fun distText(d: Float?) = d?.let { if (it < 1000) "${it.toInt()} m" else "%.1f km".format(it / 1000) } ?: "—"

// Intents implicites
fun dial(c: Context, phone: String) {
    if (phone.isBlank()) { toast(c, "Pas de numéro"); return }
    c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
}

fun openMap(c: Context, lat: Double, lng: Double, label: String) {
    if (lat == 0.0 && lng == 0.0) { toast(c, "Position non définie"); return }
    val u = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    try { c.startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (_: Exception) { toast(c, "Aucune app de carte") }
}

fun toast(c: Context, m: String) = Toast.makeText(c, m, Toast.LENGTH_LONG).show()

fun notifyMsg(c: Context, title: String, text: String) {
    val n = NotificationCompat.Builder(c, "ag")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title).setContentText(text).setAutoCancel(true).build()
    try { c.getSystemService(NotificationManager::class.java).notify((System.currentTimeMillis() % 100000).toInt(), n) } catch (_: Exception) {}
}

fun roleLabel(r: String) = when (r) {
    "restaurant" -> "🍽️ Restaurant"; "association" -> "🤝 Association"; "admin" -> "🛡️ Admin"; else -> "🙋 Citoyen"
}
fun catEmoji(c: String) = when (c) { "Plat" -> "🍲"; "Pain" -> "🥖"; "Fruits/Légumes" -> "🥕"; "Pâtisserie" -> "🥐"; else -> "🍽️" }

// ---- Photos (stockées en base64 compressé dans Room + Firestore)
fun bitmapToB64(src: android.graphics.Bitmap, maxSide: Int = 640): String {
    val k = maxSide.toFloat() / maxOf(src.width, src.height)
    val bmp = if (k < 1f) android.graphics.Bitmap.createScaledBitmap(src, (src.width * k).toInt(), (src.height * k).toInt(), true) else src
    val out = java.io.ByteArrayOutputStream()
    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 65, out)
    return android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
}

fun uriToB64(c: Context, uri: Uri): String? = try {
    c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }?.let { bitmapToB64(it) }
} catch (_: Exception) { null }

fun b64ToBitmap(s: String): android.graphics.Bitmap? = try {
    val b = android.util.Base64.decode(s, android.util.Base64.NO_WRAP)
    android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)
} catch (_: Exception) { null }
