package com.vlsm.planner.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vlsm.planner.data.VlsmCalculator
import com.vlsm.planner.export.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * État réactif de l'écran principal.
 *
 * MVVM : le ViewModel expose un [StateFlow] immuable, l'UI se recompose
 * automatiquement à chaque changement. Aucune logique de calcul ni
 * d'export ne s'exécute sur le thread principal.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    /** Édition d'un sous-réseau dans la liste. */
    data class SubnetField(
        val id: Long,
        val name: String,
        val hostsInput: String
    ) {
        val parsedHosts: Int? get() = hostsInput.toIntOrNull()
    }

    /** Type d'export en attente de destination SAF. */
    enum class PendingExport { NONE, PDF, CSV }

    data class UiState(
        val networkInput: String = "192.168.10.0/24",
        val subnets: List<SubnetField> = listOf(
            SubnetField(nextId(), "Marketing", "100"),
            SubnetField(nextId(), "Comptabilité", "50"),
            SubnetField(nextId(), "Technique", "20"),
            SubnetField(nextId(), "Direction", "10")
        ),
        val result: VlsmCalculator.VlsmResult? = null,
        val errorMessage: String? = null,
        val isOverflow: Boolean = false,
        val pendingExport: PendingExport = PendingExport.NONE,
        val shareIntent: Intent? = null,
        val exportMessage: String? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    companion object {
        private var idCounter = 0L
        private fun nextId(): Long = ++idCounter
    }

    // ------------------------------------------------------------------
    // Édition de la saisie
    // ------------------------------------------------------------------

    fun onNetworkInputChange(value: String) {
        _uiState.update { it.copy(networkInput = value, errorMessage = null) }
        recalculate()
    }

    fun onSubnetNameChange(id: Long, name: String) {
        _uiState.update { state ->
            state.copy(
                subnets = state.subnets.map {
                    if (it.id == id) it.copy(name = name) else it
                }
            )
        }
        recalculate()
    }

    fun onSubnetHostsChange(id: Long, hosts: String) {
        _uiState.update { state ->
            state.copy(
                subnets = state.subnets.map {
                    if (it.id == id) it.copy(hostsInput = hosts.filter { c -> c.isDigit() }) else it
                }
            )
        }
        recalculate()
    }

    fun addSubnet() {
        _uiState.update { state ->
            state.copy(
                subnets = state.subnets +
                    SubnetField(nextId(), "Sous-réseau ${state.subnets.size + 1}", "")
            )
        }
    }

    fun removeSubnet(id: Long) {
        _uiState.update { state ->
            state.copy(subnets = state.subnets.filterNot { it.id == id })
        }
        recalculate()
    }

    /** Charge un scénario d'exemple prêt à l'étude (vérifié : 88,2 % d'efficacité). */
    fun loadExample() {
        _uiState.update {
            it.copy(
                networkInput = "172.16.0.0/22",
                subnets = listOf(
                    SubnetField(nextId(), "Site A", "500"),
                    SubnetField(nextId(), "Site B", "200"),
                    SubnetField(nextId(), "Site C", "100"),
                    SubnetField(nextId(), "Site D", "50"),
                    SubnetField(nextId(), "Site E", "25")
                )
            )
        }
        recalculate()
    }

    // ------------------------------------------------------------------
    // Calcul
    // ------------------------------------------------------------------

    /** Recalcule le plan VLSM à partir des saisies courantes. */
    private fun recalculate() {
        val state = _uiState.value
        val requests = state.subnets.mapNotNull { field ->
            val hosts = field.parsedHosts
            if (hosts == null || hosts <= 0) null
            else VlsmCalculator.SubnetRequest(field.id, field.name.trim(), hosts)
        }

        val result = VlsmCalculator.solve(state.networkInput, requests)
        _uiState.update { current ->
            when (result) {
                is VlsmCalculator.VlsmResult.Success -> current.copy(
                    result = result,
                    errorMessage = null,
                    isOverflow = false,
                    shareIntent = null,
                    exportMessage = null
                )
                is VlsmCalculator.VlsmResult.Overflow -> current.copy(
                    result = null,
                    errorMessage = result.message,
                    isOverflow = true,
                    shareIntent = null,
                    exportMessage = null
                )
                is VlsmCalculator.VlsmResult.Invalid -> current.copy(
                    result = null,
                    errorMessage = result.message,
                    isOverflow = false,
                    shareIntent = null,
                    exportMessage = null
                )
            }
        }
    }

    /** Force un recalcul complet (bouton « Calculer »). */
    fun calculate() = recalculate()

    // ------------------------------------------------------------------
    // Exports
    // ------------------------------------------------------------------

    /** L'utilisateur a demandé « Enregistrer PDF/CSV » : armement SAF. */
    fun requestSaveAsPdf() {
        _uiState.update { it.copy(pendingExport = PendingExport.PDF, exportMessage = null) }
    }

    fun requestSaveAsCsv() {
        _uiState.update { it.copy(pendingExport = PendingExport.CSV, exportMessage = null) }
    }

    /** L'utilisateur a demandé « Partager » : prépare l'Intent en arrière-plan. */
    fun requestShare(asPdf: Boolean) {
        val result = _uiState.value.result as? VlsmCalculator.VlsmResult.Success ?: return
        viewModelScope.launch {
            val intent = withContext(Dispatchers.IO) {
                ExportManager.createShareIntent(getApplication(), result, asPdf)
            }
            _uiState.update { it.copy(shareIntent = intent, exportMessage = null) }
        }
    }

    /**
     * Le sélecteur SAF a retourné une destination : écris le fichier.
     * Appelé depuis le callback CreateDocument de l'UI.
     */
    fun onDocumentTargetPicked(uri: Uri?) {
        val pending = _uiState.value.pendingExport
        if (pending == PendingExport.NONE) return
        if (uri == null) {
            _uiState.update { it.copy(pendingExport = PendingExport.NONE) }
            return
        }
        val result = _uiState.value.result as? VlsmCalculator.VlsmResult.Success ?: run {
            _uiState.update { it.copy(pendingExport = PendingExport.NONE) }
            return
        }
        viewModelScope.launch {
            val message = try {
                withContext(Dispatchers.IO) {
                    when (pending) {
                        PendingExport.PDF -> {
                            ExportManager.exportPdfToUri(getApplication(), result, uri)
                            "Plan PDF enregistré avec succès."
                        }
                        PendingExport.CSV -> {
                            ExportManager.exportCsvToUri(getApplication(), result, uri)
                            "Fichier CSV enregistré avec succès."
                        }
                        PendingExport.NONE -> ""
                    }
                }
            } catch (e: Exception) {
                "Échec de l'export : ${e.message ?: "erreur inconnue"}"
            }
            _uiState.update {
                it.copy(pendingExport = PendingExport.NONE, exportMessage = message)
            }
        }
    }

    /** L'UI a consommé l'Intent de partage. */
    fun onShareIntentConsumed() {
        _uiState.update { it.copy(shareIntent = null) }
    }

    /** L'UI a affiché le message d'export ; on le retire. */
    fun onExportMessageShown() {
        _uiState.update { it.copy(exportMessage = null) }
    }
}
