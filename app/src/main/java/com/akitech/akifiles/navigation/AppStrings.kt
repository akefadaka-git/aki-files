package com.akitech.akifiles.navigation

enum class AppCopyKey {
    SETTINGS_STORAGE, SETTINGS_DEFAULT_VIEW, SETTINGS_ITEM_SIZE, SETTINGS_SORT, SETTINGS_GROUP, SETTINGS_FILTER,
    SETTINGS_ANDROID_PERMISSIONS, SETTINGS_ACCESS_AVAILABLE, SETTINGS_ACCESS_LIMITED, SETTINGS_MANAGE_ACCESS,
    HELP_QUICK_GUIDE, HELP_BROWSE_TITLE, HELP_BROWSE_BODY, HELP_MANAGE_TITLE, HELP_MANAGE_BODY,
    HELP_VAULT_TITLE, HELP_VAULT_BODY, HELP_SHARE_TITLE, HELP_SHARE_BODY, HELP_ACCESS_TITLE, HELP_ACCESS_BODY,
    HELP_OPEN_STORAGE, HELP_OPEN_VAULT, HELP_OPEN_SHARE, HELP_OPEN_SETTINGS,
    VAULT_SECURE_TITLE, VAULT_UNLOCKED, VAULT_LOCKED_DESCRIPTION, VAULT_STATUS_UNLOCKED, VAULT_STATUS_LOCKED,
    VAULT_OVERVIEW, VAULT_SECURITY_SETTINGS, VAULT_PRIVATE_SPACE, VAULT_ITEMS_COUNT, VAULT_AUTH_REQUIRED,
    VAULT_OPEN_ITEMS, VAULT_ADD_FILES, VAULT_ENCRYPTING, VAULT_LOCK_NOW, VAULT_UNLOCK_ACTION,
    VAULT_LEGACY_TITLE, VAULT_LEGACY_BODY, VAULT_REVIEW_MIGRATE, VAULT_MIGRATING, VAULT_AUTHENTICATION,
    VAULT_AUTH_BODY, VAULT_NO_PASSWORD, VAULT_AUTO_LOCK, VAULT_AUTO_LOCK_BODY, VAULT_KEYSTORE_NOTE,
    VAULT_DATA_PROTECTION, VAULT_DATA_PROTECTION_BODY, VAULT_SECURE_FOLDER, VAULT_PRIVATE_NOTICE, VAULT_EMPTY,
    VAULT_EXPORT, VAULT_DELETE, VAULT_CLOSE, VAULT_LOCK,
    ABOUT_DESCRIPTION, ABOUT_DEVELOPED_BY, ABOUT_MEDIA_TITLE, ABOUT_MEDIA_BODY, ABOUT_MEDIA_CONSENT,
    ABOUT_PRIVACY_TITLE, ABOUT_PRIVACY_BODY, ABOUT_VERSION, ABOUT_CALL, ABOUT_EMAIL, ABOUT_CLOSE,
    DIALOG_NO_PHONE_APP, DIALOG_NO_EMAIL_APP,
    DIALOG_MIGRATE_TITLE, DIALOG_MIGRATE_BODY, DIALOG_MIGRATE_ACTION, DIALOG_MIGRATING,
    DIALOG_DELETE_SELECTED, DIALOG_DELETE_SELECTED_BODY, DIALOG_NEW_FOLDER, DIALOG_NEW_FILE,
    DIALOG_CHOOSE_FILE_TYPE, DIALOG_CREATE, DIALOG_RENAME_ITEM, DIALOG_NEW_NAME, DIALOG_SAVE,

    DIALOG_DELETE_ENCRYPTED, DIALOG_DELETE_ENCRYPTED_BODY, DIALOG_DELETE_SECURE, DIALOG_CANCEL, DIALOG_PROPERTIES,
    DIALOG_NAME, DIALOG_KIND, DIALOG_SIZE, DIALOG_MODIFIED, DIALOG_LOCATION, DIALOG_READ_WRITE,
    OPTION_LIST, OPTION_DETAILS, OPTION_TILES, OPTION_CONTENT, OPTION_SMALL, OPTION_MEDIUM, OPTION_LARGE,
    OPTION_EXTRA_LARGE, OPTION_NAME, OPTION_TYPE, OPTION_SIZE, OPTION_MODIFIED, OPTION_NONE, OPTION_DATE,
    OPTION_FOLDERS, OPTION_ALL, OPTION_FILES, OPTION_IMAGES, OPTION_VIDEOS, OPTION_AUDIO, OPTION_DOCUMENTS,
    OPTION_ARCHIVES, OPTION_FOLDERS_FIRST, OPTION_BY_TYPE
}


/**
 * Central application copy for the persistent shell.
 * Keep feature-page copy in this catalog as each feature is migrated to the
 * same language contract; do not infer language from the device locale.
 */
data class AppStrings private constructor(
    val dashboard: String,
    val storage: String,
    val analysis: String,
    val vault: String,
    val fileShare: String,
    val settings: String,
    val help: String,
    val about: String,
    val workspaceTagline: String,
    val privacyFooter: String,
    val openNavigation: String,
    val languageLabel: String,
    val englishLanguage: String,
    val amharicLanguage: String
) {

    fun destinationTitle(destination: AppDestination): String = when (destination) {
        AppDestination.DASHBOARD -> dashboard
        AppDestination.STORAGE -> storage
        AppDestination.ANALYSIS -> analysis
        AppDestination.VAULT -> vault
        AppDestination.FILE_SHARE -> fileShare
        AppDestination.SETTINGS -> settings
        AppDestination.HELP -> help
    }

    fun destinationDescription(destination: AppDestination): String = when (destination) {
        AppDestination.DASHBOARD -> if (this == Amharic) "የሥራ ቦታዎን አጠቃላይ ሁኔታ ይመልከቱ" else "Your workspace overview"
        AppDestination.STORAGE -> if (this == Amharic) "ፋይሎችንና አቃፊዎችን ያስሱ" else "Browse files and folders"
        AppDestination.ANALYSIS -> if (this == Amharic) "የማከማቻዎን ሁኔታ ይረዱ" else "Understand your storage"
        AppDestination.VAULT -> if (this == Amharic) "የግል ፋይሎችን ይጠብቁ" else "Protected private files"
        AppDestination.FILE_SHARE -> if (this == Amharic) "ፋይሎችን ይላኩና ይቀበሉ" else "Send and receive files"
        AppDestination.SETTINGS -> if (this == Amharic) "የመተግበሪያውን ተሞክሮ ያስተዳድሩ" else "Control your app experience"
        AppDestination.HELP -> if (this == Amharic) "መመሪያና ድጋፍ" else "Guides and support"
    }


    fun text(key: AppCopyKey): String {
        val am = this == Amharic
        return when (key) {
            AppCopyKey.SETTINGS_STORAGE -> if (am) "የማከማቻ ቅንብሮች" else "Storage preferences"
            AppCopyKey.SETTINGS_DEFAULT_VIEW -> if (am) "ነባሪ እይታ" else "Default view"
            AppCopyKey.SETTINGS_ITEM_SIZE -> if (am) "የንጥል መጠን" else "Item size"
            AppCopyKey.SETTINGS_SORT -> if (am) "ደርድር በ" else "Sort by"
            AppCopyKey.SETTINGS_GROUP -> if (am) "ቡድን በ" else "Group by"
            AppCopyKey.SETTINGS_FILTER -> if (am) "ማጣሪያ" else "Filter"
            AppCopyKey.SETTINGS_ANDROID_PERMISSIONS -> if (am) "የAndroid ፈቃዶች" else "Android permissions"
            AppCopyKey.SETTINGS_ACCESS_AVAILABLE -> if (am) "ሰፊ የማከማቻ መዳረሻ ይገኛል።" else "Broad shared-storage access is available."
            AppCopyKey.SETTINGS_ACCESS_LIMITED -> if (am) "ሰፊ መዳረሻ ጠፍቷል። በAndroid አቃፊ መምረጫ መዳረሻ አሁንም ሊሰራ ይችላል።" else "Broad access is off. Folder access may still work through Android's folder picker."
            AppCopyKey.SETTINGS_MANAGE_ACCESS -> if (am) "የማከማቻ መዳረሻን ያስተዳድሩ" else "Manage storage access"
            AppCopyKey.HELP_QUICK_GUIDE -> if (am) "ፈጣን መመሪያ" else "Quick guide"
            AppCopyKey.HELP_BROWSE_TITLE -> if (am) "ፋይሎችን ያስሱ" else "Browse files"
            AppCopyKey.HELP_BROWSE_BODY -> if (am) "ማከማቻን ይክፈቱ፣ ቦታ ይምረጡ፣ ከዚያ አቃፊን ይንኩ። ንጥልን ለመምረጥ ረጅም ጊዜ ይጫኑ።" else "Open Storage, choose a location, then tap a folder to enter it. Long-press an item to select it."
            AppCopyKey.HELP_MANAGE_TITLE -> if (am) "ፋይሎችን ያስተዳድሩ" else "Manage files"
            AppCopyKey.HELP_MANAGE_BODY -> if (am) "እይታ፣ ደርድር፣ ማጣሪያ እና ቡድን ይጠቀሙ። የተመረጡ ንጥሎችን መቅዳት፣ ማንቀሳቀስ፣ ማጋራት፣ እንደገና መሰየም ወይም መሰረዝ ይችላሉ።" else "Use View, Sort, Filter and Group. Selected items can be copied, moved, shared, renamed or deleted when the provider permits."
            AppCopyKey.HELP_VAULT_TITLE -> if (am) "የግል ንጥሎችን ይጠብቁ" else "Protect private items"
            AppCopyKey.HELP_VAULT_BODY -> if (am) "የተመሰጠሩ ንጥሎችን ከማስገባት ወይም ከማስተዳደር በፊት ካዝናን ይክፈቱና የመሣሪያ ማረጋገጫን ያጠናቅቁ።" else "Open Vault and complete device authentication before importing or managing encrypted items."
            AppCopyKey.HELP_SHARE_TITLE -> if (am) "ፋይሎችን ያጋሩ" else "Share files"
            AppCopyKey.HELP_SHARE_BODY -> if (am) "በፋይል ማጋራት ውስጥ ፋይል ይምረጡ። የAndroid ማጋሪያ ምናሌ ይከፈታል፤ መድረሻውን የመተግበሪያው ይቆጣጠራል።" else "Choose a file in File Share to open Android's share sheet. The destination app controls delivery."
            AppCopyKey.HELP_ACCESS_TITLE -> if (am) "የማከማቻ መዳረሻ" else "Storage access"
            AppCopyKey.HELP_ACCESS_BODY -> if (am) "Android አቃፊ መምረጥ ወይም ልዩ ፈቃድ ሊጠይቅ ይችላል። ፈቃድ ከተሰረዘ ቦታውን እንደገና ይምረጡ።" else "Android may require folder selection or special access. If permission is revoked, select the location again."
            AppCopyKey.HELP_OPEN_STORAGE -> if (am) "ማከማቻን ክፈት" else "Open Storage"
            AppCopyKey.HELP_OPEN_VAULT -> if (am) "ካዝናን ክፈት" else "Open Vault"
            AppCopyKey.HELP_OPEN_SHARE -> if (am) "ፋይል ማጋራትን ክፈት" else "Open File Share"
            AppCopyKey.HELP_OPEN_SETTINGS -> if (am) "ቅንብሮችን ክፈት" else "Open Settings"
            AppCopyKey.VAULT_SECURE_TITLE -> if (am) "ደህንነቱ የተጠበቀ ካዝና" else "Secure Vault"
            AppCopyKey.VAULT_UNLOCKED -> if (am) "ካዝናው ለዚህ የፊት ለፊት ክፍለ ጊዜ ተከፍቷል።" else "Vault is unlocked for this foreground session."
            AppCopyKey.VAULT_LOCKED_DESCRIPTION -> if (am) "በAndroid መሣሪያ ማረጋገጫ የሚጠበቅ የግል የተመሰጠረ ቦታ።" else "A private, encrypted space protected by Android device authentication."
            AppCopyKey.VAULT_STATUS_UNLOCKED -> if (am) "ተከፍቷል" else "UNLOCKED"
            AppCopyKey.VAULT_STATUS_LOCKED -> if (am) "ተቆልፏል" else "LOCKED"
            AppCopyKey.VAULT_OVERVIEW -> if (am) "አጠቃላይ እይታ" else "Overview"
            AppCopyKey.VAULT_SECURITY_SETTINGS -> if (am) "ደህንነት እና ቅንብሮች" else "Security & settings"
            AppCopyKey.VAULT_PRIVATE_SPACE -> if (am) "የግል ቦታዎ" else "Your private space"
            AppCopyKey.VAULT_ITEMS_COUNT -> if (am) "$" + "{count} የተመሰጠሩ ንጥሎች በካዝና ውስጥ ተቀምጠዋል።" else "$" + "{count} encrypted item(s) are stored in the Vault."
            AppCopyKey.VAULT_AUTH_REQUIRED -> if (am) "የተመሰጠሩ ንጥሎችን ለማየት፣ ለማስገባት፣ ለማውጣት ወይም ለማስተዳደር በመጀመሪያ ያረጋግጡ።" else "Authenticate before viewing, importing, exporting or managing encrypted items."
            AppCopyKey.VAULT_OPEN_ITEMS -> if (am) "የካዝና ንጥሎችን ክፈት" else "Open Vault items"
            AppCopyKey.VAULT_ADD_FILES -> if (am) "ፋይሎችን ወደ ካዝና ጨምር" else "Add files to Vault"
            AppCopyKey.VAULT_ENCRYPTING -> if (am) "የተመረጡ ፋይሎችን በመመስጠር ላይ…" else "Encrypting selected files…"
            AppCopyKey.VAULT_LOCK_NOW -> if (am) "ካዝናን አሁን ቆልፍ" else "Lock Vault now"
            AppCopyKey.VAULT_UNLOCK_ACTION -> if (am) "በባዮሜትሪክ ወይም በመሣሪያ PIN / የይለፍ ቃል ክፈት" else "Unlock with biometrics or device PIN / password"
            AppCopyKey.VAULT_LEGACY_TITLE -> if (am) "የቀድሞ የካዝና ውሂብ ተገኝቷል" else "Legacy Vault data detected"
            AppCopyKey.VAULT_LEGACY_BODY -> if (am) "ያሉትን የተመሰጠሩ ንጥሎች ወደ አሁኑ የተጠበቀ ማከማቻ ቅርጸት ያዛውሩ። ማዛወሩ በደህና ካልተጠናቀቀ የመጀመሪያው ውሂብ ይጠበቃል።" else "Migrate existing encrypted items to the current protected storage format. Original data is retained if migration cannot be completed safely."
            AppCopyKey.VAULT_REVIEW_MIGRATE -> if (am) "ገምግምና አዛውር" else "Review and migrate"
            AppCopyKey.VAULT_MIGRATING -> if (am) "ማዛወር በሂደት ላይ…" else "Migration in progress…"
            AppCopyKey.VAULT_AUTHENTICATION -> if (am) "ማረጋገጫ" else "Authentication"
            AppCopyKey.VAULT_AUTH_BODY -> if (am) "መክፈት የAndroid BiometricPromptን ይጠቀማል፤ በሚደገፍበት ጊዜ የመሣሪያ ምስክርነትን ያቀርባል።" else "Unlock uses Android BiometricPrompt where supported, with the device credential option."
            AppCopyKey.VAULT_NO_PASSWORD -> if (am) "AKI FILES የተለየ የካዝና የይለፍ ቃል አያስቀምጥም ወይም የAndroid ማረጋገጫን አያልፍም።" else "AKI FILES does not store a separate Vault password or bypass Android authentication."
            AppCopyKey.VAULT_AUTO_LOCK -> if (am) "ራስ-ሰር መቆለፍ" else "Automatic locking"
            AppCopyKey.VAULT_AUTO_LOCK_BODY -> if (am) "ካዝናው ክፍት ሳለ ከዚህ ጊዜ በኋላ ይቆለፋል። AKI FILESን ሲወጡ ወዲያውኑ ይቆለፋል።" else "Lock after this period while the Vault is open. Leaving AKI FILES locks the Vault immediately."
            AppCopyKey.VAULT_KEYSTORE_NOTE -> if (am) "የመተግበሪያው ጊዜ ማስተካከያ የAndroid Keystore የማረጋገጫ ጊዜን አያራዝምም።" else "The in-app timeout never extends the Android Keystore authentication window."
            AppCopyKey.VAULT_DATA_PROTECTION -> if (am) "የውሂብ ጥበቃ" else "Data protection"
            AppCopyKey.VAULT_DATA_PROTECTION_BODY -> if (am) "የካዝና ፋይሎች በማይወጣ የAndroid Keystore ቁልፍ ይመሰጠራሉ። ማረጋገጫ ወይም ቁልፍ ካልተገኘ ካዝናው ተዘግቶ የተመሰጠረውን ውሂብ ይጠብቃል።" else "Vault files remain encrypted with a non-exportable Android Keystore key. If authentication or key access fails, the Vault fails closed and preserves encrypted data."
            AppCopyKey.VAULT_SECURE_FOLDER -> if (am) "ደህንነቱ የተጠበቀ አቃፊ" else "Secure Folder"
            AppCopyKey.VAULT_PRIVATE_NOTICE -> if (am) "የተመሰጠሩ ንጥሎች በመተግበሪያው የግል ማከማቻ ውስጥ ይቆያሉ። ስሞች ከካዝና ውጭ አይታዩም።" else "Encrypted items stay inside app-private storage. Names are intentionally not exposed outside the vault."
            AppCopyKey.VAULT_EMPTY -> if (am) "ገና የተመሰጠሩ ንጥሎች የሉም።" else "No encrypted items yet."
            AppCopyKey.VAULT_EXPORT -> if (am) "ወደ ውጭ ላክ" else "Export"
            AppCopyKey.VAULT_DELETE -> if (am) "ሰርዝ" else "Delete"
            AppCopyKey.VAULT_CLOSE -> if (am) "ዝጋ" else "Close"
            AppCopyKey.VAULT_LOCK -> if (am) "ካዝናን ቆልፍ" else "Lock vault"
            AppCopyKey.ABOUT_DESCRIPTION -> if (am) "ለማከማቻ፣ ለፋይል አስተዳደር፣ ለደህንነቱ የተጠበቀ ካዝና እና ለሚዲያ የተዘጋጀ ግላዊነትን ቅድሚያ የሚሰጥ የፋይል ሥራ ቦታ።" else "A private-first file workspace for storage, file management, secure Vault access and intelligent media experiences."
            AppCopyKey.ABOUT_DEVELOPED_BY -> if (am) "የተሰራው በ" else "DEVELOPED BY"
            AppCopyKey.ABOUT_MEDIA_TITLE -> if (am) "AKI ሚዲያ ማጫወቻ" else "AKI MEDIA PLAYER"
            AppCopyKey.ABOUT_MEDIA_BODY -> if (am) "ለምስሎች፣ ለእንቅስቃሴ ምስሎች፣ ለቪዲዮ እና ለድምጽ የጋራ ከመስመር ውጭ የሚሰራ የሚዲያ ተሞክሮ። የሚዲያ ኮር ለAKI FILES እና ለወደፊቱ ራሱን የቻለ AKI Media Player እየተዘጋጀ ነው።" else "A shared, offline-first media experience for images, animated images, video and audio. The media core is being designed for both AKI FILES integration and a future standalone AKI Media Player app."
            AppCopyKey.ABOUT_MEDIA_CONSENT -> if (am) "ማጫወትና ማየት በአካባቢያዊ ሁኔታ ይቆያሉ። አማራጭ AI እገዛ የተለየ ሲሆን ፈቃድ ያለውን IROKA ግንኙነት መጠቀም አለበት።" else "Playback and viewing remain local. Optional AI assistance is separate and must use an authorized, consent-based IROKA connection."
            AppCopyKey.ABOUT_PRIVACY_TITLE -> if (am) "ግላዊነት እና ደህንነት" else "PRIVACY & SECURITY"
            AppCopyKey.ABOUT_PRIVACY_BODY -> if (am) "የማከማቻ መዳረሻ የAndroid ፈቃዶችንና በተጠቃሚ የተመረጡ ቦታዎችን ይከተላል። የካዝና ይዘት የግል ሆኖ ይቆያል፤ በነባሪነት ወደ ይፋዊ ሚዲያ መዝገብ፣ ቋሚ ተራ ወይም AI ጥያቄ አይገባም።" else "Storage access follows Android permissions and user-selected locations. Vault content remains private and is not included in public media indexing, persistent queues or AI requests by default."
            AppCopyKey.ABOUT_VERSION -> if (am) "ስሪት 0.1.0  •  Aki Tech PLC" else "Version 0.1.0  •  Aki Tech PLC"
            AppCopyKey.ABOUT_CALL -> if (am) "ደውል" else "Call"
            AppCopyKey.ABOUT_EMAIL -> if (am) "ኢሜይል" else "Email"
            AppCopyKey.ABOUT_CLOSE -> if (am) "ዝጋ" else "Close"
            AppCopyKey.DIALOG_NO_PHONE_APP -> if (am) "የስልክ መተግበሪያ አልተገኘም።" else "No phone app is available."
            AppCopyKey.DIALOG_NO_EMAIL_APP -> if (am) "የኢሜይል መተግበሪያ አልተገኘም።" else "No email app is available."
            AppCopyKey.DIALOG_MIGRATE_TITLE -> if (am) "ያሉትን የካዝና ንጥሎች ያዛውሩ?" else "Migrate existing vault items?"
            AppCopyKey.DIALOG_MIGRATE_BODY -> if (am) "እያንዳንዱ የቀድሞ ንጥል ይረጋገጣል፣ እንደገና ይመሰጠራል እና ይረጋገጣል። ማዛወሩ ከተቋረጠ የመጀመሪያው የተመሰጠረ ውሂብ ይጠበቃል።" else "Each legacy item will be authenticated, re-encrypted and verified. Original encrypted data is preserved if migration is interrupted."
            AppCopyKey.DIALOG_MIGRATE_ACTION -> if (am) "በደህና አዛውር" else "Migrate securely"
            AppCopyKey.DIALOG_MIGRATING -> if (am) "በማዛወር ላይ…" else "Migrating…"
            AppCopyKey.DIALOG_DELETE_SELECTED -> if (am) "የተመረጡትን ንጥሎች ይሰርዙ?" else "Delete selected items?"
            AppCopyKey.DIALOG_DELETE_SELECTED_BODY -> if (am) "የተመረጡትን {count} ንጥሎች እንዲሰርዝ የማከማቻ አቅራቢውን ይጠይቁ። ይህ ሊመለስ አይችልም።" else "Ask the selected storage provider to delete {count} item(s). This may not be undoable."
            AppCopyKey.DIALOG_NEW_FOLDER -> if (am) "አዲስ አቃፊ" else "New folder"
            AppCopyKey.DIALOG_NEW_FILE -> if (am) "አዲስ ፋይል" else "New file"
            AppCopyKey.DIALOG_CHOOSE_FILE_TYPE -> if (am) "የፋይል ዓይነት ይምረጡ" else "Choose file type"
            AppCopyKey.DIALOG_CREATE -> if (am) "ፍጠር" else "Create"
            AppCopyKey.DIALOG_RENAME_ITEM -> if (am) "ንጥሉን እንደገና ሰይም" else "Rename item"
            AppCopyKey.DIALOG_NEW_NAME -> if (am) "አዲስ ስም" else "New name"
            AppCopyKey.DIALOG_SAVE -> if (am) "አስቀምጥ" else "Save"
            AppCopyKey.DIALOG_DELETE_ENCRYPTED -> if (am) "የተመሰጠረውን ንጥል ይሰርዙ?" else "Delete encrypted item?"
            AppCopyKey.DIALOG_DELETE_ENCRYPTED_BODY -> if (am) "ከትክክለኛ ማረጋገጫ በኋላ የተመረጠው የተመሰጠረ ንጥል በቋሚነት ይወገዳል።" else "This permanently removes the selected encrypted item after a valid authentication check."
            AppCopyKey.DIALOG_DELETE_SECURE -> if (am) "በደህንነት ሰርዝ" else "Delete securely"
            AppCopyKey.DIALOG_CANCEL -> if (am) "ሰርዝ" else "Cancel"
            AppCopyKey.DIALOG_PROPERTIES -> if (am) "ባህሪያት" else "Properties"
            AppCopyKey.DIALOG_NAME -> if (am) "ስም" else "Name"
            AppCopyKey.DIALOG_KIND -> if (am) "ዓይነት" else "Kind"
            AppCopyKey.DIALOG_SIZE -> if (am) "መጠን" else "Size"
            AppCopyKey.DIALOG_MODIFIED -> if (am) "የተሻሻለበት" else "Modified"
            AppCopyKey.DIALOG_LOCATION -> if (am) "ቦታ" else "Location"
            AppCopyKey.DIALOG_READ_WRITE -> if (am) "ማንበብ / መጻፍ" else "Readable / writable"
            AppCopyKey.OPTION_LIST -> if (am) "ዝርዝር" else "List"
            AppCopyKey.OPTION_DETAILS -> if (am) "ዝርዝር መረጃ" else "Details"
            AppCopyKey.OPTION_TILES -> if (am) "ሰቆች" else "Tiles"
            AppCopyKey.OPTION_CONTENT -> if (am) "ይዘት" else "Content"
            AppCopyKey.OPTION_SMALL -> if (am) "ትንሽ" else "Small"
            AppCopyKey.OPTION_MEDIUM -> if (am) "መካከለኛ" else "Medium"
            AppCopyKey.OPTION_LARGE -> if (am) "ትልቅ" else "Large"
            AppCopyKey.OPTION_EXTRA_LARGE -> if (am) "እጅግ ትልቅ" else "Extra large"
            AppCopyKey.OPTION_NAME -> if (am) "ስም" else "Name"
            AppCopyKey.OPTION_TYPE -> if (am) "ዓይነት" else "Type"
            AppCopyKey.OPTION_SIZE -> if (am) "መጠን" else "Size"
            AppCopyKey.OPTION_MODIFIED -> if (am) "የተሻሻለበት" else "Modified"
            AppCopyKey.OPTION_NONE -> if (am) "ምንም" else "None"
            AppCopyKey.OPTION_DATE -> if (am) "ቀን" else "Date"
            AppCopyKey.OPTION_FOLDERS -> if (am) "አቃፊዎች" else "Folders"
            AppCopyKey.OPTION_ALL -> if (am) "ሁሉም ንጥሎች" else "All items"
            AppCopyKey.OPTION_FILES -> if (am) "ፋይሎች" else "Files"
            AppCopyKey.OPTION_IMAGES -> if (am) "ምስሎች" else "Images"
            AppCopyKey.OPTION_VIDEOS -> if (am) "ቪዲዮዎች" else "Videos"
            AppCopyKey.OPTION_AUDIO -> if (am) "ድምጽ" else "Audio"
            AppCopyKey.OPTION_DOCUMENTS -> if (am) "ሰነዶች" else "Documents"
            AppCopyKey.OPTION_ARCHIVES -> if (am) "ማህደሮች" else "Archives"
            AppCopyKey.OPTION_FOLDERS_FIRST -> if (am) "አቃፊዎች መጀመሪያ" else "Folders first"
            AppCopyKey.OPTION_BY_TYPE -> if (am) "በዓይነት" else "File type"
        }
    }

    fun optionLabel(value: String): String {
        val key = when (value) {
            "LIST" -> AppCopyKey.OPTION_LIST
            "DETAILS" -> AppCopyKey.OPTION_DETAILS
            "TILES" -> AppCopyKey.OPTION_TILES
            "CONTENT" -> AppCopyKey.OPTION_CONTENT
            "SMALL" -> AppCopyKey.OPTION_SMALL
            "MEDIUM" -> AppCopyKey.OPTION_MEDIUM
            "LARGE" -> AppCopyKey.OPTION_LARGE
            "EXTRA_LARGE" -> AppCopyKey.OPTION_EXTRA_LARGE
            "NAME" -> AppCopyKey.OPTION_NAME
            "TYPE" -> AppCopyKey.OPTION_TYPE
            "SIZE" -> AppCopyKey.OPTION_SIZE
            "MODIFIED" -> AppCopyKey.OPTION_MODIFIED
            "NONE" -> AppCopyKey.OPTION_NONE
            "DATE" -> AppCopyKey.OPTION_DATE
            "FOLDERS" -> AppCopyKey.OPTION_FOLDERS
            "ALL" -> AppCopyKey.OPTION_ALL
            "FILES" -> AppCopyKey.OPTION_FILES
            "IMAGES" -> AppCopyKey.OPTION_IMAGES
            "VIDEOS" -> AppCopyKey.OPTION_VIDEOS
            "AUDIO" -> AppCopyKey.OPTION_AUDIO
            "DOCUMENTS" -> AppCopyKey.OPTION_DOCUMENTS
            "ARCHIVES" -> AppCopyKey.OPTION_ARCHIVES
            else -> null
        }
        return key?.let { text(it) }
            ?: value.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }

    companion object {
        val Amharic = AppStrings(
            dashboard = "ዳሽቦርድ",
            storage = "ማከማቻ",
            analysis = "ትንተና",
            vault = "ካዝና",
            fileShare = "ፋይል ማጋራት",
            settings = "ቅንብሮች",
            help = "እገዛ",
            about = "ስለ AKI FILES",
            workspaceTagline = "የግልነት ቅድሚያ የሚሰጥ የፋይል ሥራ ቦታ",
            privacyFooter = "በመሣሪያዎ ላይ ብቻ · ግላዊነት በንድፍ",
            openNavigation = "የአሰሳ ምናሌን ክፈት",
            languageLabel = "ቋንቋ",
            englishLanguage = "English",
            amharicLanguage = "አማርኛ"
        )

        val English = AppStrings(
            dashboard = "Dashboard",
            storage = "Storage",
            analysis = "Analysis",
            vault = "Vault",
            fileShare = "File Share",
            settings = "Settings",
            help = "Help",
            about = "About AKI FILES",
            workspaceTagline = "Private-first file workspace",
            privacyFooter = "LOCAL-FIRST · PRIVATE BY DESIGN",
            openNavigation = "Open navigation",
            languageLabel = "Language",
            englishLanguage = "English",
            amharicLanguage = "Amharic"
        )

        fun forLanguage(language: WelcomeLanguage): AppStrings =
            if (language == WelcomeLanguage.AMHARIC) Amharic else English
    }
}
