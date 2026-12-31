package eu.hansolo.android.scorepost

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.hansolo.android.scorepost.core.CanvasFormat
import eu.hansolo.android.scorepost.core.FontName
import eu.hansolo.android.scorepost.core.ImportNames
import eu.hansolo.android.scorepost.core.addFont
import eu.hansolo.android.scorepost.core.SavedLook
import eu.hansolo.android.scorepost.core.StyleHistory
import eu.hansolo.android.scorepost.core.StyleSnapshot
import eu.hansolo.android.scorepost.core.captureLook
import eu.hansolo.android.scorepost.core.restoreStyle
import eu.hansolo.android.scorepost.core.savedLooksOf
import eu.hansolo.android.scorepost.core.savedLooks
import eu.hansolo.android.scorepost.core.setSavedLooks
import eu.hansolo.android.scorepost.core.itemGroups
import eu.hansolo.android.scorepost.core.setItemGroups
import eu.hansolo.android.scorepost.core.itemGroupsOf
import eu.hansolo.android.scorepost.core.styleSnapshot
import eu.hansolo.android.scorepost.core.addSponsor
import eu.hansolo.android.scorepost.core.ImportResult
import eu.hansolo.android.scorepost.core.Orientation
import eu.hansolo.android.scorepost.core.OverlayEntry
import eu.hansolo.android.scorepost.core.PostKind
import eu.hansolo.android.scorepost.core.addOverlay
import eu.hansolo.android.scorepost.core.updateOverlay
import eu.hansolo.android.scorepost.core.useOverlay
import eu.hansolo.android.scorepost.core.LeagueEntry
import eu.hansolo.android.scorepost.core.Library
import eu.hansolo.android.scorepost.core.LibraryImport
import eu.hansolo.android.scorepost.core.PackageException
import eu.hansolo.android.scorepost.core.ScorePostPackage
import java.io.File
import java.util.UUID
import eu.hansolo.android.scorepost.core.addIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LibraryStore(File(application.filesDir, "library").apply { mkdirs() })
    private val preferences: SharedPreferences = application.getSharedPreferences("scorepost", Context.MODE_PRIVATE)
    private val lock = Mutex()

    /** null while loading, or when the stored library cannot be read. */
    var library: Library? by mutableStateOf(null)
        private set
    var message: String? by mutableStateOf(null)
    var pendingImport: ScorePostPackage? by mutableStateOf(null)
    var activeLeagueId: String? by mutableStateOf(preferences.getString("activeLeague", null))
        private set

    val activeLeague: LeagueEntry?
        get() {
            val leagues: List<LeagueEntry> = library?.manifest?.leagues?.sortedBy { it.sortOrder }.orEmpty()
            return leagues.find { it.id == activeLeagueId } ?: leagues.firstOrNull()
        }

    init {
        viewModelScope.launch {
            try {
                library = withContext(Dispatchers.IO) { adoptDeviceSettings(store.load()) }
            } catch (e: Exception) {
                message = "The stored library cannot be read: ${e.message}"
            }
        }
    }

    /**
     * Before 0.46 saved looks and item groups were kept on this device only. They are now settings of their league,
     * as on iOS, so they travel in a package.
     */
    private fun adoptDeviceSettings(loaded: Library): Library {
        val editor: SharedPreferences = getApplication<Application>().getSharedPreferences("editor", Context.MODE_PRIVATE)
        val moved: MutableList<Pair<SharedPreferences, String>> = mutableListOf()
        var result: Library = loaded
        loaded.manifest.leagues.forEach { league ->
            val looksKey = "savedLooks.${league.id}"
            preferences.getString(looksKey, null)?.let { text: String ->
                if (result.savedLooks(league.id).isEmpty()) result = result.setSavedLooks(league.id, savedLooksOf(text))
                moved.add(preferences to looksKey)
            }
            PostKind.entries.forEach { kind: PostKind ->
                val groupKey = "groups.${league.id}.${kind.key}"
                editor.getString(groupKey, null)?.let { text: String ->
                    if (result.itemGroups(league.id, kind).isEmpty()) result = result.setItemGroups(league.id, kind, itemGroupsOf(text))
                    moved.add(editor to groupKey)
                }
            }
        }
        if (moved.isNotEmpty()) {
            store.save(result)
            moved.forEach { (place: SharedPreferences, key: String) -> place.edit().remove(key).apply() }
        }
        return result
    }

    fun logoFile(name: String): File = store.file(name)

    fun selectLeague(id: String) {
        activeLeagueId = id
        preferences.edit().putString("activeLeague", id).apply()
    }

    fun addLeague(name: String) {
        val id: String = UUID.randomUUID().toString().uppercase()
        change { it.addLeague(id, name) }
        selectLeague(id)
    }

    fun renameLeague(id: String, name: String) = change { it.renameLeague(id, name) }

    /** Also removes the photos kept for this league. */
    fun deleteLeague(id: String) {
        File(getApplication<Application>().filesDir, "photos").listFiles()
            ?.filter { it.name.startsWith("$id.") }
            ?.forEach { it.delete() }
        change { it.deleteLeague(id) }
    }

    /** Also removes the Game Day photo kept for this home team. */
    fun deleteTeam(leagueId: String, teamId: String) {
        gameDayPhoto(leagueId, teamId).delete()
        change { it.deleteTeam(leagueId, teamId) }
    }

    fun moveTeam(fromId: String, toId: String, teamId: String) {
        gameDayPhoto(fromId, teamId).renameTo(gameDayPhoto(toId, teamId))
        change { it.moveTeam(fromId, toId, teamId) }
    }

    private fun gameDayPhoto(leagueId: String, teamId: String): File =
        File(getApplication<Application>().filesDir, "photos/$leagueId.${PostKind.GAME_DAY.key}.$teamId")

    fun removeLogo(leagueId: String, teamId: String) = change { it.removeLogo(leagueId, teamId) }

    fun setLeagueIcon(leagueId: String, uri: Uri?) = mutate { current ->
        val data: ByteArray? = uri?.let { LogoProcessor.normalizedPng(getApplication<Application>().contentResolver, it) }
        val fileName: String? = data?.let { "${UUID.randomUUID()}.png" }
        val next: Library = current.setLeagueIcon(leagueId, fileName)
        store.save(next, if (fileName != null) mapOf(fileName to data) else emptyMap())
        next
    }

    fun chooseTeams(leagueId: String, home: String?, away: String?) = change { it.chooseTeams(leagueId, home, away) }

    fun saveTeam(leagueId: String, teamId: String?, name: String, city: String, logo: Uri?) = mutate { current ->
        val data: ByteArray? = logo?.let { LogoProcessor.normalizedPng(getApplication<Application>().contentResolver, it) }
        val fileName: String? = data?.let { "${UUID.randomUUID()}.png" }
        val next: Library = current.putTeam(leagueId, teamId ?: UUID.randomUUID().toString(), name, city, fileName)
        val newFiles: Map<String, ByteArray> = if (fileName != null) mapOf(fileName to data) else emptyMap()
        store.save(next, newFiles)
        next
    }

    fun openPackage(uri: Uri) {
        viewModelScope.launch {
            try {
                pendingImport = withContext(Dispatchers.IO) {
                    val data: ByteArray = getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw PackageException(PackageException.Reason.DAMAGED)
                    ScorePostPackage.read(data)
                }
            } catch (e: Exception) {
                message = e.message ?: "Could not read the file."
            } catch (e: OutOfMemoryError) {
                message = "The package is too large for this device."
            }
        }
    }

    fun applyImport(overwrite: Boolean) {
        val pack: ScorePostPackage = pendingImport ?: return
        pendingImport = null
        // The editor is back on screen before the import is stored: its fields start over afterwards, so they
        // do not keep the old texts and write them over the imported ones
        mutate(after = { restores++ }) { current ->
            history.clear()
            val result: ImportResult = LibraryImport(current, pack, overwrite, store::read).run()
            store.save(result.library, result.newFiles)
            message = result.report.text()
            result.library
        }
    }

    /** What goes into the next exported package. */
    var exportChoice: ExportChoice? = null

    /** Writes the chosen part of the library to the file the user chose. */
    fun exportPackage(uri: Uri) {
        viewModelScope.launch {
            lock.withLock {
                val whole: Library = library ?: return@withLock
                val current: Library = exportChoice?.let { whole.only(it.leagues, it.overlays, it.sponsors, it.fonts) } ?: whole
                val resolver: ContentResolver = getApplication<Application>().contentResolver
                message = try {
                    withContext(Dispatchers.IO) {
                        val data: ByteArray = current.toPackage(store::read).toBytes()
                        checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(data) }
                    }
                    "Package exported."
                } catch (e: Exception) {
                    discard(resolver, uri)
                    "Export failed: ${e.message}"
                } catch (e: OutOfMemoryError) {
                    discard(resolver, uri)
                    "The library is too large to export on this device."
                }
            }
        }
    }

    /** Removes the empty or partial file left by a failed export. */
    private fun discard(resolver: ContentResolver, uri: Uri) {
        try {
            DocumentsContract.deleteDocument(resolver, uri)
        } catch (e: Exception) {
            // Some providers cannot delete; the message already says that the export failed
        }
    }

    private val history = StyleHistory()
    private var historyVersion: Int by mutableStateOf(0)

    /** Counts up with every undo, redo and import, so text fields take over the stored texts. */
    var restores: Int by mutableStateOf(0)
        private set

    /** A change from the Post screen; changes of the look can be undone. */
    fun edit(layoutChange: (Library) -> Library) = mutate { current ->
        val next: Library = layoutChange(current)
        store.save(next)
        val league: String? = activeLeague?.id
        if (league != null) {
            // A deleted overlay or icon takes its file with it, so nothing before that can be brought back
            if (next.manifest.overlays != current.manifest.overlays || next.manifest.icons != current.manifest.icons) {
                history.clear()
            } else if (next.styleSnapshot(league) != current.styleSnapshot(league)) {
                history.note(league, current.styleSnapshot(league), SystemClock.elapsedRealtime())
            }
            historyVersion++
        }
        next
    }

    fun canUndo(leagueId: String): Boolean = historyVersion >= 0 && history.canUndo(leagueId)
    fun canRedo(leagueId: String): Boolean = historyVersion >= 0 && history.canRedo(leagueId)
    fun undo(leagueId: String) = travel(leagueId) { current -> history.undo(leagueId, current) }
    fun redo(leagueId: String) = travel(leagueId) { current -> history.redo(leagueId, current) }

    private fun travel(leagueId: String, step: (StyleSnapshot) -> StyleSnapshot?) {
        var moved = false
        mutate(after = { if (moved) restores++ }) { current ->
            val snapshot: StyleSnapshot? = step(current.styleSnapshot(leagueId))
            historyVersion++
            if (snapshot == null) return@mutate current
            moved = true
            current.restoreStyle(leagueId, snapshot).also { store.save(it) }
        }
    }

    /* Saved looks belong to their league and travel in a package */

    fun savedLooks(leagueId: String): List<SavedLook> = library?.savedLooks(leagueId).orEmpty()

    fun saveLook(leagueId: String, kind: PostKind, name: String) {
        val id: String = UUID.randomUUID().toString().uppercase()
        change { current: Library ->
            val entry: SavedLook = current.captureLook(leagueId, kind, name, id) ?: return@change current
            current.setSavedLooks(leagueId, current.savedLooks(leagueId) + entry)
        }
    }

    fun deleteLook(leagueId: String, id: String) = change { current: Library ->
        current.setSavedLooks(leagueId, current.savedLooks(leagueId).filterNot { it.id == id })
    }

    /** An overlay being imported ([data] set) or edited. */
    var overlayDraft: OverlayDraft? by mutableStateOf<OverlayDraft?>(null)

    fun openOverlay(uri: Uri) {
        viewModelScope.launch {
            try {
                overlayDraft = withContext(Dispatchers.IO) { OverlayDraft.read(getApplication<Application>().contentResolver, uri) }
            } catch (e: Exception) {
                message = e.message ?: "Could not read the image."
            } catch (e: OutOfMemoryError) {
                message = "The image is too large for this device."
            }
        }
    }

    fun editOverlay(entry: OverlayEntry) {
        val name: String = library?.fileName(entry.file) ?: return
        viewModelScope.launch {
            val stored: Pair<Bitmap, BooleanArray>? = withContext(Dispatchers.IO) {
                OverlayDraft.preview(store.file(name))?.let { it to OverlayDraft.opaqueGrid(it) }
            }
            val preview: Bitmap? = stored?.first
            val format: CanvasFormat = CanvasFormat.of(entry.format) ?: CanvasFormat.PORTRAIT_4X5
            val orientation: Orientation = Orientation.of(entry.orientation) ?: Orientation.HORIZONTAL
            if (preview == null) message = "The overlay image cannot be read."
            else overlayDraft = OverlayDraft(entry.id, null, preview, entry.name, format, orientation, entry.box, stored.second)
        }
    }

    /** Stores the draft. A new overlay is used right away for the post it was imported from. */
    fun saveOverlay(draft: OverlayDraft, leagueId: String, kind: PostKind,
                    follow: (Library, Library) -> Library = { _, next -> next }) {
        overlayDraft = null
        mutate { current ->
            history.clear()
            val data: ByteArray? = draft.data
            if (data == null) {
                current.updateOverlay(draft.id, draft.name, draft.format, draft.orientation, draft.box).also { store.save(it) }
            } else {
                val fileName = "${UUID.randomUUID()}.png"
                val next: Library = current.addOverlay(draft.id, draft.name, draft.format, draft.orientation, draft.box, fileName)
                    .useOverlay(leagueId, kind, draft.id)
                    .let { follow(current, it) }
                store.save(next, mapOf(fileName to data))
                next
            }
        }
    }

    /** Stores an overlay that was imported or edited in the library, without using it for a post. */
    fun addOverlayToLibrary(draft: OverlayDraft) {
        overlayDraft = null
        val data: ByteArray? = draft.data
        mutate { current ->
            history.clear()
            if (data == null) {
                current.updateOverlay(draft.id, draft.name, draft.format, draft.orientation, draft.box).also { store.save(it) }
            } else {
                val fileName = "${UUID.randomUUID()}.png"
                val next: Library = current.addOverlay(draft.id, draft.name, draft.format, draft.orientation, draft.box, fileName)
                store.save(next, mapOf(fileName to data))
                next
            }
        }
    }

    /* Several files at once, as on iOS. Pictures from the gallery are numbered, files give their name. */

    fun importTeams(leagueId: String, uris: List<Uri>, fromGallery: Boolean) = importAll(
        uris, { it.manifest.leagues.find { league -> league.id == leagueId }?.teams?.size ?: 0 }
    ) { current, uri, index, count ->
        val data: ByteArray = LogoProcessor.normalizedPng(getApplication<Application>().contentResolver, uri)
        val name: String = importName(uri, "Team", count, index, fromGallery)
        val fileName = "${UUID.randomUUID()}.png"
        current.putTeam(leagueId, UUID.randomUUID().toString(), name, "", fileName) to (fileName to data)
    }

    fun importSponsors(uris: List<Uri>, fromGallery: Boolean) = importAll(uris, { it.manifest.sponsors.size }) { current, uri, index, count ->
        val data: ByteArray = LogoProcessor.trimmedPng(getApplication<Application>().contentResolver, uri)
        val name: String = importName(uri, "Sponsor", count, index, fromGallery)
        val fileName = "${UUID.randomUUID()}.png"
        current.addSponsor(UUID.randomUUID().toString().uppercase(), name, fileName) to (fileName to data)
    }

    fun importIcons(uris: List<Uri>, fromGallery: Boolean) = importAll(uris, { it.manifest.icons.orEmpty().size }) { current, uri, index, count ->
        val data: ByteArray = LogoProcessor.iconPng(getApplication<Application>().contentResolver, uri)
        val name: String = importName(uri, "Icon", count, index, fromGallery)
        val fileName = "${UUID.randomUUID()}.png"
        current.addIcon(UUID.randomUUID().toString().uppercase(), name, fileName) to (fileName to data)
    }

    /** One overlay opens the dialog; several are stored with the area found in each. */
    fun importOverlays(uris: List<Uri>, fromGallery: Boolean) {
        if (uris.size == 1) {
            openOverlay(uris.first())
            return
        }
        importAll(uris, { it.manifest.overlays.size }, clearHistory = true) { current, uri, index, count ->
            val draft: OverlayDraft = OverlayDraft.read(getApplication<Application>().contentResolver, uri)
            val name: String = if (fromGallery) ImportNames.numbered("Overlay", count, index) else draft.name
            val fileName = "${UUID.randomUUID()}.png"
            val data: ByteArray = checkNotNull(draft.data)
            current.addOverlay(draft.id, name, draft.format, draft.orientation, draft.box, fileName) to (fileName to data)
        }
    }

    /** [work] adds one file; a file that fails is counted and the others are still imported. */
    private fun importAll(uris: List<Uri>, existing: (Library) -> Int, clearHistory: Boolean = false,
                          work: (Library, Uri, Int, Int) -> Pair<Library, Pair<String, ByteArray>>) {
        if (uris.isEmpty()) return
        mutate { current ->
            if (clearHistory) history.clear()
            val before: Int = current.files.size
            val count: Int = existing(current)
            var next: Library = current
            val files: MutableMap<String, ByteArray> = mutableMapOf()
            val failures: MutableList<String> = mutableListOf()
            uris.forEachIndexed { index: Int, uri: Uri ->
                try {
                    val (changed: Library, file: Pair<String, ByteArray>) = work(next, uri, index, count)
                    next = changed
                    files[file.first] = file.second
                } catch (e: Exception) {
                    failures.add(e.message ?: "")
                } catch (e: OutOfMemoryError) {
                    failures.add("The image is too large for this device.")
                }
            }
            if (next.files.size != before || files.isNotEmpty()) store.save(next, files)
            if (failures.isNotEmpty()) {
                message = "${failures.size} file(s) could not be imported." +
                          if (uris.size == 1 && failures.first().isNotEmpty()) " ${failures.first()}" else ""
            }
            next
        }
    }

    private fun displayName(uri: Uri): String? =
        getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun importName(uri: Uri, kind: String, count: Int, index: Int, fromGallery: Boolean): String =
        if (fromGallery) ImportNames.numbered(kind, count, index)
        else ImportNames.fromFile(displayName(uri), ImportNames.numbered(kind, count, index))

    /** Copies a TrueType or OpenType font into the library. */
    fun importFont(uri: Uri) = importFonts(listOf(uri))

    fun importFonts(uris: List<Uri>) = mutate { current ->
        var next: Library = current
        val names: MutableList<String> = mutableListOf()
        val failures: MutableList<String> = mutableListOf()
        uris.forEach { uri: Uri ->
            try {
                val added: Pair<Library, String> = addFontFile(next, uri)
                next = added.first
                names.add(added.second)
            } catch (e: Exception) {
                failures.add(e.message ?: "That did not work.")
            }
        }
        message = when {
            failures.isEmpty() && names.size == 1 -> "Font ${names.first()} imported."
            failures.isEmpty()                    -> "${names.size} fonts imported."
            uris.size == 1                        -> failures.first()
            else                                  -> "${names.size} fonts imported, ${failures.size} could not be imported."
        }
        next
    }

    private fun addFontFile(current: Library, uri: Uri): Pair<Library, String> {
        val resolver: ContentResolver = getApplication<Application>().contentResolver
        val fileName: String = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "font.ttf"
        val extension: String = fileName.substringAfterLast('.', "").lowercase()
        require(extension == "ttf" || extension == "otf") { "A font must be a .ttf or .otf file." }
        val data: ByteArray = checkNotNull(resolver.openInputStream(uri)) { "Could not open the file." }.use { it.readBytes() }
        val name: String = requireNotNull(FontName.postScript(data)) { "This font has no usable name." }

        val temporary = File(getApplication<Application>().cacheDir, "import.$extension")
        temporary.writeBytes(data)
        val typeface: Typeface? = Typeface.Builder(temporary).build()
        temporary.delete()
        requireNotNull(typeface) { "Android cannot read this font." }

        val storedName = "${UUID.randomUUID()}.$extension"
        val next: Library = current.addFont(fileName, storedName)
        store.save(next, mapOf(storedName to data))
        return next to name
    }

    private fun change(edit: (Library) -> Library) = mutate { current -> edit(current).also { store.save(it) } }

    /** One change at a time, off the main thread. */
    private fun mutate(after: () -> Unit = {}, work: (Library) -> Library) {
        viewModelScope.launch {
            lock.withLock {
                val current: Library = library ?: return@withLock
                try {
                    library = withContext(Dispatchers.IO) { work(current) }
                    after()
                } catch (e: Exception) {
                    message = e.message ?: "That did not work."
                }
            }
        }
    }
}
