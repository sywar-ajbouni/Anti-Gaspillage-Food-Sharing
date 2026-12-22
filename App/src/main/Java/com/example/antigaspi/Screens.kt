@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.antigaspi

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay

// ============================================================ Composants communs
@Composable
fun AppField(
    value: String, onChange: (String) -> Unit, label: String, icon: ImageVector,
    kt: KeyboardType = KeyboardType.Text, password: Boolean = false, single: Boolean = true
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = single,
        leadingIcon = { Icon(icon, null) },
        trailingIcon = if (password) {
            { IconButton({ show = !show }) { Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) } }
        } else null,
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else kt),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
fun Pill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(text, color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun InfoChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PhotoView(b64: String, modifier: Modifier = Modifier) {
    val bmp = remember(b64) { b64ToBitmap(b64)?.asImageBitmap() }
    if (bmp != null) Image(bmp, null, modifier, contentScale = ContentScale.Crop)
}

@Composable
fun CatBadge(cat: String) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Text(catEmoji(cat), fontSize = 24.sp)
    }
}

@Composable
fun EmptyState(emoji: String, title: String, sub: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(emoji, fontSize = 56.sp)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}

@Composable
fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FilledTonalIconButton({ if (value > min) onChange(value - 1) }) { Text("−", fontSize = 22.sp) }
        Text("$value", style = MaterialTheme.typography.headlineSmall)
        FilledTonalIconButton({ if (value < max) onChange(value + 1) }) { Text("+", fontSize = 22.sp) }
    }
}

@Composable
fun RoleSelector(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple("user", "🙋", "Citoyen"), Triple("association", "🤝", "Association"), Triple("restaurant", "🍽️", "Restaurant"))
            .forEach { (k, e, l) ->
                val sel = selected == k
                Surface(
                    onClick = { onSelect(k) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(e, fontSize = 26.sp)
                        Text(l, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
    }
}

@Composable
fun GradientHeader(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF1B5E20), Color(0xFF43A047)))), content = content)
}

// ============================================================ Login / Inscription
@Composable
fun AuthScreen(vm: AppVM, onDone: () -> Unit) {
    var reg by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("user") }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        GradientHeader {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 80.dp)) {
                Text("🥗", fontSize = 48.sp)
                Text("Anti-Gaspillage", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Partageons au lieu de jeter.", color = Color.White.copy(alpha = 0.85f))
            }
        }
        Card(
            Modifier.padding(horizontal = 16.dp).offset(y = (-56).dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(selectedTabIndex = if (reg) 1 else 0, containerColor = Color.Transparent) {
                    Tab(!reg, { reg = false; vm.error = null }, text = { Text("Connexion") })
                    Tab(reg, { reg = true; vm.error = null }, text = { Text("Inscription") })
                }
                if (reg) {
                    Text("Je suis :", style = MaterialTheme.typography.labelLarge)
                    RoleSelector(role) { role = it }
                    AppField(name, { name = it }, "Nom", Icons.Default.Person)
                    AppField(phone, { phone = it }, "Téléphone", Icons.Default.Phone, KeyboardType.Phone)
                }
                AppField(email, { email = it }, "Email", Icons.Default.Email, KeyboardType.Email)
                AppField(pw, { pw = it }, "Mot de passe", Icons.Default.Lock, password = true)
                vm.error?.let {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(it, Modifier.padding(10.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    { if (reg) vm.register(name, email, pw, role, phone, onDone) else vm.login(email, pw, onDone) },
                    Modifier.fillMaxWidth().height(52.dp), enabled = !vm.loading, shape = RoundedCornerShape(16.dp)
                ) {
                    if (vm.loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text(if (reg) "Créer mon compte" else "Se connecter", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================ Home (navigation basse selon le rôle)
@Composable
fun HomeScreen(vm: AppVM, nav: NavController) {
    val ctx = LocalContext.current
    val s by vm.session.collectAsState()
    val role = s.role
    val tabs: List<Pair<String, ImageVector>> = when (role) {
        "restaurant" -> listOf("Mes offres" to Icons.Default.Restaurant, "Réservations" to Icons.Default.ListAlt)
        "admin" -> listOf("Stats" to Icons.Default.Dashboard, "Offres" to Icons.Default.Restaurant, "Réservations" to Icons.Default.ListAlt)
        else -> listOf("Offres" to Icons.Default.Home, "Mes réservations" to Icons.Default.ListAlt)
    }
    var tab by remember { mutableIntStateOf(0) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.loc.value = lastLocation(ctx)
    }
    LaunchedEffect(Unit) {
        vm.syncNow()
        if (hasLoc(ctx)) vm.loc.value = lastLocation(ctx) else permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Brand, titleContentColor = Color.White, actionIconContentColor = Color.White),
                title = {
                    Column {
                        Text("Salut ${vm.name.ifBlank { "👋" }}", style = MaterialTheme.typography.titleMedium)
                        Text(roleLabel(role), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                },
                actions = {
                    IconButton({ vm.syncNow() }) { Icon(Icons.Default.Refresh, "Sync") }
                    IconButton({ nav.navigate("profile") }) { Icon(Icons.Default.Person, "Profil") }
                })
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(tab == i, { tab = i }, icon = { Icon(icon, label) }, label = { Text(label, maxLines = 1) })
                }
            }
        },
        floatingActionButton = {
            if (role == "restaurant" && tab == 0)
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate("offer/new") }, icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Nouvelle offre") }, containerColor = Brand, contentColor = Color.White)
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            vm.syncMsg?.let {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text("⚠️ Sync: $it", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
            when {
                role == "admin" && tab == 0 -> Dashboard(vm)
                (role == "admin" && tab == 1) || (role != "admin" && tab == 0) -> OffersList(vm, nav, role) { tab = 1 }
                else -> ReservationsList(vm, role)
            }
        }
    }
}

// ============================================================ Liste des offres
@Composable
fun OffersList(vm: AppVM, nav: NavController, role: String, onReserved: () -> Unit) {
    val ctx = LocalContext.current
    val offers by vm.offers.collectAsState(emptyList())
    val cat by vm.cat.collectAsState()
    val sort by vm.sort.collectAsState()
    val loc by vm.loc.collectAsState()
    var dlg by remember { mutableStateOf<Offer?>(null) }
    var qty by remember { mutableIntStateOf(1) }
    val canReserve = role == "user" || role == "association"
    val now = System.currentTimeMillis()

    dlg?.let { o ->
        val max = if (role == "user") minOf(3, o.remaining) else o.remaining
        AlertDialog(
            onDismissRequest = { dlg = null }, containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp),
            title = { Text(if (role == "association") "Demander un don" else "Réserver") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(o.title, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Stepper(qty, 1, max.coerceAtLeast(1)) { qty = it }
                    Text("portions (max $max)", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Tu auras 30 min pour récupérer ta commande.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button({
                    vm.reserve(o, qty) { err ->
                        if (err == null) { if (vm.notifOn) notifyMsg(ctx, "Réservation confirmée ✅", "Récupère « ${o.title} » avant 30 min"); onReserved() }
                        else toast(ctx, err)
                    }
                    dlg = null
                }, shape = RoundedCornerShape(12.dp)) { Text("Confirmer") }
            },
            dismissButton = { TextButton({ dlg = null }) { Text("Annuler") } })
    }

    Column {
        if (canReserve) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(cat == "all", { vm.cat.value = "all" }, { Text("Tout") })
                CATS.forEach { c -> FilterChip(cat == c, { vm.cat.value = c }, { Text("${catEmoji(c)} $c") }) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Trier :", style = MaterialTheme.typography.labelMedium)
                listOf("distance" to "📍 Proche", "expiry" to "⏰ Bientôt expiré", "qty" to "🍽️ Quantité").forEach { (k, l) ->
                    AssistChip({ vm.sort.value = k }, { Text(l) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = if (sort == k) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface))
                }
            }
        }
        if (offers.isEmpty()) {
            EmptyState("🥗", if (role == "restaurant") "Aucune offre publiée" else "Pas d'offre pour le moment",
                if (role == "restaurant") "Publie tes surplus pour éviter le gaspillage." else "Reviens bientôt, de nouvelles offres arrivent.") {
                if (role == "restaurant") Button({ nav.navigate("offer/new") }, shape = RoundedCornerShape(14.dp)) { Text("Publier une offre") }
            }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(offers, key = { it.id }) { o ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(2.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (o.photo.isNotBlank()) PhotoView(o.photo, Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp)))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CatBadge(o.category)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(o.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                                Text("🏪 ${o.restaurantName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            when {
                                o.expiresAt < now -> Pill("Expirée", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                                o.remaining == 0 -> Pill("Épuisé", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                !o.synced -> Pill("⏳ sync", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        if (o.description.isNotBlank()) Text(o.description, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            InfoChip(Icons.Default.LocationOn, distText(distM(loc, o.lat, o.lng)))
                            InfoChip(Icons.Default.Schedule, "Jusqu'à ${fmt.format(o.expiresAt)}")
                        }
                        if (o.address.isNotBlank()) Text(o.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            LinearProgressIndicator(
                                progress = { if (o.quantity == 0) 0f else o.remaining / o.quantity.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("${o.remaining} / ${o.quantity} portions restantes", style = MaterialTheme.typography.labelMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton({ dial(ctx, o.phone) }) { Icon(Icons.Default.Call, "Appeler") }
                            FilledTonalIconButton({ openMap(ctx, o.lat, o.lng, o.title) }) { Icon(Icons.Default.LocationOn, "Carte") }
                            Spacer(Modifier.weight(1f))
                            if (canReserve) Button({ qty = 1; dlg = o }, enabled = o.remaining > 0 && o.expiresAt > now, shape = RoundedCornerShape(14.dp)) {
                                Text(if (role == "association") "Demander" else "Réserver")
                            }
                            if (role == "restaurant") FilledTonalIconButton({ nav.navigate("offer/${o.id}") }) { Icon(Icons.Default.Edit, "Modifier") }
                            if (role == "restaurant" || role == "admin") IconButton({ vm.deleteOffer(o) }) {
                                Icon(Icons.Default.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================ Réservations + Timer
@Composable
fun Countdown(expiresAt: Long, title: String, notif: Boolean) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAt) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val left = (expiresAt - now).coerceAtLeast(0)
    val soon = left in 1..300_000
    LaunchedEffect(soon) { if (soon && notif) notifyMsg(ctx, "Plus que 5 min ⏰", "Récupère « $title » avant la fin du délai") }
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp).fillMaxWidth()) {
            Text("⏱ %02d:%02d restantes pour récupérer".format(left / 60000, (left / 1000) % 60),
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { left / RESERVE_MS.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.secondary, trackColor = MaterialTheme.colorScheme.surface)
        }
    }
}

@Composable
fun ReservationsList(vm: AppVM, role: String) {
    val ctx = LocalContext.current
    val list by vm.reservations.collectAsState(emptyList())
    if (list.isEmpty()) { EmptyState("🧾", "Aucune réservation", "Tes réservations apparaîtront ici."); return }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(list, key = { it.id }) { r ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${r.offerTitle} × ${r.qty}", style = MaterialTheme.typography.titleMedium)
                            Text("🏪 ${r.restaurantName}  →  👤 ${r.userName}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when (r.status) {
                            "reserved" -> Pill("En attente", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            "picked" -> Pill("Récupéré ✓", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            "expired" -> Pill("Expirée", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                            else -> Pill("Annulée", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Réservé le ${fmt.format(r.reservedAt)}" + if (!r.synced) "  ⏳" else "", style = MaterialTheme.typography.bodySmall)
                    if (r.status == "reserved") Countdown(r.expiresAt, r.offerTitle, vm.notifOn)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (role == "user" || role == "association") {
                            FilledTonalIconButton({ dial(ctx, r.phone) }) { Icon(Icons.Default.Call, "Appeler") }
                            FilledTonalIconButton({ openMap(ctx, r.lat, r.lng, r.offerTitle) }) { Icon(Icons.Default.LocationOn, "Carte") }
                            Spacer(Modifier.weight(1f))
                            if (r.status == "reserved") OutlinedButton({ vm.cancel(r) }, shape = RoundedCornerShape(14.dp)) { Text("Annuler") }
                        }
                        if (role == "restaurant" && r.status == "reserved") {
                            Spacer(Modifier.weight(1f))
                            Button({ vm.pick(r) }, shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Marquer récupéré")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================ Admin dashboard
@Composable
fun StatTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(emoji, fontSize = 26.sp)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Dashboard(vm: AppVM) {
    val offers by vm.offers.collectAsState(emptyList())
    val res by vm.reservations.collectAsState(emptyList())
    val total = offers.sumOf { it.quantity }
    val saved = res.filter { it.status == "picked" }.sumOf { it.qty }
    val booked = res.filter { it.status == "reserved" }.sumOf { it.qty }
    LaunchedEffect(Unit) { vm.loadUsers() }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("👥", "${vm.users.size}", "Utilisateurs", Modifier.weight(1f))
                StatTile("🍲", "${offers.size}", "Offres", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("🧾", "${res.size}", "Réservations", Modifier.weight(1f))
                StatTile("⏱", "$booked", "Portions en attente", Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text("🌍 Portions sauvées", style = MaterialTheme.typography.titleMedium)
                    Text("$saved sur $total proposées", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { if (total == 0) 0f else saved / total.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
        item { Text("Utilisateurs", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp)) }
        items(vm.users) { (n, r, e) ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text(n.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(n, fontWeight = FontWeight.SemiBold)
                        Text(e, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Pill(roleLabel(r), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

// ============================================================ Ajout / Modification d'une offre
@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
fun OfferEditScreen(vm: AppVM, nav: NavController, id: String) {
    val ctx = LocalContext.current
    var old by remember { mutableStateOf<Offer?>(null) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(CATS[0]) }
    var qty by remember { mutableIntStateOf(5) }
    var hours by remember { mutableIntStateOf(3) }
    var addr by remember { mutableStateOf("") }
    var lat by remember { mutableDoubleStateOf(0.0) }
    var lng by remember { mutableDoubleStateOf(0.0) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) lastLocation(ctx)?.let { lat = it.first; lng = it.second } ?: toast(ctx, "Position indisponible")
    }
    var photo by remember { mutableStateOf("") }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) photo = bitmapToB64(bmp)
    }
    val galLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) uriToB64(ctx, uri)?.let { photo = it } ?: toast(ctx, "Image illisible")
    }
    LaunchedEffect(id) {
        if (id != "new") vm.getOffer(id)?.let {
            old = it; title = it.title; desc = it.description; cat = it.category; qty = it.quantity
            addr = it.address; lat = it.lat; lng = it.lng; photo = it.photo
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand,
                    titleContentColor = Color.White, navigationIconContentColor = Color.White),
                title = { Text(if (id == "new") "Nouvelle offre" else "Modifier l'offre") },
                navigationIcon = { IconButton({ nav.popBackStack() }) { Icon(Icons.Default.ArrowBack, "Retour") } })
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Button({
                    if (title.isBlank()) { toast(ctx, "Le titre est obligatoire"); return@Button }
                    val base = old ?: Offer()
                    val rem = if (old == null) qty else (base.remaining + qty - base.quantity).coerceIn(0, qty)
                    vm.saveOffer(base.copy(title = title.trim(), description = desc.trim(), category = cat, quantity = qty, remaining = rem,
                        address = addr.trim(), lat = lat, lng = lng, photo = photo, expiresAt = System.currentTimeMillis() + hours * 3600_000L))
                    nav.popBackStack()
                }, Modifier.fillMaxWidth().padding(16.dp).height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Text("Publier l'offre", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionCard("🍽️ Le plat") {
                AppField(title, { title = it }, "Titre (ex: 10 sandwichs)", Icons.Default.Restaurant)
                AppField(desc, { desc = it }, "Description", Icons.Default.Edit, single = false)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CATS.forEach { c -> FilterChip(cat == c, { cat = c }, { Text("${catEmoji(c)} $c") }) }
                }
            }
            SectionCard("📸 Photo du plat") {
                if (photo.isNotBlank()) PhotoView(photo, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ camLauncher.launch(null) }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("📷 Caméra") }
                    OutlinedButton({ galLauncher.launch("image/*") }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("🖼️ Galerie") }
                }
                if (photo.isNotBlank()) TextButton({ photo = "" }) { Text("Supprimer la photo", color = MaterialTheme.colorScheme.error) }
            }
            SectionCard("📦 Quantité et durée") {
                Text("Nombre de portions")
                Stepper(qty, 1, 500) { qty = it }
                Text("Disponible pendant")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 6, 12, 24).forEach { h -> FilterChip(hours == h, { hours = h }, { Text("${h}h") }) }
                }
            }
            SectionCard("📍 Lieu de retrait") {
                AppField(addr, { addr = it }, "Adresse", Icons.Default.LocationOn)
                OutlinedButton({
                    if (hasLoc(ctx)) lastLocation(ctx)?.let { lat = it.first; lng = it.second } ?: toast(ctx, "Position indisponible")
                    else launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(8.dp)); Text("Utiliser ma position GPS")
                }
                Text(if (lat != 0.0) "✅ Position : %.4f, %.4f".format(lat, lng) else "Position non définie",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ============================================================ Profil
@Composable
fun ProfileScreen(vm: AppVM, nav: NavController, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val s by vm.session.collectAsState()
    var name by remember { mutableStateOf(vm.name) }
    var phone by remember { mutableStateOf(vm.phone) }
    val radius by vm.radius.collectAsState()
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            GradientHeader {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth()) {
                        IconButton({ nav.popBackStack() }) { Icon(Icons.Default.ArrowBack, "Retour", tint = Color.White) }
                    }
                    Box(Modifier.size(84.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Text(vm.name.take(1).ifBlank { "?" }.uppercase(), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(vm.name.ifBlank { "Mon profil" }, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Pill(roleLabel(s.role), Color.White.copy(alpha = 0.25f), Color.White)
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (s.role != "admin") SectionCard("Mon rôle") {
                    RoleSelector(s.role) { vm.changeRole(it); toast(ctx, "Rôle mis à jour") }
                }
                SectionCard("Mes informations") {
                    AppField(name, { name = it }, "Nom", Icons.Default.Person)
                    AppField(phone, { phone = it }, "Téléphone", Icons.Default.Phone, KeyboardType.Phone)
                    Button({ vm.saveProfile(name, phone); toast(ctx, "Profil enregistré") }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) { Text("Enregistrer") }
                }
                SectionCard("⚙️ Préférences") {
                    Text("Thème")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "Auto", "light" to "☀️ Clair", "dark" to "🌙 Sombre").forEach { (k, l) ->
                            FilterChip(vm.themeMode == k, { vm.setTheme(k) }, { Text(l) })
                        }
                    }
                    if (s.role == "user" || s.role == "association") {
                        Text("Rayon de recherche des offres")
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Illimité", 1 to "1 km", 5 to "5 km", 10 to "10 km", 25 to "25 km").forEach { (k, l) ->
                                FilterChip(radius == k, { vm.setRadius(k) }, { Text(l) })
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications", Modifier.weight(1f))
                        Switch(vm.notifOn, { vm.setNotif(it) })
                    }
                }
                OutlinedButton({ vm.syncNow(); toast(ctx, "Synchronisation lancée") }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Synchroniser maintenant")
                }
                OutlinedButton({ vm.logout(); onLogout() }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Icon(Icons.Default.ExitToApp, null); Spacer(Modifier.width(8.dp)); Text("Déconnexion")
                }
            }
        }
    }
}
