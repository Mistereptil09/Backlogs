package com.esgi_4al1_grp_9.backlogs.ui.profile

import android.webkit.CookieManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.esgi_4al1_grp_9.backlogs.domain.model.SteamAccount
import com.esgi_4al1_grp_9.backlogs.domain.model.ThemeMode
import com.esgi_4al1_grp_9.backlogs.domain.model.UserProfile
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProfileScreen(
    onOpenSteamLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileContent(
        state = state,
        onSaveUsername = viewModel::saveUsername,
        onThemeChange = viewModel::setThemeMode,
        onSteamLogin = onOpenSteamLogin,
        onSteamUnlink = {
            // Also log out of Steam in the WebView, or the next login reuses the same account
            CookieManager.getInstance().removeAllCookies(null)
            viewModel.steamLogout()
        },
        onSteamSync = viewModel::syncSteamLibrary,
        modifier = modifier,
    )
}

private enum class ProfileDialog { USERNAME, THEME }

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "Système"
        ThemeMode.LIGHT -> "Clair"
        ThemeMode.DARK -> "Sombre"
    }

@Composable
private fun ProfileContent(
    state: ProfileUiState,
    onSaveUsername: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSteamLogin: () -> Unit,
    onSteamUnlink: () -> Unit,
    onSteamSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    var dialog by rememberSaveable { mutableStateOf<ProfileDialog?>(null) }
    val profile = state.profile

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(profile?.username, state.steamAccount?.avatarUrl)
            Spacer(Modifier.width(16.dp))
            Text(
                profile?.username ?: "Pas encore de pseudo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(24.dp))
        InfoRow("Compte créé le", profile?.createdAt?.format(DATE_FORMAT) ?: "—")
        InfoRow("Jeux dans le backlog", state.backlogCount.toString())
        InfoRow("Thème", state.themeMode.label, onClick = { dialog = ProfileDialog.THEME })
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { dialog = ProfileDialog.USERNAME },
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (profile == null) "Choisir un pseudo" else "Modifier le pseudo")
        }
        Spacer(Modifier.height(24.dp))
        SteamSection(
            account = state.steamAccount,
            message = state.steamMessage,
            onLogin = onSteamLogin,
            onUnlink = onSteamUnlink,
            onSync = onSteamSync,
        )
        Spacer(Modifier.height(16.dp))
    }

    when (dialog) {
        ProfileDialog.USERNAME -> UsernameDialog(
            initial = profile?.username.orEmpty(),
            onConfirm = {
                onSaveUsername(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        ProfileDialog.THEME -> ThemeDialog(
            selected = state.themeMode,
            onSelect = {
                onThemeChange(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun Avatar(username: String?, pictureUrl: String?) {
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        // The initial stays underneath: it shows while the picture loads, or if it fails to load
        val initial = username?.firstOrNull()?.uppercaseChar()
        if (initial != null) {
            Text(
                initial.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (pictureUrl != null) {
            AsyncImage(
                model = pictureUrl,
                contentDescription = "Avatar Steam",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (onClick != null) FontWeight.Bold else FontWeight.Normal,
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun SteamSection(
    account: SteamAccount?,
    message: String?,
    onLogin: () -> Unit,
    onUnlink: () -> Unit,
    onSync: () -> Unit,
) {
    Column {
        Text("Compte Steam", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (account != null) {
            if (account.name != null) {
                InfoRow("Compte", account.name)
            }
            InfoRow("SteamID", account.steamId)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSync,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Synchroniser avec Steam")
            }
            TextButton(onClick = onUnlink) { Text("Délier") }
        } else {
            OutlinedButton(
                onClick = onLogin,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Se connecter avec Steam")
            }
        }
        if (message != null) {
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun UsernameDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val valid = ProfileViewModel.normalizeUsername(text) != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pseudo") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(ProfileViewModel.USERNAME_MAX_LENGTH) },
                label = { Text("Ton pseudo") },
                supportingText = { Text("${text.trim().length}/${ProfileViewModel.USERNAME_MAX_LENGTH}") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) onConfirm(text) }),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = valid) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

@Composable
private fun ThemeDialog(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thème") },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = mode == selected, role = Role.RadioButton) { onSelect(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(mode.label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

private fun previewState(
    steamAccount: SteamAccount? = null,
    steamMessage: String? = null,
) = ProfileUiState(
    loading = false,
    profile = UserProfile("Pseudo", LocalDate.of(2026, 12, 1)),
    backlogCount = 12,
    steamAccount = steamAccount,
    steamMessage = steamMessage,
)

@Composable
private fun ProfilePreviewContent(state: ProfileUiState) {
    BacklogsTheme {
        ProfileContent(
            state = state,
            onSaveUsername = {},
            onThemeChange = {},
            onSteamLogin = {},
            onSteamUnlink = {},
            onSteamSync = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfilePreview() = ProfilePreviewContent(previewState())

@Preview(showBackground = true)
@Composable
// Previews can't load pictures from the network: the avatar shows the initial
private fun ProfileSteamLinkedPreview() = ProfilePreviewContent(
    previewState(
        steamAccount = SteamAccount("76561198012345678", "Pseudo Steam", "https://example.com/a.jpg"),
        steamMessage = "Synchronisation : 12 / 150 jeux. Reste sur cette page.",
    )
)

@Preview(showBackground = true)
@Composable
private fun ProfileSteamErrorPreview() =
    ProfilePreviewContent(previewState(steamMessage = "La connexion Steam a échoué. Réessaie."))
