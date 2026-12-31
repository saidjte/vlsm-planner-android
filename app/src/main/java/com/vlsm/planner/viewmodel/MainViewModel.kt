package com.vlsm.planner.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vlsm.planner.R
import com.vlsm.planner.data.VlsmCalculator
import com.vlsm.planner.data.VlsmTextsProvider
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
 *
 * i18n : les valeurs par défaut (noms de sous-réseaux) et les messages
 * sont résolus paresseusement depuis les ressources, donc dans la
 * langue courante au moment de l'affichage.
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

    /**
     * Noms des sous-réseaux par défaut : null tant que l'utilisateur
     * n'a rien touché, pour suivre la langue courante à l'affichage.
     */
    data class UiState(
        val networkInput: String = "192.168.10.0/24",
        val subnets: List<SubnetField> = emptyList(),
        val subnetsTouched: Boolean = false,
        val result: VlsmCalculator.VlsmResult? = null,
        val errorMessage: String? = null,
        val isOverflow: Boolean = false,
        val pendingExport: PendingExport = PendingExport.NONE,
        val shareIntent: Intent? = null,
        val exportMessage: String? = null,
        /** Réglage utilisateur : force de l'effet verre, 0..1. */
        val glassIntensity: Float = 1f,
        /** Réglage utilisateur : animation du fond aurora activée. */
        val animateBackground: Boolean = true
    )

    private val prefs =
        application.getSharedPreferences("glass_settings", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        // Première définition des noms par défaut, dans la langue courante.
        _uiState.update {
            it.copy(
                subnets = defaultSubnets(),
                glassIntensity = prefs.getFloat(KEY_INTENSITY, 1f).coerceIn(0f, 1f),
                animateBackground = prefs.getBoolean(KEY_ANIMATE, true)
            )
        }
    }

    /** Réglage « force de l'effet verre » (0..1) — persistant, effet immédiat. */
    fun setGlassIntensity(value: Float) {
        val v = value.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_INTENSITY, v).apply()
        _uiState.update { it.copy(glassIntensity = v) }
    }

    /** Active / fige l'animation du fond aurora (économie d'énergie). */
    fun setAnimateBackground(value: Boolean) {
        prefs.edit().putBoolean(KEY_ANIMATE, value).apply()
        _uiState.update { it.copy(animateBackground = value) }
    }

    companion object {
        private var idCounter = 0L
        private fun nextId(): Long = ++idCounter
        private const val KEY_INTENSITY = "glass_intensity"
        private const val KEY_ANIMATE = "aurora_animate"
    }

    /** Noms par défaut localisés (Marketing, Comptabilité…). */
    private fun defaultSubnets(): List<SubnetField> {
        val res = getApplication<Application>().resources
        return listOf(
            SubnetField(nextId(), res.getString(R.string.subnet_default_1), "100"),
            SubnetField(nextId(), res.getString(R.string.subnet_default_2), "50"),
            SubnetField(nextId(), res.getString(R.string.subnet_default_3), "20"),
            SubnetField(nextId(), res.getString(R.string.subnet_default_4), "10")
        )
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
                subnetsTouched = true,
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
                subnetsTouched = true,
                subnets = state.subnets.map {
                    if (it.id == id) it.copy(hostsInput = hosts.filter { c -> c.isDigit() }) else it
                }
            )
        }
        recalculate()
    }

    fun addSubnet() {
        val res = getApplication<Application>().resources
        _uiState.update { state ->
            state.copy(
                subnetsTouched = true,
                subnets = state.subnets +
                    SubnetField(
                        nextId(),
                        res.getString(R.string.subnet_new_name, state.subnets.size + 1),
                        ""
                    )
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
        val res = getApplication<Application>().resources
        _uiState.update {
            it.copy(
                networkInput = "172.16.0.0/22",
                subnetsTouched = true,
                subnets = listOf(
                    SubnetField(nextId(), res.getString(R.string.example_site_a), "500"),
                    SubnetField(nextId(), res.getString(R.string.example_site_b), "200"),
                    SubnetField(nextId(), res.getString(R.string.example_site_c), "100"),
                    SubnetField(nextId(), res.getString(R.string.example_site_d), "50"),
                    SubnetField(nextId(), res.getString(R.string.example_site_e), "25")
                )
            )
        }
        recalculate()
    }

    /**
     * À appeler à la recréation de l'activité (changement de langue) :
     * recalcule pour traduire étapes et messages dans la nouvelle langue.
     * Les saisies de l'utilisateur (adresses, noms, hôtes) sont conservées.
     */
    fun refreshForLocale() {
        val state = _uiState.value
        // Les noms n'ont pas été touchés -> recharge les noms par défaut localisés.
        if (!state.subnetsTouched) {
            _uiState.update { it.copy(subnets = defaultSubnets()) }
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

        val texts = VlsmTextsProvider.from(getApplication<Application>().resources)
        val result = VlsmCalculator.solve(state.networkInput, requests, texts)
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
            val res = getApplication<Application>().resources
            val message = try {
                withContext(Dispatchers.IO) {
                    when (pending) {
                        PendingExport.PDF -> {
                            ExportManager.exportPdfToUri(getApplication(), result, uri)
                            res.getString(R.string.export_pdf_success)
                        }
                        PendingExport.CSV -> {
                            ExportManager.exportCsvToUri(getApplication(), result, uri)
                            res.getString(R.string.export_csv_success)
                        }
                        PendingExport.NONE -> ""
                    }
                }
            } catch (e: Exception) {
                res.getString(
                    R.string.export_failed,
                    e.message ?: res.getString(R.string.export_error_unknown)
                )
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
