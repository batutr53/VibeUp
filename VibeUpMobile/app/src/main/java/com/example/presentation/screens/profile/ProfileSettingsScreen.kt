package com.example.presentation.screens.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.presentation.components.AppScaffold
import com.example.presentation.components.AppSectionTitle
import com.example.presentation.components.AppTopBar
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveHorizontalPadding

@Composable
fun ProfileSettingsScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit,
    onOpenProfileEdit: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenBadges: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTrustCenter: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    onOpenFollowRequests: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenVenueOwnerDashboard: () -> Unit,
    onOpenAdminVenueReview: () -> Unit,
    onLogoutSuccess: () -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val notificationSummary by viewModel.notificationSummary.collectAsState()
    val horizontalPadding = responsiveHorizontalPadding()
    val currentUser = user
    val currentRole = currentUser?.role
    val showOwnerTools = BuildConfig.DEBUG || currentRole == "VenueOwner" || currentRole == "Admin"

    AppScaffold(
        topBar = {
            AppTopBar(
                title = "Ayarlar",
                onBackClick = onBackClick
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SettingsIntroCard(
                title = currentUser?.fullName ?: "Profil",
                subtitle = "Hesap, görünürlük ve uygulama kontrolleri"
            )

            SettingsSection(title = "Hesap") {
                SettingsActionRow(Icons.Default.Edit, "Profili düzenle", "Ad, bio, fotoğraf") {
                    onOpenProfileEdit()
                }
                SettingsDivider()
                SettingsActionRow(Icons.Default.Star, "Premium & planlar", "Abonelik ve ayrıcalıklar") {
                    onOpenPremium()
                }
                SettingsDivider()
                SettingsActionRow(Icons.Default.EmojiEvents, "Seviye & rozetler", "Puan, seviye ve kazanımlar") {
                    onOpenBadges()
                }
            }

            SettingsSection(title = "Bildirimler") {
                SettingsToggleRow(
                    icon = Icons.Default.Notifications,
                    title = "Bildirim al",
                    subtitle = "Etkinlik, sohbet ve sosyal güncellemeler",
                    checked = notificationsEnabled,
                    onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Default.Notifications,
                    title = if (notificationSummary.unreadCount > 0) {
                        "Bildirim merkezi (${notificationSummary.unreadCount})"
                    } else {
                        "Bildirim merkezi"
                    },
                    subtitle = "Okunmamışlar ve geçmiş bildirimler",
                    onClick = onOpenNotifications
                )
            }

            SettingsSection(title = "Sosyal ve güvenlik") {
                SettingsActionRow(Icons.Default.PrivacyTip, "Gizlilik ayarları", "Profil, mesaj ve içerik görünürlüğü") {
                    onOpenPrivacySettings()
                }
                SettingsDivider()
                SettingsActionRow(Icons.Default.PersonAdd, "Takip istekleri", "Bekleyen bağlantı talepleri") {
                    onOpenFollowRequests()
                }
                SettingsDivider()
                SettingsActionRow(Icons.Default.Block, "Engellenen kullanıcılar", "Engel listesini yönet") {
                    onOpenBlockedUsers()
                }
                SettingsDivider()
                SettingsActionRow(Icons.Default.Shield, "Güven merkezi", "İtirazlar ve güven durumu") {
                    onOpenTrustCenter()
                }
            }

            SettingsSection(title = "Kayıtlı öğeler") {
                SettingsActionRow(Icons.Default.Star, "Favorilerim", "Kulüp ve mekan favorileri") {
                    onOpenFavorites()
                }
            }

            if (showOwnerTools) {
                SettingsSection(title = "Yönetim") {
                    SettingsActionRow(Icons.Default.Storefront, "Mekan ve saha araçları", "Yeni mekan ekle, kanıt yükle ve operasyonu izle") {
                        onOpenVenueOwnerDashboard()
                    }
                    if (currentRole == "Admin") {
                        SettingsDivider()
                        SettingsActionRow(Icons.Default.Settings, "Saha onayları", "Kanıt ve doğrulama incelemeleri") {
                            onOpenAdminVenueReview()
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.logoutUser {
                        onLogoutSuccess()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çıkış yap", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SettingsIntroCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppSectionTitle(text = title)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsRowLabel(icon = icon, title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsRowLabel(icon = icon, title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsRowLabel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 50.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    )
}
