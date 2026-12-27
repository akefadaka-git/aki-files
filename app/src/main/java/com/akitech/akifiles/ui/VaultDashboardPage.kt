package com.akitech.akifiles.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akitech.akifiles.navigation.AppCopyKey
import com.akitech.akifiles.navigation.AppStrings

@Composable
internal fun VaultDashboardPage(
    contentPadding: PaddingValues,
    strings: AppStrings,
    unlocked: Boolean,
    itemCount: Int,
    autoLockSeconds: Int,
    importBusy: Boolean,
    importMessage: String?,
    errorMessage: String?,
    migrationMessage: String?,
    migrationBusy: Boolean,
    legacyAvailable: Boolean,
    onUnlock: () -> Unit,
    onOpenVault: () -> Unit,
    onImport: () -> Unit,
    onLock: () -> Unit,
    onAutoLockChanged: (Int) -> Unit,
    onMigrate: () -> Unit
) {
    var selectedSection by rememberSaveable { mutableStateOf(0) }
    val doorRotation by animateFloatAsState(
        targetValue = if (unlocked) -72f else 0f,
        animationSpec = tween(durationMillis = 850),
        label = "vault-door-open"
    )
    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    Modifier.size(width = 104.dp, height = 124.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(width = 70.dp, height = 104.dp)
                            .graphicsLayer { rotationY = doorRotation },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(if (unlocked) "◉" else "●", color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.headlineMedium)
                                Text("AKI", color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.text(AppCopyKey.VAULT_SECURE_TITLE), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (unlocked) strings.text(AppCopyKey.VAULT_UNLOCKED)
                        else strings.text(AppCopyKey.VAULT_LOCKED_DESCRIPTION),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            if (unlocked) strings.text(AppCopyKey.VAULT_STATUS_UNLOCKED) else strings.text(AppCopyKey.VAULT_STATUS_LOCKED),
                            Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedSection) {
            Tab(selected = selectedSection == 0, onClick = { selectedSection = 0 }, text = { Text(strings.text(AppCopyKey.VAULT_OVERVIEW)) })
            Tab(selected = selectedSection == 1, onClick = { selectedSection = 1 }, text = { Text(strings.text(AppCopyKey.VAULT_SECURITY_SETTINGS)) })
        }

        AnimatedVisibility(visible = selectedSection == 0, enter = fadeIn() + expandVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(strings.text(AppCopyKey.VAULT_PRIVATE_SPACE), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (unlocked) strings.text(AppCopyKey.VAULT_ITEMS_COUNT).replace("{count}", itemCount.toString())
                            else strings.text(AppCopyKey.VAULT_AUTH_REQUIRED),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (unlocked) {
                            Button(onClick = onOpenVault, modifier = Modifier.fillMaxWidth()) { Text(strings.text(AppCopyKey.VAULT_OPEN_ITEMS)) }
                            OutlinedButton(onClick = onImport, enabled = !importBusy, modifier = Modifier.fillMaxWidth()) {
                                Text(if (importBusy) strings.text(AppCopyKey.VAULT_ENCRYPTING) else strings.text(AppCopyKey.VAULT_ADD_FILES))
                            }
                            OutlinedButton(onClick = onLock, modifier = Modifier.fillMaxWidth()) { Text(strings.text(AppCopyKey.VAULT_LOCK_NOW)) }
                        } else {
                            Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) {
                                Text(strings.text(AppCopyKey.VAULT_UNLOCK_ACTION))
                            }
                        }
                    }
                }
                importMessage?.let {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Text(it, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (legacyAvailable) {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.text(AppCopyKey.VAULT_LEGACY_TITLE), fontWeight = FontWeight.SemiBold)
                            Text(strings.text(AppCopyKey.VAULT_LEGACY_BODY),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = onMigrate, enabled = !migrationBusy) {
                                Text(if (migrationBusy) strings.text(AppCopyKey.VAULT_MIGRATING) else strings.text(AppCopyKey.VAULT_REVIEW_MIGRATE))
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedSection == 1, enter = fadeIn() + expandVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text(AppCopyKey.VAULT_AUTHENTICATION), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.text(AppCopyKey.VAULT_AUTH_BODY) + if (strings == AppStrings.Amharic) " በአሮጌ የAndroid ስሪቶች ላይ የመሣሪያ PIN፣ የይለፍ ቃል ወይም ንድፍ ማረጋገጫ ይጠቀሙ።" else " On older Android versions, secure device PIN, password or pattern confirmation is used.",
                            style = MaterialTheme.typography.bodyMedium)
                        Text(strings.text(AppCopyKey.VAULT_NO_PASSWORD),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.text(AppCopyKey.VAULT_AUTO_LOCK), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.text(AppCopyKey.VAULT_AUTO_LOCK_BODY),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 30).forEach { seconds ->
                                if (autoLockSeconds == seconds) {
                                    Button(onClick = { onAutoLockChanged(seconds) }) { Text("${seconds}s") }
                                } else {
                                    OutlinedButton(onClick = { onAutoLockChanged(seconds) }) { Text("${seconds}s") }
                                }
                            }
                        }
                        Text(strings.text(AppCopyKey.VAULT_KEYSTORE_NOTE),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.text(AppCopyKey.VAULT_DATA_PROTECTION), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.text(AppCopyKey.VAULT_DATA_PROTECTION_BODY),
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        migrationMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (migrationBusy) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text((if (strings == AppStrings.Amharic) "ያለውን የካዝና ውሂብ በመጠበቅ ላይ…" else "Protecting your existing Vault data…"), style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
