package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.DashboardData
import com.example.data.model.MealCycleSummary
import com.example.data.model.MealRateCycle
import com.example.data.model.MessEntryType
import com.example.data.model.MessMealEntry
import com.example.data.model.MessMember
import com.example.ui.components.AnimatedDecimalText
import com.example.ui.components.AnimatedTakaText
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.EntryMode
import com.example.ui.components.MessEntryCard
import com.example.ui.components.SheetTarget
import com.example.ui.components.rememberSoftPressScale
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularAmountMedium
import com.example.ui.theme.TabularAmountSmall
import kotlin.math.abs

private enum class MessSubTab {
    MEALS,
    DEPOSITS
}

private sealed interface MealCycleDialogTarget {
    data class Create(val startDateKey: String, val endDateKey: String) : MealCycleDialogTarget
    data class Edit(val cycle: MealRateCycle) : MealCycleDialogTarget
}

@Composable
fun MessScreen(
    data: DashboardData,
    strings: AppStrings,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectToday: () -> Unit,
    onAdjustMeal: (
        memberId: String,
        dateKey: String,
        currentMeal: MessMealEntry?,
        breakfastDelta: Double,
        lunchDelta: Double,
        dinnerDelta: Double
    ) -> Unit,
    onSetCustomMealRate: (Double?) -> Unit,
    onSetDailyMealRate: (dateKey: String, rate: Double?) -> Unit,
    onSaveMealCycle: (editingId: String?, label: String, startDateKey: String, endDateKey: String, rate: Double?) -> Unit,
    onDeleteMealCycle: (cycleId: String) -> Unit,
    onOpenSheet: (SheetTarget) -> Unit,
    onDeleteMessEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(MessSubTab.MEALS) }
    var showMealRateDialog by remember { mutableStateOf(false) }
    var showDailyMealRateDialog by remember { mutableStateOf(false) }
    var cycleDialogTarget by remember { mutableStateOf<MealCycleDialogTarget?>(null) }

    val selfMember = remember(data.members, strings.defaultMeName) {
        data.members.firstOrNull { it.selfMember }
            ?: data.members.firstOrNull()
            ?: MessMember(id = "self", name = strings.defaultMeName, selfMember = true, active = true)
    }
    val deposits = remember(data.monthMessEntries) {
        data.monthMessEntries.filter { it.messType == MessEntryType.DEPOSIT }
    }
    val dailyMealsList = remember(data.monthMeals) {
        data.monthMeals
            .filter { it.totalMeals > 0.0 }
            .sortedByDescending { it.dateKey }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mess_summary_banner", contentType = "mess_banner") {
            MessSummaryBanner(
                data = data,
                strings = strings,
                onEditMealRate = { showMealRateDialog = true }
            )
        }

        item(key = "mess_subtab_row", contentType = "subtab_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeSubTab == MessSubTab.MEALS,
                    onClick = { activeSubTab = MessSubTab.MEALS },
                    label = { Text(strings.messSubMeals) },
                    modifier = Modifier.testTag("mess_tab_meals")
                )
                FilterChip(
                    selected = activeSubTab == MessSubTab.DEPOSITS,
                    onClick = { activeSubTab = MessSubTab.DEPOSITS },
                    label = { Text(strings.messSubMembers) },
                    modifier = Modifier.testTag("mess_tab_members")
                )
            }
        }

        when (activeSubTab) {
            MessSubTab.MEALS -> {
                item(key = "mess_date_stepper", contentType = "date_stepper") {
                    DateStepperBar(
                        dateKey = data.selectedDateKey,
                        strings = strings,
                        onPrevDay = { onShiftDate(-1) },
                        onNextDay = { onShiftDate(1) },
                        onSelectDate = onSelectDate,
                        onToday = onSelectToday
                    )
                }

                item(key = "mess_personal_meal_card", contentType = "meal_card") {
                    val currentMeal = data.monthMeals.firstOrNull {
                        it.dateKey == data.selectedDateKey && it.memberId == selfMember.id
                    }
                    val dayOverrideRate = data.messSummary.dailyRates[data.selectedDateKey]
                    val matchingCycle = data.messSummary.matchingCycleForDate(data.selectedDateKey)
                    val isPendingCycle = dayOverrideRate == null && matchingCycle != null && matchingCycle.rate == null
                    val effectiveOpt = data.messSummary.effectiveRateForDate(data.selectedDateKey)
                    val isRateUnset = effectiveOpt == null || effectiveOpt <= 0.0
                    val effectiveDayRate = effectiveOpt ?: 0.0
                    val rateBadgeText = when {
                        dayOverrideRate != null -> strings.customRateBadge
                        matchingCycle != null -> matchingCycle.label.ifBlank {
                            "${LedgerFormatter.formatDateKeyLabel(matchingCycle.startDateKey)} – ${LedgerFormatter.formatDateKeyLabel(matchingCycle.endDateKey)}"
                        }
                        else -> strings.monthlyMealRateLabel
                    }
                    PersonalMealCard(
                        title = strings.messSubMeals,
                        memberId = selfMember.id,
                        meal = currentMeal,
                        effectiveDayRate = effectiveDayRate,
                        isPendingCycleRate = isPendingCycle,
                        isRateUnset = isRateUnset,
                        rateBadgeText = rateBadgeText,
                        strings = strings,
                        onAdjust = { b, l, d ->
                            onAdjustMeal(selfMember.id, data.selectedDateKey, currentMeal, b, l, d)
                        },
                        onEditDailyRate = { showDailyMealRateDialog = true }
                    )
                }

                item(key = "mess_cost_breakdown", contentType = "cost_breakdown") {
                    PersonalMessCostBreakdownCard(data = data, strings = strings)
                }

                item(key = "mess_meal_cycles", contentType = "meal_cycles") {
                    MealRateCyclesCard(
                        data = data,
                        strings = strings,
                        onAddCycle = {
                            val monthStart = LedgerFormatter.monthStartDateKey(data.selectedMonthKey)
                            val monthEnd = LedgerFormatter.monthEndDateKey(data.selectedMonthKey)
                            val latestEnd = data.messSummary.mealCycles.maxOfOrNull { it.cycle.endDateKey }
                            val suggestedStart = if (latestEnd != null && latestEnd < monthEnd) {
                                LedgerFormatter.shiftDateKey(latestEnd, 1)
                            } else {
                                monthStart
                            }
                            cycleDialogTarget = MealCycleDialogTarget.Create(
                                startDateKey = suggestedStart,
                                endDateKey = monthEnd
                            )
                        },
                        onEditCycle = { cycle ->
                            cycleDialogTarget = MealCycleDialogTarget.Edit(cycle)
                        },
                        onDeleteCycle = onDeleteMealCycle
                    )
                }

                item(key = "mess_daily_list_hdr", contentType = "section_header") {
                    Text(
                        text = "${strings.dailyMealListTitle} (${dailyMealsList.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (dailyMealsList.isEmpty()) {
                    item(key = "mess_daily_empty", contentType = "empty_state") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                        ) {
                            Text(
                                text = strings.dailyMealListEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = dailyMealsList,
                        key = { it.dateKey },
                        contentType = { "daily_meal_row" }
                    ) { meal ->
                        val dayOverride = data.messSummary.dailyRates[meal.dateKey]
                        val matchingCycle = data.messSummary.matchingCycleForDate(meal.dateKey)
                        val isPending = dayOverride == null && matchingCycle != null && matchingCycle.rate == null
                        val dayRate = data.messSummary.effectiveRateForDate(meal.dateKey) ?: 0.0
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(160, easing = FastOutSlowInEasing),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(120, easing = FastOutSlowInEasing)
                            )
                        ) {
                            DailyMealHistoryRow(
                                meal = meal,
                                effectiveRate = dayRate,
                                isPendingRate = isPending,
                                isSelected = meal.dateKey == data.selectedDateKey,
                                strings = strings,
                                onClick = { onSelectDate(meal.dateKey) }
                            )
                        }
                    }
                }
            }

            MessSubTab.DEPOSITS -> {
                item(key = "mess_deposit_balance", contentType = "deposit_balance") {
                    PersonalDepositBalanceCard(
                        data = data,
                        strings = strings,
                        onAddDeposit = { onOpenSheet(SheetTarget.Create(EntryMode.DEPOSIT)) }
                    )
                }

                if (deposits.isEmpty()) {
                    item(key = "mess_deposit_empty", contentType = "empty_state") {
                        EmptyLedgerState(
                            title = strings.depositsTitle,
                            body = strings.emptyOverviewBody,
                            ctaLabel = strings.modeDeposit,
                            onCtaClick = { onOpenSheet(SheetTarget.Create(EntryMode.DEPOSIT)) }
                        )
                    }
                } else {
                    item(key = "mess_deposit_hdr", contentType = "section_header") {
                        Text(
                            text = strings.depositsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(
                        items = deposits,
                        key = { it.id },
                        contentType = { "mess_entry_card" }
                    ) { entry ->
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(160, easing = FastOutSlowInEasing),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(120, easing = FastOutSlowInEasing)
                            )
                        ) {
                            MessEntryCard(
                                entry = entry,
                                memberName = selfMember.name,
                                strings = strings,
                                onClick = { onOpenSheet(SheetTarget.EditMess(entry)) },
                                onDelete = { onDeleteMessEntry(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMealRateDialog) {
        SetMealRateDialog(
            currentRate = data.messSummary.monthlyCustomRate,
            strings = strings,
            onDismiss = { showMealRateDialog = false },
            onSave = { rate ->
                onSetCustomMealRate(rate)
                showMealRateDialog = false
            }
        )
    }

    if (showDailyMealRateDialog) {
        SetDailyMealRateDialog(
            dateKey = data.selectedDateKey,
            currentDailyRate = data.messSummary.dailyRates[data.selectedDateKey],
            strings = strings,
            onDismiss = { showDailyMealRateDialog = false },
            onSave = { rate ->
                onSetDailyMealRate(data.selectedDateKey, rate)
                showDailyMealRateDialog = false
            }
        )
    }

    val activeCycleTarget = cycleDialogTarget
    if (activeCycleTarget != null) {
        MealCycleDialog(
            target = activeCycleTarget,
            strings = strings,
            onDismiss = { cycleDialogTarget = null },
            onSave = { editingId, label, startKey, endKey, rate ->
                onSaveMealCycle(editingId, label, startKey, endKey, rate)
                cycleDialogTarget = null
            }
        )
    }
}

@Composable
private fun MessSummaryBanner(
    data: DashboardData,
    strings: AppStrings,
    onEditMealRate: () -> Unit
) {
    val summary = data.messSummary
    val selfNet = summary.closingBalance
    val badgeColor by animateColorAsState(
        targetValue = when {
            selfNet > 0.5 -> IncomeGreen
            selfNet < -0.5 -> ExpenseRose
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "mess_badge_fg"
    )
    val badgeBg by animateColorAsState(
        targetValue = when {
            selfNet > 0.5 -> MaterialTheme.colorScheme.primaryContainer
            selfNet < -0.5 -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "mess_badge_bg"
    )
    val badgeLabel = when {
        selfNet > 0.5 -> "${strings.youWillGetBackLabel}: ${LedgerFormatter.formatTaka(selfNet)}"
        selfNet < -0.5 -> "${strings.youNeedToPayLabel}: ${LedgerFormatter.formatTaka(abs(selfNet))}"
        else -> strings.settled
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val explicitRate = summary.monthlyCustomRate?.takeIf { it > 0.0 }
                    Text(
                        text = if (explicitRate != null) {
                            "${strings.monthlyMealRateLabel} (${strings.customRateBadge})"
                        } else {
                            strings.monthlyMealRateLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (explicitRate != null) {
                        AnimatedTakaText(
                            amount = explicitRate,
                            style = TabularAmountMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (summary.hasAnyPricing) {
                        Text(
                            text = strings.cycleBasedRateLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = strings.mealRateNotSetLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.ui.graphics.Color(0xFFD97706)
                        )
                        Text(
                            text = strings.setRateAtMonthEndHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                val editRateInteraction = remember { MutableInteractionSource() }
                val editRateScale by rememberSoftPressScale(editRateInteraction, pressedScale = 0.95f)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = editRateScale
                            scaleY = editRateScale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = editRateInteraction,
                            indication = ripple(),
                            onClick = onEditMealRate
                        )
                        .minimumInteractiveComponentSize()
                        .testTag("edit_meal_rate_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.setMealRateLabel,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.changeRateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            if (abs(summary.openingBalance) > 0.5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.openingBalanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LedgerFormatter.formatTaka(summary.openingBalance, showSign = true),
                        style = TabularAmountSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (summary.openingBalance >= 0.0) IncomeGreen else ExpenseRose
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.mealsEatenLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedDecimalText(
                        value = summary.totalMeals,
                        style = TabularAmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.messFoodPaidLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedTakaText(
                        amount = data.myMessDepositsPaid,
                        style = TabularAmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.totalMessExpenses,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedTakaText(
                        amount = data.myMessCost,
                        style = TabularAmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalMessCostBreakdownCard(
    data: DashboardData,
    strings: AppStrings
) {
    val mealFoodCost = data.messSummary.selfSettlement?.mealCost ?: 0.0
    val explicitRate = data.messSummary.monthlyCustomRate?.takeIf { it > 0.0 }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("personal_mess_breakdown_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.sharedSplitTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryColumn(
                    label = strings.mealsEatenLabel,
                    value = LedgerFormatter.formatDecimal(data.messSummary.totalMeals),
                    modifier = Modifier.weight(1f)
                )
                if (explicitRate != null) {
                    SummaryColumn(
                        label = strings.mealRateLabel,
                        value = LedgerFormatter.formatTaka(explicitRate),
                        modifier = Modifier.weight(1f)
                    )
                }
                SummaryColumn(
                    label = strings.activeRoommatesLabel,
                    value = if (data.messSummary.hasAnyPricing || mealFoodCost > 0.0) LedgerFormatter.formatTaka(mealFoodCost) else "—",
                    modifier = Modifier.weight(1f)
                )
            }
            if (data.messSummary.totalFixedBills > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.perPersonShareLabel}: ${LedgerFormatter.formatTaka(data.messSummary.totalFixedBills)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.totalMessExpenses}: ${LedgerFormatter.formatTaka(data.myMessCost)}",
                        style = TabularAmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalDepositBalanceCard(
    data: DashboardData,
    strings: AppStrings,
    onAddDeposit: () -> Unit
) {
    val net = data.messSummary.closingBalance
    val netColor = when {
        net > 0.5 -> IncomeGreen
        net < -0.5 -> ExpenseRose
        else -> MaterialTheme.colorScheme.onSurface
    }
    val netText = when {
        net > 0.5 -> "${strings.youWillGetBackLabel}: ${LedgerFormatter.formatTaka(net)}"
        net < -0.5 -> "${strings.youNeedToPayLabel}: ${LedgerFormatter.formatTaka(abs(net))}"
        else -> strings.settled
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("personal_deposit_balance_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.membersTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = netText,
                    style = MaterialTheme.typography.labelLarge,
                    color = netColor
                )
            }

            if (abs(data.messSummary.openingBalance) > 0.5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.openingBalanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LedgerFormatter.formatTaka(data.messSummary.openingBalance, showSign = true),
                        style = TabularAmountSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (data.messSummary.openingBalance >= 0.0) IncomeGreen else ExpenseRose
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryColumn(
                    label = strings.messFoodPaidLabel,
                    value = LedgerFormatter.formatTaka(data.myMessDepositsPaid),
                    modifier = Modifier.weight(1f)
                )
                SummaryColumn(
                    label = strings.totalMessExpenses,
                    value = LedgerFormatter.formatTaka(data.myMessCost),
                    modifier = Modifier.weight(1f)
                )
                SummaryColumn(
                    label = strings.mealsEatenLabel,
                    value = LedgerFormatter.formatDecimal(data.messSummary.totalMeals),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onAddDeposit,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("add_deposit_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.modeDeposit)
            }
        }
    }
}

@Composable
private fun SetMealRateDialog(
    currentRate: Double?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var rateText by remember {
        mutableStateOf(if (currentRate != null && currentRate > 0.0) LedgerFormatter.formatDecimal(currentRate) else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.setMealRateLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() || it == '.' }) {
                            rateText = input
                        }
                    },
                    label = { Text(strings.mealRateLabel) },
                    prefix = { Text("৳ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_meal_rate_input")
                )
                Text(
                    text = strings.mealRateHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    onSave(if (parsed != null && parsed > 0.0) parsed else null)
                },
                modifier = Modifier.testTag("save_meal_rate_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = { onSave(null) }) {
                Text(strings.autoRateLabel)
            }
        }
    )
}

@Composable
private fun SetDailyMealRateDialog(
    dateKey: String,
    currentDailyRate: Double?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var rateText by remember(dateKey) {
        mutableStateOf(
            if (currentDailyRate != null && currentDailyRate > 0.0) {
                LedgerFormatter.formatDecimal(currentDailyRate)
            } else {
                ""
            }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.setDailyMealRateTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = LedgerFormatter.formatDateKeyLabel(dateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() || it == '.' }) {
                            rateText = input
                        }
                    },
                    label = { Text(strings.dailyMealRateLabel) },
                    prefix = { Text("৳ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_meal_rate_input")
                )
                Text(
                    text = strings.dailyMealRateHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    onSave(if (parsed != null && parsed > 0.0) parsed else null)
                },
                modifier = Modifier.testTag("save_daily_meal_rate_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = { onSave(null) }) {
                Text(strings.useMonthlyRateLabel)
            }
        }
    )
}

@Composable
private fun SummaryColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TabularAmountSmall,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateStepperBar(
    dateKey: String,
    strings: AppStrings,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (String) -> Unit,
    onToday: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevDay,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prev_day_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = { showDatePicker = true })
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("pick_meal_date_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = strings.pickDateLabel,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                AnimatedContent(
                    targetState = dateKey,
                    transitionSpec = {
                        fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(110, easing = FastOutSlowInEasing))
                    },
                    label = "date_stepper_label"
                ) { key ->
                    Text(
                        text = LedgerFormatter.formatDateKeyLabel(key),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onToday, modifier = Modifier.testTag("today_button")) {
                    Text(strings.todayLabel)
                }
                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("next_day_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LedgerFormatter.dateKeyToUtcMidnight(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            onSelectDate(LedgerFormatter.utcMidnightToDateKey(utcMillis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_meal_date_button")
                ) {
                    Text(strings.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PersonalMealCard(
    title: String,
    memberId: String,
    meal: MessMealEntry?,
    effectiveDayRate: Double,
    isPendingCycleRate: Boolean,
    isRateUnset: Boolean,
    rateBadgeText: String,
    strings: AppStrings,
    onAdjust: (breakfastDelta: Double, lunchDelta: Double, dinnerDelta: Double) -> Unit,
    onEditDailyRate: () -> Unit
) {
    val dayMeals = meal?.totalMeals ?: 0.0
    val hasValidDayRate = !isPendingCycleRate && !isRateUnset && effectiveDayRate > 0.0
    val dayCost = if (hasValidDayRate) dayMeals * effectiveDayRate else 0.0

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .testTag("meal_card_$memberId")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AnimatedDecimalText(
                    value = dayMeals,
                    suffix = " ${strings.mealsEatenLabel}",
                    style = TabularAmountSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealStepper(
                    label = strings.breakfastLabel,
                    value = meal?.breakfast ?: 0.0,
                    onDec = { onAdjust(-1.0, 0.0, 0.0) },
                    onInc = { onAdjust(1.0, 0.0, 0.0) },
                    tagPrefix = "${memberId}_breakfast",
                    modifier = Modifier.weight(1f)
                )
                MealStepper(
                    label = strings.lunchLabel,
                    value = meal?.lunch ?: 0.0,
                    onDec = { onAdjust(0.0, -1.0, 0.0) },
                    onInc = { onAdjust(0.0, 1.0, 0.0) },
                    tagPrefix = "${memberId}_lunch",
                    modifier = Modifier.weight(1f)
                )
                MealStepper(
                    label = strings.dinnerLabel,
                    value = meal?.dinner ?: 0.0,
                    onDec = { onAdjust(0.0, 0.0, -1.0) },
                    onInc = { onAdjust(0.0, 0.0, 1.0) },
                    tagPrefix = "${memberId}_dinner",
                    modifier = Modifier.weight(1f)
                )
            }

            // Per-Day Meal Price & Day Cost Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isPendingCycleRate -> "${strings.dailyMealRateLabel}: ${strings.pendingRateBadge}"
                                isRateUnset -> "${strings.dailyMealRateLabel}: ${strings.mealRateNotSetLabel}"
                                else -> "${strings.dailyMealRateLabel}: ${LedgerFormatter.formatTaka(effectiveDayRate)} ($rateBadgeText)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!hasValidDayRate) androidx.compose.ui.graphics.Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${strings.todayMealCostLabel}: ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hasValidDayRate) {
                                AnimatedTakaText(
                                    amount = dayCost,
                                    style = TabularAmountSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Text(
                                    text = strings.setRateAtMonthEndHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    val chipInteraction = remember { MutableInteractionSource() }
                    val chipScale by rememberSoftPressScale(chipInteraction, pressedScale = 0.95f)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = chipInteraction,
                                indication = ripple(),
                                onClick = onEditDailyRate
                            )
                            .minimumInteractiveComponentSize()
                            .testTag("edit_daily_meal_rate_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.setDailyMealRateTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.changeRateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MealStepper(
    label: String,
    value: Double,
    onDec: () -> Unit,
    onInc: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onDec,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_dec")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $label",
                        modifier = Modifier.size(16.dp)
                    )
                }
                AnimatedDecimalText(
                    value = value,
                    style = TabularAmountSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onInc,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_inc")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $label",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyMealHistoryRow(
    meal: MessMealEntry,
    effectiveRate: Double,
    isPendingRate: Boolean,
    isSelected: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSoftPressScale(interactionSource)
    val dayCost = if (isPendingRate) 0.0 else meal.totalMeals * effectiveRate
    val breakdown = buildList {
        if (meal.breakfast > 0.0) add("${strings.breakfastLabel}: ${LedgerFormatter.formatDecimal(meal.breakfast)}")
        if (meal.lunch > 0.0) add("${strings.lunchLabel}: ${LedgerFormatter.formatDecimal(meal.lunch)}")
        if (meal.dinner > 0.0) add("${strings.dinnerLabel}: ${LedgerFormatter.formatDecimal(meal.dinner)}")
    }.joinToString(" • ")

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium
            )
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .testTag("daily_meal_row_${meal.dateKey}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = LedgerFormatter.formatDateKeyLabel(meal.dateKey),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = breakdown,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${LedgerFormatter.formatDecimal(meal.totalMeals)} ${strings.mealsUnit}",
                    style = TabularAmountSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isPendingRate) {
                    Text(
                        text = strings.pendingRateBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color(0xFFD97706)
                    )
                } else if (effectiveRate > 0.0) {
                    Text(
                        text = LedgerFormatter.formatTaka(dayCost),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MealRateCyclesCard(
    data: DashboardData,
    strings: AppStrings,
    onAddCycle: () -> Unit,
    onEditCycle: (MealRateCycle) -> Unit,
    onDeleteCycle: (String) -> Unit
) {
    val cycles = data.messSummary.mealCycles
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("meal_rate_cycles_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.mealCyclesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onAddCycle,
                    modifier = Modifier.testTag("add_meal_cycle_button")
                ) {
                    Text(strings.addMealCycleLabel)
                }
            }

            if (cycles.isEmpty()) {
                Text(
                    text = strings.mealCycleEmptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                cycles.forEach { summary ->
                    MealCycleRowItem(
                        summary = summary,
                        strings = strings,
                        onEdit = { onEditCycle(summary.cycle) },
                        onDelete = { onDeleteCycle(summary.cycle.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MealCycleRowItem(
    summary: MealCycleSummary,
    strings: AppStrings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cycle = summary.cycle
    val dateRange = "${LedgerFormatter.formatDateKeyLabel(cycle.startDateKey)} – ${LedgerFormatter.formatDateKeyLabel(cycle.endDateKey)}"
    val isPending = cycle.rate == null || cycle.rate <= 0.0

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onEdit)
            .testTag("meal_cycle_item_${cycle.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (cycle.label.isNotBlank()) {
                    Text(
                        text = cycle.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = dateRange,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${LedgerFormatter.formatDecimal(summary.mealsInMonth)} ${strings.mealsUnit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isPending) {
                        Text(
                            text = "• ${strings.pendingRateBadge}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.ui.graphics.Color(0xFFD97706)
                        )
                    } else {
                        Text(
                            text = "• ${LedgerFormatter.formatTaka(cycle.rate!!)}/${strings.mealsUnit} = ${LedgerFormatter.formatTaka(summary.costInMonth)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IncomeGreen
                        )
                    }
                }
            }
            TextButton(onClick = onEdit) {
                Text(if (isPending) strings.setRateActionLabel else strings.changeRateLabel)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_meal_cycle_${cycle.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteLabel,
                    tint = ExpenseRose.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealCycleDialog(
    target: MealCycleDialogTarget,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (editingId: String?, label: String, startDateKey: String, endDateKey: String, rate: Double?) -> Unit
) {
    val editingCycle = (target as? MealCycleDialogTarget.Edit)?.cycle
    var label by remember(target) { mutableStateOf(editingCycle?.label ?: "") }
    var startDateKey by remember(target) {
        mutableStateOf(
            when (target) {
                is MealCycleDialogTarget.Create -> target.startDateKey
                is MealCycleDialogTarget.Edit -> target.cycle.startDateKey
            }
        )
    }
    var endDateKey by remember(target) {
        mutableStateOf(
            when (target) {
                is MealCycleDialogTarget.Create -> target.endDateKey
                is MealCycleDialogTarget.Edit -> target.cycle.endDateKey
            }
        )
    }
    var rateText by remember(target) {
        mutableStateOf(
            editingCycle?.rate?.takeIf { it > 0.0 }?.let { LedgerFormatter.formatDecimal(it) } ?: ""
        )
    }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editingCycle != null) strings.editMealCycleTitle else strings.newMealCycleTitle
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 40) label = it },
                    label = { Text(strings.cycleNameLabel) },
                    placeholder = { Text(strings.cycleNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_cycle_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { pickingStart = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = strings.startDateLabel)
                        },
                        label = {
                            Column {
                                Text(strings.startDateLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    LedgerFormatter.formatDateKeyLabel(startDateKey),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meal_cycle_start_date_btn")
                    )
                    FilterChip(
                        selected = true,
                        onClick = { pickingStart = false },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = strings.endDateLabel)
                        },
                        label = {
                            Column {
                                Text(strings.endDateLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    LedgerFormatter.formatDateKeyLabel(endDateKey),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("meal_cycle_end_date_btn")
                    )
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() || it == '.' }) {
                            rateText = input
                        }
                    },
                    label = { Text(strings.cycleRateLabel) },
                    prefix = { Text("৳ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_cycle_rate_input")
                )
                Text(
                    text = strings.cycleRateHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    onSave(editingCycle?.id, label, startDateKey, endDateKey, parsed)
                },
                modifier = Modifier.testTag("save_meal_cycle_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    val isPickingStart = pickingStart
    if (isPickingStart != null) {
        val initialKey = if (isPickingStart) startDateKey else endDateKey
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LedgerFormatter.dateKeyToUtcMidnight(initialKey)
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedKey = LedgerFormatter.utcMidnightToDateKey(utcMillis)
                            if (isPickingStart) {
                                startDateKey = pickedKey
                                if (endDateKey < startDateKey) endDateKey = startDateKey
                            } else {
                                endDateKey = pickedKey
                                if (endDateKey < startDateKey) startDateKey = endDateKey
                            }
                        }
                        pickingStart = null
                    },
                    modifier = Modifier.testTag("confirm_cycle_date_button")
                ) {
                    Text(strings.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
