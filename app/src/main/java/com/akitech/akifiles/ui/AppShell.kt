package com.akitech.akifiles.ui

import com.akitech.akifiles.storage.FileTypeResolver
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.LinearProgressIndicator
import com.akitech.akifiles.storage.StorageLocationKind
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akitech.akifiles.AppIdentity
import com.akitech.akifiles.navigation.AppDestination
import com.akitech.akifiles.navigation.AppStrings
import com.akitech.akifiles.navigation.WelcomeLanguage
import com.akitech.akifiles.ui.designsystem.AkiPanel
import com.akitech.akifiles.ui.designsystem.AkiPageFooter
import com.akitech.akifiles.ui.designsystem.AkiPageHeader
import com.akitech.akifiles.ui.designsystem.AkiLanguageSwitcher
import com.akitech.akifiles.storage.StorageLocation
import com.akitech.akifiles.storage.StorageStatistics
import com.akitech.akifiles.storage.StorageCategory
import com.akitech.akifiles.storage.StorageStatisticsFile
import java.util.Locale
import kotlinx.coroutines.launch

private val AppDestination.icon: ImageVector
    get() = when (this) {
        AppDestination.DASHBOARD -> Icons.Outlined.Dashboard
        AppDestination.STORAGE -> Icons.Outlined.FolderOpen
        AppDestination.ANALYSIS -> Icons.Outlined.Analytics
        AppDestination.VAULT -> Icons.Outlined.Lock
        AppDestination.FILE_SHARE -> Icons.Outlined.Share
        AppDestination.SETTINGS -> Icons.Outlined.Settings
        AppDestination.HELP -> Icons.Outlined.HelpOutline
    }

internal fun initialAppDestination(): AppDestination = AppDestination.STORAGE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppShell(
    destination: AppDestination,
    language: WelcomeLanguage,
    onLanguageChange: (WelcomeLanguage) -> Unit,
    onDestinationSelected: (AppDestination) -> Unit,
    storageHeader: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val strings = AppStrings.forLanguage(language)
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(304.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Text(AppIdentity.NAME, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    AkiPanel(Modifier.fillMaxWidth()) {
                        Text(strings.workspaceTagline, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AkiLanguageSwitcher(
                        languageLabel = strings.languageLabel,
                        englishLabel = strings.englishLanguage,
                        amharicLabel = strings.amharicLanguage,
                        selectedLanguage = language,
                        onLanguageChange = onLanguageChange
                    )
                }
                AppDestination.values().forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(strings.destinationTitle(item), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = destination == item,
                        icon = { Icon(item.icon, contentDescription = null) },
                        onClick = {
                            onDestinationSelected(item)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(strings.privacyFooter, Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            AkiPageHeader(
                                title = strings.destinationTitle(destination),
                                supportingText = strings.destinationDescription(destination)
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Outlined.Menu, contentDescription = strings.openNavigation)
                            }
                        }
                    )
                    if (destination == AppDestination.STORAGE) storageHeader?.invoke()
                }
            },
            bottomBar = {
                AkiPageFooter(strings.privacyFooter)
            }
        ) { padding -> content(padding) }
    }
}

@Composable
internal fun AppWelcomeScreen(
    storageAccessGranted: Boolean,
    language: com.akitech.akifiles.navigation.WelcomeLanguage,
    onLanguageChange: (com.akitech.akifiles.navigation.WelcomeLanguage) -> Unit,
    onRequestStorageAccess: () -> Unit,
    onContinue: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    val am = language == com.akitech.akifiles.navigation.WelcomeLanguage.AMHARIC
    val titles = if (am) listOf(
        "AKI FILES እንኳን ደህና መጡ",
        "ፋይሎችዎ በአንድ የሥራ ቦታ",
        "የማከማቻ ፈቃድዎን ያዘጋጁ",
        "ለመጀመር ዝግጁ ነዎት"
    ) else listOf(
        "Welcome to AKI FILES",
        "One workspace for your files",
        "Choose your storage access",
        "You're ready to begin"
    )
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "welcome-illustration")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "welcome-pulse"
    )
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(if (am) "ቋንቋ" else "Language", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                if (language == com.akitech.akifiles.navigation.WelcomeLanguage.ENGLISH) {
                    Button(onClick = { onLanguageChange(com.akitech.akifiles.navigation.WelcomeLanguage.ENGLISH) }) { Text("English") }
                } else {
                    TextButton(onClick = { onLanguageChange(com.akitech.akifiles.navigation.WelcomeLanguage.ENGLISH) }) { Text("English") }
                }
                if (language == com.akitech.akifiles.navigation.WelcomeLanguage.AMHARIC) {
                    Button(onClick = { onLanguageChange(com.akitech.akifiles.navigation.WelcomeLanguage.AMHARIC) }) { Text("አማርኛ") }
                } else {
                    TextButton(onClick = { onLanguageChange(com.akitech.akifiles.navigation.WelcomeLanguage.AMHARIC) }) { Text("አማርኛ") }
                }
            }
            Spacer(Modifier.height(18.dp))
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            Canvas(Modifier.size(156.dp).graphicsLayer(scaleX = pulse, scaleY = pulse)) {
                drawCircle(primary.copy(alpha = 0.10f), radius = size.minDimension * 0.48f)
                drawCircle(primary.copy(alpha = 0.18f), radius = size.minDimension * 0.31f,
                    center = Offset(size.width * 0.38f, size.height * 0.40f))
                drawCircle(secondary.copy(alpha = 0.25f), radius = size.minDimension * 0.15f,
                    center = Offset(size.width * 0.66f, size.height * 0.64f))
                drawCircle(primary.copy(alpha = 0.65f), radius = size.minDimension * 0.055f,
                    center = Offset(size.width * 0.66f, size.height * 0.64f))
            }
            Spacer(Modifier.height(18.dp))
            Text(titles[step], style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            when (step) {
                0 -> {
                    Text(
                        if (am) "የግል ፋይሎችዎን፣ ፎቶዎችዎን፣ ቪዲዮዎን እና ሰነዶችዎን በአንድ የተደራጀ ቦታ ያግኙ።" else "Keep your documents, photos, videos and everyday files together in one clear, organized workspace.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                        Text(
                            if (am) "የእርስዎ ፋይሎች በእርስዎ ቁጥጥር ሥር ናቸው። AKI FILES በመሣሪያዎ ላይ በአካባቢያዊ ሁኔታ ይሠራል፤ ምን እንደሚከፈት፣ እንደሚንቀሳቀስ ወይም እንደሚጋራ እርስዎ ይወስናሉ።"
                            else "Your files stay under your control. AKI FILES works locally, and you decide what to open, organize, move or share.",
                            Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                1 -> {
                    val features = if (am) listOf(
                        "⌂ ዳሽቦርድ — የማከማቻዎን አጠቃላይ ሁኔታ ይመልከቱ።",
                        "▣ ማከማቻ — አቃፊዎችን ያስሱ፣ ይፈልጉ እና ያደራጁ።",
                        "◆ ካዝና — የግል ፋይሎችን በመሣሪያዎ የደህንነት ማረጋገጫ ይጠብቁ።",
                        "⇧ ፋይል ማጋራት — የሚጋሩትን ይምረጡ እና ይቆጣጠሩ።"
                    ) else listOf(
                        "⌂  Dashboard — see your storage overview and useful shortcuts.",
                        "▣  Storage — browse folders, search and organize your files.",
                        "◆  Vault — protect private files with your device's secure authentication.",
                        "⇧  File Share — choose what you share and keep control of the handoff."
                    )
                    features.forEach { item ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(item, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                2 -> {
                    Text(
                        if (storageAccessGranted) {
                            if (am) "የጋራ ማከማቻ መዳረሻ በዚህ መሣሪያ ላይ አሁን ይገኛል።" else "Shared-storage access is available on this device."
                        } else {
                            if (am) "ሙሉ የመሣሪያ ማሰሻ ለማግኘት የAndroid ፈቃድዎን ይስጡ። ይህን ካልመረጡ በእርስዎ የሚመረጡ አቃፊዎች ብቻ መጠቀም ይችላሉ።"
                            else "Grant Android's shared-storage access if you want broad device browsing. You can also continue with folders that you select yourself."
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    if (storageAccessGranted) {
                        Text(if (am) "✓ የማከማቻ መዳረሻ ዝግጁ ነው" else "✓ Storage access is ready",
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    } else {
                        Button(onClick = onRequestStorageAccess, modifier = Modifier.fillMaxWidth()) {
                            Text(if (am) "የማከማቻ ፈቃድ ያዘጋጁ" else "Configure storage access")
                        }
                        Text(
                            if (am) "ፈቃዱን በኋላ በSettings መቀየር ይችላሉ። ከዚህ ጋር ያልተያያዙ ፈቃዶችን አንጠይቅም።"
                            else "You can change this later in Settings. Setup does not request unrelated permissions.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    Text(
                        if (am) "ዝግጅቱ ተጠናቋል። የAKI FILES ዳሽቦርድዎ ለመጠቀም ዝግጁ ነው።"
                        else "Setup is complete. Your AKI FILES dashboard is ready when you are.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (storageAccessGranted) {
                            if (am) "የማከማቻ መዳረሻ፦ ዝግጁ" else "Storage access: ready"
                        } else {
                            if (am) "የማከማቻ መዳረሻ፦ እስኪፈቀድ ድረስ ውስን" else "Storage access: limited until granted"
                        },
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    TextButton(onClick = { step-- }, modifier = Modifier.weight(1f)) {
                        Text(if (am) "ተመለስ" else "Back")
                    }
                }
                Button(onClick = { if (step < 3) step++ else onContinue() }, modifier = Modifier.weight(2f)) {
                    Text(
                        when {
                            step == 3 -> if (am) "ዳሽቦርዱን ክፈት" else "Open dashboard"
                            step == 2 && !storageAccessGranted -> if (am) "በውስን መዳረሻ ቀጥል" else "Continue with limited access"
                            else -> if (am) "ቀጥል" else "Continue"
                        }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(4) { index ->
                    Surface(
                        Modifier.size(if (step == index) 10.dp else 7.dp).clickable { step = index },
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = if (step == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ) {}
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                (if (am) "ደረጃ " else "STEP ") + (step + 1) + (if (am) " / 4  ·  በአካባቢያዊ ሁኔታ ይሠራል" else " OF 4  ·  LOCAL-FIRST"),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
@Composable
internal fun AppDashboardPage(
    onNavigate: (AppDestination) -> Unit,
    locations: List<StorageLocation>,
    statistics: StorageStatistics?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenCategory: (StorageCategory) -> Unit,
    onOpenStorageAnalysis: () -> Unit,
    onOpenStorageLocation: (StorageLocation) -> Unit,
    onOpenRecentFile: (StorageStatisticsFile) -> Unit,
    onOpenWithFile: (StorageStatisticsFile) -> Unit
) {
    val used = locations.sumOf { it.usedBytes ?: 0L }
    val total = locations.sumOf { it.totalBytes ?: 0L }
    val free = locations.sumOf { it.freeBytes ?: 0L }
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 3
    val tiles = listOf(
        Triple("Downloads", "⇩", AppDestination.STORAGE), Triple("Analysis", "◈", AppDestination.ANALYSIS),
        Triple("Images", "▧", AppDestination.STORAGE), Triple("Audio", "♫", AppDestination.STORAGE),
        Triple("Videos", "▷", AppDestination.STORAGE), Triple("Documents", "▤", AppDestination.STORAGE),
        Triple("Apps", "▣", AppDestination.STORAGE), Triple("New files", "✦", AppDestination.STORAGE),
        Triple("Cloud", "☁", AppDestination.FILE_SHARE), Triple("Remote", "⌁", AppDestination.FILE_SHARE),
        Triple("Network", "⌘", AppDestination.FILE_SHARE), Triple("Recycle", "♲", AppDestination.STORAGE)
    )
    val categories = mapOf("Images" to StorageCategory.IMAGE, "Audio" to StorageCategory.AUDIO,
        "Videos" to StorageCategory.VIDEO, "Documents" to StorageCategory.OTHER_DOCUMENTS,
        "Apps" to StorageCategory.APK)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(40.dp)) {
                    drawRoundRect(Color(0xFF1D7892), topLeft = androidx.compose.ui.geometry.Offset(size.width*.15f,size.height*.12f),
                        size = androidx.compose.ui.geometry.Size(size.width*.70f,size.height*.76f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                    drawRoundRect(Color(0xFF83D6D8), topLeft = androidx.compose.ui.geometry.Offset(size.width*.25f,size.height*.23f),
                        size = androidx.compose.ui.geometry.Size(size.width*.50f,size.height*.53f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
                }
            }
            Column(Modifier.weight(1f).padding(start=10.dp)) {
                Text("AKI FILES", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.ExtraBold)
                Text("Your files. One workspace.", style=MaterialTheme.typography.labelSmall,
                    color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick=onRefresh) { Text("↻", style=MaterialTheme.typography.titleLarge) }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("STORAGE DEVICES", Modifier.weight(1f), style=MaterialTheme.typography.labelMedium,
                color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
            TextButton(onClick={onNavigate(AppDestination.STORAGE)}) { Text("View all") }
        }
        if (locations.isEmpty()) {
            Card(Modifier.fillMaxWidth().clickable { onNavigate(AppDestination.STORAGE) }) {
                Row(Modifier.padding(14.dp), verticalAlignment=Alignment.CenterVertically) {
                    Text("▣", style=MaterialTheme.typography.headlineMedium, color=MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start=10.dp)) {
                        Text("No storage devices discovered", fontWeight=FontWeight.SemiBold)
                        Text("Open Storage to grant access or add a folder.", style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
        } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            locations.forEach { location ->
                Card(Modifier.width(185.dp).clickable { onOpenStorageLocation(location) },
                    shape=RoundedCornerShape(15.dp)) {
                    Column(Modifier.padding(11.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(if(location.kind==StorageLocationKind.INTERNAL) "▣" else "▤",
                            style=MaterialTheme.typography.headlineSmall, color=MaterialTheme.colorScheme.primary)
                        Text(location.name, fontWeight=FontWeight.Bold, maxLines=1, overflow=TextOverflow.Ellipsis)
                        Text(if(location.needsUserGrant) "Permission needed" else if(location.mounted) "Available" else "Not connected",
                            style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if(location.totalBytes!=null) "${dashboardFormatSize(location.usedBytes ?: 0L)} / ${dashboardFormatSize(location.totalBytes)}" else "Capacity unavailable",
                            style=MaterialTheme.typography.labelSmall)
                        if(location.totalBytes!=null && location.totalBytes>0L) {
                            LinearProgressIndicator(progress={((location.usedBytes ?: 0L).toFloat()/location.totalBytes.toFloat()).coerceIn(0f,1f)},
                                Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("BROWSE FILES", Modifier.weight(1f), style=MaterialTheme.typography.labelMedium,
                color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
            if(loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth=2.dp)
        }
        tiles.chunked(columns).forEach { rowTiles ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                rowTiles.forEach { tile ->
                    Card(Modifier.weight(1f).clickable {
                        when(tile.first) {
                            "Analysis" -> onOpenStorageAnalysis()
                            "Downloads", "New files", "Recycle" -> onNavigate(AppDestination.STORAGE)
                            "Cloud", "Remote", "Network" -> onNavigate(AppDestination.FILE_SHARE)
                            else -> categories[tile.first]?.let(onOpenCategory) ?: onNavigate(AppDestination.STORAGE)
                        }
                    }, shape=RoundedCornerShape(13.dp)) {
                        Column(Modifier.fillMaxWidth().padding(vertical=10.dp,horizontal=2.dp),
                            horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text(tile.second, style=MaterialTheme.typography.headlineSmall, color=MaterialTheme.colorScheme.primary)
                            Text(tile.first, style=MaterialTheme.typography.labelSmall, maxLines=1, overflow=TextOverflow.Ellipsis)
                            if(tile.first in setOf("Cloud","Remote","Network","Recycle"))
                                Text("Not configured", style=MaterialTheme.typography.labelSmall,
                                    color=MaterialTheme.colorScheme.onSurfaceVariant, maxLines=1)
                        }
                    }
                }
                repeat(columns-rowTiles.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Card(Modifier.fillMaxWidth().clickable { onNavigate(AppDestination.ANALYSIS) }, shape=RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("WORKSPACE STATUS", style=MaterialTheme.typography.labelSmall,
                        color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
                    Text(statistics?.let { "${it.scannedFiles} files · ${it.scannedFolders} folders" }
                        ?: if(loading) "Scanning accessible storage…" else "Analysis not run yet",
                        style=MaterialTheme.typography.bodyMedium, fontWeight=FontWeight.SemiBold)
                    if(total>0L) Text("${dashboardFormatSize(used)} used · ${dashboardFormatSize(free)} free",
                        style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›", style=MaterialTheme.typography.headlineMedium, color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun DashboardSnapshotMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private data class DashboardCategoryGroup(
    val id: String,
    val title: String,
    val icon: String,
    val categories: List<StorageCategory>
)

@Composable
private fun DashboardCategoryExplorer(
    group: DashboardCategoryGroup,
    files: List<StorageStatisticsFile>,
    selectedExtension: String?,
    onSelectExtension: (String?) -> Unit,
    onBack: () -> Unit,
    onOpen: (StorageStatisticsFile) -> Unit,
    onOpenWith: (StorageStatisticsFile) -> Unit
) {
    val sortedFiles = files.sortedBy { it.document.name.orEmpty().lowercase(Locale.ROOT) }
    val extensions = sortedFiles.groupBy { dashboardTypeKey(it.document.name.orEmpty(), group.id) }
        .toList().sortedByDescending { it.second.size }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.TextButton(onClick = onBack) { Text("‹ Back") }
            Column(Modifier.weight(1f)) {
                Text(group.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${files.size} files · ${dashboardFormatSize(files.sumOf { it.sizeBytes })}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (selectedExtension == null) {
            Text(if (group.id == "documents") "DOCUMENT TYPES" else "FILE TYPES",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            if (extensions.isEmpty()) Text("No accessible files in this category.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            extensions.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowItems.forEach { entry ->
                        val extension = entry.first
                        val sample = entry.second.firstOrNull()?.document?.name.orEmpty()
                        Card(Modifier.weight(1f).clickable { onSelectExtension(extension) },
                            shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                FileTypeIcon(sample, Modifier.size(38.dp))
                                Text(dashboardTypeTitle(extension),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${entry.second.size} files · ${dashboardFormatSize(entry.second.sumOf { it.sizeBytes })}",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            TextButton(onClick = { onSelectExtension(null) }) { Text("‹ All ${group.title.lowercase(Locale.ROOT)} types") }
            Text(dashboardTypeTitle(selectedExtension!!),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            sortedFiles.filter {
                dashboardTypeKey(it.document.name.orEmpty(), group.id) == selectedExtension
            }.forEach { file ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(file) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        FileThumbnail(file.document, FileTypeResolver.resolve(file.document.type, file.document.name, file.document.isDirectory), Modifier.size(64.dp))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(file.document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold)
                            Text((file.document.parentFile?.name ?: "Storage") + " · " +
                                (if (file.modifiedAt > 0L) java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.modifiedAt)) else "Date unknown"),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(dashboardFormatSize(file.sizeBytes), style = MaterialTheme.typography.labelSmall)
                            androidx.compose.material3.TextButton(onClick = { onOpenWith(file) }) {
                                Text("Open with", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun dashboardTypeKey(name: String, groupId: String): String {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (groupId == "documents") return when (ext) {
        "pdf" -> "pdf"
        "doc", "docx", "odt", "rtf" -> "word"
        "xls", "xlsx", "ods", "csv" -> "excel"
        "ppt", "pptx", "odp" -> "powerpoint"
        "txt", "text", "md", "markdown", "log", "json", "xml", "yaml", "yml" -> "text"
        else -> "other-documents"
    }
    return ext.ifBlank { "unknown" }
}

private fun dashboardTypeTitle(key: String): String = when (key) {
    "pdf" -> "PDF"
    "word" -> "Word documents"
    "excel" -> "Excel spreadsheets"
    "powerpoint" -> "PowerPoint"
    "text" -> "Text & notes"
    "other-documents" -> "Other documents"
    "unknown" -> "Unknown type"
    else -> key.uppercase(Locale.ROOT)
}


@Composable
private fun FileTypeIcon(name: String, modifier: Modifier = Modifier) {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val icon = when (ext) {
        "apk" -> Icons.Outlined.Android
        "pdf" -> Icons.Outlined.PictureAsPdf
        "doc", "docx", "odt", "rtf" -> Icons.Outlined.Description
        "xls", "xlsx", "ods", "csv" -> Icons.Outlined.TableChart
        "ppt", "pptx", "odp" -> Icons.Outlined.Slideshow
        "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg" -> Icons.Outlined.Image
        "zip", "rar", "7z", "tar", "gz", "bz2" -> Icons.Outlined.Archive
        "mp3", "m4a", "aac", "wav", "ogg", "flac" -> Icons.Outlined.AudioFile
        "mp4", "mkv", "mov", "avi", "webm", "3gp" -> Icons.Outlined.VideoFile
        "txt", "md", "log", "json", "xml" -> Icons.Outlined.Description
        else -> Icons.Outlined.InsertDriveFile
    }
    val tint = when (ext) {
        "pdf" -> Color(0xFFD64B4B)
        "doc", "docx", "odt", "rtf" -> Color(0xFF3975C6)
        "xls", "xlsx", "ods", "csv" -> Color(0xFF27845B)
        "ppt", "pptx", "odp" -> Color(0xFFD87935)
        "apk" -> Color(0xFF3B9A66)
        "zip", "rar", "7z", "tar", "gz", "bz2" -> Color(0xFFB88935)
        "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg" -> Color(0xFF8B66C9)
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = tint.copy(alpha = 0.12f)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = "$ext file", tint = tint, modifier = Modifier.padding(7.dp).fillMaxSize())
        }
    }
}


private fun categoryGlyph(label: String): String = when (label.lowercase(Locale.ROOT)) {
    "images", "image", "pictures" -> "🖼️"
    "audio", "music" -> "🎵"
    "videos", "video" -> "🎬"
    "documents", "pdf", "word", "spreadsheet", "presentation", "text", "excel / spreadsheets" -> "📄"
    "archives", "compressed" -> "🗜️"
    "applications", "apk", "apps" -> "📦"
    else -> "📁"
}



private fun dashboardFormatSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024.0; index++ } while (value >= 1024.0 && index < units.lastIndex)
    return String.format(Locale.ROOT, "%.1f %s", value, units[index.coerceAtMost(units.lastIndex)])
}
