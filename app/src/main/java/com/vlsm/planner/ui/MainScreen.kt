package com.vlsm.planner.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vlsm.planner.R
import com.vlsm.planner.data.VlsmCalculator
import com.vlsm.planner.ui.theme.*
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport

/**
 * Écran principal : saisie du réseau, liste des sous-réseaux, résultats,
 * explication pédagogique et actions d'export.
 * i18n : toutes les chaînes proviennent de stringResource(), donc
 * suivent la langue système ou par application (arabe inclus, RTL).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onCreateDocument: (PendingExport) -> Unit,
    onShareFile: (android.content.Intent) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Snackbar : confirmation d'export ou message d'erreur
    val exportMessage = state.exportMessage
    LaunchedEffect(exportMessage) {
        if (exportMessage != null) {
            snackbarHostState.showSnackbar(exportMessage)
            viewModel.onExportMessageShown()
        }
    }

    // Intent de partage prêt -> lancer le sélecteur système
    val shareIntent = state.shareIntent
    LaunchedEffect(shareIntent) {
        shareIntent?.let {
            onShareFile(it)
            viewModel.onShareIntentConsumed()
        }
    }

    // Export PDF/CSV armé -> ouvrir le sélecteur de fichiers SAF
    val pendingExport = state.pendingExport
    LaunchedEffect(pendingExport) {
        if (pendingExport != PendingExport.NONE) {
            onCreateDocument(pendingExport)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.calculate() },
                icon = { Icon(Icons.Filled.Calculate, contentDescription = null) },
                text = { Text(stringResource(R.string.action_calculate)) },
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp)
        ) {
            item { NetworkInputCard(state, viewModel) }

            item {
                SubnetListCard(state, viewModel)
            }

            state.errorMessage?.let { message ->
                item {
                    if (state.isOverflow) {
                        OverflowBanner(message)
                    } else {
                        ErrorBanner(message)
                    }
                }
            }

            (state.result as? VlsmCalculator.VlsmResult.Success)?.let { result ->
                item { EfficiencyCard(result) }
                item { ResultsCard(result) }
                item { StepsCard(result) }
                item { ExportCard(state, viewModel, onCreateDocument) }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Carte 1 — Réseau de départ
// ----------------------------------------------------------------------

@Composable
private fun NetworkInputCard(state: MainViewModel.UiState, viewModel: MainViewModel) {
    SectionCard(
        title = stringResource(R.string.section_base_network),
        icon = Icons.Filled.Hub,
        trailing = {
            TextButton(onClick = viewModel::loadExample) {
                Text(stringResource(R.string.action_example))
            }
        }
    ) {
        OutlinedTextField(
            value = state.networkInput,
            onValueChange = viewModel::onNetworkInputChange,
            label = { Text(stringResource(R.string.field_cidr_label)) },
            placeholder = { Text("192.168.10.0/24") },
            singleLine = true,
            isError = state.errorMessage != null && !state.isOverflow,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(R.string.field_cidr_helper),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

// ----------------------------------------------------------------------
// Carte 2 — Liste des sous-réseaux
// ----------------------------------------------------------------------

@Composable
private fun SubnetListCard(state: MainViewModel.UiState, viewModel: MainViewModel) {
    SectionCard(
        title = stringResource(R.string.section_subnets, state.subnets.size),
        icon = Icons.Filled.Add,
        trailing = {
            TextButton(onClick = viewModel::addSubnet) {
                Icon(Icons.Filled.Add, contentDescription = null,
                    modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_add))
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.subnets.forEach { subnet ->
                SubnetRow(subnet, viewModel)
            }
            if (state.subnets.isEmpty()) {
                Text(
                    stringResource(R.string.subnets_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SubnetRow(field: MainViewModel.SubnetField, viewModel: MainViewModel) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = field.name,
            onValueChange = { viewModel.onSubnetNameChange(field.id, it) },
            label = { Text(stringResource(R.string.field_name_label)) },
            singleLine = true,
            modifier = Modifier.weight(1.4f)
        )
        OutlinedTextField(
            value = field.hostsInput,
            onValueChange = { viewModel.onSubnetHostsChange(field.id, it) },
            label = { Text(stringResource(R.string.field_hosts_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.weight(0.9f)
        )
        IconButton(onClick = { viewModel.removeSubnet(field.id) }) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(R.string.action_delete_subnet, field.name),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

// ----------------------------------------------------------------------
// Carte 3 — Efficacité
// ----------------------------------------------------------------------

@Composable
private fun EfficiencyCard(result: VlsmCalculator.VlsmResult.Success) {
    val stats = result.stats
    val animatedProgress by animateFloatAsState(
        targetValue = (stats.efficiencyPercent / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900),
        label = "efficiency"
    )
    val efficiencyColor = efficiencyTint(stats.efficiencyPercent)

    SectionCard(title = stringResource(R.string.section_efficiency), icon = Icons.Filled.Speed) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Jauge circulaire animée du taux d'efficacité
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    color = efficiencyColor,
                    strokeWidth = 10.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(120.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%.1f".format(java.util.Locale.getDefault(), stats.efficiencyPercent) + " %",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = efficiencyColor
                    )
                    Text(
                        stringResource(R.string.efficiency_word),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatLine(
                    stringResource(R.string.stat_block_capacity),
                    stringResource(R.string.unit_addresses, stats.totalBlockAddresses)
                )
                StatLine(
                    stringResource(R.string.stat_requested_hosts),
                    "${stats.totalRequestedHosts}"
                )
                StatLine(
                    stringResource(R.string.stat_allocated_addresses),
                    "${stats.totalAllocatedAddresses}"
                )
                StatLine(
                    stringResource(R.string.stat_remaining_range),
                    stats.remainingRange
                        ?: stringResource(R.string.stat_remaining_none)
                )
            }
        }
        LinearProgressIndicator(
            progress = {
                (stats.totalAllocatedAddresses.toFloat() /
                    stats.totalBlockAddresses.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
        Text(
            stringResource(
                R.string.occupation_line,
                stats.totalAllocatedAddresses, stats.totalBlockAddresses
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold))
    }
}

/** Vert au-delà de 80 %, orange entre 50 et 80 %, rouge en dessous. */
@Composable
private fun efficiencyTint(percent: Double): Color = when {
    percent >= 80.0 -> if (isDark()) SuccessGreenDark else SuccessGreen
    percent >= 50.0 -> if (isDark()) WarningOrangeDark else WarningOrange
    else -> if (isDark()) AlertRedDark else AlertRed
}

/** Détection simple de thème sombre : luminance perçue du fond. */
@Composable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Luminance perçue approximative (Rec. 601), pour basculer les accents. */
private fun Color.luminance(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)

// ----------------------------------------------------------------------
// Carte 4 — Résultats par sous-réseau
// ----------------------------------------------------------------------

@Composable
private fun ResultsCard(result: VlsmCalculator.VlsmResult.Success) {
    SectionCard(title = stringResource(R.string.section_plan), icon = Icons.Filled.TableChart) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            result.subnets.forEach { subnet ->
                SubnetResultCard(subnet)
            }
        }
    }
}

@Composable
private fun SubnetResultCard(subnet: VlsmCalculator.AllocatedSubnet) {
    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    subnet.request.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                // Badge du masque CIDR
                AssistChip(
                    onClick = { },
                    enabled = false,
                    label = {
                        Text(
                            "/${subnet.cidrPrefix}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        disabledLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
            Text(
                subnet.maskDotted,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_network_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoText(subnet.networkAddress)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_broadcast_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoText(subnet.broadcastAddress)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_first_usable_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoText(subnet.firstUsable)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_last_usable_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoText(subnet.lastUsable)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_capacity_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoText(
                        stringResource(
                            R.string.subnet_capacity_value,
                            subnet.usableHosts, subnet.blockSize
                        )
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.subnet_waste_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.subnet_waste_value, subnet.wastedAddresses),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = if (subnet.wastedAddresses > 0)
                            if (isDark()) WarningOrangeDark else WarningOrange
                        else if (isDark()) SuccessGreenDark else SuccessGreen
                    )
                }
            }
        }
    }
}

/** Texte monospace réutilisable pour toutes les adresses IP. */
@Composable
private fun MonoText(text: String) {
    Text(
        text,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.bodyMedium
    )
}

// ----------------------------------------------------------------------
// Carte 5 — Explication pédagogique dépliable
// ----------------------------------------------------------------------

@Composable
private fun StepsCard(result: VlsmCalculator.VlsmResult.Success) {
    var expanded by remember { mutableStateOf(false) }
    SectionCard(
        title = stringResource(R.string.section_steps),
        icon = Icons.Filled.AutoStories,
        trailing = {
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    stringResource(
                        if (expanded) R.string.action_hide else R.string.action_show
                    )
                )
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .animateContentSize()
                .fillMaxWidth()
        ) {
            if (expanded) {
                result.steps.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Pastille numérotée de l'étape
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                step.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                step.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                Text(
                    stringResource(R.string.steps_collapsed_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ----------------------------------------------------------------------
// Carte 6 — Export
// ----------------------------------------------------------------------

@Composable
private fun ExportCard(
    state: MainViewModel.UiState,
    viewModel: MainViewModel,
    onCreateDocument: (PendingExport) -> Unit
) {
    SectionCard(title = stringResource(R.string.section_export), icon = Icons.Filled.PictureAsPdf) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { viewModel.requestSaveAsPdf() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = { viewModel.requestSaveAsCsv() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { viewModel.requestShare(asPdf = true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share_pdf))
                }
                OutlinedButton(
                    onClick = { viewModel.requestShare(asPdf = false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share_csv))
                }
            }
            Text(
                stringResource(R.string.export_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------
// Composants partagés
// ----------------------------------------------------------------------

/**
 * Conteneur commun : ElevatedCard arrondie 16.dp, en-tête avec icône,
 * titre et zone d'action optionnelle à droite.
 */
@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large, // 16.dp
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                trailing()
            }
            content()
        }
    }
}

/** Bandeau d'alerte rouge : capacité du bloc dépassée. */
@Composable
private fun OverflowBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

/** Bandeau discret : erreur de saisie réparable. */
@Composable
private fun ErrorBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
