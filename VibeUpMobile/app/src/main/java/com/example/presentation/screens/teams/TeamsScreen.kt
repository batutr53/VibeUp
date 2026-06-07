package com.example.presentation.screens.teams

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.Team
import com.example.presentation.components.*
import com.example.presentation.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamsScreen(
    viewModel: AppViewModel,
    openCreateOnLaunch: Boolean = false,
    onTeamClick: (String) -> Unit
) {
    val context = LocalContext.current
    val teams by viewModel.teams.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showCreateTeamDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Dialog state
    var nameInput by remember { mutableStateOf("") }
    var sportTypeInput by remember { mutableStateOf("Futbol") }
    var cityInput by remember { mutableStateOf("İstanbul") }
    var districtInput by remember { mutableStateOf("Beşiktaş") }
    var levelInput by remember { mutableStateOf("Orta") }
    var descInput by remember { mutableStateOf("") }

    LaunchedEffect(openCreateOnLaunch) {
        if (openCreateOnLaunch) {
            showCreateTeamDialog = true
        }
    }

    // Roster checks
    val myJoinedTeams = remember(teams, currentUser) {
        currentUser?.let { user ->
            teams.filter { it.captainName == user.fullName || it.memberIds.contains(user.id) }
        } ?: emptyList()
    }

    val nearbyTeams = remember(teams, myJoinedTeams) {
        teams.filter { it !in myJoinedTeams }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kulüpler & Takımlar", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = { showCreateTeamDialog = true },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = "Takım Oluştur", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.refreshAll()
                    delay(800)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Section 1: Create team promotion card
                item {
                    FormTeamPromotionCard {
                        showCreateTeamDialog = true
                    }
                }

                item {
                    SmartMatchmakingCard(
                        myTeams = myJoinedTeams,
                        candidateTeams = nearbyTeams,
                        onTeamClick = onTeamClick
                    )
                }

                // Section 2: User's Teams ("Takımlarım")
                if (myJoinedTeams.isNotEmpty()) {
                    item {
                        Text(
                            "Benim Takımlarım",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    items(myJoinedTeams, key = { it.id }) { team ->
                        TeamListCard(team = team, onClick = { onTeamClick(team.id) })
                    }
                }

                // Section 3: Nearby Teams ("Yakındaki Takımlar")
                item {
                    Text(
                        "Keşfedilebilecek Takımlar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                    )
                }

                if (nearbyTeams.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Text(
                                "Mevcut olan başka takım bulunamadı.",
                                modifier = Modifier.padding(16.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(nearbyTeams, key = { it.id }) { team ->
                        TeamListCard(team = team, onClick = { onTeamClick(team.id) })
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }

        // CREATE TEAM DIALOG
        if (showCreateTeamDialog) {
            AlertDialog(
                onDismissRequest = { showCreateTeamDialog = false },
                title = { Text("Yeni Takım Kur", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Takım Adı") },
                            placeholder = { Text("Örn: Moda Kaplanları") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = sportTypeInput,
                            onValueChange = { sportTypeInput = it },
                            label = { Text("Spor Branşı") },
                            placeholder = { Text("Futbol, Voleybol vb.") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it },
                                label = { Text("İl") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = districtInput,
                                onValueChange = { districtInput = it },
                                label = { Text("İlçe") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = levelInput,
                            onValueChange = { levelInput = it },
                            label = { Text("Genel Kondisyon Seviyesi") },
                            placeholder = { Text("Orta, Rekabetçi vb.") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = descInput,
                            onValueChange = { descInput = it },
                            label = { Text("Takım Açıklaması") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (nameInput.isBlank()) {
                                Toast.makeText(context, "Lütfen bir takım adı girin.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val user = currentUser ?: return@Button
                            val newTeam = Team(
                                id = "",
                                name = nameInput,
                                sportType = sportTypeInput,
                                city = cityInput,
                                district = districtInput,
                                captainName = user.fullName,
                                playerCount = 1,
                                maxPlayerCount = 15,
                                level = levelInput,
                                openPositions = listOf("Tüm Pozisyonlar Açık"),
                                description = descInput,
                                logoUrl = "https://images.unsplash.com/photo-1544698310-74ea9d1c8258?auto=format&fit=crop&q=80&w=200",
                                isRecruiting = true,
                                memberIds = listOf(user.id)
                            )
                            viewModel.createNewTeam(newTeam) { result ->
                                result.fold(
                                    onSuccess = {
                                        showCreateTeamDialog = false
                                        viewModel.refreshAll()
                                        Toast.makeText(context, "Birlikten Kuvvet Doğar! Takımınız Kuruldu.", Toast.LENGTH_LONG).show()
                                    },
                                    onFailure = { error ->
                                        val errorMsg = error.message ?: "Takım oluşturulamadı."
                                        Toast.makeText(context, "Hata: $errorMsg", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Kur")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateTeamDialog = false }) {
                        Text("İptal")
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun SmartMatchmakingCard(
    myTeams: List<Team>,
    candidateTeams: List<Team>,
    onTeamClick: (String) -> Unit
) {
    val primaryTeam = myTeams.firstOrNull()
    val matches = remember(primaryTeam, candidateTeams) {
        candidateTeams
            .map { team -> team to calculateMatchScore(primaryTeam, team) }
            .sortedByDescending { it.second }
            .take(3)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Akilli Rakip Eslesmesi", fontWeight = FontWeight.ExtraBold)
                    Text(
                        primaryTeam?.let { "${it.name} icin en yakin rakipler" } ?: "Once takim kur veya oyuncu arayan ekiplere katil",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (matches.isEmpty()) {
                Text("Uygun aday henuz yok. Takim olusturunca sehir, spor ve seviyeye gore eslesme onerileri burada gorunur.", style = MaterialTheme.typography.bodySmall)
            } else {
                matches.forEach { (team, score) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth().clickable { onTeamClick(team.id) }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(team.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${team.sportType} - ${team.district} - ${team.level}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("%$score", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

private fun calculateMatchScore(myTeam: Team?, candidate: Team): Int {
    if (myTeam == null) {
        var joinScore = 35
        if (candidate.isRecruiting) joinScore += 30
        if (candidate.playerCount < candidate.maxPlayerCount) joinScore += 20
        if (candidate.openPositions.isNotEmpty()) joinScore += 15
        return joinScore.coerceIn(0, 100)
    }

    var score = 30
    if (myTeam.sportType.equals(candidate.sportType, ignoreCase = true)) score += 25
    if (myTeam.city.equals(candidate.city, ignoreCase = true)) score += 15
    if (myTeam.district.equals(candidate.district, ignoreCase = true)) score += 15
    if (myTeam.level.equals(candidate.level, ignoreCase = true)) score += 10
    if (candidate.isRecruiting || candidate.playerCount < candidate.maxPlayerCount) score += 10
    return score.coerceIn(0, 100)
}

@Composable
fun FormTeamPromotionCard(
    onActionClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onActionClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    "Kendi Kulübünü Kur!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "Futbol, voleybol ya da basketbol takımı kurup, eksik mevkiler için oyuncu arayabilir, diğer takımlara meydan okuyabilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ücretsiz Kulüp Kur", fontWeight = FontWeight.Bold)
            }
        }
    }
}
