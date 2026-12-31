package com.vlsm.planner

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.vlsm.planner.ui.MainScreen
import com.vlsm.planner.ui.theme.VlsmTheme
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport

/**
 * Point d'entrée unique. Héberge le ViewModel, branche les contrats SAF
 * (CreateDocument) pour l'enregistrement et le partage ACTION_SEND.
 *
 * AppCompatActivity : active le backport « langue par application »
 * d'AppCompat (setApplicationLocales) sous Android 8-12 ; sur Android 13+
 * la langue se règle aussi depuis les paramètres système.
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    /**
     * Contrat SAF : lancé quand le ViewModel arme un export PDF/CSV.
     * Le constructeur typé restreint le sélecteur au bon format.
     */
    private val createDocument =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/pdf")
        ) { uri ->
            viewModel.onDocumentTargetPicked(uri)
        }

    private val createCsvDocument =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->
            viewModel.onDocumentTargetPicked(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fond aurora dessiné de bord à bord (barres système transparentes).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Recréation (ex. changement de langue) : retraduit les résultats
        // en conservant les saisies de l'utilisateur.
        viewModel.refreshForLocale()
        setContent {
            val state by viewModel.uiState.collectAsState()
            VlsmTheme(glassIntensity = state.glassIntensity) {
                MainScreen(
                    viewModel = viewModel,
                    onCreateDocument = { pending ->
                        when (pending) {
                            PendingExport.PDF ->
                                createDocument.launch("plan_vlsm.pdf")
                            PendingExport.CSV ->
                                createCsvDocument.launch("plan_vlsm.csv")
                            PendingExport.NONE -> Unit
                        }
                    },
                    onShareFile = { intent -> shareFile(intent) }
                )
            }
        }
    }

    /** Ouvre le menu de partage système pour le fichier exporté. */
    private fun shareFile(intent: android.content.Intent) {
        startActivity(
            android.content.Intent.createChooser(
                intent,
                getString(R.string.share_chooser_title)
            )
        )
    }
}
