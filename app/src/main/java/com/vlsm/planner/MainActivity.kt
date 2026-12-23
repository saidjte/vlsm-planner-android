package com.vlsm.planner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.vlsm.planner.ui.MainScreen
import com.vlsm.planner.ui.theme.VlsmTheme
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport
import androidx.activity.viewModels

/**
 * Point d'entrée unique. Héberge le ViewModel, branche les contrats SAF
 * (CreateDocument) pour l'enregistrement et le partage ACTION_SEND.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /**
     * Contrat SAF : lançé quand le ViewModel arme un export PDF/CSV.
     * Le type MIME et le nom par défaut dépendent du format demandé.
     */
    private val createDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument()) { uri ->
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
                                createDocument.launch("plan_vlsm.csv")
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
        startActivity(android.content.Intent.createChooser(intent, "Partager le plan VLSM"))
    }
}
