@file:OptIn(ExperimentalMaterial3Api::class)

package com.vlsm.planner.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.vlsm.planner.R
import com.vlsm.planner.data.VlsmCalculator
import com.vlsm.planner.ui.lang.LanguageManager
import com.vlsm.planner.ui.theme.*
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport
import java.util.Locale

/**
 * Écran principal : saisie du réseau, liste des sous-réseaux, résultats,
 * explication pédagogique et actions d'export.
 *
 * Design : Material 3, cartes surélevées à coins doux, accents en dégradé
 * cyan→bleu, jauge d'efficacité en arc dégradé. i18n : stringResource()
 * partout + sélecteur de langue intégré (arabe RTL inclus).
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
    var showLanguageDialog by remember { mutableStateOf(false) }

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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { HeroHeader(onLanguageClick = { showLanguageDialog = true }) },
        floatingActionButton = { GradientFab(onClick = viewModel::calculate) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp)
        ) {
            item { NetworkInputCard(state, viewModel) }
            item { SubnetListCard(state, viewModel) }

            state.errorMessage?.let { message ->
                item {
                    if (state.isOverflow) OverflowBanner(message) else ErrorBanner(message)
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

    if (showLanguageDialog) {
        LanguagePickerDialog(
            current = LanguageManager.currentLanguage(),
            onDismiss = { showLanguageDialog = false },
            onSelect = { code ->
                showLanguageDialog = false
                LanguageManager.apply(code)
            }
        )
    }
}

// ----------------------------------------------------------------------
// En-tête héro + bouton de langue
// ----------------------------------------------------------------------

/**
 * Barre d'application immersive : dégradé cyan→bleu nuit, logo
 * monogramme, titre + slogan, bouton de langue translucide.
 */
@Composable
private fun HeroHeader(onLanguageClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradient = heroGradient(dark)
    val current = LanguageManager.currentLanguage()
    val label = current?.let { it.language.uppercase(Locale.ROOT) } ?: "AUTO"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(gradient))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Monogramme « VP » dans une pastille translucide
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    Icons.Filled.Hub,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            // Bouton langue : code ISO en pastille translucide
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                onClick = onLanguageClick
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.Language,
                        contentDescription = stringResource(R.string.action_language),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Sélecteur de langue
// ----------------------------------------------------------------------

/**
 * Dialog Material 3 : langue du système + les 6 langues natives,
 * radio de sélection, application immédiate via [LanguageManager].
 */
@Composable
private fun LanguagePickerDialog(
    current: Locale?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {},
        title = { Text(stringResource(R.string.language_dialog_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                LanguageRow(
                    label = stringResource(R.string.language_system),
                    code = null,
                    selected = current == null,
                    onSelect = onSelect
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                LanguageManager.SUPPORTED.forEach { locale ->
                    LanguageRow(
                        label = LanguageManager.displayName(locale),
                        code = locale.language,
                        selected = current?.language == locale.language,
                        onSelect = onSelect
                    )
                }
            }
        }
    )
}

@Composable
private fun LanguageRow(
    label: String,
    code: String?,
    selected: Boolean,
    onSelect: (String?) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect(code) }
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------
// FAB dégradé
// ----------------------------------------------------------------------

/** Bouton d'action principal en dégradé cyan, ombre portée douce. */
@Composable
private fun GradientFab(onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradient = fabGradient(dark)
    Box(
        modifier = Modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.horizontalGradient(gradient))
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.Calculate,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                stringResource(R.string.action_calculate),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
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
            shape = RoundedCornerShape(14.dp),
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
            FilledTonalButton(onClick = viewModel::addSubnet) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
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
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1.4f)
        )
        OutlinedTextField(
            value = field.hostsInput,
            onValueChange = { viewModel.onSubnetHostsChange(field.id, it) },
            label = { Text(stringResource(R.string.field_hosts_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            shape = RoundedCornerShape(14.dp),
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
// Carte 3 — Efficacité (jauge en arc dégradé)
// ----------------------------------------------------------------------

@Composable
private fun EfficiencyCard(result: VlsmCalculator.VlsmResult.Success) {
    val stats = result.stats
    val animatedProgress by animateFloatAsState(
        targetValue = (stats.efficiencyPercent / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 1100, easing = EaseOutCubic),
        label = "efficiency"
    )
    val efficiencyColor = efficiencyTint(stats.efficiencyPercent)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val accentColor = MaterialTheme.colorScheme.tertiary
    val dark = isDarkTheme()

    SectionCard(title = stringResource(R.string.section_efficiency), icon = Icons.Filled.Speed) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Jauge : arc dégradé cyan→corail dessiné à la main
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .drawBehind {
                            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            // Contour centré : marge = demi-épaisseur de trait
                            val inset = stroke.width / 2
                            val arcSize = size.copy(
                                width = size.width - stroke.width,
                                height = size.height - stroke.width
                            )
                            // Piste
                            drawArc(
                                color = trackColor.copy(alpha = if (dark) 0.35f else 0.6f),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = Offset(inset, inset), size = arcSize, style = stroke
                            )
                            // Arc dégradé animé
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(efficiencyColor, accentColor, efficiencyColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset), size = arcSize, style = stroke
                            )
                        }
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
                    stats.remainingRange ?: stringResource(R.string.stat_remaining_none)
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
    percent >= 80.0 -> if (isDarkTheme()) SuccessGreenDark else SuccessGreen
    percent >= 50.0 -> if (isDarkTheme()) WarningOrangeDark else WarningOrange
    else -> if (isDarkTheme()) AlertRedDark else AlertRed
}

/** Thème sombre actif ? (fond sombre du schéma courant, Material You inclus) */
@Composable
private fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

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
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = if (isDarkTheme()) 0.45f else 1f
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
                // Badge du masque CIDR, style « chip » dégradé
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        "/${subnet.cidrPrefix}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                subnet.maskDotted,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ResultGridRow(
                stringResource(R.string.subnet_network_label) to subnet.networkAddress,
                stringResource(R.string.subnet_broadcast_label) to subnet.broadcastAddress
            )
            ResultGridRow(
                stringResource(R.string.subnet_first_usable_label) to subnet.firstUsable,
                stringResource(R.string.subnet_last_usable_label) to subnet.lastUsable
            )
            ResultGridRow(
                stringResource(R.string.subnet_capacity_label) to stringResource(
                    R.string.subnet_capacity_value, subnet.usableHosts, subnet.blockSize
                ),
                stringResource(R.string.subnet_waste_label) to stringResource(
                    R.string.subnet_waste_value, subnet.wastedAddresses
                ),
                valueColor2 = if (subnet.wastedAddresses > 0)
                    if (isDarkTheme()) WarningOrangeDark else WarningOrange
                else if (isDarkTheme()) SuccessGreenDark else SuccessGreen
            )
        }
    }
}

/** Ligne « label : valeur » × 2, en lecturenaturelle gauche/droite (RTL-safe). */
@Composable
private fun ResultGridRow(pair1: Pair<String, String>, pair2: Pair<String, String>, valueColor2: Color? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.weight(1f)) {
            Text(pair1.first, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            MonoText(pair1.second)
        }
        Column(Modifier.weight(1f)) {
            Text(pair2.first, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            MonoText(pair2.second, colorOverride = valueColor2)
        }
    }
}

/** Texte monospace réutilisable pour toutes les adresses IP. */
@Composable
private fun MonoText(text: String, colorOverride: Color? = null) {
    Text(
        text,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.bodyMedium,
        color = colorOverride ?: Color.Unspecified
    )
}

// ----------------------------------------------------------------------
// Carte 5 — Explication pédagogique (timeline verticale)
// ----------------------------------------------------------------------

@Composable
private fun StepsCard(result: VlsmCalculator.VlsmResult.Success) {
    var expanded by remember { mutableStateOf(false) }
    SectionCard(
        title = stringResource(R.string.section_steps),
        icon = Icons.Filled.AutoStories,
        trailing = {
            FilledTonalIconButton(onClick = { expanded = !expanded }) {
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_hide else R.string.action_show
                    ),
                    modifier = Modifier.rotateAngle(if (expanded) 180f else 0f)
                )
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .animateContentSize()
                .fillMaxWidth()
        ) {
            if (expanded) {
                result.steps.forEachIndexed { index, step ->
                    // Timeline : pastille numérotée reliée par un trait vertical
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            if (index < result.steps.lastIndex) {
                                VerticalDivider(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    thickness = 2.dp,
                                    modifier = Modifier.height(30.dp)
                                )
                            }
                        }
                        Column(Modifier.padding(top = 2.dp)) {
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

/** Rotation douce utilitaire pour l'icône d'expansion. */
private fun Modifier.rotateAngle(angle: Float): Modifier =
    this.graphicsLayer { rotationZ = angle }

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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = { viewModel.requestSaveAsCsv() },
                    shape = RoundedCornerShape(14.dp),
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share_pdf))
                }
                OutlinedButton(
                    onClick = { viewModel.requestShare(asPdf = false) },
                    shape = RoundedCornerShape(14.dp),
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
 * Conteneur commun : carte surélevée à coins très doux (20.dp), en-tête
 * avec pastille d'icône colorée, titre et zone d'action à droite.
 */
@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Pastille d'icône : conteneur primaire arrondi
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }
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
        shape = RoundedCornerShape(20.dp),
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
        shape = RoundedCornerShape(20.dp),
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
