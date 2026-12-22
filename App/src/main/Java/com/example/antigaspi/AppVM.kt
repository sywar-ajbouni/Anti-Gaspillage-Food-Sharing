package com.example.antigaspi

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class Session(val uid: String? = null, val role: String = "user")

@OptIn(ExperimentalCoroutinesApi::class)
class AppVM(app: Application) : AndroidViewModel(app) {
    private val auth = FirebaseAuth.getInstance()
    private val fs = FirebaseFirestore.getInstance()
    private val db = AppDb.get(app)
    private val repo = Repo(db.offers(), db.reservations(), fs)
    private val prefs = app.getSharedPreferences("p", 0)

    val session = MutableStateFlow(Session(auth.currentUser?.uid, prefs.getString("role", "user")!!))
    var name by mutableStateOf(prefs.getString("name", "") ?: "")
    var phone by mutableStateOf(prefs.getString("phone", "") ?: "")
    var error by mutableStateOf<String?>(null)
    var loading by mutableStateOf(false)
    var syncMsg by mutableStateOf<String?>(null)
    var users by mutableStateOf<List<Triple<String, String, String>>>(emptyList())

    // Préférences utilisateur
    var themeMode by mutableStateOf(prefs.getString("theme", "system") ?: "system")   // system / light / dark
    var notifOn by mutableStateOf(prefs.getBoolean("notif", true))
    val radius = MutableStateFlow(prefs.getInt("radius", 0))                          // km, 0 = illimité

    val cat = MutableStateFlow("all")
    val sort = MutableStateFlow("distance")   // distance / expiry / qty
    val loc = MutableStateFlow<Pair<Double, Double>?>(null)

    val isLogged get() = session.value.uid != null

    private val filters = combine(cat, sort, radius) { c, o, r -> Triple(c, o, r) }

    val offers: Flow<List<Offer>> = combine(session, repo.offers(), filters, loc) { s, all, fl, l ->
        val (c, o, r) = fl
        val now = System.currentTimeMillis()
        val base = when (s.role) {
            "restaurant" -> all.filter { it.restaurantId == s.uid }
            "admin" -> all
            else -> all.filter { it.remaining > 0 && it.expiresAt > now }
        }
        val buyer = s.role == "user" || s.role == "association"
        val byCat = if (c == "all" || !buyer) base else base.filter { it.category == c }
        val near = if (buyer && r > 0 && l != null) byCat.filter { val d = distM(l, it.lat, it.lng); d == null || d <= r * 1000f } else byCat
        when (o) {
            "expiry" -> near.sortedBy { it.expiresAt }
            "qty" -> near.sortedByDescending { it.remaining }
            else -> near.sortedBy { distM(l, it.lat, it.lng) ?: Float.MAX_VALUE }
        }
    }

    val reservations: Flow<List<Reservation>> = session.flatMapLatest { repo.reservations(it.uid, it.role) }

    init { if (isLogged) viewModelScope.launch { loadProfile() } }

    private suspend fun loadProfile() {
        val uid = auth.currentUser?.uid ?: return
        val cachedRole = session.value.role
        try {
            val d = fs.collection("users").document(uid).get().await()
            if (d.exists()) {
                val role = d.getString("role") ?: cachedRole
                name = d.getString("name") ?: name
                phone = d.getString("phone") ?: phone
                d.getString("theme")?.let { themeMode = it }
                d.getLong("radius")?.let { radius.value = it.toInt() }
                d.getBoolean("notif")?.let { notifOn = it }
                prefs.edit().putString("role", role).putString("name", name).putString("phone", phone)
                    .putString("theme", themeMode).putInt("radius", radius.value).putBoolean("notif", notifOn).apply()
                session.value = Session(uid, role)
            } else {
                fs.collection("users").document(uid).set(mapOf("name" to name, "role" to cachedRole, "phone" to phone,
                    "email" to (auth.currentUser?.email ?: ""))).await()
                session.value = Session(uid, cachedRole)
            }
        } catch (e: Exception) {
            session.value = Session(uid, cachedRole)
            syncMsg = e.localizedMessage
        }
        syncMsg = repo.sync(uid, session.value.role)
        if (session.value.role == "admin") loadUsers()
    }

    fun login(email: String, pw: String, ok: () -> Unit) {
        if (email.isBlank() || pw.isBlank()) { error = "Remplis tous les champs"; return }
        loading = true; error = null
        auth.signInWithEmailAndPassword(email.trim(), pw).addOnCompleteListener { t ->
            if (t.isSuccessful) viewModelScope.launch { loadProfile(); loading = false; ok() }
            else { loading = false; error = t.exception?.localizedMessage }
        }
    }

    fun register(n: String, email: String, pw: String, role: String, ph: String, ok: () -> Unit) {
        if (n.isBlank() || email.isBlank() || pw.length < 6) { error = "Nom, email et mot de passe (6+) requis"; return }
        loading = true; error = null
        auth.createUserWithEmailAndPassword(email.trim(), pw).addOnCompleteListener { t ->
            if (t.isSuccessful) viewModelScope.launch {
                val uid = auth.currentUser!!.uid
                name = n; phone = ph
                prefs.edit().putString("role", role).putString("name", n).putString("phone", ph).apply()
                session.value = Session(uid, role)
                syncMsg = try {
                    fs.collection("users").document(uid).set(mapOf("name" to n, "role" to role, "phone" to ph, "email" to email.trim(),
                        "theme" to themeMode, "radius" to radius.value, "notif" to notifOn)).await()
                    null
                } catch (e: Exception) { "Firestore: ${e.localizedMessage}" }
                loading = false; ok()
            } else { loading = false; error = t.exception?.localizedMessage }
        }
    }

    fun logout() {
        auth.signOut(); session.value = Session()
        prefs.edit().remove("role").remove("name").remove("phone").apply()
        name = ""; phone = ""
    }

    fun saveProfile(n: String, ph: String) {
        name = n; phone = ph
        prefs.edit().putString("name", n).putString("phone", ph).apply()
        session.value.uid?.let { fs.collection("users").document(it).update(mapOf("name" to n, "phone" to ph)) }
    }

    private fun savePref(field: String, v: Any) {
        session.value.uid?.let { fs.collection("users").document(it).update(field, v) }
    }
    fun setTheme(t: String) { themeMode = t; prefs.edit().putString("theme", t).apply(); savePref("theme", t) }
    fun setRadius(r: Int) { radius.value = r; prefs.edit().putInt("radius", r).apply(); savePref("radius", r) }
    fun setNotif(b: Boolean) { notifOn = b; prefs.edit().putBoolean("notif", b).apply(); savePref("notif", b) }

    fun changeRole(r: String) {
        val uid = session.value.uid ?: return
        if (session.value.role == "admin") return
        session.value = Session(uid, r)
        prefs.edit().putString("role", r).apply()
        fs.collection("users").document(uid).update("role", r).addOnFailureListener { syncMsg = it.localizedMessage }
        syncNow()
    }

    fun loadUsers() = viewModelScope.launch {
        try {
            users = fs.collection("users").get().await().documents.map {
                Triple(it.getString("name") ?: "?", it.getString("role") ?: "user", it.getString("email") ?: "")
            }
        } catch (_: Exception) {}
    }

    suspend fun getOffer(id: String) = repo.getOffer(id)

    fun saveOffer(o: Offer) = viewModelScope.launch {
        val s = session.value; val uid = s.uid ?: return@launch
        syncMsg = repo.saveOffer(o.copy(restaurantId = uid, restaurantName = name, phone = phone), uid, s.role)
    }

    fun deleteOffer(o: Offer) = viewModelScope.launch { repo.deleteOffer(o.id) }

    fun reserve(o: Offer, qty: Int, result: (String?) -> Unit) = viewModelScope.launch {
        val s = session.value
        result(repo.reserve(o, qty, s.uid ?: return@launch, name, s.role))
    }

    fun cancel(r: Reservation) = viewModelScope.launch { session.value.let { repo.cancel(r, it.uid ?: "", it.role) } }
    fun pick(r: Reservation) = viewModelScope.launch { session.value.let { repo.pick(r, it.uid ?: "", it.role) } }
    fun syncNow() = viewModelScope.launch {
        val s = session.value
        s.uid?.let { syncMsg = repo.sync(it, s.role) }
        if (s.role == "admin") loadUsers()
    }
}
