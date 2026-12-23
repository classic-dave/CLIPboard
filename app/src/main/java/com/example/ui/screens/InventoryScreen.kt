package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AppState
import com.example.data.PlateItem
import com.example.data.PlateType
import com.example.data.WeightUnit
import com.example.data.fmtDisplay
import com.example.data.fmtWeight
import com.example.data.toLb
import com.example.data.uid
import com.example.multiplayer.MultiplayerUiState
import com.example.ui.adaptive.AdaptiveLayoutState
import com.example.ui.components.AccentButton
import com.example.ui.components.BookFoldClipboardBoard
import com.example.ui.components.ClipboardBoardContainer
import com.example.ui.components.ClipboardPaper
import com.example.ui.components.ContinuousClipboardSheet
import com.example.ui.components.GuestReadOnlyBanner
import com.example.ui.components.IntField
import com.example.ui.components.NumericField
import com.example.ui.components.OutlinedPaperButton
import com.example.ui.components.PaperCheckbox
import com.example.ui.components.PaperDivider
import com.example.ui.components.PaperTextField
import com.example.ui.components.PaperToggleChip
import com.example.ui.components.RecessedSection
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SheetColumnDivider
import com.example.ui.components.SheetTopClipClearance
import com.example.ui.components.SwatchSquare
import com.example.ui.components.UnitToggleChip
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ClipboardTheme
import kotlin.math.abs

private enum class InventoryGroupBy(val label: String) {
    TYPE("Type"),
    WEIGHT("Weight")
}

private enum class InventorySortOrder(val label: String) {
    HEAVIEST("Heaviest first"),
    LIGHTEST("Lightest first")
}

private data class PlateGroupSection(
    val key: String,
    val title: String,
    val subtitle: String,
    val plates: List<PlateItem>
)

private class InventoryFilterState(
    val groupBy: InventoryGroupBy,
    val sortOrder: InventorySortOrder,
    val hiddenTypes: Set<PlateType>,
    val activeOnly: Boolean,
    val onSetGroupBy: (InventoryGroupBy) -> Unit,
    val onSetSortOrder: (InventorySortOrder) -> Unit,
    val onToggleType: (PlateType) -> Unit,
    val onSetActiveOnly: (Boolean) -> Unit,
    val onReset: () -> Unit
) {
    val activeFilterCount: Int
        get() = hiddenTypes.size + (if (activeOnly) 1 else 0)
    val isModified: Boolean
        get() = groupBy != InventoryGroupBy.TYPE ||
            sortOrder != InventorySortOrder.HEAVIEST ||
            hiddenTypes.isNotEmpty() ||
            activeOnly
}

@Composable
private fun rememberInventoryFilterState(): InventoryFilterState {
    var groupByName by rememberSaveable { mutableStateOf(InventoryGroupBy.TYPE.name) }
    var sortOrderName by rememberSaveable { mutableStateOf(InventorySortOrder.HEAVIEST.name) }
    var hiddenTypeNames by rememberSaveable { mutableStateOf("") }
    var activeOnly by rememberSaveable { mutableStateOf(false) }

    val groupBy = remember(groupByName) {
        InventoryGroupBy.entries.firstOrNull { it.name == groupByName } ?: InventoryGroupBy.TYPE
    }
    val sortOrder = remember(sortOrderName) {
        InventorySortOrder.entries.firstOrNull { it.name == sortOrderName } ?: InventorySortOrder.HEAVIEST
    }
    val hiddenTypes = remember(hiddenTypeNames) {
        if (hiddenTypeNames.isBlank()) emptySet()
        else hiddenTypeNames.split(',').mapNotNull { name -> PlateType.entries.firstOrNull { it.name == name } }.toSet()
    }

    return InventoryFilterState(
        groupBy = groupBy,
        sortOrder = sortOrder,
        hiddenTypes = hiddenTypes,
        activeOnly = activeOnly,
        onSetGroupBy = { groupByName = it.name },
        onSetSortOrder = { sortOrderName = it.name },
        onToggleType = { t ->
            val next = if (t in hiddenTypes) hiddenTypes - t else hiddenTypes + t
            hiddenTypeNames = next.joinToString(",") { it.name }
        },
        onSetActiveOnly = { activeOnly = it },
        onReset = {
            groupByName = InventoryGroupBy.TYPE.name
            sortOrderName = InventorySortOrder.HEAVIEST.name
            hiddenTypeNames = ""
            activeOnly = false
        }
    )
}

@Composable
private fun rememberGroupedPlates(
    plates: List<PlateItem>,
    filterState: InventoryFilterState,
    displayUnit: WeightUnit
): List<PlateGroupSection> = remember(plates, filterState.groupBy, filterState.sortOrder, filterState.hiddenTypes, filterState.activeOnly, displayUnit) {
    val filtered = plates.filter { p ->
        p.type !in filterState.hiddenTypes && (!filterState.activeOnly || p.enabled)
    }
    if (filtered.isEmpty()) return@remember emptyList()

    val weightComparator = Comparator<PlateItem> { a, b ->
        val diff = toLb(a.weight, a.unit) - toLb(b.weight, b.unit)
        val cmp = when {
            diff > 0.0001 -> 1
            diff < -0.0001 -> -1
            else -> a.type.placementRank - b.type.placementRank
        }
        if (filterState.sortOrder == InventorySortOrder.HEAVIEST) -cmp else cmp
    }

    when (filterState.groupBy) {
        InventoryGroupBy.TYPE -> {
            PlateType.entries
                .sortedBy { it.placementRank }
                .mapNotNull { type ->
                    val groupItems = filtered.filter { it.type == type }.sortedWith(weightComparator)
                    if (groupItems.isEmpty()) null
                    else {
                        val qtySum = groupItems.sumOf { it.quantity }
                        val sizeWord = if (groupItems.size == 1) "size" else "sizes"
                        val plateWord = if (qtySum == 1) "plate" else "plates"
                        PlateGroupSection(
                            key = "type_${type.name}",
                            title = type.label,
                            subtitle = "${groupItems.size} $sizeWord · $qtySum $plateWord",
                            plates = groupItems
                        )
                    }
                }
        }
        InventoryGroupBy.WEIGHT -> {
            val buckets = filtered.groupBy { plate ->
                kotlin.math.round(toLb(plate.weight, plate.unit) * 100.0).toLong()
            }
            val orderedKeys = if (filterState.sortOrder == InventorySortOrder.HEAVIEST) {
                buckets.keys.sortedDescending()
            } else {
                buckets.keys.sorted()
            }
            orderedKeys.map { bucketKey ->
                val groupItems = buckets.getValue(bucketKey).sortedWith(
                    compareBy<PlateItem> { it.type.placementRank }.thenBy { it.label ?: "" }
                )
                val qtySum = groupItems.sumOf { it.quantity }
                val typeCount = groupItems.map { it.type }.distinct().size
                val typeWord = if (typeCount == 1) "type" else "types"
                val plateWord = if (qtySum == 1) "plate" else "plates"
                PlateGroupSection(
                    key = "weight_$bucketKey",
                    title = "${fmtDisplay(bucketKey / 100.0, displayUnit)} ${displayUnit.wire}",
                    subtitle = "$typeCount $typeWord · $qtySum $plateWord",
                    plates = groupItems
                )
            }
        }
    }
}

@Composable
fun InventoryScreen(
    state: AppState,
    adaptiveState: AdaptiveLayoutState,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdatePlates: (List<PlateItem>) -> Unit,
    onClearPlates: () -> Unit,
    onResetPlates: () -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val filterState = rememberInventoryFilterState()
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val groups = rememberGroupedPlates(state.plates, filterState, state.unit)
    val columns = if (adaptiveState.isMultiColumnCapable) 2 else 1
    val sheetTopPadding = SheetTopClipClearance + 14.dp
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    ContinuousClipboardSheet(
        topPadding = sheetTopPadding,
        sectionSpacing = 36.dp
    ) {
        InventoryHeaderSection(
            state = state,
            filterBadge = filterState.activeFilterCount,
            onOpenFilter = { showFilterDialog = true }
        )

        if (readOnlyGuest) {
            GuestReadOnlyBanner(
                hostName = multiplayer.hostName ?: "Host",
                subject = "plate inventory",
                onOpenSession = onOpenSession
            )
        }

        RecessedSection(padding = 0.dp, spacing = 14.dp) {
            InventoryPlateCollection(
                plates = state.plates,
                groups = groups,
                groupBy = filterState.groupBy,
                displayUnit = state.unit,
                editMode = effectiveEditMode,
                readOnly = readOnlyGuest,
                columns = columns,
                hasActiveFilters = filterState.activeFilterCount > 0,
                onClearFilters = filterState.onReset,
                onUpdatePlates = onUpdatePlates,
                onResetPlates = onResetPlates
            )
        }

        if (effectiveEditMode && state.plates.isNotEmpty()) {
            PaperDivider()
            RecessedSection(padding = 0.dp, spacing = 12.dp) {
                ClearInventorySection(
                    confirmClear = confirmClear,
                    onPromptClear = { confirmClear = true },
                    onCancelClear = { confirmClear = false },
                    onConfirmClear = {
                        onClearPlates()
                        confirmClear = false
                        onToggleEditMode()
                    }
                )
            }
        }
    }

    if (showFilterDialog) {
        InventoryFilterDialog(
            state = state,
            filterState = filterState,
            onDismiss = { showFilterDialog = false }
        )
    }

    if (showAddSheet && !readOnlyGuest) {
        InventoryAddDialogHost(
            state = state,
            onDismissAddSheet = onDismissAddSheet,
            onUpdatePlates = onUpdatePlates
        )
    }
}

@Composable
fun InventoryBookLayout(
    state: AppState,
    hingeWidth: Dp,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdatePlates: (List<PlateItem>) -> Unit,
    onClearPlates: () -> Unit,
    onResetPlates: () -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val filterState = rememberInventoryFilterState()
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val groups = rememberGroupedPlates(state.plates, filterState, state.unit)
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    BookFoldClipboardBoard(
        hingeWidth = hingeWidth,
        sectionSpacing = 36.dp,
        leftContent = {
            InventoryHeaderSection(
                state = state,
                filterBadge = filterState.activeFilterCount,
                onOpenFilter = { showFilterDialog = true }
            )
            if (readOnlyGuest) {
                GuestReadOnlyBanner(
                    hostName = multiplayer.hostName ?: "Host",
                    subject = "plate inventory",
                    onOpenSession = onOpenSession
                )
            }
            if (effectiveEditMode && state.plates.isNotEmpty()) {
                PaperDivider()
                RecessedSection(padding = 0.dp, spacing = 12.dp) {
                    ClearInventorySection(
                        confirmClear = confirmClear,
                        onPromptClear = { confirmClear = true },
                        onCancelClear = { confirmClear = false },
                        onConfirmClear = {
                            onClearPlates()
                            confirmClear = false
                            onToggleEditMode()
                        }
                    )
                }
            }
        },
        rightContent = {
            RecessedSection(padding = 0.dp, spacing = 14.dp) {
                InventoryPlateCollection(
                    plates = state.plates,
                    groups = groups,
                    groupBy = filterState.groupBy,
                    displayUnit = state.unit,
                    editMode = effectiveEditMode,
                    readOnly = readOnlyGuest,
                    columns = 1,
                    hasActiveFilters = filterState.activeFilterCount > 0,
                    onClearFilters = filterState.onReset,
                    onUpdatePlates = onUpdatePlates,
                    onResetPlates = onResetPlates
                )
            }
        }
    )

    if (showFilterDialog) {
        InventoryFilterDialog(
            state = state,
            filterState = filterState,
            onDismiss = { showFilterDialog = false }
        )
    }

    if (showAddSheet && !readOnlyGuest) {
        InventoryAddDialogHost(
            state = state,
            onDismissAddSheet = onDismissAddSheet,
            onUpdatePlates = onUpdatePlates
        )
    }
}

@Composable
fun InventoryTabletopLayout(
    state: AppState,
    topPaneMaxHeight: Dp,
    hingeHeight: Dp,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdatePlates: (List<PlateItem>) -> Unit,
    onClearPlates: () -> Unit,
    onResetPlates: () -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val filterState = rememberInventoryFilterState()
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val groups = rememberGroupedPlates(state.plates, filterState, state.unit)
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(topPaneMaxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 8.dp, bottomPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = SheetTopClipClearance + 14.dp, bottomPadding = 16.dp, sectionSpacing = 20.dp) {
                    InventoryHeaderSection(
                        state = state,
                        filterBadge = filterState.activeFilterCount,
                        onOpenFilter = { showFilterDialog = true }
                    )
                    if (readOnlyGuest) {
                        GuestReadOnlyBanner(
                            hostName = multiplayer.hostName ?: "Host",
                            subject = "plate inventory",
                            onOpenSession = onOpenSession
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(hingeHeight.coerceAtLeast(12.dp)))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = 18.dp, sectionSpacing = 34.dp) {
                    RecessedSection(padding = 0.dp, spacing = 14.dp) {
                        InventoryPlateCollection(
                            plates = state.plates,
                            groups = groups,
                            groupBy = filterState.groupBy,
                            displayUnit = state.unit,
                            editMode = effectiveEditMode,
                            readOnly = readOnlyGuest,
                            columns = 1,
                            hasActiveFilters = filterState.activeFilterCount > 0,
                            onClearFilters = filterState.onReset,
                            onUpdatePlates = onUpdatePlates,
                            onResetPlates = onResetPlates
                        )
                    }
                    if (effectiveEditMode && state.plates.isNotEmpty()) {
                        PaperDivider()
                        RecessedSection(padding = 0.dp, spacing = 12.dp) {
                            ClearInventorySection(
                                confirmClear = confirmClear,
                                onPromptClear = { confirmClear = true },
                                onCancelClear = { confirmClear = false },
                                onConfirmClear = {
                                    onClearPlates()
                                    confirmClear = false
                                    onToggleEditMode()
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.navigationBarsPadding().height(88.dp))
        }
    }

    if (showFilterDialog) {
        InventoryFilterDialog(
            state = state,
            filterState = filterState,
            onDismiss = { showFilterDialog = false }
        )
    }

    if (showAddSheet && !readOnlyGuest) {
        InventoryAddDialogHost(
            state = state,
            onDismissAddSheet = onDismissAddSheet,
            onUpdatePlates = onUpdatePlates
        )
    }
}

@Composable
private fun InventoryHeaderSection(
    state: AppState,
    filterBadge: Int,
    onOpenFilter: () -> Unit
) {
    val pal = ClipboardTheme.palette
    val totalCount = state.plates.sumOf { it.quantity }
    val activeCount = state.plates.filter { it.enabled }.sumOf { it.quantity }
    val totalWeightLb = state.plates.filter { it.enabled }.sumOf { toLb(it.weight, it.unit) * it.quantity }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Plate inventory",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = pal.text
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$activeCount active / $totalCount owned · ${fmtDisplay(totalWeightLb, state.unit)} ${state.unit.wire} active mass",
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.textMuted
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenFilter)
                    .testTag("inventory_filter_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (filterBadge > 0) pal.accent else pal.surface,
                    border = BorderStroke(1.dp, if (filterBadge > 0) pal.accent else pal.borderStrong),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filter and sort inventory",
                            tint = if (filterBadge > 0) pal.accentFg else pal.text,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (filterBadge > 0) "Filter ($filterBadge)" else "Filter",
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = if (filterBadge > 0) pal.accentFg else pal.text,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InventoryFilterDialog(
    state: AppState,
    filterState: InventoryFilterState,
    onDismiss: () -> Unit
) {
    val pal = ClipboardTheme.palette
    Dialog(onDismissRequest = onDismiss) {
        ClipboardPaper(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter & sort",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = pal.text
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close filter dialog", tint = pal.textMuted)
                    }
                }

                // Group by
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "GROUP BY",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        color = pal.textMuted
                    )
                    SegmentedControl(
                        options = InventoryGroupBy.entries,
                        selected = filterState.groupBy,
                        label = { it.label },
                        onSelect = filterState.onSetGroupBy,
                        testTag = { "filter_group_${it.name.lowercase()}" },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Sort order
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SORT BY WEIGHT",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        color = pal.textMuted
                    )
                    SegmentedControl(
                        options = InventorySortOrder.entries,
                        selected = filterState.sortOrder,
                        label = { it.label },
                        onSelect = filterState.onSetSortOrder,
                        testTag = { "filter_sort_${it.name.lowercase()}" },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Plate type filters
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SHOW PLATE TYPES",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        color = pal.textMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlateType.entries.sortedBy { it.placementRank }.forEach { type ->
                            val shown = type !in filterState.hiddenTypes
                            val count = state.plates.count { it.type == type }
                            PaperToggleChip(
                                checked = shown,
                                label = "${type.label} ($count)",
                                onCheckedChange = { filterState.onToggleType(type) },
                                modifier = Modifier.testTag("filter_type_${type.name.lowercase()}")
                            )
                        }
                    }
                }

                PaperCheckbox(
                    checked = filterState.activeOnly,
                    label = "Show active plates only",
                    onCheckedChange = filterState.onSetActiveOnly
                )

                PaperDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (filterState.isModified) {
                        OutlinedPaperButton(
                            text = "Reset",
                            onClick = filterState.onReset
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    AccentButton(
                        text = "Done",
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryPlateCollection(
    plates: List<PlateItem>,
    groups: List<PlateGroupSection>,
    groupBy: InventoryGroupBy,
    displayUnit: WeightUnit,
    editMode: Boolean,
    readOnly: Boolean = false,
    columns: Int,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onUpdatePlates: (List<PlateItem>) -> Unit,
    onResetPlates: () -> Unit
) {
    val pal = ClipboardTheme.palette

    fun updatePlate(id: String, transform: (PlateItem) -> PlateItem) {
        onUpdatePlates(plates.map { if (it.id == id) transform(it) else it })
    }

    fun removePlate(id: String) {
        onUpdatePlates(plates.filterNot { it.id == id })
    }

    if (groups.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (plates.isEmpty()) {
                    "No plates in your inventory yet."
                } else {
                    "No plates match your current filters."
                },
                fontFamily = DmSansFamily,
                fontSize = 15.sp,
                color = pal.textMuted
            )
            if (plates.isEmpty() && !readOnly) {
                OutlinedPaperButton(
                    text = "Load sample plates",
                    onClick = onResetPlates,
                    leadingIcon = {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = pal.text, modifier = Modifier.size(16.dp))
                    }
                )
            } else if (hasActiveFilters) {
                OutlinedPaperButton(
                    text = "Reset filters",
                    onClick = onClearFilters
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(34.dp)) {
        groups.forEachIndexed { groupIdx, group ->
            Column(modifier = Modifier.fillMaxWidth()) {
                // Editorial group header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = group.title,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = pal.text
                    )
                    Text(
                        text = group.subtitle,
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = pal.textMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pal.borderStrong)
                )
                Spacer(Modifier.height(4.dp))

                if (columns <= 1) {
                    Column {
                        group.plates.forEachIndexed { idx, plate ->
                            PlateRow(
                                plate = plate,
                                displayUnit = displayUnit,
                                showTypeLabel = groupBy == InventoryGroupBy.WEIGHT,
                                editMode = editMode,
                                onUpdate = { transform -> updatePlate(plate.id, transform) },
                                onDelete = { removePlate(plate.id) }
                            )
                            if (editMode && idx < group.plates.lastIndex) PaperDivider()
                        }
                    }
                } else {
                    val rows = group.plates.chunked(columns)
                    Column {
                        rows.forEachIndexed { rowIdx, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                for (colIdx in 0 until columns) {
                                    val item = rowItems.getOrNull(colIdx)
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (item != null) {
                                            PlateRow(
                                                plate = item,
                                                displayUnit = displayUnit,
                                                showTypeLabel = groupBy == InventoryGroupBy.WEIGHT,
                                                editMode = editMode,
                                                onUpdate = { transform -> updatePlate(item.id, transform) },
                                                onDelete = { removePlate(item.id) }
                                            )
                                        }
                                    }
                                    if (colIdx < columns - 1) {
                                        SheetColumnDivider()
                                    }
                                }
                            }
                            if (editMode && rowIdx < rows.lastIndex) PaperDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearInventorySection(
    confirmClear: Boolean,
    onPromptClear: () -> Unit,
    onCancelClear: () -> Unit,
    onConfirmClear: () -> Unit
) {
    val pal = ClipboardTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Clear plate inventory",
            fontFamily = DmSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = pal.text
        )
        Text(
            text = "Removes all plates while keeping your bars, handles, and weight stacks.",
            fontFamily = DmSansFamily,
            fontSize = 13.sp,
            color = pal.textMuted
        )
        if (confirmClear) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = pal.danger,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onConfirmClear)
                ) {
                    Text(
                        text = "Confirm clear",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                OutlinedPaperButton(
                    text = "Cancel",
                    onClick = onCancelClear
                )
            }
        } else {
            OutlinedPaperButton(
                text = "Clear plates",
                isDanger = true,
                onClick = onPromptClear,
                leadingIcon = {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = pal.danger, modifier = Modifier.size(16.dp))
                }
            )
        }
    }
}

@Composable
private fun InventoryAddDialogHost(
    state: AppState,
    onDismissAddSheet: () -> Unit,
    onUpdatePlates: (List<PlateItem>) -> Unit
) {
    AddPlateDialog(
        defaultUnit = state.unit,
        onDismiss = onDismissAddSheet,
        onAdd = { weight, unit, type, qty, label ->
            val cleanLabel = label.trim().ifEmpty { null }
            val existing = state.plates.firstOrNull {
                it.type == type &&
                    it.unit == unit &&
                    abs(it.weight - weight) < 0.001 &&
                    (it.label ?: "").trim().lowercase() == (cleanLabel ?: "").lowercase()
            }
            if (existing != null) {
                onUpdatePlates(
                    state.plates.map {
                        if (it.id == existing.id) it.copy(quantity = it.quantity + qty, enabled = true) else it
                    }
                )
            } else {
                onUpdatePlates(
                    state.plates + PlateItem(
                        id = uid("plate"),
                        weight = weight,
                        unit = unit,
                        type = type,
                        quantity = qty,
                        enabled = true,
                        label = cleanLabel
                    )
                )
            }
            onDismissAddSheet()
        }
    )
}

@Composable
private fun PlateRow(
    plate: PlateItem,
    displayUnit: WeightUnit,
    showTypeLabel: Boolean,
    editMode: Boolean,
    onUpdate: ((PlateItem) -> PlateItem) -> Unit,
    onDelete: () -> Unit
) {
    val pal = ClipboardTheme.palette
    var typeMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (plate.enabled) 1f else 0.55f)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (editMode) {
                PaperCheckbox(
                    checked = plate.enabled,
                    label = "",
                    onCheckedChange = { checked -> onUpdate { it.copy(enabled = checked) } }
                )
            }
            SwatchSquare(plate.type, plate.weight, plate.unit)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${fmtWeight(plate.weight)} ${plate.unit.wire}",
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.text
                )
                if (plate.unit != displayUnit) {
                    Text(
                        text = "(${fmtDisplay(toLb(plate.weight, plate.unit), displayUnit)} ${displayUnit.wire})",
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = pal.textMuted
                    )
                }
                val metaLabel = buildString {
                    if (showTypeLabel) {
                        append(plate.type.label)
                    }
                    if (!plate.label.isNullOrBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(plate.label)
                    }
                }
                if (metaLabel.isNotEmpty()) {
                    Text(
                        text = metaLabel,
                        fontFamily = DmSansFamily,
                        fontSize = 13.sp,
                        color = pal.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!editMode) {
                Text(
                    text = "× ${plate.quantity}" + if (!plate.enabled) " off" else "",
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.text
                )
            } else {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${fmtWeight(plate.weight)} ${plate.unit.wire} plate",
                        tint = pal.danger,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (editMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pal.surface,
                        border = BorderStroke(1.dp, pal.borderStrong),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { typeMenuOpen = true }
                    ) {
                        Text(
                            text = plate.type.label,
                            fontFamily = DmSansFamily,
                            fontSize = 13.sp,
                            color = pal.text,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                        PlateType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.label, fontFamily = DmSansFamily, fontSize = 14.sp) },
                                onClick = {
                                    onUpdate { it.copy(type = t) }
                                    typeMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onUpdate { it.copy(quantity = maxOf(0, it.quantity - 1)) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pal.surface,
                            border = BorderStroke(1.dp, pal.borderStrong),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = pal.text, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    IntField(
                        value = plate.quantity,
                        onValueChange = { q -> onUpdate { it.copy(quantity = q) } },
                        min = 0,
                        modifier = Modifier.width(62.dp),
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onUpdate { it.copy(quantity = it.quantity + 1) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pal.surface,
                            border = BorderStroke(1.dp, pal.borderStrong),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = pal.text, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            PaperTextField(
                value = plate.label ?: "",
                onValueChange = { v -> onUpdate { it.copy(label = v.ifEmpty { null }) } },
                placeholder = "Note / brand",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPlateDialog(
    defaultUnit: WeightUnit,
    onDismiss: () -> Unit,
    onAdd: (Double, WeightUnit, PlateType, Int, String) -> Unit
) {
    val pal = ClipboardTheme.palette
    var weight by remember { mutableDoubleStateOf(10.0) }
    var unit by remember { mutableStateOf(defaultUnit) }
    var type by remember { mutableStateOf(PlateType.IRON) }
    var qty by remember { mutableIntStateOf(4) }
    var label by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        ClipboardPaper {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Add plate",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = pal.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Weight", fontSize = 12.sp, color = pal.textMuted)
                        Spacer(Modifier.height(4.dp))
                        NumericField(
                            value = weight,
                            onValueChange = { weight = it },
                            min = 0.05,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Column {
                        Text("Unit", fontSize = 12.sp, color = pal.textMuted)
                        Spacer(Modifier.height(4.dp))
                        UnitToggleChip(unit = unit, onToggle = { unit = it })
                    }
                }

                Column {
                    Text("Type", fontSize = 12.sp, color = pal.textMuted)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PlateType.entries.forEach { t ->
                            PaperToggleChip(
                                checked = t == type,
                                label = t.label,
                                onCheckedChange = { type = t }
                            )
                        }
                    }
                }

                Column {
                    Text("Total qty", fontSize = 12.sp, color = pal.textMuted)
                    Spacer(Modifier.height(4.dp))
                    IntField(
                        value = qty,
                        onValueChange = { qty = it },
                        min = 0,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column {
                    Text("Note / brand", fontSize = 12.sp, color = pal.textMuted)
                    Spacer(Modifier.height(4.dp))
                    PaperTextField(
                        value = label,
                        onValueChange = { label = it },
                        placeholder = "PlateMate, Micro...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedPaperButton(text = "Cancel", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    AccentButton(
                        text = "Add plate",
                        enabled = weight > 0.0 && qty >= 0,
                        onClick = { onAdd(weight, unit, type, qty, label) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = pal.accentFg, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }
    }
}
