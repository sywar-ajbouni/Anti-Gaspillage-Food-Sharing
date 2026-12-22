package com.example.antigaspi

import android.content.Context
import androidx.room.*
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val RESERVE_MS = 30 * 60 * 1000L   // 30 min pour récupérer

@Entity(tableName = "offers")
data class Offer(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val restaurantId: String = "", val restaurantName: String = "", val phone: String = "",
    val title: String = "", val description: String = "", val category: String = "Plat",
    val quantity: Int = 1, val remaining: Int = 1,
    val address: String = "", val lat: Double = 0.0, val lng: Double = 0.0, val photo: String = "",
    val expiresAt: Long = 0, val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(), val synced: Boolean = false
)

@Entity(tableName = "reservations")
data class Reservation(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val offerId: String = "", val offerTitle: String = "",
    val restaurantId: String = "", val restaurantName: String = "", val phone: String = "",
    val address: String = "", val lat: Double = 0.0, val lng: Double = 0.0,
    val userId: String = "", val userName: String = "", val userRole: String = "user",
    val qty: Int = 1,
    val status: String = "reserved",   // reserved / picked / cancelled / expired
    val reservedAt: Long = System.currentTimeMillis(), val expiresAt: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(), val synced: Boolean = false
)

@Dao
interface OfferDao {
    @Query("SELECT * FROM offers") fun all(): Flow<List<Offer>>
    @Query("SELECT * FROM offers WHERE synced = 0") suspend fun unsynced(): List<Offer>
    @Query("SELECT id FROM offers WHERE synced = 1") suspend fun syncedIds(): List<String>
    @Query("SELECT * FROM offers WHERE id = :id") suspend fun get(id: String): Offer?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(o: Offer)
    @Query("DELETE FROM offers WHERE id = :id") suspend fun delete(id: String)
}

@Dao
interface ResDao {
    @Query("SELECT * FROM reservations ORDER BY reservedAt DESC") fun all(): Flow<List<Reservation>>
    @Query("SELECT * FROM reservations WHERE userId = :uid ORDER BY reservedAt DESC") fun byUser(uid: String): Flow<List<Reservation>>
    @Query("SELECT * FROM reservations WHERE restaurantId = :rid ORDER BY reservedAt DESC") fun byRestaurant(rid: String): Flow<List<Reservation>>
    @Query("SELECT * FROM reservations WHERE synced = 0") suspend fun unsynced(): List<Reservation>
    @Query("SELECT * FROM reservations WHERE status = 'reserved' AND expiresAt < :now") suspend fun expired(now: Long): List<Reservation>
    @Query("SELECT * FROM reservations WHERE id = :id") suspend fun get(id: String): Reservation?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(r: Reservation)
}

@Database(entities = [Offer::class, Reservation::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun offers(): OfferDao
    abstract fun reservations(): ResDao
    companion object {
        @Volatile private var i: AppDb? = null
        fun get(c: Context) = i ?: synchronized(this) {
            i ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "antigaspi.db").fallbackToDestructiveMigration().build().also { i = it }
        }
    }
}

private fun Offer.toMap() = mapOf("restaurantId" to restaurantId, "restaurantName" to restaurantName, "phone" to phone,
    "title" to title, "description" to description, "category" to category, "quantity" to quantity, "remaining" to remaining,
    "address" to address, "lat" to lat, "lng" to lng, "photo" to photo, "expiresAt" to expiresAt, "createdAt" to createdAt, "updatedAt" to updatedAt)

private fun DocumentSnapshot.toOffer() = Offer(
    id = id, restaurantId = getString("restaurantId") ?: "", restaurantName = getString("restaurantName") ?: "",
    phone = getString("phone") ?: "", title = getString("title") ?: "", description = getString("description") ?: "",
    category = getString("category") ?: "Plat", quantity = (getLong("quantity") ?: 1).toInt(),
    remaining = (getLong("remaining") ?: 0).toInt(), address = getString("address") ?: "",
    lat = getDouble("lat") ?: 0.0, lng = getDouble("lng") ?: 0.0, photo = getString("photo") ?: "", expiresAt = getLong("expiresAt") ?: 0,
    createdAt = getLong("createdAt") ?: 0, updatedAt = getLong("updatedAt") ?: 0, synced = true
)

private fun Reservation.toMap() = mapOf("offerId" to offerId, "offerTitle" to offerTitle, "restaurantId" to restaurantId,
    "restaurantName" to restaurantName, "phone" to phone, "address" to address, "lat" to lat, "lng" to lng,
    "userId" to userId, "userName" to userName, "userRole" to userRole, "qty" to qty, "status" to status,
    "reservedAt" to reservedAt, "expiresAt" to expiresAt, "updatedAt" to updatedAt)

private fun DocumentSnapshot.toRes() = Reservation(
    id = id, offerId = getString("offerId") ?: "", offerTitle = getString("offerTitle") ?: "",
    restaurantId = getString("restaurantId") ?: "", restaurantName = getString("restaurantName") ?: "",
    phone = getString("phone") ?: "", address = getString("address") ?: "",
    lat = getDouble("lat") ?: 0.0, lng = getDouble("lng") ?: 0.0,
    userId = getString("userId") ?: "", userName = getString("userName") ?: "", userRole = getString("userRole") ?: "user",
    qty = (getLong("qty") ?: 1).toInt(), status = getString("status") ?: "reserved",
    reservedAt = getLong("reservedAt") ?: 0, expiresAt = getLong("expiresAt") ?: 0,
    updatedAt = getLong("updatedAt") ?: 0, synced = true
)

class Repo(private val od: OfferDao, private val rd: ResDao, private val fs: FirebaseFirestore) {
    fun offers() = od.all()
    fun reservations(uid: String?, role: String): Flow<List<Reservation>> =
        if (uid == null) flowOf(emptyList()) else when (role) {
            "admin" -> rd.all(); "restaurant" -> rd.byRestaurant(uid); else -> rd.byUser(uid)
        }

    suspend fun getOffer(id: String) = od.get(id)

    suspend fun saveOffer(o: Offer, uid: String, role: String): String? {
        od.upsert(o.copy(synced = false, updatedAt = System.currentTimeMillis()))
        return sync(uid, role)
    }

    suspend fun deleteOffer(id: String) {
        od.delete(id)
        try { fs.collection("offers").document(id).delete().await() } catch (_: Exception) {}
    }

    /** Réservation (particulier) ou demande de don (association). Retourne un message d'erreur ou null. */
    suspend fun reserve(o: Offer, qty: Int, uid: String, uname: String, urole: String): String? {
        val cur = od.get(o.id) ?: return "Offre introuvable"
        val now = System.currentTimeMillis()
        if (qty <= 0) return "Quantité invalide"
        if (urole == "user" && qty > 3) return "Maximum 3 portions pour un particulier"
        if (cur.expiresAt < now) return "Offre expirée"
        if (qty > cur.remaining) return "Plus assez de portions"
        od.upsert(cur.copy(remaining = cur.remaining - qty, updatedAt = now, synced = false))
        rd.upsert(Reservation(offerId = cur.id, offerTitle = cur.title, restaurantId = cur.restaurantId,
            restaurantName = cur.restaurantName, phone = cur.phone, address = cur.address, lat = cur.lat, lng = cur.lng,
            userId = uid, userName = uname, userRole = urole, qty = qty, reservedAt = now, expiresAt = now + RESERVE_MS))
        sync(uid, urole)
        return null
    }

    private suspend fun release(r: Reservation, status: String) {
        val now = System.currentTimeMillis()
        rd.upsert(r.copy(status = status, updatedAt = now, synced = false))
        od.get(r.offerId)?.let {
            od.upsert(it.copy(remaining = (it.remaining + r.qty).coerceAtMost(it.quantity), updatedAt = now, synced = false))
        }
    }

    suspend fun cancel(r: Reservation, uid: String, role: String) { release(r, "cancelled"); sync(uid, role) }

    suspend fun pick(r: Reservation, uid: String, role: String) {
        rd.upsert(r.copy(status = "picked", updatedAt = System.currentTimeMillis(), synced = false))
        sync(uid, role)
    }

    suspend fun expireOld() { rd.expired(System.currentTimeMillis()).forEach { release(it, "expired") } }

    suspend fun sync(uid: String, role: String): String? {
        try {
            expireOld()
            od.unsynced().forEach { fs.collection("offers").document(it.id).set(it.toMap()).await(); od.upsert(it.copy(synced = true)) }
            rd.unsynced().forEach { fs.collection("reservations").document(it.id).set(it.toMap()).await(); rd.upsert(it.copy(synced = true)) }

            // offres (visibles par tous)
            val docs = fs.collection("offers").get().await().documents
            val remoteIds = docs.map { it.id }.toSet()
            docs.forEach { d ->
                val r = d.toOffer(); val l = od.get(d.id)
                if (l == null || (l.synced && r.updatedAt > l.updatedAt)) od.upsert(r)
            }
            od.syncedIds().filter { it !in remoteIds }.forEach { od.delete(it) }

            // réservations selon le rôle
            val col = fs.collection("reservations")
            val q = when (role) { "admin" -> col; "restaurant" -> col.whereEqualTo("restaurantId", uid); else -> col.whereEqualTo("userId", uid) }
            q.get().await().documents.forEach { d ->
                val r = d.toRes(); val l = rd.get(d.id)
                if (l == null || (l.synced && r.updatedAt > l.updatedAt)) rd.upsert(r)
            }
        return null
        } catch (e: Exception) { return e.localizedMessage ?: "Erreur de synchronisation" }
    }
}
