package com.akitech.akifiles.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.documentfile.provider.DocumentFile
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.media3.common.util.UnstableApi
import com.akitech.akifiles.AppIdentity
import com.akitech.akifiles.navigation.AppDestination
import com.akitech.akifiles.navigation.AppStrings
import com.akitech.akifiles.navigation.AppCopyKey
import com.akitech.akifiles.navigation.WelcomeLanguage
import com.akitech.akifiles.ui.designsystem.AkiModalHeader
import com.akitech.akifiles.navigation.AppNavigationState
import com.akitech.akifiles.ui.navigation.AppNavHost
import com.akitech.akifiles.storage.BuiltInViewer
import com.akitech.akifiles.storage.DocumentOperations
import com.akitech.akifiles.storage.FileOpenRouter
import com.akitech.akifiles.storage.ExternalOpenStager
import com.akitech.akifiles.storage.FileSearchPolicy
import com.akitech.akifiles.storage.StorageLocation
import com.akitech.akifiles.storage.StorageLocationKind
import com.akitech.akifiles.storage.StorageLocationRegistry
import com.akitech.akifiles.storage.StorageStatistics
import com.akitech.akifiles.storage.StorageStatisticsScanner
import com.akitech.akifiles.storage.StorageCategory
import com.akitech.akifiles.storage.FileTypeResolver
import com.akitech.akifiles.storage.DiscoveredFile
import com.akitech.akifiles.storage.GlobalFileDiscovery
import com.akitech.akifiles.ui.storage.StorageScreenState
import com.akitech.akifiles.vault.VaultBiometricAuthenticator
import com.akitech.akifiles.vault.VaultKeyStore
import com.akitech.akifiles.vault.VaultSession
import com.akitech.akifiles.vault.VaultStorage
import com.akitech.akifiles.vault.VaultSecurityPolicy
import com.akitech.akifiles.vault.VaultItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class BrowserView(val label: String) { LIST("List"), DETAILS("Details"), TILES("Tiles"), CONTENT("Content") }
private enum class ItemScale(val label: String, val columns: Int, val iconSize: Int) {
    SMALL("Small", 4, 26), MEDIUM("Medium", 3, 36), LARGE("Large", 2, 48), EXTRA_LARGE("Extra large", 1, 64)
}
private enum class SortMode(val label: String) { NAME("Name"), TYPE("Type"), SIZE("Size"), MODIFIED("Modified") }
private enum class GroupMode(val label: String) { NONE("None"), TYPE("File type"), DATE("Date"), FOLDERS("Folders first") }
private enum class FilterMode(val label: String) { ALL("All items"), FOLDERS("Folders"), FILES("Files"), IMAGES("Images"), VIDEOS("Videos"), AUDIO("Audio"), DOCUMENTS("Documents"), ARCHIVES("Archives") }


private suspend fun <T> captureFailure(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

@OptIn(ExperimentalFoundationApi::class)
@UnstableApi
@Composable
fun AkiFilesApp(isInPictureInPictureMode: Boolean = false) {
    val context = LocalContext.current
    val storageState = remember { StorageScreenState() }
    var storageLocations by remember { mutableStateOf(emptyList<StorageLocation>()) }
    var locationRefreshKey by remember { mutableIntStateOf(0) }
    var rootUri by storageState.rootUri
    var statsVisible by rememberSaveable { mutableStateOf(false) }
    var statsLoading by remember { mutableStateOf(false) }
    var dashboardLoading by remember { mutableStateOf(false) }
    var storageStats by remember { mutableStateOf<StorageStatistics?>(null) }
    var statsLocationName by remember { mutableStateOf("Internal shared storage") }
    var selectedAnalysisCategory by remember { mutableStateOf<StorageCategory?>(null) }
    var globalDiscoveryVisible by rememberSaveable { mutableStateOf(false) }
    var globalLoading by remember { mutableStateOf(false) }
    var globalFiles by remember { mutableStateOf(emptyList<DiscoveredFile>()) }
    var globalPartialReasons by remember { mutableStateOf(emptyList<String>()) }
    val allFilesAccessGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    var refreshKey by remember { mutableIntStateOf(0) }
    val allFilesAccessSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        locationRefreshKey++
        refreshKey++
    }
    var storageMenu by remember { mutableStateOf(false) }
    var currentDocument by storageState.currentDocument
    var parents by storageState.parents
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var loading by storageState.loading
    var errorMessage by storageState.errorMessage
    val entries = storageState.entries
    val selectedUris = storageState.selectedUris
    val scope = rememberCoroutineScope()
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    locationRefreshKey++
                } else if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                    // Lock immediately when the app leaves the foreground; the configured
                    // in-foreground timeout never overrides this background security boundary.
                    VaultSession.lock()
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    var viewMode by rememberSaveable { mutableStateOf(BrowserView.TILES.name) }
    var itemScale by rememberSaveable { mutableStateOf(ItemScale.MEDIUM.name) }
    var sortMode by rememberSaveable { mutableStateOf(SortMode.NAME.name) }
    var groupMode by rememberSaveable { mutableStateOf(GroupMode.FOLDERS.name) }
    var filterMode by rememberSaveable { mutableStateOf(FilterMode.ALL.name) }
    var filterMenu by remember { mutableStateOf(false) }
    var navigationState by rememberSaveable(stateSaver = AppNavigationState.Saver) {
        val completed = context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("welcome_completed", false)
        val initial = AppNavigationState.initial()
        mutableStateOf(if (completed) initial.navigate(AppDestination.DASHBOARD) else initial)
    }
    var aboutDialog by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var sharePickerActive by rememberSaveable { mutableStateOf(false) }
    var pendingStorageFolder by remember { mutableStateOf<DocumentFile?>(null) }
    val shareFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            shareTarget = DocumentFile.fromSingleUri(context, uri)
            navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
        }
    }
    var welcomeCompleted by rememberSaveable {
        mutableStateOf(context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("welcome_completed", false))
    }
    var welcomeLanguage by rememberSaveable {
        mutableStateOf(com.akitech.akifiles.navigation.WelcomeLanguage.fromPreference(
            context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
                .getString("welcome_language", null)
        ))
    }
    var viewMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var groupMenu by remember { mutableStateOf(false) }
    var newMenu by remember { mutableStateOf(false) }
    var propertiesTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var createDialog by remember { mutableStateOf(false) }
    var createKind by remember { mutableStateOf("folder") }
    var createName by remember { mutableStateOf("") }
    var createMime by remember { mutableStateOf("text/plain") }
    var renameTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteDialog by remember { mutableStateOf(false) }
    var pendingMove by remember { mutableStateOf(false) }
    var destinationBrowserVisible by remember { mutableStateOf(false) }
    var textViewer by remember { mutableStateOf<DocumentFile?>(null) }
    var pdfViewer by remember { mutableStateOf<DocumentFile?>(null) }
    var mediaViewer by remember { mutableStateOf<DocumentFile?>(null) }
    var mediaIsVideo by remember { mutableStateOf(false) }
    var gallery by remember { mutableStateOf(emptyList<DocumentFile>()) }
    var galleryIndex by remember { mutableIntStateOf(0) }

    val vaultUnlocked = VaultSession.unlocked
    var vaultUnlockCounter by remember { mutableIntStateOf(0) }
    var vaultError by remember { mutableStateOf<String?>(null) }
    var legacyAvailable by remember { mutableStateOf(false) }
    var migrationDialog by remember { mutableStateOf(false) }
    var migrationBusy by remember { mutableStateOf(false) }
    var migrationMessage by remember { mutableStateOf<String?>(null) }
    var vaultItems by remember { mutableStateOf(emptyList<VaultItem>()) }
    var showVaultBrowser by remember { mutableStateOf(false) }
    val vaultPreferences = remember {
        context.getSharedPreferences("aki_files_vault_preferences", android.content.Context.MODE_PRIVATE)
    }
    var vaultAutoLockSeconds by rememberSaveable {
        mutableIntStateOf(VaultSecurityPolicy.normalizeAutoLockSeconds(
            vaultPreferences.getInt("auto_lock_seconds", VaultSecurityPolicy.DEFAULT_AUTO_LOCK_SECONDS)
        ))
    }
    var vaultLockMenuExpanded by remember { mutableStateOf(false) }
    var vaultDeleteTarget by remember { mutableStateOf<String?>(null) }
    var vaultExportTarget by remember { mutableStateOf<String?>(null) }
    var vaultImportBusy by remember { mutableStateOf(false) }
    var vaultImportMessage by remember { mutableStateOf<String?>(null) }

    val activeDestination = navigationState.current

    // Prevent Android screenshots and recents thumbnails while the private Vault is active.
    DisposableEffect(activeDestination, vaultUnlocked, showVaultBrowser) {
        val activity = context as? android.app.Activity
        val protectWindow = activeDestination == AppDestination.VAULT || showVaultBrowser
        if (protectWindow) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (protectWindow) {
                activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
    val inStorage = activeDestination == AppDestination.STORAGE
    val backAction = resolveBackNavigationAction(
        overlayOpen = destinationBrowserVisible || deleteDialog || createDialog || renameTarget != null || propertiesTarget != null ||
            aboutDialog || migrationDialog || showVaultBrowser || vaultDeleteTarget != null ||
            textViewer != null || pdfViewer != null || mediaViewer != null || gallery.isNotEmpty(),
        selectionActive = inStorage && selectedUris.isNotEmpty(),
        globalDiscoveryVisible = inStorage && globalDiscoveryVisible,
        statisticsVisible = inStorage && statsVisible,
        hasParentFolder = inStorage && parents.isNotEmpty(),
        filePickerActive = inStorage && sharePickerActive,
        storageRootOpen = inStorage && rootUri != null
    )
    BackHandler(enabled = welcomeCompleted && (backAction != BackNavigationAction.EXIT_APP || activeDestination != AppDestination.STORAGE)) {
        when (backAction) {
            BackNavigationAction.DISMISS_OVERLAY -> when {
                destinationBrowserVisible -> destinationBrowserVisible = false
                gallery.isNotEmpty() -> gallery = emptyList()
                mediaViewer != null -> mediaViewer = null
                pdfViewer != null -> pdfViewer = null
                textViewer != null -> textViewer = null
                vaultDeleteTarget != null -> vaultDeleteTarget = null
                showVaultBrowser -> showVaultBrowser = false
                migrationDialog -> migrationDialog = false
                aboutDialog -> aboutDialog = false
                propertiesTarget != null -> propertiesTarget = null
                renameTarget != null -> renameTarget = null
                createDialog -> createDialog = false
                deleteDialog -> deleteDialog = false
            }
            BackNavigationAction.CLEAR_SELECTION -> selectedUris.clear()
            BackNavigationAction.EXIT_GLOBAL_DISCOVERY -> {
                globalDiscoveryVisible = false
                selectedUris.clear()
            }
            BackNavigationAction.EXIT_STATISTICS -> { if (selectedAnalysisCategory != null) selectedAnalysisCategory = null else statsVisible = false }
            BackNavigationAction.NAVIGATE_UP -> {
                currentDocument = parents.last()
                parents = parents.dropLast(1)
                searchQuery = ""
                selectedUris.clear()
            }
            BackNavigationAction.CANCEL_FILE_PICKER -> {
                sharePickerActive = false
                navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
            }
            BackNavigationAction.RETURN_TO_STORAGE_HOME -> {
                rootUri = null
                statsVisible = false
                globalDiscoveryVisible = false
                searchQuery = ""
                selectedUris.clear()
            }
            BackNavigationAction.EXIT_APP -> {
                if (activeDestination != AppDestination.STORAGE) {
                    navigationState = navigationState.pop()
                }
            }
        }
    }

    LaunchedEffect(vaultUnlockCounter, vaultAutoLockSeconds) {
        if (vaultUnlockCounter > 0) {
            VaultSession.unlock()
            delay(vaultAutoLockSeconds * 1000L)
            VaultSession.lock()
        }
    }
    LaunchedEffect(vaultUnlocked) {
        if (vaultUnlocked) {
            val result = withContext(Dispatchers.IO) {
                runCatching { VaultStorage(context).listItems() to VaultStorage(context).hasLegacyItems() }
            }
            result.onSuccess {
                vaultItems = it.first
                legacyAvailable = it.second
            }.onFailure {
                vaultItems = emptyList()
                legacyAvailable = false
                vaultError = it.message ?: "The secure folder could not be opened."
            }
        } else {
            vaultItems = emptyList()
            legacyAvailable = false
            showVaultBrowser = false
        }
    }

    val vaultExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val itemId = vaultExportTarget
        if (uri != null && itemId != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Android could not create the export file.")
                        output.use { VaultStorage(context).export(itemId, it).getOrThrow() }
                    }
                }
                result.onFailure { vaultError = it.message ?: "Secure export failed." }
                result.onSuccess { android.widget.Toast.makeText(context, "Secure item exported.", android.widget.Toast.LENGTH_LONG).show() }
            }
        }
        vaultExportTarget = null
    }

    val vaultImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                vaultImportBusy = true
                vaultImportMessage = null
                val results = withContext(Dispatchers.IO) {
                    val storage = VaultStorage(context)
                    val imported = uris.map { uri ->
                        runCatching {
                            val input = context.contentResolver.openInputStream(uri)
                                ?: error("Android could not read the selected file.")
                            input.use { storage.import(it).getOrThrow() }
                        }
                    }
                    imported to runCatching { storage.listItems() }
                }
                val succeeded = results.first.count { it.isSuccess }
                val failed = results.first.size - succeeded
                results.second.onSuccess { vaultItems = it }
                    .onFailure { vaultError = it.message ?: "The Vault could not be refreshed." }
                vaultImportMessage = "$succeeded file(s) encrypted and added; $failed failed. Original files were not changed."
                vaultImportBusy = false
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val permission = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }.recoverCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val hasGrant = permission.isSuccess || context.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isReadPermission
            }
            if (hasGrant) {
                locationRefreshKey++
                rootUri = uri
                statsVisible = false
                searchQuery = ""
                parents = emptyList()
                selectedUris.clear()
                errorMessage = null
            } else {
                errorMessage = "Android did not grant persistent access to that storage location. Choose it again."
            }
        }
    }

    if (destinationBrowserVisible) {
        DestinationBrowserDialog(
            locations = storageLocations,
            initialLocationId = storageLocations.firstOrNull { it.rootUri == rootUri }?.id,
            operationLabel = if (pendingMove) "Move" else "Copy",
            selectedCount = selectedUris.size,
            onDismiss = { destinationBrowserVisible = false },
            onConfirm = { destination ->
                destinationBrowserVisible = false
                scope.launch {
                    var failures = 0
                    var completed = 0
                    val sources = (entries + globalFiles.map { it.document })
                        .distinctBy { it.uri }
                        .filter { it.uri in selectedUris }
                    sources.forEach { source ->
                        val result = withContext(Dispatchers.IO) {
                            if (pendingMove) DocumentOperations.move(context, source, destination)
                            else DocumentOperations.copy(context, source, destination)
                        }
                        if (result.isSuccess) completed++ else failures++
                    }
                    selectedUris.clear()
                    refreshKey++
                    val action = if (pendingMove) "Move" else "Copy"
                    val message = if (failures == 0) {
                        "$action completed for $completed item(s)."
                    } else {
                        "$action completed for $completed item(s); $failures item(s) failed. Originals are retained when verification or source deletion fails."
                    }
                    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    LaunchedEffect(locationRefreshKey) {
        val discovered = withContext(Dispatchers.IO) {
            runCatching { StorageLocationRegistry.discover(context) }.getOrDefault(emptyList())
        }
        storageLocations = discovered
        val selectedRoot = rootUri
        if (selectedRoot != null && discovered.none {
                it.rootUri == selectedRoot && it.mounted && !it.needsUserGrant && it.root != null
            }) {
            rootUri = null
            currentDocument = null
            parents = emptyList()
            selectedUris.clear()
            errorMessage = "The selected storage is unavailable or access was revoked. Reconnect it from Storage Home."
        }
    }

    LaunchedEffect(rootUri) {
        val root = runCatching { rootUri?.let { StorageLocationRegistry.resolve(context, it) } }.getOrNull()
        val requestedFolder = pendingStorageFolder
        pendingStorageFolder = null
        currentDocument = requestedFolder ?: root
        parents = if (requestedFolder != null && root != null) listOf(root) else emptyList()
        selectedUris.clear()
        searchQuery = ""
        refreshKey++
    }

    LaunchedEffect(statsVisible, rootUri, currentDocument?.uri, refreshKey) {
        if (statsVisible) {
            val root = currentDocument
            statsLocationName = storageLocations.firstOrNull { it.rootUri == rootUri }?.name
                ?: root?.name ?: "Selected storage"
            if (root != null) {
                statsLoading = true
                try {
                    storageStats = withContext(Dispatchers.IO) { StorageStatisticsScanner.scan(root) }
                } finally {
                    statsLoading = false
                }
            } else {
                storageStats = null
                statsLoading = false
            }
        }
    }


    LaunchedEffect(activeDestination, rootUri, refreshKey, locationRefreshKey) {
        if (activeDestination == AppDestination.DASHBOARD) {
            val scanRoot = storageLocations.firstOrNull {
                it.kind == StorageLocationKind.INTERNAL && it.root != null && !it.needsUserGrant
            }?.root
            if (scanRoot != null) {
                dashboardLoading = true
                try {
                    storageStats = withContext(Dispatchers.IO) { StorageStatisticsScanner.scan(scanRoot) }
                } catch (_: Exception) {
                    storageStats = null
                } finally {
                    dashboardLoading = false
                }
            } else {
                storageStats = null
                dashboardLoading = false
            }
        }
    }


    LaunchedEffect(globalDiscoveryVisible, storageLocations, refreshKey) {
        if (globalDiscoveryVisible) {
            globalLoading = true
            try {
                val result = withContext(Dispatchers.IO) { GlobalFileDiscovery.scan(storageLocations) }
                globalFiles = result.files
                globalPartialReasons = result.partialReasons
            } finally {
                globalLoading = false
            }
        }
    }

    LaunchedEffect(currentDocument?.uri, refreshKey) {
        val folder = currentDocument
        val generation = storageState.beginFolderLoad(folder?.uri)
        if (folder != null) {
            try {
                val result = withContext(Dispatchers.IO) {
                    runCatching { folder.listFiles().toList() }
                }
                storageState.publishFolderLoad(generation, result)
            } finally {
                storageState.finishFolderLoad(generation)
            }
        }
    }

    if (!welcomeCompleted) {
        AppWelcomeScreen(
            storageAccessGranted = allFilesAccessGranted,
            language = welcomeLanguage,
            onLanguageChange = { selected ->
                welcomeLanguage = selected
                context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
                    .edit().putString("welcome_language", selected.preferenceValue).apply()
            },
            onRequestStorageAccess = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:" + context.packageName)
                    }
                    runCatching { allFilesAccessSettings.launch(intent) }.onFailure {
                        errorMessage = "Storage permission settings could not be opened."
                    }
                }
            },
            onContinue = {
                context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("welcome_completed", true).apply()
                welcomeCompleted = true
                navigationState = AppNavigationState.initial().navigate(AppDestination.DASHBOARD)
            }
        )
        return
    }

    val selected = entries.filter { it.uri in selectedUris }
    val activeFilter = if (FileSearchPolicy.shouldApplyBrowserFilter(searchQuery)) FilterMode.valueOf(filterMode) else FilterMode.ALL
    val filtered = entries.filter { FileSearchPolicy.matchesName(it.name, searchQuery) && matchesFilter(it, activeFilter) }
    val sorted = filtered.sortedWith(when (SortMode.valueOf(sortMode)) {
        SortMode.NAME -> compareBy<DocumentFile> { !it.isDirectory }.thenBy { it.name.orEmpty().lowercase(Locale.ROOT) }
        SortMode.TYPE -> compareBy<DocumentFile> { !it.isDirectory }.thenBy { fileType(it).lowercase(Locale.ROOT) }.thenBy { it.name.orEmpty().lowercase(Locale.ROOT) }
        SortMode.SIZE -> compareBy<DocumentFile> { !it.isDirectory }.thenByDescending { it.length() }
        SortMode.MODIFIED -> compareBy<DocumentFile> { !it.isDirectory }.thenByDescending { it.lastModified() }
    })
    val groups = when (GroupMode.valueOf(groupMode)) {
        GroupMode.NONE -> listOf("ALL ITEMS" to sorted)
        GroupMode.FOLDERS -> sorted.groupBy { if (it.isDirectory) "FOLDERS" else "FILES" }.toList().sortedBy { if (it.first == "FOLDERS") 0 else 1 }
        GroupMode.TYPE -> sorted.groupBy { if (it.isDirectory) "FOLDERS" else fileType(it).uppercase(Locale.ROOT) }.toList().sortedBy { it.first }
        GroupMode.DATE -> sorted.groupBy { dateBucket(it.lastModified()) }.toList().sortedBy { it.first }
    }

    if (migrationDialog) {
        AlertDialog(
            onDismissRequest = { if (!migrationBusy) migrationDialog = false },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_MIGRATE_TITLE)) },
            text = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_MIGRATE_BODY)) },
            confirmButton = {
                TextButton(enabled = !migrationBusy, onClick = {
                    migrationDialog = false
                    migrationBusy = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            captureFailure {
                                val storage = VaultStorage(context)
                                val report = storage.migrateLegacyItems().getOrThrow()
                                report to storage.hasLegacyItems()
                            }
                        }
                        result.onSuccess { (report, hasLegacyItems) ->
                            legacyAvailable = hasLegacyItems
                            migrationMessage = "Migration complete: " + report.migrated + " migrated; " + report.remaining + " remaining."
                        }.onFailure { migrationMessage = it.message ?: "Migration failed; originals were preserved." }
                        migrationBusy = false
                    }
                }) { Text(if (migrationBusy) AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_MIGRATING) else AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_MIGRATE_ACTION)) }
            },
            dismissButton = { TextButton(enabled = !migrationBusy, onClick = { migrationDialog = false }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CANCEL)) } }
        )
    }

    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_DELETE_SELECTED)) },
            text = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_DELETE_SELECTED_BODY).replace("{count}", selected.size.toString())) },
            confirmButton = {
                TextButton(onClick = {
                    deleteDialog = false
                    scope.launch {
                        var failures = 0
                        selected.forEach { if (DocumentOperations.delete(it).isFailure) failures++ }
                        selectedUris.clear()
                        refreshKey++
                        android.widget.Toast.makeText(context, if (failures == 0) "Delete completed." else failures.toString() + " item(s) could not be deleted.", android.widget.Toast.LENGTH_LONG).show()
                    }
                }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_DELETE)) }
            },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CANCEL)) } }
        )
    }

    if (createDialog) {
        AlertDialog(
            onDismissRequest = { createDialog = false },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(if (createKind == "folder") AppCopyKey.DIALOG_NEW_FOLDER else AppCopyKey.DIALOG_NEW_FILE)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (createKind == "file") {
                        Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CHOOSE_FILE_TYPE))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf("TXT" to "text/plain", "MD" to "text/markdown", "CSV" to "text/csv").forEach { pair ->
                                TextButton(onClick = {
                                    createMime = pair.second
                                    createName = when (pair.second) {
                                        "text/csv" -> "New file.csv"
                                        "text/markdown" -> "New file.md"
                                        else -> "New file.txt"
                                    }
                                }) { Text(pair.first) }
                            }
                        }
                    }
                    OutlinedTextField(value = createName, onValueChange = { createName = it }, singleLine = true, label = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_NAME)) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parent = currentDocument
                    val name = createName.trim()
                    if (parent == null || name.isBlank()) return@TextButton
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                check(parent.findFile(name) == null) { "An item with that name already exists." }
                                val item = if (createKind == "folder") parent.createDirectory(name) else parent.createFile(createMime, name)
                                item ?: error("The storage provider could not create this item.")
                            }
                        }
                        android.widget.Toast.makeText(context, result.exceptionOrNull()?.message ?: "Created successfully.", android.widget.Toast.LENGTH_LONG).show()
                        createDialog = false
                        createName = ""
                        refreshKey++
                    }
                }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CREATE)) }
            },
            dismissButton = { TextButton(onClick = { createDialog = false }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CANCEL)) } }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_RENAME_ITEM)) },
            text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_NEW_NAME)) }) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val result = DocumentOperations.rename(target, renameValue)
                        android.widget.Toast.makeText(context, result.exceptionOrNull()?.message ?: "Rename completed.", android.widget.Toast.LENGTH_LONG).show()
                        renameTarget = null
                        selectedUris.clear()
                        refreshKey++
                    }
                }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_SAVE)) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CANCEL)) } }
        )
    }

    if (aboutDialog) {
        AboutAkiFilesDialog(language = welcomeLanguage, onDismiss = { aboutDialog = false })
    }

    if (showVaultBrowser && vaultUnlocked) {
        AlertDialog(
            onDismissRequest = { showVaultBrowser = false },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_SECURE_FOLDER)) },
            text = {
                Column(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_PRIVATE_NOTICE))
                    if (vaultItems.isEmpty()) {
                        Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_EMPTY))
                    } else {
                        LazyColumn {
                            items(vaultItems, key = { it.id }) { item ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Secure item " + item.id.take(8), fontWeight = FontWeight.Medium)
                                        Text(formatSize(item.encryptedSize), style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = {
                                        vaultExportTarget = item.id
                                        vaultExportPicker.launch("AKI-Secure-" + item.id.take(8) + ".bin")
                                    }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_EXPORT)) }
                                    TextButton(onClick = { vaultDeleteTarget = item.id }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_DELETE)) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVaultBrowser = false }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_CLOSE)) } },
            dismissButton = {
                TextButton(onClick = {
                    showVaultBrowser = false
                    VaultSession.lock()
                }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_LOCK)) }
            }
        )
    }

    vaultDeleteTarget?.let { itemId ->
        AlertDialog(
            onDismissRequest = { vaultDeleteTarget = null },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_DELETE_ENCRYPTED)) },
            text = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_DELETE_ENCRYPTED_BODY)) },
            confirmButton = {
                TextButton(onClick = {
                    vaultDeleteTarget = null
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            captureFailure {
                                val storage = VaultStorage(context)
                                storage.delete(itemId).getOrThrow()
                                storage.listItems()
                            }
                        }
                        result.onSuccess { vaultItems = it }.onFailure {
                            vaultError = it.message ?: "The secure item could not be deleted. Unlock again if the session expired."
                        }
                    }
                }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_DELETE_SECURE)) }
            },
            dismissButton = { TextButton(onClick = { vaultDeleteTarget = null }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_CANCEL)) } }
        )
    }

    propertiesTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { propertiesTarget = null },
            title = { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_PROPERTIES)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_NAME), item.name ?: "Unknown")
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_KIND), if (item.isDirectory) "Folder" else fileType(item))
                    PropertyLine("MIME", item.type ?: "Not provided")
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_SIZE), if (item.isDirectory) "Provider-dependent" else formatSize(item.length()))
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_MODIFIED), if (item.lastModified() > 0) java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.lastModified())) else "Not provided")
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_LOCATION), item.uri.toString())
                    PropertyLine(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.DIALOG_READ_WRITE), item.canRead().toString() + " / " + item.canWrite().toString())
                }
            },
            confirmButton = { TextButton(onClick = { propertiesTarget = null }) { Text(AppStrings.forLanguage(welcomeLanguage).text(AppCopyKey.VAULT_CLOSE)) } }
        )
    }

    AppShell(
        destination = activeDestination,
        language = welcomeLanguage,
        onLanguageChange = { selected ->
            welcomeLanguage = selected
            context.getSharedPreferences("aki_files_preferences", android.content.Context.MODE_PRIVATE)
                .edit().putString("welcome_language", selected.preferenceValue).apply()
        },
        onDestinationSelected = { destination ->
            navigationState = navigationState.navigate(destination)
            selectedUris.clear()
            globalDiscoveryVisible = false
            selectedAnalysisCategory = null
            statsVisible = false
        },
        storageHeader = if (inStorage && rootUri != null && !statsVisible && !globalDiscoveryVisible) {
            {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { currentDocument = parents.firstOrNull(); parents = emptyList(); searchQuery = "" },
                            enabled = parents.isNotEmpty()
                        ) { Text(storageLocations.firstOrNull { it.rootUri == rootUri }?.name ?: "Root") }
                        parents.forEachIndexed { index, folder ->
                            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = {
                                currentDocument = folder
                                parents = parents.take(index)
                                searchQuery = ""
                                selectedUris.clear()
                            }) { Text(folder.name ?: "Folder", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        if (parents.isNotEmpty()) Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(currentDocument?.name ?: "Root", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                        IconButton(onClick = { searchExpanded = !searchExpanded; if (!searchExpanded) searchQuery = "" }) {
                            Text("⌕", style = MaterialTheme.typography.titleLarge)
                        }
                        Box {
                            IconButton(onClick = { newMenu = true }) { Text("+", style = MaterialTheme.typography.titleLarge) }
                            DropdownMenu(expanded = newMenu, onDismissRequest = { newMenu = false }) {
                                DropdownMenuItem(text = { Text("New folder") }, onClick = { createKind = "folder"; createName = ""; createDialog = true; newMenu = false })
                                DropdownMenuItem(text = { Text("Text file (.txt)") }, onClick = { createKind = "file"; createMime = "text/plain"; createName = "New file.txt"; createDialog = true; newMenu = false })
                                DropdownMenuItem(text = { Text("Markdown (.md)") }, onClick = { createKind = "file"; createMime = "text/markdown"; createName = "New file.md"; createDialog = true; newMenu = false })
                                DropdownMenuItem(text = { Text("CSV (.csv)") }, onClick = { createKind = "file"; createMime = "text/csv"; createName = "New file.csv"; createDialog = true; newMenu = false })
                                DropdownMenuItem(text = { Text("JSON (.json)") }, onClick = { createKind = "file"; createMime = "application/json"; createName = "New file.json"; createDialog = true; newMenu = false })
                                DropdownMenuItem(text = { Text("HTML (.html)") }, onClick = { createKind = "file"; createMime = "text/html"; createName = "New file.html"; createDialog = true; newMenu = false })
                            }
                        }
                        Box {
                            IconButton(onClick = { viewMenu = true }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                            DropdownMenu(expanded = viewMenu, onDismissRequest = { viewMenu = false }) {
                                Text("VIEW", modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                BrowserView.values().forEach { mode ->
                                    DropdownMenuItem(text = { Text(mode.label + if (viewMode == mode.name) " ✓" else "") }, onClick = { viewMode = mode.name; viewMenu = false })
                                }
                                Divider()
                                Text("ITEM SIZE", modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                ItemScale.values().forEach { scale ->
                                    DropdownMenuItem(text = { Text(scale.label + if (itemScale == scale.name) " ✓" else "") }, onClick = { itemScale = scale.name; viewMenu = false })
                                }
                                Divider()
                                DropdownMenuItem(text = { Text("Sort by · " + SortMode.valueOf(sortMode).label) }, onClick = { sortMenu = true; viewMenu = false })
                                DropdownMenuItem(text = { Text("Filter · " + FilterMode.valueOf(filterMode).label) }, onClick = { filterMenu = true; viewMenu = false })
                                DropdownMenuItem(text = { Text("Group by · " + GroupMode.valueOf(groupMode).label) }, onClick = { groupMenu = true; viewMenu = false })
                            }
                            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                SortMode.values().forEach { mode -> DropdownMenuItem(text = { Text(mode.label + if (sortMode == mode.name) " ✓" else "") }, onClick = { sortMode = mode.name; sortMenu = false }) }
                            }
                            DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                                FilterMode.values().forEach { mode -> DropdownMenuItem(text = { Text(mode.label + if (filterMode == mode.name) " ✓" else "") }, onClick = { filterMode = mode.name; filterMenu = false }) }
                            }
                            DropdownMenu(expanded = groupMenu, onDismissRequest = { groupMenu = false }) {
                                GroupMode.values().forEach { mode -> DropdownMenuItem(text = { Text(mode.label + if (groupMode == mode.name) " ✓" else "") }, onClick = { groupMode = mode.name; groupMenu = false }) }
                            }
                        }
                        IconButton(onClick = { refreshKey++ }) { Text("↻") }
                    }
                    if (searchExpanded) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            singleLine = true,
                            label = { Text("Search files and folders") },
                            leadingIcon = { Text("⌕") },
                            trailingIcon = {
                                TextButton(onClick = { searchQuery = ""; searchExpanded = false }) { Text("Close") }
                            }
                        )
                    }
                }
            }
        } else null
    ) { padding ->
        AppNavHost(navigationState) { hostDestination ->
            when (hostDestination) {
            AppDestination.DASHBOARD -> Box(Modifier.fillMaxSize().padding(padding)) {
                AppDashboardPage(
                    onNavigate = { destination -> navigationState = navigationState.navigate(destination) },
                    locations = storageLocations,
                    statistics = storageStats,
                    loading = dashboardLoading,
                    onRefresh = { refreshKey++ },
                    onOpenCategory = { category ->
                        selectedAnalysisCategory = category
                        rootUri = storageLocations.firstOrNull { it.kind == StorageLocationKind.INTERNAL }?.rootUri
                        statsVisible = true
                        navigationState = navigationState.returnToStorage()
                    },
                    onOpenStorageAnalysis = {
                        selectedAnalysisCategory = null
                        rootUri = storageLocations.firstOrNull { it.kind == StorageLocationKind.INTERNAL }?.rootUri
                        statsVisible = true
                        navigationState = navigationState.returnToStorage()
                    },
                    onOpenStorageLocation = { location ->
                        navigationState = navigationState.returnToStorage()
                        selectedAnalysisCategory = null
                        statsVisible = false
                        globalDiscoveryVisible = false
                        selectedUris.clear()
                        when (com.akitech.akifiles.navigation.DashboardStorageNavigationPolicy.resolve(
                            hasRoot = location.root != null,
                            hasRootUri = location.rootUri != null,
                            mounted = location.mounted,
                            needsUserGrant = location.needsUserGrant,
                            isInternal = location.kind == StorageLocationKind.INTERNAL,
                            requiresAllFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
                            allFilesAccessGranted = allFilesAccessGranted
                        )) {
                            com.akitech.akifiles.navigation.DashboardStorageAction.OPEN_ROOT -> {
                                rootUri = location.rootUri
                                errorMessage = null
                            }
                            com.akitech.akifiles.navigation.DashboardStorageAction.REQUEST_ALL_FILES_ACCESS -> {
                                rootUri = location.rootUri
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                    data = Uri.parse("package:" + context.packageName)
                                }
                                runCatching { allFilesAccessSettings.launch(intent) }.onFailure {
                                    runCatching { allFilesAccessSettings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                                }
                            }
                            com.akitech.akifiles.navigation.DashboardStorageAction.PICK_FOLDER -> {
                                rootUri = null
                                android.widget.Toast.makeText(
                                    context,
                                    "Select the root folder for " + location.name + " to open this location.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                                folderPicker.launch(null)
                            }
                        }
                    },
                    onOpenRecentFile = { file ->
                        when (FileOpenRouter.resolve(file.document.type, file.document.name).viewer) {
                            BuiltInViewer.TEXT -> textViewer = file.document
                            BuiltInViewer.PDF -> pdfViewer = file.document
                            BuiltInViewer.AUDIO -> { mediaViewer = file.document; mediaIsVideo = false }
                            BuiltInViewer.VIDEO -> { mediaViewer = file.document; mediaIsVideo = true }
                            BuiltInViewer.IMAGE -> {
                                val images = storageStats?.files.orEmpty().filter { it.category == StorageCategory.IMAGE }.map { it.document }
                                gallery = images.ifEmpty { listOf(file.document) }
                                galleryIndex = gallery.indexOfFirst { it.uri == file.document.uri }.coerceAtLeast(0)
                            }
                            else -> openWithDocument(context, file.document, scope)
                        }
                    },
                    onOpenWithFile = { file -> openWithDocument(context, file.document, scope) }
                )
            }
            AppDestination.STORAGE -> Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
            if (globalDiscoveryVisible) {
                GlobalDiscoveryPanel(
                    files = globalFiles,
                    loading = globalLoading,
                    partialReasons = globalPartialReasons,
                    selectedUris = selectedUris,
                    onToggleSelection = { uri -> if (uri in selectedUris) selectedUris.remove(uri) else selectedUris.add(uri) },
                    onBack = { globalDiscoveryVisible = false; selectedUris.clear() },
                    onRefresh = { refreshKey++ },
                    onCopy = { pendingMove = false; destinationBrowserVisible = true },
                    onMove = { pendingMove = true; destinationBrowserVisible = true },
                    onOpen = { item -> openDocument(context, item.document, scope) }
                )
            } else if (rootUri == null) {
                if (statsVisible) {
                    if (selectedAnalysisCategory != null && storageStats != null) {
                        StorageCategoryFilesPanel(
                            locationName = statsLocationName,
                            category = selectedAnalysisCategory!!,
                            files = storageStats!!.files,
                            onBack = { selectedAnalysisCategory = null },
                            onOpen = { openDocument(context, it, scope) }
                        )
                    } else StorageStatisticsPanel(
                        locationName = statsLocationName,
                        locations = storageLocations,
                        statistics = storageStats,
                        loading = statsLoading,
                        onBack = { if (selectedAnalysisCategory != null) selectedAnalysisCategory = null else statsVisible = false },
                        onRefresh = { locationRefreshKey++; refreshKey++ },
                        onOpenCategory = { selectedAnalysisCategory = it },
                        onOpenLocation = { location ->
                            if (location.root != null && !location.needsUserGrant) {
                                rootUri = location.rootUri
                                statsLocationName = location.name
                                statsVisible = false
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !allFilesAccessGranted) {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                                runCatching { allFilesAccessSettings.launch(intent) }.onFailure {
                                    runCatching { allFilesAccessSettings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                                }
                            } else {
                                errorMessage = "Choose the root of " + location.name + " using Android's storage picker."
                                folderPicker.launch(null)
                            }
                        }
                    )
                } else {
                    StorageHomePanel(
                        locations = storageLocations,
                        sharePickerMode = sharePickerActive,
                        onSelectFile = { document ->
                            shareTarget = document
                            sharePickerActive = false
                            navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
                        },
                        onOpenFolder = { location, folder ->
                            pendingStorageFolder = folder
                            rootUri = location.rootUri
                            statsVisible = false
                            selectedAnalysisCategory = null
                            errorMessage = null
                        },
                        onOpen = { location ->
                            if (location.root != null && !location.needsUserGrant) rootUri = location.rootUri
                            else if (location.kind != StorageLocationKind.INTERNAL &&
                                (location.root == null || location.needsUserGrant)) {
                                errorMessage = "Choose the root of " + location.name + " using Android's storage picker."
                                folderPicker.launch(null)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !allFilesAccessGranted) {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                                runCatching { allFilesAccessSettings.launch(intent) }.onFailure {
                                    runCatching { allFilesAccessSettings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                                }
                            } else {
                                errorMessage = "Choose the root of " + location.name + " using Android's storage picker."
                                folderPicker.launch(null)
                            }
                        },
                        onAnalyze = { location ->
                            statsLocationName = location.name
                            selectedAnalysisCategory = null
                            rootUri = location.rootUri
                            statsVisible = true
                        },
                        onAddLocation = { folderPicker.launch(null) },
                        onGlobalDiscovery = { selectedUris.clear(); globalDiscoveryVisible = true },
                        onEnableFullAccess = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                                runCatching { allFilesAccessSettings.launch(intent) }.onFailure {
                                    allFilesAccessSettings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                }
                            } else folderPicker.launch(null)
                        },
                        allFilesAccessGranted = allFilesAccessGranted,
                        onRefresh = { locationRefreshKey++ },
                        onOpenFile = { openDocument(context, it, scope) }
                    )
                }
            } else if (statsVisible) {
                if (selectedAnalysisCategory != null && storageStats != null) {
                    StorageCategoryFilesPanel(
                        locationName = statsLocationName,
                        category = selectedAnalysisCategory!!,
                        files = storageStats!!.files,
                        onBack = { selectedAnalysisCategory = null },
                        onOpen = { openDocument(context, it, scope) }
                    )
                } else StorageStatisticsPanel(
                    locationName = statsLocationName,
                    locations = storageLocations,
                    statistics = storageStats,
                    loading = statsLoading,
                    onBack = { if (selectedAnalysisCategory != null) selectedAnalysisCategory = null else statsVisible = false },
                    onRefresh = { refreshKey++ },
                    onOpenCategory = { selectedAnalysisCategory = it },
                    onOpenLocation = { location ->
                        if (location.root != null && !location.needsUserGrant) {
                            rootUri = location.rootUri
                            statsVisible = true
                        } else folderPicker.launch(null)
                    }
                )
            } else {


                if (selected.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(selected.size.toString() + " selected", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { selectedUris.clear() }) { Text("× Cancel") }
                        TextButton(enabled = selected.size == 1, onClick = {
                            shareTarget = selected.singleOrNull()
                            sharePickerActive = false
                            navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
                        }) { Text("Share") }
                        TextButton(onClick = { pendingMove = false; destinationBrowserVisible = true }) { Text("Copy") }
                        TextButton(onClick = { pendingMove = true; destinationBrowserVisible = true }) { Text("Move") }
                        TextButton(
                            enabled = selected.isNotEmpty(),
                            onClick = {
                                if (!vaultUnlocked) {
                                    vaultError = "Unlock Secure Folder before moving files or folders into it."
                                } else {
                                    val sources = (entries + globalFiles.map { it.document }).distinctBy { it.uri }.filter { it.uri in selectedUris }
                                    scope.launch {
                                        var moved = 0
                                        var originalsRetained = 0
                                        var failures = 0
                                        sources.forEach { source ->
                                            val imported = importDocumentToVault(context, source)
                                            imported.onSuccess { originalsDeleted ->
                                                if (originalsDeleted) moved++ else originalsRetained++
                                            }.onFailure { failures++ }
                                        }
                                        selectedUris.clear()
                                        refreshKey++
                                        val refreshedVault = withContext(Dispatchers.IO) {
                                            runCatching { VaultStorage(context).listItems() }
                                        }
                                        refreshedVault.onSuccess { vaultItems = it }
                                            .onFailure { vaultError = it.message ?: "The Secure Folder could not be refreshed." }
                                        android.widget.Toast.makeText(
                                            context,
                                            moved.toString() + " item(s) moved; " + originalsRetained.toString() +
                                                " encrypted copy/copies created but source(s) remain; " + failures.toString() + " import(s) failed.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        ) { Text("Move to Secure Folder") }
                        TextButton(enabled = selected.size == 1, onClick = { propertiesTarget = selected.singleOrNull() }) { Text("Properties") }
                        TextButton(enabled = selected.size == 1, onClick = { renameTarget = selected.singleOrNull(); renameValue = renameTarget?.name.orEmpty() }) { Text("Rename") }
                        TextButton(onClick = { deleteDialog = true }) { Text("Delete") }
                        TextButton(onClick = { selectedUris.clear() }) { Text("Clear") }
                    }
                }

                when {
                    loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    errorMessage != null -> EmptyState("Storage unavailable", errorMessage.orEmpty(), "Choose folder again") { folderPicker.launch(rootUri) }
                    sorted.isEmpty() -> EmptyState(if (searchQuery.isBlank()) "Nothing here yet" else "No matching items", if (searchQuery.isBlank()) "Create a folder or file to get started." else "Try another search term.", if (searchQuery.isBlank()) "Create folder" else "Clear search") {
                        if (searchQuery.isBlank()) { createKind = "folder"; createName = ""; createDialog = true } else searchQuery = ""
                    }
                    else -> Box(Modifier.fillMaxWidth().weight(1f)) {
                        BrowserContent(
                            groups, BrowserView.valueOf(viewMode), ItemScale.valueOf(itemScale), selectedUris,
                            onSelect = { if (it.uri in selectedUris) selectedUris.remove(it.uri) else selectedUris.add(it.uri) },
                            onContextAction = { document, action ->
                                when (action) {
                                    "Select" -> { if (document.uri in selectedUris) selectedUris.remove(document.uri) else selectedUris.add(document.uri) }
                                    "Copy", "Move" -> {
                                        selectedUris.clear()
                                        selectedUris.add(document.uri)
                                        pendingMove = action == "Move"
                                        destinationBrowserVisible = true
                                    }
                                    "Share" -> {
                                        shareTarget = document
                                        sharePickerActive = false
                                        navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
                                    }
                                    "Rename" -> { renameTarget = document; renameValue = document.name.orEmpty() }
                                    "Delete" -> { selectedUris.clear(); selectedUris.add(document.uri); deleteDialog = true }
                                    "Details" -> propertiesTarget = document
                                    "Open with" -> openWithDocument(context, document, scope)
                                    "Add to Vault" -> {
                                        if (!vaultUnlocked) {
                                            vaultError = "Unlock Secure Folder before moving files or folders into it."
                                        } else {
                                            scope.launch {
                                                val imported = importDocumentToVault(context, document)
                                                imported.onSuccess { originalsDeleted ->
                                                    if (originalsDeleted) {
                                                        android.widget.Toast.makeText(context, "Item moved into Secure Folder.", android.widget.Toast.LENGTH_LONG).show()
                                                    } else {
                                                        vaultError = "The encrypted copy was created, but the source could not be fully deleted. The original remains accessible."
                                                    }
                                                }.onFailure {
                                                    vaultError = it.message ?: "Vault import failed; the source was retained."
                                                }
                                                refreshKey++
                                            }
                                        }
                                    }
                                }
                            },
                            onOpen = { document ->
                                if (selectedUris.isNotEmpty()) {
                                    if (document.uri in selectedUris) selectedUris.remove(document.uri) else selectedUris.add(document.uri)
                                } else if (document.isDirectory) {
                                    currentDocument?.let { parents = parents + it }
                                    currentDocument = document
                                    searchQuery = ""
                                    selectedUris.clear()
                                } else if (sharePickerActive) {
                                    shareTarget = document
                                    sharePickerActive = false
                                    navigationState = navigationState.navigate(AppDestination.FILE_SHARE)
                                } else {
                                    when (FileOpenRouter.resolve(document.type, document.name).viewer) {
                                        BuiltInViewer.TEXT -> textViewer = document
                                        BuiltInViewer.PDF -> pdfViewer = document
                                        BuiltInViewer.AUDIO -> { mediaViewer = document; mediaIsVideo = false }
                                        BuiltInViewer.VIDEO -> { mediaViewer = document; mediaIsVideo = true }
                                        BuiltInViewer.IMAGE -> {
                                            val images = entries.filter { !it.isDirectory && FileOpenRouter.resolve(it.type, it.name).viewer == BuiltInViewer.IMAGE }
                                            // A stale/empty folder snapshot must never prevent opening the selected image.
                                            gallery = images.ifEmpty { listOf(document) }
                                            galleryIndex = gallery.indexOfFirst { it.uri == document.uri }.coerceAtLeast(0)
                                        }
                                        else -> openDocument(context, document, scope)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            }
            AppDestination.VAULT -> VaultDashboardPage(
                contentPadding = padding,
                strings = AppStrings.forLanguage(welcomeLanguage),
                unlocked = vaultUnlocked,
                itemCount = vaultItems.size,
                autoLockSeconds = vaultAutoLockSeconds,
                importBusy = vaultImportBusy,
                importMessage = vaultImportMessage,
                errorMessage = vaultError,
                migrationMessage = migrationMessage,
                migrationBusy = migrationBusy,
                legacyAvailable = legacyAvailable,
                onUnlock = {
                    val host = context as? FragmentActivity
                    if (host == null) vaultError = "Secure authentication is unavailable."
                    else {
                        vaultError = null
                        VaultBiometricAuthenticator(host).authenticate { result ->
                            result.onSuccess { vaultUnlockCounter++ }
                                .onFailure { vaultError = it.message ?: "Authentication was not completed." }
                        }
                    }
                },
                onOpenVault = { showVaultBrowser = true },
                onImport = { vaultImportPicker.launch(arrayOf("*/*")) },
                onLock = {
                    VaultSession.lock()
                    showVaultBrowser = false
                },
                onAutoLockChanged = { seconds ->
                    vaultAutoLockSeconds = seconds
                    vaultPreferences.edit().putInt("auto_lock_seconds", seconds).apply()
                },
                onMigrate = { migrationDialog = true }
            )
            AppDestination.ANALYSIS -> AnalysisWorkspacePage(
                contentPadding = padding,
                locations = storageLocations,
                currentFolder = currentDocument,
                onOpenFile = { file ->
                    when (FileOpenRouter.resolve(file.type, file.name).viewer) {
                        BuiltInViewer.TEXT -> textViewer = file
                        BuiltInViewer.PDF -> pdfViewer = file
                        BuiltInViewer.AUDIO -> { mediaViewer = file; mediaIsVideo = false }
                        BuiltInViewer.VIDEO -> { mediaViewer = file; mediaIsVideo = true }
                        BuiltInViewer.IMAGE -> { gallery = listOf(file); galleryIndex = 0 }
                        else -> openWithDocument(context, file, scope)
                    }
                },
                onOpenStorage = { navigationState = navigationState.returnToStorage() }
            )
            AppDestination.FILE_SHARE -> FileSharePage(
                selectedDocument = shareTarget,
                onChooseFile = {
                    sharePickerActive = true
                    navigationState = navigationState.returnToStorage()
                },
                onShareWithAndroid = { document -> shareDocumentWithAndroid(context, document) },
                onClearSelection = { shareTarget = null },
                onOpenStorage = { navigationState = navigationState.returnToStorage() },
                contentPadding = padding
            )
            AppDestination.SETTINGS -> SettingsPage(viewMode, itemScale, sortMode, groupMode, filterMode, allFilesAccessGranted,
                { viewMode = it }, { itemScale = it }, { sortMode = it }, { groupMode = it }, { filterMode = it },
                { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply { data = Uri.parse("package:" + context.packageName) }
                    allFilesAccessSettings.launch(intent)
                } }, { aboutDialog = true }, AppStrings.forLanguage(welcomeLanguage), padding)
            AppDestination.HELP -> HelpPage({ navigationState = navigationState.returnToStorage() }, { navigationState = navigationState.navigate(AppDestination.VAULT) },
                { navigationState = navigationState.navigate(AppDestination.SETTINGS) }, { navigationState = navigationState.navigate(AppDestination.FILE_SHARE) },
                AppStrings.forLanguage(welcomeLanguage), padding)
            }
        }
    }

    textViewer?.let { TextReaderDialog(document = it, onDismiss = { textViewer = null }) }
    pdfViewer?.let { PdfReaderDialog(document = it, onDismiss = { pdfViewer = null }) }
    mediaViewer?.let { MediaPlayerDialog(document = it, isVideo = mediaIsVideo, onDismiss = { mediaViewer = null }, isInPictureInPictureMode = isInPictureInPictureMode) }
    if (gallery.isNotEmpty()) ImageViewerDialog(images = gallery, startIndex = galleryIndex, onDismiss = { gallery = emptyList() })
}

private suspend fun importDocumentToVault(
    context: android.content.Context,
    document: DocumentFile
): Result<Boolean> = withContext(Dispatchers.IO) {
    runCatching {
        val vault = VaultStorage(context)
        if (!document.isDirectory) {
            val input = context.contentResolver.openInputStream(document.uri)
                ?: error("Could not read " + (document.name ?: "selected file"))
            input.use { vault.import(it).getOrThrow() }
        } else {
            val input = java.io.PipedInputStream(64 * 1024)
            val output = java.io.PipedOutputStream(input)
            val writerFailure = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
            val writer = Thread({
                try {
                    java.util.zip.ZipOutputStream(output).use { zip ->
                        var count = 0
                        fun add(node: DocumentFile, parent: String, depth: Int) {
                            require(depth <= 40) { "The folder exceeds the safe nesting depth." }
                            count++
                            require(count <= 150_000) { "The folder contains too many entries for one Vault import." }
                            val name = (node.name ?: "unnamed").replace('/', '_').replace('\\', '_')
                            val entryName = parent + name + if (node.isDirectory) "/" else ""
                            if (node.isDirectory) {
                                zip.putNextEntry(java.util.zip.ZipEntry(entryName))
                                zip.closeEntry()
                                node.listFiles().forEach { child -> add(child, entryName, depth + 1) }
                            } else {
                                zip.putNextEntry(java.util.zip.ZipEntry(entryName))
                                val source = context.contentResolver.openInputStream(node.uri)
                                    ?: error("Could not read a file while archiving the selected folder.")
                                source.use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                        add(document, "", 0)
                    }
                } catch (failure: Throwable) {
                    writerFailure.set(failure)
                    runCatching { output.close() }
                }
            }, "aki-vault-folder-import").apply { isDaemon = true }
            writer.start()
            var importedId: String? = null
            try {
                importedId = vault.import(input).getOrThrow()
            } finally {
                runCatching { input.close() }
                writer.join()
            }
            writerFailure.get()?.let { failure ->
                importedId?.let { runCatching { vault.delete(it) } }
                throw java.io.IOException("Folder archive failed; the original folder was retained.", failure)
            }
            check(importedId != null) { "The encrypted folder archive was not committed." }
        }
        fun deleteTree(node: DocumentFile): Boolean {
            if (node.isDirectory) {
                val children = runCatching { node.listFiles().toList() }.getOrElse { return false }
                val childrenDeleted = children.map { deleteTree(it) }.all { it }
                if (!childrenDeleted) return false
            }
            return runCatching { node.delete() }.getOrDefault(false)
        }
        deleteTree(document)
    }
}

@Composable
private fun FileContextMenu(
    document: DocumentFile,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpen: (DocumentFile) -> Unit,
    onAction: (DocumentFile, String) -> Unit
) {
    Box {
        TextButton(onClick = { onExpandedChange(true) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
            Text("⋮", style = MaterialTheme.typography.titleLarge)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            fun perform(action: String) {
                onExpandedChange(false)
                onAction(document, action)
            }
            DropdownMenuItem(text = { Text("Open") }, onClick = {
                onExpandedChange(false)
                onOpen(document)
            })
            DropdownMenuItem(text = { Text("Open with…") }, enabled = !document.isDirectory, onClick = { perform("Open with") })
            DropdownMenuItem(text = { Text("Select") }, onClick = { perform("Select") })
            Divider()
            DropdownMenuItem(text = { Text("Copy to…") }, onClick = { perform("Copy") })
            DropdownMenuItem(text = { Text("Move to…") }, onClick = { perform("Move") })
            DropdownMenuItem(text = { Text("Share") }, enabled = !document.isDirectory, onClick = { perform("Share") })
            Divider()
            DropdownMenuItem(text = { Text("Rename") }, onClick = { perform("Rename") })
            DropdownMenuItem(text = { Text("Delete") }, onClick = { perform("Delete") })
            DropdownMenuItem(text = { Text("Details") }, onClick = { perform("Details") })
            DropdownMenuItem(text = { Text("Add to Vault") }, enabled = true, onClick = { perform("Add to Vault") })
            Divider()
            DropdownMenuItem(text = { Text("Compress — coming soon") }, enabled = false, onClick = {})
            DropdownMenuItem(text = { Text("Extract — coming soon") }, enabled = false, onClick = {})
        }
    }
}

@Composable
private fun BrowserContent(groups: List<Pair<String, List<DocumentFile>>>, view: BrowserView, scale: ItemScale, selectedUris: List<Uri>, onSelect: (DocumentFile) -> Unit, onContextAction: (DocumentFile, String) -> Unit, onOpen: (DocumentFile) -> Unit) {
    if (view == BrowserView.TILES) {
        val state = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(state = state, columns = GridCells.Fixed(scale.columns), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 14.dp, end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { group ->
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { Text(group.first, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                    gridItems(group.second, key = { it.uri.toString() }) { doc -> FileTile(doc, selectedUris.contains(doc.uri), selectedUris.isNotEmpty(), scale, onSelect, onOpen, onContextAction) }
                }
            }
            ScrollThumb(state.firstVisibleItemIndex, state.layoutInfo.totalItemsCount, state.layoutInfo.visibleItemsInfo.size)
        }
    } else {
        val state = androidx.compose.foundation.lazy.rememberLazyListState()
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 14.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                groups.forEach { group ->
                    item { Text(group.first, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                    items(group.second, key = { it.uri.toString() }) { doc ->
                        when (view) {
                            BrowserView.LIST -> FileRow(doc, selectedUris.contains(doc.uri), selectedUris.isNotEmpty(), scale, false, onSelect, onOpen, onContextAction)
                            BrowserView.DETAILS -> FileRow(doc, selectedUris.contains(doc.uri), selectedUris.isNotEmpty(), scale, true, onSelect, onOpen, onContextAction)
                            BrowserView.CONTENT -> FileContentCard(doc, selectedUris.contains(doc.uri), selectedUris.isNotEmpty(), onSelect, onOpen, onContextAction)
                            BrowserView.TILES -> Unit
                        }
                    }
                }
            }
            ScrollThumb(state.firstVisibleItemIndex, state.layoutInfo.totalItemsCount, state.layoutInfo.visibleItemsInfo.size)
        }
    }
}
@Composable
private fun ScrollThumb(first: Int, total: Int, visible: Int) {
    if (total > visible && visible > 0) {
        // Resolve theme colors in composition; DrawScope is not a composable context.
        val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
        val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
        Box(Modifier.fillMaxSize()) {
            androidx.compose.foundation.Canvas(
                Modifier.align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(5.dp)
                    .padding(vertical = 4.dp)
            ) {
                val thumb = (size.height * visible.toFloat() / total.toFloat())
                    .coerceAtLeast(26.dp.toPx())
                    .coerceAtMost(size.height)
                val maxScroll = (total - visible).coerceAtLeast(1)
                val top = (size.height - thumb) * first.coerceIn(0, maxScroll).toFloat() / maxScroll.toFloat()
                val radius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                drawRoundRect(trackColor, cornerRadius = radius)
                drawRoundRect(
                    thumbColor,
                    topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                    size = androidx.compose.ui.geometry.Size(size.width, thumb),
                    cornerRadius = radius
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileTile(doc: DocumentFile, selected: Boolean, selectionMode: Boolean, scale: ItemScale, onSelect: (DocumentFile) -> Unit, onOpen: (DocumentFile) -> Unit, onContextAction: (DocumentFile, String) -> Unit) {
    var contextMenuExpanded by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(doc) }, onLongClick = { contextMenuExpanded = true }), shape = RoundedCornerShape(17.dp), color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (selectionMode) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Checkbox(checked = selected, onCheckedChange = { onSelect(doc) })
                }
            }
            FileThumbnail(
                document = doc,
                fallback = FileTypeResolver.resolve(doc.type, doc.name, doc.isDirectory),
                modifier = Modifier.size(width = (scale.iconSize * 2.5f).dp, height = (scale.iconSize * 2.1f).dp)
            )
            Text(doc.name ?: "Unnamed", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (doc.isDirectory) "Folder" else formatSize(doc.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            FileContextMenu(doc, expanded = contextMenuExpanded, onExpandedChange = { contextMenuExpanded = it }, onOpen = onOpen, onAction = onContextAction)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(doc: DocumentFile, selected: Boolean, selectionMode: Boolean, scale: ItemScale, details: Boolean, onSelect: (DocumentFile) -> Unit, onOpen: (DocumentFile) -> Unit, onContextAction: (DocumentFile, String) -> Unit) {
    var contextMenuExpanded by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(doc) }, onLongClick = { contextMenuExpanded = true }), shape = RoundedCornerShape(14.dp), color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = if (scale == ItemScale.SMALL) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
            FileThumbnail(document = doc, fallback = FileTypeResolver.resolve(doc.type, doc.name, doc.isDirectory), modifier = Modifier.size((scale.iconSize + 18).dp))
            Column(Modifier.weight(1f)) {
                Text(doc.name ?: "Unnamed", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (doc.isDirectory) "Folder" else fileType(doc) + "  •  " + formatSize(doc.length()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (details) Text("Modified: " + if (doc.lastModified() > 0) java.text.DateFormat.getDateTimeInstance().format(java.util.Date(doc.lastModified())) else "Unknown", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selectionMode) Checkbox(checked = selected, onCheckedChange = { onSelect(doc) })
            FileContextMenu(doc, expanded = contextMenuExpanded, onExpandedChange = { contextMenuExpanded = it }, onOpen = onOpen, onAction = onContextAction)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileContentCard(doc: DocumentFile, selected: Boolean, selectionMode: Boolean, onSelect: (DocumentFile) -> Unit, onOpen: (DocumentFile) -> Unit, onContextAction: (DocumentFile, String) -> Unit) {
    var contextMenuExpanded by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(doc) }, onLongClick = { contextMenuExpanded = true }), shape = RoundedCornerShape(18.dp), color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FileThumbnail(document = doc, fallback = FileTypeResolver.resolve(doc.type, doc.name, doc.isDirectory), modifier = Modifier.size(64.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(doc.name ?: "Unnamed", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (doc.isDirectory) "Folder" else fileType(doc) + " • " + formatSize(doc.length()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Tap to open  •  Long press to select", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (selectionMode) Checkbox(checked = selected, onCheckedChange = { onSelect(doc) })
            FileContextMenu(doc, expanded = contextMenuExpanded, onExpandedChange = { contextMenuExpanded = it }, onOpen = onOpen, onAction = onContextAction)
        }
    }
}

@Composable
private fun WelcomePanel(onChoose: () -> Unit) {
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("◈", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            Text("Welcome to your intelligent file space", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Connect a folder you choose to browse, organize, search and manage files. Your storage stays under your control.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onChoose, modifier = Modifier.fillMaxWidth()) { Text("Choose storage folder") }
            Text("No broad storage permission required.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
 
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlobalDiscoveryPanel(
    files: List<DiscoveredFile>,
    loading: Boolean,
    partialReasons: List<String>,
    selectedUris: List<Uri>,
    onToggleSelection: (Uri) -> Unit,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onOpen: (DiscoveredFile) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("ALL") }
    var mode by rememberSaveable { mutableStateOf("ALL") }
    var categoryMenu by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val recentCutoff = now - 30L * 24L * 60L * 60L * 1000L
    val oldCutoff = now - 365L * 24L * 60L * 60L * 1000L
    val duplicateKeys = files.groupBy { it.document.name.orEmpty().lowercase(Locale.ROOT) + "|" + it.sizeBytes }
        .filterValues { it.size > 1 }.keys
    val filtered = files.asSequence()
        .filter { it.document.name.orEmpty().contains(query, ignoreCase = true) }
        .filter { category == "ALL" || it.category.name == category }
        .filter { when (mode) {
            "RECENT" -> it.modifiedAt >= recentCutoff
            "LARGE" -> it.sizeBytes >= 100L * 1024L * 1024L
            "DUPLICATES" -> (it.document.name.orEmpty().lowercase(Locale.ROOT) + "|" + it.sizeBytes) in duplicateKeys
            "OLD" -> it.modifiedAt > 0L && it.modifiedAt < oldCutoff
            else -> true
        } }
        .let { sequence -> if (mode == "LARGE") sequence.sortedByDescending { it.sizeBytes } else sequence.sortedByDescending { it.modifiedAt } }
        .toList()
    val selected = files.filter { it.document.uri in selectedUris }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Storage Home") }
            Column(Modifier.weight(1f)) {
                Text("GLOBAL DISCOVERY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("All accessible files", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onRefresh) { Text("Scan again") }
        }
        Text("Search spans every indexed location that AKI FILES can currently access.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (partialReasons.isNotEmpty()) {
            Text("Partial scan: " + partialReasons.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search all storage locations") })
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("ALL" to "All", "RECENT" to "Recent", "LARGE" to "Large", "DUPLICATES" to "Potential duplicates", "OLD" to "Older than 1 year").forEach { (key, label) ->
                FilterChip(selected = mode == key, onClick = { mode = key }, label = { Text(label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(onClick = { categoryMenu = true }) { Text("Type: " + if (category == "ALL") "All" else StorageCategory.valueOf(category).label) }
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    DropdownMenuItem(text = { Text("All file types") }, onClick = { category = "ALL"; categoryMenu = false })
                    StorageCategory.values().forEach { item ->
                        DropdownMenuItem(text = { Text(item.label) }, onClick = { category = item.name; categoryMenu = false })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(filtered.size.toString() + " result(s)", style = MaterialTheme.typography.labelSmall)
        }
        if (mode == "DUPLICATES") {
            Text("Potential duplicates are matched by filename and size only. Review the files before taking action; no automatic deletion is performed.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(selected.size.toString() + " selected", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = onCopy) { Text("Copy to…") }
                TextButton(onClick = onMove) { Text("Move to…") }
                TextButton(onClick = { selected.forEach { onToggleSelection(it.document.uri) } }) { Text("Clear") }
            }
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            files.isEmpty() -> EmptyState("No accessible files indexed", "Grant storage access or add a location, then scan again.", "Scan again", onRefresh)
            filtered.isEmpty() -> EmptyState("No matching files", "Change the search text or file-type filter.", "Clear filters") { query = ""; category = "ALL"; mode = "ALL" }
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(filtered, key = { it.document.uri.toString() }) { item ->
                    val isSelected = item.document.uri in selectedUris
                    Card {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isSelected, onCheckedChange = { onToggleSelection(item.document.uri) })
                            Column(Modifier.weight(1f).combinedClickable(onClick = { onOpen(item) }, onLongClick = { onToggleSelection(item.document.uri) }).padding(vertical = 5.dp)) {
                                Text(item.document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Text(item.locationName + " · " + item.category.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatSize(item.sizeBytes) + " · " + if (item.modifiedAt > 0L) java.text.DateFormat.getDateInstance().format(java.util.Date(item.modifiedAt)) else "Date unknown",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageHomePanel(
    locations: List<StorageLocation>,
    sharePickerMode: Boolean,
    onSelectFile: (DocumentFile) -> Unit,
    onOpenFolder: (StorageLocation, DocumentFile) -> Unit,
    onOpen: (StorageLocation) -> Unit,
    onAnalyze: (StorageLocation) -> Unit,
    onAddLocation: () -> Unit,
    onGlobalDiscovery: () -> Unit,
    onEnableFullAccess: () -> Unit,
    allFilesAccessGranted: Boolean,
    onRefresh: () -> Unit,
    onOpenFile: (DocumentFile) -> Unit
) {
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    val active = locations.firstOrNull { it.id == activeId } ?: locations.firstOrNull()
    val children by produceState(initialValue=emptyList<DocumentFile>(), active?.id, active?.root) {
        value = withContext(Dispatchers.IO) { runCatching { active?.root?.listFiles()?.toList().orEmpty() }.getOrDefault(emptyList()) }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("STORAGE WORKSPACE", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.primary)
                Text("Devices & files", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold)
            }
            TextButton(onClick=onRefresh) { Text("Refresh") }
        }
        if (sharePickerMode) {
            Card(Modifier.fillMaxWidth()) {
                Text("Choose a file to add to your share. Open a folder to browse inside it.",
                    Modifier.padding(12.dp), style=MaterialTheme.typography.bodySmall)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            locations.forEach { location ->
                FilterChip(selected=active?.id==location.id, onClick={activeId=location.id},
                    label={Text(location.name, maxLines=1, overflow=TextOverflow.Ellipsis)})
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick=onAddLocation, modifier=Modifier.weight(1f)) { Text("＋ Add location") }
            OutlinedButton(onClick=onGlobalDiscovery, modifier=Modifier.weight(1f)) { Text("Discover") }
        }
        if(!allFilesAccessGranted) {
            Text("Some shared-storage locations require Android's special access. Protected system and app-private folders remain restricted.",
                style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick=onEnableFullAccess, modifier=Modifier.fillMaxWidth()) { Text("Enable full storage access") }
        }
        if(active==null) {
            EmptyState("No storage devices found", "Connect a device or add a folder with Android's storage picker.", "Add location", onAddLocation)
        } else {
            Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(active.name, fontWeight=FontWeight.Bold)
                            Text(if(active.mounted) "Available" else "Not mounted",
                                style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick={onAnalyze(active)}) { Text("Analyze") }
                    }
                    if(active.totalBytes!=null && active.freeBytes!=null) {
                        val used=active.usedBytes ?: 0L
                        LinearProgressIndicator(progress={(used.toDouble()/active.totalBytes.toDouble()).toFloat().coerceIn(0f,1f)}, Modifier.fillMaxWidth())
                        Text("Used " + formatSize(used) + " · Free " + formatSize(active.freeBytes) + " · Total " + formatSize(active.totalBytes),
                            style=MaterialTheme.typography.labelSmall)
                    } else Text("Capacity is not exposed by this provider.", style=MaterialTheme.typography.labelSmall,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("FOLDERS & FILES", Modifier.weight(1f), style=MaterialTheme.typography.labelMedium,
                    color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
                Text(children.size.toString() + " items", style=MaterialTheme.typography.labelSmall)
            }
            if(active.needsUserGrant || active.root==null) {
                EmptyState("Access required", active.description, "Grant access", { onOpen(active) })
            } else if(children.isEmpty()) {
                EmptyState("This location is empty", "No folders or files are visible at this level.", "Refresh", onRefresh)
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(5.dp),
                    contentPadding=PaddingValues(bottom=14.dp)) {
                    items(children, key={it.uri.toString()}) { child ->
                        Card(Modifier.fillMaxWidth().clickable {
                            if (child.isDirectory) onOpenFolder(active, child)
                            else if (sharePickerMode) onSelectFile(child)
                            else onOpenFile(child)
                        }) {
                            Row(Modifier.padding(horizontal=11.dp, vertical=10.dp), verticalAlignment=Alignment.CenterVertically) {
                                Text(if(child.isDirectory) "▰" else "▤", color=MaterialTheme.colorScheme.primary,
                                    style=MaterialTheme.typography.titleLarge)
                                Column(Modifier.weight(1f).padding(start=10.dp)) {
                                    Text(child.name ?: "Unnamed item", maxLines=1, overflow=TextOverflow.Ellipsis,
                                        fontWeight=FontWeight.SemiBold)
                                    Text(if(child.isDirectory) "Folder" else child.type ?: "File",
                                        style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("›", color=MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageStatisticsPanel(
    locationName: String,
    locations: List<StorageLocation>,
    statistics: StorageStatistics?,
    loading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLocation: (StorageLocation) -> Unit,
    onOpenCategory: (StorageCategory) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Column(Modifier.weight(1f)) {
                Text("STORAGE INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Storage statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onRefresh) { Text("Refresh") }
        }
        Text(locationName, style = MaterialTheme.typography.titleMedium)
        statistics?.takeIf { it.partialReasons.isNotEmpty() }?.let { result ->
            Text("Partial scan: " + result.partialReasons.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        val selected = locations.firstOrNull { it.name == locationName }
        if (selected?.totalBytes != null && selected.freeBytes != null) {
            val total = selected.totalBytes
            val free = selected.freeBytes
            val used = selected.usedBytes ?: 0L
            val usedPercent = if (total > 0L) used.toDouble() * 100.0 / total else 0.0
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TOTAL CAPACITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(formatSize(total), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { (usedPercent / 100.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Row {
                        Column(Modifier.weight(1f)) { Text("Used", style = MaterialTheme.typography.labelSmall); Text(formatSize(used) + " · " + String.format(Locale.ROOT, "%.1f%%", usedPercent), fontWeight = FontWeight.SemiBold) }
                        Column(Modifier.weight(1f)) { Text("Free", style = MaterialTheme.typography.labelSmall); Text(formatSize(free), fontWeight = FontWeight.SemiBold) }
                    }
                    Text("System and reserved space are not included in the browsable-file scan; Android does not expose a reliable per-volume OS size here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (statistics == null) {
            EmptyState("Statistics unavailable", "This location needs permission or could not be scanned.", "Refresh", onRefresh)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetric("Files", statistics.scannedFiles.toString(), Modifier.weight(1f))
                StatMetric("Folders", statistics.scannedFolders.toString(), Modifier.weight(1f))
                StatMetric("Scanned size", formatSize(statistics.scannedBytes), Modifier.weight(1f))
            }
            val documentCategories = setOf(StorageCategory.PDF, StorageCategory.WORD, StorageCategory.SPREADSHEET, StorageCategory.PRESENTATION, StorageCategory.TEXT, StorageCategory.OTHER_DOCUMENTS)
            val documentFiles = statistics.categories.filter { it.category in documentCategories }
            val documentCount = documentFiles.sumOf { it.fileCount }
            val documentBytes = documentFiles.sumOf { it.bytes }
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("DOCUMENTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(documentCount.toString() + " files", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(formatSize(documentBytes) + " · " + String.format(Locale.ROOT, "%.1f%%", if (statistics.scannedBytes > 0L) documentBytes.toDouble() * 100.0 / statistics.scannedBytes else 0.0),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("FILE TYPE BREAKDOWN · LARGEST FIRST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            statistics.categories.filter { it.fileCount > 0 }.sortedByDescending { it.bytes }.forEach { item ->
                val percent = if (statistics.scannedBytes > 0L) item.bytes.toDouble() * 100.0 / statistics.scannedBytes else 0.0
                Card(Modifier.fillMaxWidth().clickable { onOpenCategory(item.category) }) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.category.label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(item.fileCount.toString() + " files", style = MaterialTheme.typography.bodySmall)
                            Text("  ›", color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(progress = { (percent / 100.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Text(formatSize(item.bytes) + " · " + String.format(Locale.ROOT, "%.1f%%", percent), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMetric("File types", statistics.categories.count { it.fileCount > 0 }.toString(), Modifier.weight(1f))
                StatMetric("Unreadable items", statistics.inaccessibleItems.toString(), Modifier.weight(1f))
                StatMetric("Coverage", if (statistics.truncated) "Partial" else "Complete", Modifier.weight(1f))
            }
            Text("LARGEST FILES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            statistics.files.sortedByDescending { it.sizeBytes }.take(10).forEach { item ->
                Row(Modifier.fillMaxWidth().clickable { openDocument(context, item.document, scope) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text(item.category.label + " · " + (item.document.parentFile?.name ?: locationName),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatSize(item.sizeBytes), style = MaterialTheme.typography.labelMedium)
                }
                Divider()
            }
            if (statistics.inaccessibleFolders > 0 || statistics.truncated) {
                Text("Scan limitations: ${statistics.inaccessibleFolders} inaccessible folder(s)" + if (statistics.truncated) "; scan stopped at the safety limit." else ".",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        if (locations.size > 1) {
            Text("OTHER STORAGE LOCATIONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            locations.filter { it.name != locationName }.forEach { location ->
                TextButton(onClick = { onOpenLocation(location) }) { Text(location.name + "  ›") }
            }
        }
    }
}

@Composable
private fun StatMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PropertyLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EmptyState(title: String, message: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("◈", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onAction) { Text(action) }
    }
}

private fun matchesFilter(doc: DocumentFile, filter: FilterMode): Boolean {
    if (filter == FilterMode.ALL) return true
    if (filter == FilterMode.FOLDERS) return doc.isDirectory
    if (doc.isDirectory) return false
    val mime = doc.type.orEmpty().lowercase(Locale.ROOT)
    val name = doc.name.orEmpty().lowercase(Locale.ROOT)
    return when (filter) {
        FilterMode.ALL -> true
        FilterMode.FOLDERS -> false
        FilterMode.FILES -> true
        FilterMode.IMAGES -> mime.startsWith("image/") || name.matches(Regex(".*\\.(png|jpe?g|gif|webp|heic|bmp)$"))
        FilterMode.VIDEOS -> mime.startsWith("video/") || name.matches(Regex(".*\\.(mp4|mkv|mov|avi|webm)$"))
        FilterMode.AUDIO -> mime.startsWith("audio/") || name.matches(Regex(".*\\.(mp3|wav|aac|flac|ogg|m4a)$"))
        FilterMode.DOCUMENTS -> mime.startsWith("text/") || mime == "application/pdf" || name.matches(Regex(".*\\.(doc|docx|odt|rtf|pdf|txt|md)$"))
        FilterMode.ARCHIVES -> name.matches(Regex(".*\\.(zip|rar|7z|tar|gz)$"))
    }
}

@Composable
private fun SplashPanel() {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("◈", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text(AppIdentity.NAME, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Text("YOUR FILES. YOUR PRIVACY. YOUR INTELLIGENCE.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator()
        }
    }
}

private fun fileType(doc: DocumentFile): String {
    if (doc.isDirectory) return "Folder"
    val mime = doc.type.orEmpty()
    return mime.substringAfter('/', doc.name?.substringAfterLast('.', "File") ?: "File").uppercase(Locale.ROOT)
}

private fun dateBucket(timestamp: Long): String {
    if (timestamp <= 0L) return "DATE UNKNOWN"
    val age = System.currentTimeMillis() - timestamp
    return when {
        age < 86400000L -> "TODAY"
        age < 604800000L -> "THIS WEEK"
        age < 2592000000L -> "THIS MONTH"
        else -> "OLDER"
    }
}

private fun openDocument(
    context: android.content.Context,
    document: DocumentFile,
    scope: CoroutineScope
) = launchExternalViewer(context, document, chooser = false, scope = scope)

private fun openWithDocument(
    context: android.content.Context,
    document: DocumentFile,
    scope: CoroutineScope
) = launchExternalViewer(context, document, chooser = true, scope = scope)

private fun launchExternalViewer(
    context: android.content.Context,
    document: DocumentFile,
    chooser: Boolean,
    scope: CoroutineScope
) {
    scope.launch {
        var stagedFile: java.io.File? = null
        try {
            val staged = withContext(Dispatchers.IO) {
                ExternalOpenStager.stage(context, document)
            }
            stagedFile = staged.file
            val targetIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(staged.uri, staged.mimeType)
                addCategory(Intent.CATEGORY_DEFAULT)
                clipData = android.content.ClipData.newUri(
                    context.contentResolver,
                    staged.displayName,
                    staged.uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val launchIntent = if (chooser) {
                Intent.createChooser(targetIntent, "Open with").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = targetIntent.clipData
                }
            } else {
                targetIntent
            }
            context.startActivity(launchIntent)
        } catch (cancelled: CancellationException) {
            stagedFile?.delete()
            throw cancelled
        } catch (exception: Exception) {
            stagedFile?.delete()
            Log.e("AkiFiles.OpenWith", "Unable to stage or launch external document", exception)
            val message = when (exception) {
                is ActivityNotFoundException ->
                    "No installed app can open this file type. Install a compatible app and try again."
                is SecurityException ->
                    "AKI FILES could not read this file. Reopen its folder or grant access, then try again."
                else ->
                    "AKI FILES could not prepare this file for an external app. Check that the file is accessible and try again."
            }
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.ROOT, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

@Composable
private fun StorageAnalysisPage(
    entries: List<DocumentFile>,
    onRefresh: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenFile: (DocumentFile) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val files = entries.filterNot { it.isDirectory }
    val folders = entries.filter { it.isDirectory }
    val bytes = files.sumOf { runCatching { it.length().coerceAtLeast(0L) }.getOrDefault(0L) }
    val typeStats = files.groupBy {
        it.type?.substringBefore('/')?.takeIf { type -> type.isNotBlank() }
            ?: it.name?.substringAfterLast('.', "other") ?: "other"
    }.map { (type, items) ->
        type to (items.size to items.sumOf { runCatching { it.length().coerceAtLeast(0L) }.getOrDefault(0L) })
    }.sortedByDescending { it.second.second }.take(12)
    val largestFiles = files.sortedByDescending { runCatching { it.length() }.getOrDefault(0L) }.take(10)
    val largestTypeBytes = typeStats.maxOfOrNull { it.second.second } ?: 0L
    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Current folder analysis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Figures describe the folder currently open in Storage, not a whole-device scan. Open Storage Home and choose Analyze for a complete accessible-location report.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnalysisMetric("Files", files.size.toString(), Modifier.weight(1f))
            AnalysisMetric("Folders", folders.size.toString(), Modifier.weight(1f))
            AnalysisMetric("Known size", android.text.format.Formatter.formatFileSize(context, bytes), Modifier.weight(1f))
        }
        Text("FILE TYPE CAPACITY · LARGEST FIRST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        if (typeStats.isEmpty()) {
            Text("No files in the current folder.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            typeStats.forEach { (type, stats) ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(type.uppercase(Locale.ROOT), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text(stats.first.toString() + " files")
                        }
                        LinearProgressIndicator(
                            progress = { if (largestTypeBytes > 0L) (stats.second.toDouble() / largestTypeBytes).toFloat().coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(android.text.format.Formatter.formatFileSize(context, stats.second) + " total",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text("LARGEST FILES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        if (largestFiles.isEmpty()) Text("No files to rank.")
        largestFiles.forEach { file ->
            Row(Modifier.fillMaxWidth().clickable { onOpenFile(file) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(file.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Text(file.type ?: fileType(file), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (file.lastModified() > 0L) java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified())) else "Date unknown",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(android.text.format.Formatter.formatFileSize(context, runCatching { file.length() }.getOrDefault(0L)),
                    style = MaterialTheme.typography.labelMedium)
            }
            Divider()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRefresh, modifier = Modifier.weight(1f)) { Text("Refresh analysis") }
            OutlinedButton(onClick = onOpenStorage, modifier = Modifier.weight(1f)) { Text("Open Storage") }
        }
    }
}
@Composable private fun AnalysisMetric(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier) { Column(Modifier.padding(10.dp)) { Text(label, style = MaterialTheme.typography.labelSmall); Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1) } } }
@Composable
private fun FileSharePage(
    selectedDocument: DocumentFile?,
    onChooseFile: () -> Unit,
    onShareWithAndroid: (DocumentFile) -> Unit,
    onClearSelection: () -> Unit,
    onOpenStorage: () -> Unit,
    contentPadding: PaddingValues
) {
    var page by rememberSaveable { mutableStateOf("WELCOME") }
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(14.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("AKI FILE SHARE", style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
        Text("Share workspace", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("WELCOME","SHARE","ANALYSIS","DEVICES").forEach { key ->
                FilterChip(selected=page==key, onClick={page=key}, label={Text(when(key) {
                    "WELCOME"->"Welcome"; "SHARE"->"File Share"; "ANALYSIS"->"Share analysis"; else->"Active devices"
                })})
            }
        }
        when(page) {
            "WELCOME" -> {
                Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("⇄", style=MaterialTheme.typography.displaySmall, color=MaterialTheme.colorScheme.primary)
                        Text("Send files with control", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("Select content inside AKI FILES, review it, then choose an available Android sharing app.",
                            color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick={page="SHARE"}, modifier=Modifier.fillMaxWidth()) { Text("Prepare a share") }
                    }
                }
                Text("No automatic sending. You review and confirm every handoff.", style=MaterialTheme.typography.bodySmall)
            }
            "SHARE" -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("Add files from AKI FILES", fontWeight=FontWeight.Bold)
                        Text("Use the built-in Storage browser. The separate Android file picker is not used for this workflow.",
                            style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick=onChooseFile, modifier=Modifier.fillMaxWidth()) { Text("Open AKI FILES browser") }
                    }
                }
                selectedDocument?.let { document ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text(document.name ?: "Selected item", fontWeight=FontWeight.SemiBold)
                            Text(if(document.isDirectory) "Folder" else document.type ?: "File",
                                style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick={onShareWithAndroid(document)}, modifier=Modifier.fillMaxWidth()) { Text("Continue to Android share") }
                            TextButton(onClick=onClearSelection) { Text("Remove selection") }
                        }
                    }
                } ?: Text("No item selected yet.")
                OutlinedButton(onClick=onOpenStorage, modifier=Modifier.fillMaxWidth()) { Text("Browse Storage") }
            }
            "ANALYSIS" -> {
                Text("SHARE ANALYSIS", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.primary)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text("Transfer statistics", fontWeight=FontWeight.Bold)
                        Text(if(selectedDocument==null) "Queue: 0 items" else "Queue: 1 selected item")
                        Text("Completed transfers and throughput will be shown when AKI FILES owns a transfer engine. Android chooser handoffs are not counted as completed transfers.",
                            style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            else -> {
                Text("ACTIVE DEVICES", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.primary)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        listOf("Bluetooth", "Wi-Fi / local network", "USB / other supported links").forEach {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(it, Modifier.weight(1f))
                                Text("Not connected", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text("Discovery, pairing and direct transfer are not enabled in this build. No devices are fabricated or scanned without consent.",
                            style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun shareDocumentWithAndroid(context: android.content.Context, document: DocumentFile) {
    try {
        val children = if (document.isDirectory) document.listFiles().filterNot { it.isDirectory } else listOf(document)
        if (children.isEmpty()) {
            android.widget.Toast.makeText(context, "This folder has no shareable files. Choose files inside it instead.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val uris = ArrayList(children.map { it.uri })
        val mimeTypes = children.mapNotNull { it.type }.distinct()
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply { type = children.first().type ?: "*/*"; putExtra(Intent.EXTRA_STREAM, uris.first()) }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = mimeTypes.singleOrNull() ?: "*/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris) }
        }.apply {
            clipData = android.content.ClipData.newUri(context.contentResolver, document.name ?: "Shared item", uris.first()).also { clip ->
                uris.drop(1).forEach { clip.addItem(android.content.ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share with Android apps"))
    } catch (error: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "No compatible sharing app is installed.", android.widget.Toast.LENGTH_LONG).show()
    } catch (error: SecurityException) {
        android.widget.Toast.makeText(context, "Android could not grant access to this item. Reopen its storage location and try again.", android.widget.Toast.LENGTH_LONG).show()
    } catch (error: Exception) {
        android.widget.Toast.makeText(context, "The selected item could not be prepared for sharing.", android.widget.Toast.LENGTH_LONG).show()
    }
}
@Composable
private fun AboutAkiFilesDialog(language: WelcomeLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val strings = AppStrings.forLanguage(language)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AkiModalHeader(title = AppStrings.forLanguage(language).about) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(AppIdentity.NAME, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(AppIdentity.TAGLINE, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(strings.text(AppCopyKey.ABOUT_DESCRIPTION))
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.text(AppCopyKey.ABOUT_DEVELOPED_BY), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Akefa Ayele Daka", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("+251916546488")
                        Text("akefadaka@gmail.com")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+251916546488")))
                                }.onFailure {
                                    android.widget.Toast.makeText(context, strings.text(AppCopyKey.DIALOG_NO_PHONE_APP), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }) { Text(strings.text(AppCopyKey.ABOUT_CALL)) }
                            OutlinedButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:akefadaka@gmail.com")))
                                }.onFailure {
                                    android.widget.Toast.makeText(context, strings.text(AppCopyKey.DIALOG_NO_EMAIL_APP), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }) { Text(strings.text(AppCopyKey.ABOUT_EMAIL)) }
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(strings.text(AppCopyKey.ABOUT_MEDIA_TITLE), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings.text(AppCopyKey.ABOUT_MEDIA_BODY))
                        Text(strings.text(AppCopyKey.ABOUT_MEDIA_CONSENT))
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(strings.text(AppCopyKey.ABOUT_PRIVACY_TITLE), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(strings.text(AppCopyKey.ABOUT_PRIVACY_BODY))
                    }
                }
                Text(strings.text(AppCopyKey.ABOUT_VERSION), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.text(AppCopyKey.ABOUT_CLOSE)) } }
    )
}

@Composable
private fun SettingsPage(viewMode: String, itemScale: String, sortMode: String, groupMode: String, filterMode: String, allFilesAccessGranted: Boolean,
    onViewMode: (String) -> Unit, onItemScale: (String) -> Unit, onSortMode: (String) -> Unit, onGroupMode: (String) -> Unit, onFilterMode: (String) -> Unit,
    onRequestAccess: () -> Unit, onAbout: () -> Unit, strings: AppStrings, contentPadding: PaddingValues) {
    var expanded by rememberSaveable { mutableStateOf("BROWSING") }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = listOf("BROWSING", "APPEARANCE", "ORGANIZATION", "SYSTEM", "ABOUT")
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(14.dp), verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Text("SYSTEM MANAGEMENT", style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
        Text("Settings", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold)
        groups.forEach { group ->
            Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(15.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { expanded=if(expanded==group) "" else group }, verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(when(group) { "BROWSING"->"File browsing"; "APPEARANCE"->"Appearance"; "ORGANIZATION"->"Organization"; "SYSTEM"->"Android & permissions"; else->"About AKI FILES" }, fontWeight=FontWeight.Bold)
                            Text(when(group) { "BROWSING"->"Default view and navigation"; "APPEARANCE"->"Density and item presentation"; "ORGANIZATION"->"Sorting, grouping and filters"; "SYSTEM"->if(allFilesAccessGranted) "Storage access available" else "Storage access limited"; else->"Application information" },
                                style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if(expanded==group) "−" else "+", color=MaterialTheme.colorScheme.primary, style=MaterialTheme.typography.titleLarge)
                    }
                    if(expanded==group) when(group) {
                        "BROWSING" -> SettingsDialogRow("Default view", viewMode) { dialog="VIEW" }
                        "APPEARANCE" -> SettingsDialogRow("Item size", itemScale) { dialog="SIZE" }
                        "ORGANIZATION" -> {
                            SettingsDialogRow("Sort order", sortMode) { dialog="SORT" }
                            SettingsDialogRow("Group items", groupMode) { dialog="GROUP" }
                            SettingsDialogRow("File filter", filterMode) { dialog="FILTER" }
                        }
                        "SYSTEM" -> {
                            Text(if(allFilesAccessGranted) "Full shared-storage access is granted." else "Android restricts shared-storage browsing until access is granted.",
                                style=MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick=onRequestAccess, modifier=Modifier.fillMaxWidth()) { Text("Manage Android storage access") }
                        }
                        "ABOUT" -> OutlinedButton(onClick=onAbout, modifier=Modifier.fillMaxWidth()) { Text(strings.about) }
                    }
                }
            }
        }
    }
    val options = when(dialog) {
        "VIEW" -> listOf("LIST","DETAILS","TILES","CONTENT")
        "SIZE" -> listOf("SMALL","MEDIUM","LARGE","EXTRA_LARGE")
        "SORT" -> listOf("NAME","TYPE","SIZE","MODIFIED")
        "GROUP" -> listOf("NONE","TYPE","DATE","FOLDERS")
        "FILTER" -> listOf("ALL","FOLDERS","FILES","IMAGES","VIDEOS","AUDIO","DOCUMENTS","ARCHIVES")
        else -> emptyList()
    }
    if(dialog!=null) AlertDialog(onDismissRequest={dialog=null},
        title={Text(when(dialog) { "VIEW"->"Default view"; "SIZE"->"Item size"; "SORT"->"Sort order"; "GROUP"->"Group items"; else->"File filter" })},
        text={Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
            options.forEach { option ->
                TextButton(onClick={
                    when(dialog) { "VIEW"->onViewMode(option); "SIZE"->onItemScale(option); "SORT"->onSortMode(option); "GROUP"->onGroupMode(option); "FILTER"->onFilterMode(option) }
                    dialog=null
                }, modifier=Modifier.fillMaxWidth()) { Text(strings.optionLabel(option), modifier=Modifier.fillMaxWidth()) }
            }
        }},
        confirmButton={TextButton(onClick={dialog=null}) { Text("Close") }})
}

@Composable
private fun SettingsDialogRow(label: String, value: String, onClick: () -> Unit) {
    OutlinedButton(onClick=onClick, modifier=Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f))
        Text(value, color=MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SettingsChoice(label: String, selected: String, options: List<String>, strings: AppStrings, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column { Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(strings.optionLabel(selected)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options.forEach { option -> DropdownMenuItem(text = { Text(strings.optionLabel(option)) }, onClick = { onSelect(option); expanded = false }) } }
    } }
}
@Composable
private fun HelpPage(onStorage: () -> Unit, onVault: () -> Unit, onSettings: () -> Unit, onShare: () -> Unit, strings: AppStrings, contentPadding: PaddingValues) {
    var section by rememberSaveable { mutableStateOf("TUTORIALS") }
    var faq by rememberSaveable { mutableStateOf(-1) }
    val faqs = listOf(
        "How do I browse a storage device?" to "Open Storage, choose a device and browse its folders. Some removable devices require access through Android's folder picker.",
        "Why are some folders unavailable?" to "Android protects app-private, system and restricted directories. AKI FILES only shows locations Android exposes and permissions you grant.",
        "How do I share a file?" to "Open File Share, choose Add files, browse inside AKI FILES and select the item. Review it before handing it to an Android sharing app.",
        "How does Vault protect files?" to "Vault access uses Android-backed key protection and device authentication. Keep your device credentials private.",
        "Why are Bluetooth and Wi-Fi devices not listed?" to "Nearby discovery and transfer need dedicated permission, pairing and transport implementations. They are not shown as active until those services exist."
    )
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(14.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("HELP & LEARNING", style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.Bold)
        Text("Learn AKI FILES", style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            FilterChip(selected=section=="TUTORIALS", onClick={section="TUTORIALS"}, label={Text("Tutorials")})
            FilterChip(selected=section=="FAQ", onClick={section="FAQ"}, label={Text("FAQ")})
            FilterChip(selected=section=="GUIDES", onClick={section="GUIDES"}, label={Text("Quick guides")})
        }
        when(section) {
            "TUTORIALS" -> {
                Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(15.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("▣  01 / STORAGE", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.primary)
                        Text("Find and manage your files", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                        Text("Choose a storage device, open folders, search, sort and use file actions. Android permissions control which locations are visible.",
                            style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick=onStorage, modifier=Modifier.fillMaxWidth()) { Text("Start Storage tutorial") }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text("02 / VAULT", fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.primary)
                        Text("Create a protected space and authenticate before opening it.")
                        OutlinedButton(onClick=onVault, modifier=Modifier.fillMaxWidth()) { Text("Explore Vault") }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text("03 / FILE SHARE", fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.primary)
                        Text("Select files in AKI FILES and review the Android handoff.")
                        OutlinedButton(onClick=onShare, modifier=Modifier.fillMaxWidth()) { Text("Explore File Share") }
                    }
                }
            }
            "FAQ" -> faqs.forEachIndexed { index, item ->
                Card(Modifier.fillMaxWidth().clickable { faq=if(faq==index) -1 else index }) {
                    Column(Modifier.padding(13.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(item.first, Modifier.weight(1f), fontWeight=FontWeight.SemiBold)
                            Text(if(faq==index) "−" else "+", color=MaterialTheme.colorScheme.primary)
                        }
                        if(faq==index) Text(item.second, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            else -> listOf("Storage & file operations" to onStorage, "Vault & authentication" to onVault,
                "File sharing" to onShare, "System settings & permissions" to onSettings).forEach { item ->
                OutlinedButton(onClick=item.second, modifier=Modifier.fillMaxWidth()) { Text(item.first) }
            }
        }
    }
}

@Composable private fun HelpEntry(title: String, description: String) { Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { Text(title, fontWeight = FontWeight.SemiBold); Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }