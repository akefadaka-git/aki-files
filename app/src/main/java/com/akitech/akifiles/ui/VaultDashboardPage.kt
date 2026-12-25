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

@Composable
internal fun VaultDashboardPage(
    contentPadding: PaddingValues,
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
                    Text("Secure Vault", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (unlocked) "Vault is unlocked for this foreground session."
                        else "A private, encrypted space protected by Android device authentication.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            if (unlocked) "UNLOCKED" else "LOCKED",
                            Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedSection) {
            Tab(selected = selectedSection == 0, onClick = { selectedSection = 0 }, text = { Text("Overview") })
            Tab(selected = selectedSection == 1, onClick = { selectedSection = 1 }, text = { Text("Security & settings") })
        }

        AnimatedVisibility(visible = selectedSection == 0, enter = fadeIn() + expandVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Your private space", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (unlocked) "$itemCount encrypted item(s) are stored in the Vault."
                            else "Authenticate before viewing, importing, exporting or managing encrypted items.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (unlocked) {
                            Button(onClick = onOpenVault, modifier = Modifier.fillMaxWidth()) { Text("Open Vault items") }
                            OutlinedButton(onClick = onImport, enabled = !importBusy, modifier = Modifier.fillMaxWidth()) {
                                Text(if (importBusy) "Encrypting selected files…" else "Add files to Vault")
                            }
                            OutlinedButton(onClick = onLock, modifier = Modifier.fillMaxWidth()) { Text("Lock Vault now") }
                        } else {
                            Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) {
                                Text("Unlock with biometrics or device PIN / password")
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
                            Text("Legacy Vault data detected", fontWeight = FontWeight.SemiBold)
                            Text("Migrate existing encrypted items to the current protected storage format. Original data is retained if migration cannot be completed safely.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = onMigrate, enabled = !migrationBusy) {
                                Text(if (migrationBusy) "Migration in progress…" else "Review and migrate")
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
                        Text("Authentication", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Unlock uses Android BiometricPrompt where supported, with the device credential option. On older Android versions, secure device PIN, password or pattern confirmation is used.",
                            style = MaterialTheme.typography.bodyMedium)
                        Text("AKI FILES does not store a separate Vault password or bypass Android authentication.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Automatic locking", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Lock after this period while the Vault is open. Leaving AKI FILES locks the Vault immediately.",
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
                        Text("The in-app timeout never extends the Android Keystore authentication window.",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Data protection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Vault files remain encrypted with a non-exportable Android Keystore key. If authentication or key access fails, the Vault fails closed and preserves encrypted data.",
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
                Text("Protecting your existing Vault data…", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
