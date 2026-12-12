package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.UserSession
import com.example.ui.components.GlassCard
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    session: UserSession,
    likedCount: Int,
    downloadedCount: Int,
    playlistsCount: Int,
    bottomContentPadding: Dp,
    onOpenLikedSongs: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onLogout: () -> Unit
) {
    val initial = session.displayName.firstOrNull()?.uppercase() ?: "T"
    var showCopyrightDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "profile_title") {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPure
                )
            }

            item(key = "account_card") {
                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        if (session.isAdmin) listOf(CinemaGold, NeonViolet)
                                        else listOf(ElectricCyan, NeonViolet, PulseMagenta)
                                    )
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPure
                            )
                        }

                        Text(
                            text = session.displayName.ifBlank { "Tuno Listener" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )

                        Text(
                            text = session.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (session.isAdmin) CinemaGold.copy(alpha = 0.16f)
                                    else ElectricCyan.copy(alpha = 0.14f)
                                )
                                .border(
                                    1.dp,
                                    if (session.isAdmin) CinemaGold.copy(alpha = 0.55f)
                                    else ElectricCyan.copy(alpha = 0.45f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (session.isAdmin) {
                                        Icons.Rounded.AdminPanelSettings
                                    } else {
                                        Icons.Rounded.VerifiedUser
                                    },
                                    contentDescription = null,
                                    tint = if (session.isAdmin) CinemaGold else ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (session.isAdmin) "ADMIN STUDIO ACCESS" else "TUNO MEMBER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (session.isAdmin) CinemaGold else ElectricCyan
                                )
                            }
                        }
                    }
                }
            }

            // Interactive User Library Stats: Liked Songs, Downloads, Playlists
            item(key = "user_library_stats") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileLibraryActionRow(
                        icon = Icons.Rounded.Favorite,
                        title = "Liked Songs",
                        subtitle = "$likedCount song${if (likedCount == 1) "" else "s"} liked",
                        count = likedCount.toString(),
                        accent = PulseMagenta,
                        onClick = onOpenLikedSongs,
                        testTag = "profile_liked_stat_card"
                    )

                    ProfileLibraryActionRow(
                        icon = Icons.Rounded.DownloadDone,
                        title = "Downloads",
                        subtitle = "$downloadedCount song${if (downloadedCount == 1) "" else "s"} downloaded",
                        count = downloadedCount.toString(),
                        accent = ElectricCyan,
                        onClick = onOpenDownloads,
                        testTag = "profile_downloads_stat_card"
                    )

                    ProfileLibraryActionRow(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Playlists",
                        subtitle = "$playlistsCount playlist${if (playlistsCount == 1) "" else "s"} created",
                        count = playlistsCount.toString(),
                        accent = NeonViolet,
                        onClick = onOpenPlaylists,
                        testTag = "profile_playlists_stat_card"
                    )
                }
            }

            // Exclusive Admin Panel shortcut — completely hidden for all non-admin users
            if (session.isAdmin) {
                item(key = "admin_panel_shortcut") {
                    GlassCard(
                        cornerRadius = 20.dp,
                        borderColor = CinemaGold.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAdminDashboard)
                            .testTag("profile_admin_dashboard_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CinemaGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = CinemaGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Dashboard",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "Upload single songs, publish full albums & manage catalog",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = CinemaGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            item(key = "about_copyright_card") {
                GlassCard(
                    cornerRadius = 20.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCopyrightDialog = true }
                        .testTag("profile_copyright_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElectricCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Copyright,
                                contentDescription = stringResource(R.string.legal_section_title),
                                tint = ElectricCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.legal_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = stringResource(R.string.legal_section_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            item(key = "logout_button") {
                Button(
                    onClick = onLogout,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError.copy(alpha = 0.18f),
                        contentColor = CoralError
                    ),
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.logout_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item(key = "profile_copyright_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.copyright_app_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.copyright_short),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("profile_copyright_footer")
                    )
                }
            }
        }
    }

    if (showCopyrightDialog) {
        CopyrightLegalDialog(onDismiss = { showCopyrightDialog = false })
    }
}

@Composable
private fun CopyrightLegalDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val contactEmail = stringResource(R.string.legal_contact_email)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            cornerRadius = 26.dp,
            borderColor = ElectricCyan.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(ElectricCyan, NeonViolet))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Copyright,
                            contentDescription = null,
                            tint = TextPure,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.legal_dialog_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPure
                        )
                        Text(
                            text = stringResource(R.string.copyright_app_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }

                HorizontalDivider(color = GlassBorder)

                LegalSectionBlock(
                    icon = Icons.Rounded.VerifiedUser,
                    accent = ElectricCyan,
                    heading = stringResource(R.string.legal_ownership_heading),
                    body = stringResource(R.string.legal_ownership_body)
                )

                LegalSectionBlock(
                    icon = Icons.Rounded.MusicNote,
                    accent = NeonViolet,
                    heading = stringResource(R.string.legal_audio_rights_heading),
                    body = stringResource(R.string.legal_audio_rights_body)
                )

                LegalSectionBlock(
                    icon = Icons.Rounded.Gavel,
                    accent = CinemaGold,
                    heading = stringResource(R.string.legal_dmca_heading),
                    body = stringResource(R.string.legal_dmca_body)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse(
                                    "mailto:$contactEmail?subject=${Uri.encode("Tuno Copyright Inquiry")}"
                                )
                            }
                            val launched = runCatching {
                                context.startActivity(emailIntent)
                            }.isSuccess
                            if (!launched) {
                                Toast.makeText(
                                    context,
                                    "Contact: $contactEmail",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan.copy(alpha = 0.2f),
                            contentColor = ElectricCyan
                        ),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copyright_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.legal_contact_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copyright_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.legal_close_cta),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPure
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalSectionBlock(
    icon: ImageVector,
    accent: Color,
    heading: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPure
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun ProfileLibraryActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCard(
        cornerRadius = 20.dp,
        borderColor = accent.copy(alpha = 0.40f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPure
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Open $title",
                tint = TextSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
