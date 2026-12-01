package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExpenseRose
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.MessEntryType
import com.example.data.model.MessLedgerEntry
import com.example.data.model.MessMember
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import java.util.Calendar

enum class EntryMode {
    EXPENSE,
    BKASH_SPEND,
    INCOME,
    BKASH_CASHIN,
    BKASH_CASHOUT,
    BAZAR,
    FIXED_BILL,
    DEPOSIT,
    LOAN_GIVEN,
    LOAN_RETURNED,
    LOAN_TAKEN,
    LOAN_REPAID
}

sealed interface SheetTarget {
    data class Create(
        val initialMode: EntryMode,
        val initialCategory: TransactionCategory? = null,
        val initialTitle: String? = null,
        val initialAmount: Double? = null,
        val initialWallet: WalletType = WalletType.CASH
    ) : SheetTarget
    data class EditPersonal(val tx: PersonalTransaction) : SheetTarget
    data class EditMess(val entry: MessLedgerEntry) : SheetTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntrySheet(
    target: SheetTarget,
    selectedMonthKey: String,
    members: List<MessMember>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSavePersonal: (
        editingId: String?,
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        dateMillis: Long,
        wallet: WalletType,
        dueDateMillis: Long,
        loanSettled: Boolean,
        settledDateMillis: Long
    ) -> Unit,
    onSaveMess: (
        editingId: String?,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType
    ) -> Unit,
    onDeletePersonal: ((String) -> Unit)? = null,
    onDeleteMess: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialMode = when (target) {
        is SheetTarget.Create -> target.initialMode
        is SheetTarget.EditPersonal -> when {
            target.tx.transactionCategory == TransactionCategory.LOAN_GIVEN -> EntryMode.LOAN_GIVEN
            target.tx.transactionCategory == TransactionCategory.LOAN_RETURNED -> EntryMode.LOAN_RETURNED
            target.tx.transactionCategory == TransactionCategory.LOAN_TAKEN -> EntryMode.LOAN_TAKEN
            target.tx.transactionCategory == TransactionCategory.LOAN_REPAID -> EntryMode.LOAN_REPAID
            target.tx.transactionCategory == TransactionCategory.BKASH_CASHIN -> EntryMode.BKASH_CASHIN
            target.tx.transactionCategory == TransactionCategory.BKASH_CASHOUT -> EntryMode.BKASH_CASHOUT
            target.tx.transactionType == TransactionType.INCOME -> EntryMode.INCOME
            target.tx.transactionCategory.isBkashOnlyExpenseCategory ||
                target.tx.walletType == WalletType.BKASH -> EntryMode.BKASH_SPEND
            else -> EntryMode.EXPENSE
        }
        is SheetTarget.EditMess -> when (target.entry.messType) {
            MessEntryType.BAZAR -> EntryMode.BAZAR
            MessEntryType.FIXED_BILL -> EntryMode.FIXED_BILL
            MessEntryType.DEPOSIT -> EntryMode.DEPOSIT
        }
    }
    val editingPersonalId = (target as? SheetTarget.EditPersonal)?.tx?.id
    val editingMessId = (target as? SheetTarget.EditMess)?.entry?.id
    val isEditing = editingPersonalId != null || editingMessId != null

    var mode by remember(target) { mutableStateOf(initialMode) }
    var amountText by remember(target) {
        mutableStateOf(
            when (target) {
                is SheetTarget.EditPersonal -> LedgerFormatter.formatDecimal(target.tx.amount)
                is SheetTarget.EditMess -> LedgerFormatter.formatDecimal(target.entry.amount)
                is SheetTarget.Create -> target.initialAmount?.let { LedgerFormatter.formatDecimal(it) } ?: ""
            }
        )
    }
    var titleOrNote by remember(target) {
        mutableStateOf(
            when (target) {
                is SheetTarget.EditPersonal -> target.tx.note
                is SheetTarget.EditMess -> target.entry.title
                is SheetTarget.Create -> target.initialTitle ?: ""
            }
        )
    }
    var selectedCategory by remember(target) {
        mutableStateOf(
            when (target) {
                is SheetTarget.EditPersonal -> target.tx.transactionCategory
                is SheetTarget.Create -> target.initialCategory ?: when (initialMode) {
                    EntryMode.INCOME -> TransactionCategory.ALLOWANCE
                    EntryMode.BKASH_SPEND -> TransactionCategory.BKASH_SEND_MONEY
                    EntryMode.LOAN_GIVEN -> TransactionCategory.LOAN_GIVEN
                    EntryMode.LOAN_RETURNED -> TransactionCategory.LOAN_RETURNED
                    EntryMode.LOAN_TAKEN -> TransactionCategory.LOAN_TAKEN
                    EntryMode.LOAN_REPAID -> TransactionCategory.LOAN_REPAID
                    EntryMode.BKASH_CASHIN -> TransactionCategory.BKASH_CASHIN
                    EntryMode.BKASH_CASHOUT -> TransactionCategory.BKASH_CASHOUT
                    else -> TransactionCategory.FOOD_TEA
                }
                else -> TransactionCategory.FOOD_TEA
            }
        )
    }
    var selectedWallet by remember(target) {
        mutableStateOf(
            when (target) {
                is SheetTarget.EditPersonal -> when {
                    target.tx.transactionCategory.isBkashTransferCategory ||
                        target.tx.transactionCategory.isBkashOnlyExpenseCategory -> WalletType.BKASH
                    else -> target.tx.walletType
                }
                is SheetTarget.EditMess -> target.entry.walletType
                is SheetTarget.Create -> when {
                    target.initialMode == EntryMode.BKASH_CASHOUT ||
                        target.initialMode == EntryMode.BKASH_CASHIN ||
                        target.initialMode == EntryMode.BKASH_SPEND ||
                        target.initialCategory?.isBkashOnlyExpenseCategory == true -> WalletType.BKASH
                    else -> target.initialWallet
                }
            }
        )
    }
    val defaultSelfId = members.firstOrNull { it.selfMember }?.id ?: members.firstOrNull()?.id ?: "self"
    var selectedMemberId by remember(target) {
        mutableStateOf(
            when (target) {
                is SheetTarget.EditMess -> target.entry.memberId
                else -> defaultSelfId
            }
        )
    }
    val defaultDateMillis = remember(target, selectedMonthKey) {
        when (target) {
            is SheetTarget.EditPersonal -> target.tx.dateMillis
            is SheetTarget.EditMess -> target.entry.dateMillis
            is SheetTarget.Create -> LedgerFormatter.defaultDateMillisForMonth(selectedMonthKey)
        }
    }
    var dateMillis by remember(target) { mutableLongStateOf(defaultDateMillis) }
    var dueDateMillis by remember(target) {
        mutableLongStateOf((target as? SheetTarget.EditPersonal)?.tx?.dueDateMillis ?: 0L)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showDueTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEditing) strings.editEntryTitle else strings.quickAddTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!isEditing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        EntryMode.EXPENSE to strings.modeExpense,
                        EntryMode.BKASH_SPEND to strings.modeBkashSpend,
                        EntryMode.INCOME to strings.modeIncome,
                        EntryMode.BKASH_CASHIN to strings.modeBkashCashIn,
                        EntryMode.BKASH_CASHOUT to strings.modeBkashCashOut,
                        EntryMode.DEPOSIT to strings.modeDeposit,
                        EntryMode.LOAN_GIVEN to strings.modeLoanGiven,
                        EntryMode.LOAN_RETURNED to strings.modeLoanReturned,
                        EntryMode.LOAN_TAKEN to strings.modeLoanTaken,
                        EntryMode.LOAN_REPAID to strings.modeLoanRepaid
                    )
                    modes.forEach { (itemMode, label) ->
                        FilterChip(
                            selected = mode == itemMode,
                            onClick = {
                                mode = itemMode
                                validationError = null
                                selectedCategory = when (itemMode) {
                                    EntryMode.INCOME -> if (selectedCategory.isIncomeCategory &&
                                        !selectedCategory.isLoanCategory
                                    ) selectedCategory else TransactionCategory.ALLOWANCE
                                    EntryMode.BKASH_SPEND -> if (!selectedCategory.isIncomeCategory &&
                                        !selectedCategory.isBkashTransferCategory &&
                                        !selectedCategory.isLoanCategory
                                    ) selectedCategory else TransactionCategory.BKASH_SEND_MONEY
                                    EntryMode.EXPENSE -> if (!selectedCategory.isIncomeCategory &&
                                        !selectedCategory.isLoanCategory &&
                                        !selectedCategory.isBkashTransferCategory
                                    ) selectedCategory else TransactionCategory.FOOD_TEA
                                    EntryMode.LOAN_GIVEN -> TransactionCategory.LOAN_GIVEN
                                    EntryMode.LOAN_RETURNED -> TransactionCategory.LOAN_RETURNED
                                    EntryMode.LOAN_TAKEN -> TransactionCategory.LOAN_TAKEN
                                    EntryMode.LOAN_REPAID -> TransactionCategory.LOAN_REPAID
                                    EntryMode.BKASH_CASHIN -> TransactionCategory.BKASH_CASHIN
                                    EntryMode.BKASH_CASHOUT -> TransactionCategory.BKASH_CASHOUT
                                    else -> selectedCategory
                                }
                                selectedWallet = when (itemMode) {
                                    EntryMode.BKASH_CASHOUT, EntryMode.BKASH_CASHIN, EntryMode.BKASH_SPEND -> WalletType.BKASH
                                    EntryMode.EXPENSE -> if (selectedCategory.isBkashOnlyExpenseCategory) WalletType.BKASH else selectedWallet
                                    EntryMode.INCOME, EntryMode.LOAN_RETURNED, EntryMode.LOAN_GIVEN,
                                    EntryMode.LOAN_TAKEN, EntryMode.LOAN_REPAID -> selectedWallet
                                    else -> WalletType.CASH
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("mode_chip_${itemMode.name.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.length <= 10 && input.all { it.isDigit() || it == '.' }) {
                        amountText = input
                        validationError = null
                    }
                },
                label = { Text(strings.amountLabel) },
                prefix = { Text("৳ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_amount_input")
            )

            val isLoanMode = mode == EntryMode.LOAN_GIVEN ||
                mode == EntryMode.LOAN_RETURNED ||
                mode == EntryMode.LOAN_TAKEN ||
                mode == EntryMode.LOAN_REPAID
            val isPersonal = mode == EntryMode.EXPENSE || mode == EntryMode.BKASH_SPEND ||
                mode == EntryMode.INCOME || isLoanMode ||
                mode == EntryMode.BKASH_CASHOUT || mode == EntryMode.BKASH_CASHIN

            if (mode == EntryMode.INCOME || isLoanMode || mode == EntryMode.EXPENSE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.walletLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedWallet == WalletType.CASH,
                            onClick = {
                                selectedWallet = WalletType.CASH
                                if (selectedCategory.isBkashOnlyExpenseCategory) {
                                    selectedCategory = TransactionCategory.OTHER
                                }
                            },
                            label = { Text(strings.walletCashLabel) },
                            modifier = Modifier.testTag("wallet_chip_cash")
                        )
                        FilterChip(
                            selected = selectedWallet == WalletType.BKASH,
                            onClick = { selectedWallet = WalletType.BKASH },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = null
                                )
                            },
                            label = { Text(strings.walletBkashLabel) },
                            modifier = Modifier.testTag("wallet_chip_bkash")
                        )
                    }
                    if (mode == EntryMode.EXPENSE || mode == EntryMode.LOAN_GIVEN || mode == EntryMode.LOAN_REPAID) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selectedWallet == WalletType.BKASH) {
                                BkashAccent.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (selectedWallet == WalletType.BKASH) {
                                    strings.bkashDirectSpendHint
                                } else {
                                    strings.expenseFromCashHint
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedWallet == WalletType.BKASH) {
                                    BkashAccent
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            } else if (mode == EntryMode.BKASH_SPEND) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = BkashAccent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.bkashDirectSpendHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = BkashAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (mode == EntryMode.BKASH_CASHIN) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = BkashAccent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.bkashCashInHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = BkashAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (mode != EntryMode.BKASH_CASHOUT) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.expenseFromCashHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            AnimatedVisibility(
                visible = mode == EntryMode.DEPOSIT,
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.messPurposeChipsTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        strings.messPurposePresets.forEach { preset ->
                            FilterChip(
                                selected = titleOrNote.equals(preset, ignoreCase = true),
                                onClick = { titleOrNote = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = mode == EntryMode.EXPENSE && selectedCategory == TransactionCategory.FOOD_TEA,
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.outsideFoodPresetsTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        strings.outsideFoodPresets.forEach { preset ->
                            FilterChip(
                                selected = titleOrNote.equals(preset, ignoreCase = true),
                                onClick = { titleOrNote = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isEditing && mode == EntryMode.FIXED_BILL,
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        strings.presetBuaBill,
                        strings.presetRent,
                        strings.presetElectricity,
                        strings.presetGas,
                        strings.presetWifi,
                        strings.presetGroceries
                    ).forEach { preset ->
                        FilterChip(
                            selected = titleOrNote.equals(preset, ignoreCase = true),
                            onClick = { titleOrNote = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = titleOrNote,
                onValueChange = { input ->
                    val maxLen = if (isPersonal) 140 else 100
                    if (input.length <= maxLen) {
                        titleOrNote = input
                        validationError = null
                    }
                },
                label = {
                    Text(
                        when (mode) {
                            EntryMode.INCOME -> strings.incomeNoteLabel
                            EntryMode.EXPENSE, EntryMode.BKASH_SPEND -> strings.noteLabel
                            EntryMode.LOAN_GIVEN -> strings.loanGivenNoteLabel
                            EntryMode.LOAN_RETURNED -> strings.loanReturnedNoteLabel
                            EntryMode.LOAN_TAKEN -> strings.loanTakenNoteLabel
                            EntryMode.LOAN_REPAID -> strings.loanRepaidNoteLabel
                            EntryMode.BKASH_CASHIN -> strings.modeBkashCashIn
                            EntryMode.BKASH_CASHOUT -> strings.modeBkashCashOut
                            else -> strings.titleLabel
                        }
                    )
                },
                placeholder = {
                    val hint = when (mode) {
                        EntryMode.EXPENSE -> strings.expenseItemPlaceholder
                        EntryMode.BKASH_SPEND -> strings.bkashSpendNotePlaceholder
                        EntryMode.DEPOSIT -> strings.messPurposeHint
                        EntryMode.LOAN_GIVEN -> strings.loanGivenPlaceholder
                        EntryMode.LOAN_RETURNED -> strings.loanReturnedPlaceholder
                        EntryMode.LOAN_TAKEN -> strings.loanTakenPlaceholder
                        EntryMode.LOAN_REPAID -> strings.loanRepaidPlaceholder
                        EntryMode.BKASH_CASHIN -> strings.bkashCashInNotePlaceholder
                        EntryMode.BKASH_CASHOUT -> strings.bkashCashOutNotePlaceholder
                        else -> ""
                    }
                    if (hint.isNotEmpty()) Text(hint)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_note_input")
            )

            AnimatedVisibility(
                visible = mode == EntryMode.LOAN_GIVEN || mode == EntryMode.LOAN_TAKEN,
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (mode == EntryMode.LOAN_TAKEN) strings.loanDueRepayTitle else strings.loanDueTimeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (dueDateMillis > 0L) {
                                Text(
                                    text = LedgerFormatter.formatShortDateTime(dueDateMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = strings.loanDueOptionalHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = { dueDateMillis = System.currentTimeMillis() + 3L * 86_400_000L },
                                label = { Text(strings.loanDueIn3Days) },
                                modifier = Modifier.testTag("loan_due_3d")
                            )
                            FilterChip(
                                selected = false,
                                onClick = { dueDateMillis = System.currentTimeMillis() + 7L * 86_400_000L },
                                label = { Text(strings.loanDueIn7Days) },
                                modifier = Modifier.testTag("loan_due_7d")
                            )
                            FilterChip(
                                selected = false,
                                onClick = { dueDateMillis = System.currentTimeMillis() + 15L * 86_400_000L },
                                label = { Text(strings.loanDueIn15Days) },
                                modifier = Modifier.testTag("loan_due_15d")
                            )
                            FilterChip(
                                selected = dueDateMillis > 0L,
                                onClick = { showDueDatePicker = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                },
                                label = { Text(strings.pickDateLabel) },
                                modifier = Modifier.testTag("loan_due_pick_date")
                            )
                            FilterChip(
                                selected = dueDateMillis > 0L,
                                onClick = { showDueTimePicker = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                                },
                                label = { Text(strings.loanDuePickTimeLabel) },
                                modifier = Modifier.testTag("loan_due_pick_time")
                            )
                            if (dueDateMillis > 0L) {
                                FilterChip(
                                    selected = false,
                                    onClick = { dueDateMillis = 0L },
                                    label = { Text(strings.loanDueClearLabel) },
                                    modifier = Modifier.testTag("loan_due_clear")
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = mode == EntryMode.EXPENSE || mode == EntryMode.BKASH_SPEND || mode == EntryMode.INCOME,
                enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.categoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val availableCategories = when (mode) {
                        EntryMode.INCOME -> listOf(
                            TransactionCategory.ALLOWANCE,
                            TransactionCategory.TUITION,
                            TransactionCategory.LOAN_RETURNED,
                            TransactionCategory.LOAN_TAKEN,
                            TransactionCategory.OTHER
                        )
                        EntryMode.BKASH_SPEND -> listOf(
                            TransactionCategory.BKASH_SEND_MONEY,
                            TransactionCategory.BKASH_RECHARGE,
                            TransactionCategory.BKASH_PAYMENT,
                            TransactionCategory.SHOPPING,
                            TransactionCategory.MOBILE_NET,
                            TransactionCategory.FOOD_TEA,
                            TransactionCategory.COLLEGE,
                            TransactionCategory.COACHING,
                            TransactionCategory.TRANSPORT,
                            TransactionCategory.HEALTH,
                            TransactionCategory.UTILITY_BILLS,
                            TransactionCategory.OTHER
                        )
                        else -> listOf(
                            TransactionCategory.FOOD_TEA,
                            TransactionCategory.RENT,
                            TransactionCategory.COLLEGE,
                            TransactionCategory.COACHING,
                            TransactionCategory.TRANSPORT,
                            TransactionCategory.HEALTH,
                            TransactionCategory.SHOPPING,
                            TransactionCategory.MOBILE_NET,
                            TransactionCategory.STUDY,
                            TransactionCategory.BKASH_SEND_MONEY,
                            TransactionCategory.BKASH_RECHARGE,
                            TransactionCategory.BKASH_PAYMENT,
                            TransactionCategory.LOAN_GIVEN,
                            TransactionCategory.LOAN_REPAID,
                            TransactionCategory.OTHER
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    if (cat.isBkashOnlyExpenseCategory) {
                                        selectedWallet = WalletType.BKASH
                                    }
                                },
                                label = { Text(strings.categoryLabel(cat)) },
                                modifier = Modifier.testTag("cat_chip_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val now = System.currentTimeMillis()
                val yesterday = now - 86_400_000L
                val twoDaysAgo = now - 2L * 86_400_000L
                val selectedDateKey = LedgerFormatter.dateKeyFromMillis(dateMillis)
                val todayKey = LedgerFormatter.dateKeyFromMillis(now)
                val yesterdayKey = LedgerFormatter.dateKeyFromMillis(yesterday)
                val twoDaysAgoKey = LedgerFormatter.dateKeyFromMillis(twoDaysAgo)
                val isCustomDate = selectedDateKey != todayKey &&
                    selectedDateKey != yesterdayKey &&
                    selectedDateKey != twoDaysAgoKey

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.dateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LedgerFormatter.formatDateKeyLabel(selectedDateKey),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDateKey == todayKey,
                        onClick = { dateMillis = System.currentTimeMillis() },
                        label = { Text(strings.todayLabel) },
                        modifier = Modifier.testTag("date_chip_today")
                    )
                    FilterChip(
                        selected = selectedDateKey == yesterdayKey,
                        onClick = { dateMillis = System.currentTimeMillis() - 86_400_000L },
                        label = { Text(strings.yesterdayLabel) },
                        modifier = Modifier.testTag("date_chip_yesterday")
                    )
                    FilterChip(
                        selected = selectedDateKey == twoDaysAgoKey,
                        onClick = { dateMillis = System.currentTimeMillis() - 2L * 86_400_000L },
                        label = { Text(strings.twoDaysAgoLabel) },
                        modifier = Modifier.testTag("date_chip_two_days_ago")
                    )
                    FilterChip(
                        selected = isCustomDate,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = strings.pickDateLabel
                            )
                        },
                        label = {
                            Text(
                                if (isCustomDate) {
                                    LedgerFormatter.formatShortDate(dateMillis)
                                } else {
                                    strings.pickDateLabel
                                }
                            )
                        },
                        modifier = Modifier.testTag("date_chip_pick_calendar")
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingPersonalId != null && onDeletePersonal != null) {
                    TextButton(
                        onClick = {
                            onDeletePersonal(editingPersonalId)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("sheet_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteLabel,
                            tint = ExpenseRose
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.deleteLabel, color = ExpenseRose)
                    }
                    Spacer(Modifier.weight(1f))
                } else if (editingMessId != null && onDeleteMess != null) {
                    TextButton(
                        onClick = {
                            onDeleteMess(editingMessId)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("sheet_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteLabel,
                            tint = ExpenseRose
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.deleteLabel, color = ExpenseRose)
                    }
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelLabel)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val parsed = amountText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0 || parsed > 10_000_000.0) {
                            validationError = "Enter a valid amount greater than 0."
                            return@Button
                        }
                        if (isPersonal) {
                            val resolvedType = when (mode) {
                                EntryMode.INCOME, EntryMode.LOAN_RETURNED, EntryMode.LOAN_TAKEN -> TransactionType.INCOME
                                else -> TransactionType.EXPENSE
                            }
                            val resolvedCategory = when (mode) {
                                EntryMode.LOAN_GIVEN -> TransactionCategory.LOAN_GIVEN
                                EntryMode.LOAN_RETURNED -> TransactionCategory.LOAN_RETURNED
                                EntryMode.LOAN_TAKEN -> TransactionCategory.LOAN_TAKEN
                                EntryMode.LOAN_REPAID -> TransactionCategory.LOAN_REPAID
                                EntryMode.BKASH_CASHIN -> TransactionCategory.BKASH_CASHIN
                                EntryMode.BKASH_CASHOUT -> TransactionCategory.BKASH_CASHOUT
                                else -> selectedCategory
                            }
                            val resolvedWallet = when (mode) {
                                EntryMode.BKASH_CASHOUT, EntryMode.BKASH_CASHIN, EntryMode.BKASH_SPEND -> WalletType.BKASH
                                else -> if (resolvedCategory.isBkashOnlyExpenseCategory) WalletType.BKASH else selectedWallet
                            }
                            val resolvedNote = when {
                                mode == EntryMode.BKASH_CASHOUT && titleOrNote.isBlank() -> strings.modeBkashCashOut
                                mode == EntryMode.BKASH_CASHIN && titleOrNote.isBlank() -> strings.modeBkashCashIn
                                else -> titleOrNote.trim()
                            }
                            val resolvedDue = if (resolvedCategory.isTrackableLoanOrigin) dueDateMillis else 0L
                            val editingTx = (target as? SheetTarget.EditPersonal)?.tx
                            val preservedSettled = editingTx?.loanSettled ?: false
                            val preservedSettledDate = editingTx?.settledDateMillis ?: 0L
                            onSavePersonal(
                                editingPersonalId,
                                resolvedType,
                                resolvedCategory,
                                parsed,
                                resolvedNote,
                                dateMillis,
                                resolvedWallet,
                                resolvedDue,
                                preservedSettled,
                                preservedSettledDate
                            )
                        } else {
                            val defaultTitle = when (mode) {
                                EntryMode.BAZAR -> strings.modeBazar
                                EntryMode.FIXED_BILL -> strings.modeBill
                                EntryMode.DEPOSIT -> strings.modeDeposit
                                else -> "Mess"
                            }
                            val resolvedTitle = titleOrNote.trim().ifEmpty { defaultTitle }
                            val messType = when (mode) {
                                EntryMode.FIXED_BILL -> MessEntryType.FIXED_BILL
                                EntryMode.DEPOSIT -> MessEntryType.DEPOSIT
                                else -> MessEntryType.BAZAR
                            }
                            onSaveMess(
                                editingMessId,
                                messType,
                                resolvedTitle,
                                selectedMemberId,
                                parsed,
                                dateMillis,
                                WalletType.CASH
                            )
                        }
                        onDismiss()
                    },
                    modifier = Modifier.testTag("save_entry_button")
                ) {
                    Text(strings.saveLabel)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LedgerFormatter.localMillisToUtcMidnight(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            dateMillis = LedgerFormatter.utcMidnightToLocalMillis(utcMillis, dateMillis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_entry_date_button")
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

    if (showDueDatePicker) {
        val baseDue = if (dueDateMillis > 0L) dueDateMillis else System.currentTimeMillis() + 3L * 86_400_000L
        val dueDateState = rememberDatePickerState(
            initialSelectedDateMillis = LedgerFormatter.localMillisToUtcMidnight(baseDue)
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueDateState.selectedDateMillis?.let { utcMillis ->
                            dueDateMillis = LedgerFormatter.utcMidnightToLocalMillis(utcMillis, baseDue)
                        }
                        showDueDatePicker = false
                        showDueTimePicker = true
                    },
                    modifier = Modifier.testTag("confirm_loan_due_date")
                ) {
                    Text(strings.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DatePicker(state = dueDateState)
        }
    }

    if (showDueTimePicker) {
        val baseDue = if (dueDateMillis > 0L) dueDateMillis else System.currentTimeMillis() + 3L * 86_400_000L
        val cal = remember(baseDue) { Calendar.getInstance().apply { timeInMillis = baseDue } }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showDueTimePicker = false },
            title = { Text(strings.loanDuePickTimeLabel) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = baseDue
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        dueDateMillis = updated.timeInMillis
                        showDueTimePicker = false
                    },
                    modifier = Modifier.testTag("confirm_loan_due_time")
                ) {
                    Text(strings.confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueTimePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}
