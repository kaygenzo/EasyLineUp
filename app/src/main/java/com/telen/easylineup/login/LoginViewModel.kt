/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.login

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.ImportFileReader
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.ImportData
import com.telen.easylineup.domain.usecases.ImportResult
import com.telen.easylineup.domain.usecases.exceptions.NoCurrentTeamException
import com.telen.easylineup.utils.UserPreferencesStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

sealed class LoginEvent
/**
 * @property fileName the picked file's display name, for the confirm/success sheets
 * @property exportBase the parsed (not yet applied) payload
 */
data class ImportPreviewReady(val fileName: String, val exportBase: ExportBase) : LoginEvent()
/**
 * @property result per-entity inserted/updated counts, for the success sheet
 */
data class ImportSuccessfulEvent(val result: ImportResult) : LoginEvent()
/** Why an import stopped, for the message: [kind] says at which step. */
data class ImportFailure(val kind: ImportFailureKind) : LoginEvent()

/**
 * The step an import failed at: the file couldn't be read as a backup of the app (not a backup,
 * damaged, or not openable), or it was read but writing it to the device didn't work.
 */
enum class ImportFailureKind { UNREADABLE_FILE, NOT_APPLIED }
/**
 * @property team
 */
data class GetTeamSuccess(val team: Team) : LoginEvent()
object GetTeamFailed : LoginEvent()

/**
 * The import flow's sheets and dialog, for the Activities that show them: kept here rather than
 * in the Activity, a rotation neither loses them nor starts the import over.
 *
 * @property fileName the picked file's display name
 * @property preview the parsed file waiting for the user's confirmation
 * @property result what an import done wrote, until the user dismisses it
 * @property failed the file can't be read, or importing it failed
 */
data class ImportUiState(
    val fileName: String = "",
    val preview: ExportBase? = null,
    val result: ImportResult? = null,
    val failure: ImportFailureKind? = null
)

/**
 * Reading and importing a file, for the Activities that show [importState], and for the settings,
 * which hold the import in their own state and follow [events].
 */
class LoginViewModel(
    private val getTeamUseCase: GetTeam,
    private val importDataUseCase: ImportData,
    private val importFileReader: ImportFileReader,
    private val dispatcherProvider: DispatcherProvider,
    private val preferences: UserPreferencesStore
) : ViewModel() {
    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    private val _importState = MutableStateFlow(ImportUiState())
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()
    private var fileOpened = false
    private var importJob: Job? = null

    private val _importOverwriteExisting = MutableStateFlow(false)

    /** The import sheet's "update what already exists" switch, as last left by the user. */
    val importOverwriteExisting: StateFlow<Boolean> = _importOverwriteExisting.asStateFlow()

    init {
        viewModelScope.launch {
            _importOverwriteExisting.value = withContext(dispatcherProvider.io()) {
                preferences.read().importOverwriteExisting
            }
        }
    }

    fun onImportOverwriteChanged(checked: Boolean) {
        preferences.setImportOverwriteExisting(checked)
        _importOverwriteExisting.value = checked
    }

    /** [peekImportFile] for a file the app was opened on: once, whatever recreates the Activity. */
    fun openImportFile(uri: Uri) {
        if (!fileOpened) {
            fileOpened = true
            peekImportFile(uri)
        }
    }

    /**
     * Parses the picked file into an [ExportBase] preview - no database writes yet, so the
     * confirm sheet can show real counts before [confirmImport] actually applies them.
     */
    fun peekImportFile(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(dispatcherProvider.io()) { importFileReader.read(uri.toString()) }
            }
                .onSuccess { exportBase ->
                    val displayName = importFileReader.queryDisplayName(uri.toString())
                    _importState.value = ImportUiState(displayName, preview = exportBase)
                    _events.send(ImportPreviewReady(displayName, exportBase))
                }
                .onFailure {
                    Timber.e(it)
                    val kind = ImportFailureKind.UNREADABLE_FILE
                    _importState.update { state -> state.copy(failure = kind) }
                    _events.send(ImportFailure(kind))
                }
        }
    }

    /** Ignored while one is running: a second import would report nothing new. */
    fun confirmImport(exportBase: ExportBase, updateIfExists: Boolean) {
        if (importJob?.isActive == true) {
            return
        }
        importJob = viewModelScope.launch {
            importDataUseCase(exportBase, updateIfExists)
                .onSuccess { result ->
                    _importState.update { it.copy(preview = null, result = result) }
                    _events.send(ImportSuccessfulEvent(result))
                }
                .onFailure {
                    Timber.e(it)
                    val kind = ImportFailureKind.NOT_APPLIED
                    _importState.update { state -> state.copy(failure = kind) }
                    _events.send(ImportFailure(kind))
                }
        }
    }

    fun onImportPreviewDismiss() {
        _importState.update { it.copy(preview = null) }
    }

    /** Then says, through [events], whether there is a team to show or one to create. */
    fun onImportResultDismiss() {
        if (_importState.value.result != null) {
            _importState.update { it.copy(result = null) }
            getMainTeam()
        }
    }

    fun onImportFailureDismiss() {
        _importState.update { it.copy(failure = null) }
    }

    fun getMainTeam() {
        viewModelScope.launch {
            getTeamUseCase()
                .onSuccess { _events.send(GetTeamSuccess(it)) }
                .onFailure {
                    if (it !is NoCurrentTeamException) {
                        Timber.e(it)
                    }
                    _events.send(GetTeamFailed)
                }
        }
    }
}
