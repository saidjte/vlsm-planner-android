package com.vlsm.planner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.vlsm.planner.ui.MainScreen
import com.vlsm.planner.ui.theme.VlsmTheme
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport

/**
 * Point d'entrée unique. Héberge le ViewModel, branche les contrats SAF
 * (CreateDocument) pour l'enregistrement et le partage ACTION_SEND.
 * Les langues suivent la configuration système ou par application
 * (locales_config.xml, Android 13+).
 */
class MainActivity : ComponentActivity() {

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
        setContent {
            VlsmTheme {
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
