/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.telen.easylineup.compose.ErrorDialog
import com.telen.easylineup.compose.ImportConfirmSheet
import com.telen.easylineup.compose.ImportSuccessSheet
import com.telen.easylineup.domain.model.export.toDataCounts
import com.telen.easylineup.login.GetTeamFailed
import com.telen.easylineup.login.GetTeamSuccess
import com.telen.easylineup.login.ImportFailure
import com.telen.easylineup.login.ImportFailureKind
import com.telen.easylineup.login.ImportPreviewReady
import com.telen.easylineup.login.ImportSuccessfulEvent
import com.telen.easylineup.login.LoginViewModel
import com.telen.easylineup.team.createTeam.TeamCreationActivity
import com.telen.easylineup.utils.AnalyticsTracker
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.androidx.viewmodel.ext.android.viewModel

abstract class BaseImportActivity : BaseActivity() {
    private val analytics: AnalyticsTracker by lazy { get() }
    protected val viewModel by viewModel<LoginViewModel>()

    private val openFile = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::peekImportFile) }

    private val createTeam = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) launchHome() else onTeamCreationCancelled()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect {
                    when (it) {
                        is ImportSuccessfulEvent -> analytics.importData()

                        // Shown by ImportSheets, from the ViewModel's own state.
                        is ImportPreviewReady, is ImportFailure -> Unit

                        is GetTeamSuccess -> {
                            // the file contains at least one main team
                            launchHome()
                        }

                        GetTeamFailed -> {
                            // no main team selected, let's create new one
                            launchTeamCreation()
                        }
                    }
                }
            }
        }
    }

    /**
     * Renders the import confirm/success sheets from the shared [LoginViewModel.importState] - a
     * sibling to call inside each subclass's own `setContent {}`, so both the cold-start
     * file-open flow and the Welcome screen's "Import an existing team" show the exact same
     * confirmation regardless of how they got here.
     *
     * No preview of its own: it only wires that state into [ImportConfirmSheet],
     * [ImportSuccessSheet] and [ErrorDialog], which have theirs.
     */
    @Composable
    protected fun ImportSheets(onCancelled: () -> Unit = {}, onFailureDismissed: () -> Unit = {}) {
        val state by viewModel.importState.collectAsStateWithLifecycle()
        val overwriteExisting by viewModel.importOverwriteExisting.collectAsStateWithLifecycle()
        state.preview?.let { exportBase ->
            ImportConfirmSheet(
                fileName = state.fileName,
                counts = exportBase.toDataCounts(),
                overwriteExisting = overwriteExisting,
                onOverwriteChanged = viewModel::onImportOverwriteChanged,
                onDismiss = {
                    viewModel.onImportPreviewDismiss()
                    onCancelled()
                },
                onConfirm = {
                    analytics.onClick("click_import_data_confirm")
                    viewModel.confirmImport(exportBase, overwriteExisting)
                }
            )
        }

        state.result?.let { result ->
            ImportSuccessSheet(
                fileName = state.fileName,
                result = result,
                onDismiss = viewModel::onImportResultDismiss
            )
        }

        state.failure?.let { kind ->
            ErrorDialog(
                title = stringResource(R.string.settings_import_error_title),
                message = stringResource(
                    when (kind) {
                        ImportFailureKind.UNREADABLE_FILE ->
                            R.string.settings_import_error_unreadable_file
                        ImportFailureKind.NOT_APPLIED -> R.string.settings_import_error_message
                    }
                ),
                onDismiss = {
                    viewModel.onImportFailureDismiss()
                    onFailureDismissed()
                }
            )
        }
    }

    protected fun importDataFromBrowser() {
        openFile.launch(IMPORT_MIME_TYPES)
    }

    protected fun launchTeamCreation() {
        analytics.startTutorial(true)
        createTeam.launch(Intent(this, TeamCreationActivity::class.java))
    }

    /** Called once [TeamCreationActivity] was left without a team; stays here by default. */
    protected open fun onTeamCreationCancelled() {}

    /** Back to the Home already open, if there is one, rather than a second one over it. */
    protected fun launchHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    companion object {
        /**
         * The export archive, and what mail and messaging apps hand an attachment over as - an
         * archive or an older plain .elu file - which the file picker may only know it by.
         */
        val IMPORT_MIME_TYPES = arrayOf("application/zip", "application/octet-stream")
    }
}
