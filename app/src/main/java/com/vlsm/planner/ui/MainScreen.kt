@file:OptIn(ExperimentalMaterial3Api::class)

package com.vlsm.planner.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vlsm.planner.R
import com.vlsm.planner.data.VlsmCalculator
import com.vlsm.planner.ui.glass.AuroraBackground
import com.vlsm.planner.ui.glass.GlassButton
import com.vlsm.planner.ui.glass.GlassButtonStyle
import com.vlsm.planner.ui.glass.GlassCard
import com.vlsm.planner.ui.glass.GlassChip
import com.vlsm.planner.ui.glass.GlassDialog
import com.vlsm.planner.ui.glass.GlassIconButton
import com.vlsm.planner.ui.glass.GlassSurface
import com.vlsm.planner.ui.glass.rememberEffectiveGlass
import com.vlsm.planner.ui.lang.LanguageManager
import com.vlsm.planner.ui.theme.GaugeGradient
import com.vlsm.planner.ui.theme.MonoAddressStyle
import com.vlsm.planner.ui.theme.luminance
import com.vlsm.planner.viewmodel.MainViewModel
import com.vlsm.planner.viewmodel.MainViewModel.PendingExport
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Écran principal — verre dépoli (« glassmorphism ») sur fond aurora.
 *
 * Toute l'interface passe par la bibliothèque de verre : GlassCard, GlassButton,
 * GlassIconButton, GlassChip, GlassDialog, sur un GlassSurface à cinq couches
 * de lumière. Aucune ombre système : la profondeur est cuite dans le verre.
 */
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onCreateDocument: (PendingExport) -> Unit,
    onShareFile: (android.content.Intent) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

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

    AuroraBackground(animate = state.animateBackground) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                HeroFab(
                    onClick = viewModel::calculate,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp)
            ) {
                item {
                    HeroHeader(
                        onLanguageClick = { showLanguageDialog = true },
                        onSettingsClick = { showSettingsDialog = true }
                    )
                }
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
                    item { ExportCard(viewModel) }
                }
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

    if (showSettingsDialog) {
        GlassSettingsDialog(
            intensity = state.glassIntensity,
            animateBackground = state.animateBackground,
            onIntensityChange = viewModel::setGlassIntensity,
            onAnimateChange = viewModel::setAnimateBackground,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

// ----------------------------------------------------------------------
// En-tête héro en verre
// ----------------------------------------------------------------------

@Composable
private fun HeroHeader(onLanguageClick: () -> Unit, onSettingsClick: () -> Unit) {
    GlassCard(
        heroGlow = MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Monogramme dans une pastille de verre
            GlassSurface(shape = CircleShape) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Filled.Hub,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(
                icon = Icons.Filled.Language,
                contentDescription = stringResource(R.string.action_language),
                onClick = onLanguageClick
            )
            GlassIconButton(
                icon = Icons.Filled.Tune,
                contentDescription = stringResource(R.string.action_settings),
                onClick = onSettingsClick
            )
        }
    }
}

// ----------------------------------------------------------------------
// Cartes de section — en-tête commun (icône + titre + action)
// ----------------------------------------------------------------------

@Composable
private fun CardHeader(
    icon: ImageVector,
    title: String,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        GlassSurface(shape = CircleShape) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing()
    }
}

// ----------------------------------------------------------------------
// Carte 1 — Réseau de départ
// ----------------------------------------------------------------------

@Composable
private fun NetworkInputCard(state: MainViewModel.UiState, viewModel: MainViewModel) {
    GlassCard {
        CardHeader(
            icon = Icons.Filled.Hub,
            title = stringResource(R.string.section_base_network),
            trailing = {
                GlassChip(
                    label = stringResource(R.string.action_example),
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = viewModel::loadExample
                )
            }
        )
        GlassTextField(
            value = state.networkInput,
            onValueChange = viewModel::onNetworkInputChange,
            label = stringResource(R.string.field_cidr_label),
            isError = state.errorMessage != null && !state.isOverflow,
            mono = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(R.string.field_cidr_helper),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ----------------------------------------------------------------------
// Carte 2 — Liste des sous-réseaux (puits encastrés)
// ----------------------------------------------------------------------

@Composable
private fun SubnetListCard(state: MainViewModel.UiState, viewModel: MainViewModel) {
    GlassCard {
        CardHeader(
            icon = Icons.Filled.AccountTree,
            title = stringResource(R.string.section_subnets, state.subnets.size),
            trailing = {
                GlassChip(
                    label = stringResource(R.string.action_add),
                    icon = Icons.Filled.Add,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = viewModel::addSubnet
                )
            }
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.subnets.forEach { subnet ->
                RecessedWell {
                    SubnetRow(subnet, viewModel)
                }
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
        GlassTextField(
            value = field.name,
            onValueChange = { viewModel.onSubnetNameChange(field.id, it) },
            label = stringResource(R.string.field_name_label),
            modifier = Modifier.weight(1.4f)
        )
        GlassTextField(
            value = field.hostsInput,
            onValueChange = { viewModel.onSubnetHostsChange(field.id, it) },
            label = stringResource(R.string.field_hosts_label),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            mono = true,
            modifier = Modifier.weight(1f)
        )
        GlassIconButton(
            icon = Icons.Filled.Delete,
            contentDescription = stringResource(R.string.action_delete_subnet, field.name),
            onClick = { viewModel.removeSubnet(field.id) },
            tint = MaterialTheme.colorScheme.error
        )
    }
}

/** Puits encastré : zone légèrement plus sombre à l'intérieur d'une carte. */
@Composable
private fun RecessedWell(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = isDarkTheme()
    val shade = if (dark) Color.Black else Color(0xFF4A5578)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .drawBehind {
                // fond encastré
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            shade.copy(alpha = if (dark) 0.20f else 0.10f),
                            shade.copy(alpha = if (dark) 0.08f else 0.04f)
                        )
                    )
                )
                // ombre interne supérieure : la profondeur vient de la lumière
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = if (dark) 0.18f else 0.08f),
                            Color.Transparent
                        ),
                        endY = size.height * 0.35f
                    )
                )
            }
            .padding(10.dp),
        content = content
    )
}

// ----------------------------------------------------------------------
// Carte 3 — Efficacité (jauge en arc)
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
    val accent = MaterialTheme.colorScheme.primary
    val dark = isDarkTheme()

    GlassCard {
        CardHeader(icon = Icons.Filled.Speed, title = stringResource(R.string.section_efficiency))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .drawBehind {
                            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            val inset = stroke.width / 2
                            val arcSize = size.copy(
                                width = size.width - stroke.width,
                                height = size.height - stroke.width
                            )
                            drawArc(
                                color = outlineColor(dark),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = Offset(inset, inset), size = arcSize, style = stroke
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(efficiencyColor, accent, efficiencyColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset), size = arcSize, style = stroke
                            )
                        }
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Locale.US : chiffres 0123456789 dans toutes les langues (ar inclus).
                    Text(
                        "%.1f".format(Locale.US, stats.efficiencyPercent) + " %",
                        style = MaterialTheme.typography.titleLarge,
                        color = efficiencyColor
                    )
                    Text(
                        stringResource(R.string.efficiency_word),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // Chaque statistique sur DEUX lignes (libellé puis valeur) : plus de
            // libellé/valeur comprimés côte à côte — lisibilité maximale en RTL.
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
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
        GlassProgressBar(
            fraction = (stats.totalAllocatedAddresses.toFloat() /
                stats.totalBlockAddresses.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            stringResource(
                R.string.occupation_line,
                stats.totalAllocatedAddresses, stats.totalBlockAddresses
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Couleur de piste de jauge selon le thème. */
private fun outlineColor(dark: Boolean): Color =
    if (dark) Color(0xFF39415F) else Color(0xFFB4BEDE)

/** Barre de progression en verre : piste discrète + remplissage dégradé. */
@Composable
private fun GlassProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val dark = isDarkTheme()
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
    ) {
        drawRect(color = (if (dark) Color(0xFF39415F) else Color(0xFFB4BEDE)).copy(alpha = if (dark) 0.45f else 0.7f))
        val w = size.width * fraction
        drawRect(
            brush = Brush.horizontalGradient(GaugeGradient),
            size = size.copy(width = w)
        )
    }
}

/**
 * Statistique « aérée » : le libellé occupe sa propre ligne, la valeur
 * s'affiche en dessous — jamais comprimés côte à côte (lisibilité RTL).
 */
@Composable
private fun StatLine(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MonoAddressStyle.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = MaterialTheme.typography.labelLarge.fontSize
            ),
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Vert au-delà de 80 %, orange entre 50 et 80 %, rouge en dessous. */
@Composable
private fun efficiencyTint(percent: Double): Color {
    val dark = isDarkTheme()
    return when {
        percent >= 80.0 -> if (dark) Color(0xFF34D399) else Color(0xFF059669)
        percent >= 50.0 -> if (dark) Color(0xFFFBBF24) else Color(0xFFD97706)
        else -> if (dark) Color(0xFFFB7185) else Color(0xFFE11D48)
    }
}

/** Thème sombre actif ? */
@Composable
private fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

// ----------------------------------------------------------------------
// Carte 4 — Plan d'adressage (résultats par sous-réseau)
// ----------------------------------------------------------------------

@Composable
private fun ResultsCard(result: VlsmCalculator.VlsmResult.Success) {
    GlassCard {
        CardHeader(icon = Icons.Filled.TableChart, title = stringResource(R.string.section_plan))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            result.subnets.forEach { subnet ->
                RecessedWell { SubnetResultBlock(subnet) }
            }
        }
    }
}

@Composable
private fun SubnetResultBlock(subnet: VlsmCalculator.AllocatedSubnet) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                subnet.request.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            GlassChip(
                label = "/${subnet.cidrPrefix}",
                accent = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            subnet.maskDotted,
            style = MonoAddressStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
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
            valueColor2 = if (subnet.wastedAddresses > 0) efficiencyTint(60.0) else efficiencyTint(90.0)
        )
    }
}

/** Ligne « label : valeur » × 2, en lecture naturelle gauche/droite (RTL-safe). */
@Composable
private fun ResultGridRow(pair1: Pair<String, String>, pair2: Pair<String, String>, valueColor2: Color? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                pair1.first,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonoText(pair1.second)
        }
        Column(Modifier.weight(1f)) {
            Text(
                pair2.first,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonoText(pair2.second, colorOverride = valueColor2)
        }
    }
}

/** Texte monospace pour toutes les adresses IP. */
@Composable
private fun MonoText(text: String, colorOverride: Color? = null) {
    Text(
        text,
        style = MonoAddressStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
        color = colorOverride ?: MaterialTheme.colorScheme.onSurface
    )
}

// ----------------------------------------------------------------------
// Carte 5 — Explication pédagogique (chronologie)
// ----------------------------------------------------------------------

@Composable
private fun StepsCard(result: VlsmCalculator.VlsmResult.Success) {
    var expanded by remember { mutableStateOf(false) }
    GlassCard {
        CardHeader(
            icon = Icons.Filled.AutoStories,
            title = stringResource(R.string.section_steps),
            trailing = {
                GlassIconButton(
                    icon = Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_hide else R.string.action_show
                    ),
                    onClick = { expanded = !expanded },
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .animateContentSize()
                .fillMaxWidth()
        ) {
            if (expanded) {
                result.steps.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GlassSurface(shape = CircleShape) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Text(
                                        "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (index < result.steps.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(30.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        )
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

// ----------------------------------------------------------------------
// Carte 6 — Export
// ----------------------------------------------------------------------

@Composable
private fun ExportCard(viewModel: MainViewModel) {
    GlassCard {
        CardHeader(icon = Icons.Filled.PictureAsPdf, title = stringResource(R.string.section_export))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassButton(
                    text = "PDF",
                    onClick = { viewModel.requestSaveAsPdf() },
                    style = GlassButtonStyle.Primary,
                    icon = Icons.Filled.PictureAsPdf,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "CSV",
                    onClick = { viewModel.requestSaveAsCsv() },
                    icon = Icons.Filled.TableChart,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassButton(
                    text = stringResource(R.string.action_share_pdf),
                    onClick = { viewModel.requestShare(asPdf = true) },
                    icon = Icons.Filled.Share,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = stringResource(R.string.action_share_csv),
                    onClick = { viewModel.requestShare(asPdf = false) },
                    icon = Icons.Filled.Share,
                    modifier = Modifier.weight(1f)
                )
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
// FAB héro — verre teinté, halo qui se renforce à la pression
// ----------------------------------------------------------------------

@Composable
private fun HeroFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroFabPress"
    )
    val accent = MaterialTheme.colorScheme.primary
    val glass = rememberEffectiveGlass().copy(
        fillTop = accent.copy(alpha = 0.38f),
        fillBottom = accent.copy(alpha = 0.14f),
        borderTop = Color.White.copy(alpha = 0.45f),
        borderBottom = accent.copy(alpha = 0.30f),
        shine = 0.22f
    )

    GlassSurface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(28.dp),
        heroGlow = accent,
        glowIntensity = if (pressed) 0.78f else 0.55f,
        glass = glass
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp)
        ) {
            Icon(
                Icons.Filled.Calculate,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                stringResource(R.string.action_calculate),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

// ----------------------------------------------------------------------
// Bandeaux d'alerte
// ----------------------------------------------------------------------

/** Bandeau rouge : capacité du bloc dépassée. */
@Composable
private fun OverflowBanner(message: String) {
    GlassCard(heroGlow = MaterialTheme.colorScheme.error, contentPadding = PaddingValues(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Bandeau discret : erreur de saisie réparable. */
@Composable
private fun ErrorBanner(message: String) {
    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ----------------------------------------------------------------------
// Champ de texte en verre
// ----------------------------------------------------------------------

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    mono: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = keyboardOptions,
        textStyle = if (mono) {
            MonoAddressStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize)
        } else MaterialTheme.typography.bodyLarge,
        shape = RoundedCornerShape(14.dp),
        colors = glassFieldColors(),
        modifier = modifier
    )
}

@Composable
private fun glassFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    errorCursorColor = MaterialTheme.colorScheme.error,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error
)

// ----------------------------------------------------------------------
// Sélecteur de langue — GlassDialog
// ----------------------------------------------------------------------

@Composable
private fun LanguagePickerDialog(
    current: Locale?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    GlassDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.language_dialog_title),
        buttons = {
            GlassButton(
                text = stringResource(R.string.action_close),
                onClick = onDismiss
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LanguageRow(
                label = stringResource(R.string.language_system),
                selected = current == null,
                onClick = { onSelect(null) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            LanguageManager.SUPPORTED.forEach { locale ->
                LanguageRow(
                    label = LanguageManager.displayName(locale),
                    selected = current?.language == locale.language,
                    onClick = { onSelect(locale.language) }
                )
            }
        }
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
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
// Réglages du verre — intensité + animation du fond
// ----------------------------------------------------------------------

@Composable
private fun GlassSettingsDialog(
    intensity: Float,
    animateBackground: Boolean,
    onIntensityChange: (Float) -> Unit,
    onAnimateChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    GlassDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_title),
        buttons = {
            GlassButton(
                text = stringResource(R.string.action_close),
                onClick = onDismiss
            )
        }
    ) {
        Text(
            stringResource(R.string.settings_glass_strength),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.percent_value, (intensity * 100f).roundToInt()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                stringResource(R.string.settings_motion),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = animateBackground,
                onCheckedChange = onAnimateChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}
