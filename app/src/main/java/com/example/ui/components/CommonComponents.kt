package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.example.R
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.AppReleaseInfo
import com.example.data.model.BkashSummary
import com.example.data.model.MessEntryType
import com.example.data.model.MessLedgerEntry
import com.example.data.model.PeriodMode
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularAmountMedium
import com.example.ui.theme.TabularAmountSmall

val BkashAccent = Color(0xFFE2136E)

@Composable
fun LedgerTopBar(
    monthKey: String,
    language: AppLanguage,
    strings: AppStrings,
    userEmail: String?,
    isGuestMode: Boolean = false,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleLanguage: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo_fg),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("prev_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = LedgerFormatter.formatMonthLabel(monthKey),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("next_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggleLanguage)
                    .minimumInteractiveComponentSize()
                    .testTag("top_language_toggle")
            ) {
                Text(
                    text = if (language == AppLanguage.EN) "বাং" else "EN",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            IconButton(
                onClick = onProfileClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_settings_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGuestMode) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        tint = if (isGuestMode) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PersonalTransactionCard(
    tx: PersonalTransaction,
    strings: AppStrings,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onReturnLoan: (() -> Unit)? = null,
    nowMillis: Long = System.currentTimeMillis(),
    isCarriedFromPrior: Boolean = false
) {
    val isCashOut = tx.transactionCategory == TransactionCategory.BKASH_CASHOUT
    val isCashIn = tx.transactionCategory == TransactionCategory.BKASH_CASHIN
    val isBkashTransfer = tx.transactionCategory.isBkashTransferCategory
    val isIncome = tx.transactionType == TransactionType.INCOME
    val isBkash = tx.walletType == WalletType.BKASH ||
        isBkashTransfer ||
        tx.transactionCategory.isBkashOnlyExpenseCategory
    val amountColor = when {
        isCashOut -> BkashAccent
        isCashIn -> Color(0xFFC026D3)
        isIncome -> IncomeGreen
        else -> ExpenseRose
    }
    val catTint = categoryColor(
        tx.transactionCategory.name,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary
    )
    val containerColor = catTint.copy(alpha = 0.14f)
    val iconTint = catTint
    val isLoan = tx.transactionCategory.isTrackableLoanOrigin
    val isBorrowedOrigin = tx.transactionCategory == TransactionCategory.LOAN_TAKEN
    val isOverdue = isLoan && !tx.loanSettled && tx.dueDateMillis > 0L && tx.dueDateMillis <= nowMillis

    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSoftPressScale(interactionSource)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(
                width = if (isOverdue) 1.5.dp else 1.dp,
                color = if (isOverdue) Color(0xFFD97706) else MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium
            )
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interactionSource, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .testTag("personal_tx_card_${tx.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(tx.transactionCategory),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.note.ifBlank { strings.categoryLabel(tx.transactionCategory) },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${strings.categoryLabel(tx.transactionCategory)} • ${LedgerFormatter.formatShortDateTime(tx.dateMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isBkash) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BkashAccent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = strings.walletBkashLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BkashAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isCarriedFromPrior) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFD97706).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = strings.loanCarriedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (isLoan && tx.dueDateMillis > 0L && !tx.loanSettled) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${if (isOverdue) strings.loanOverduePrefix else strings.loanExpectedPrefix} ${LedgerFormatter.formatShortDateTime(tx.dueDateMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Medium,
                        color = if (isOverdue) ExpenseRose else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isLoan) {
                    Spacer(Modifier.height(6.dp))
                    if (tx.loanSettled) {
                        val settledLabel = if (tx.settledDateMillis > 0L) {
                            "${strings.loanSettledBadge} • ${LedgerFormatter.formatShortDate(tx.settledDateMillis)}"
                        } else {
                            strings.loanSettledBadge
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = IncomeGreen.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("settled_loan_badge_${tx.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = IncomeGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = settledLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IncomeGreen
                                )
                            }
                        }
                    } else if (onReturnLoan != null) {
                        val actionText = if (isBorrowedOrigin) strings.markLoanRepaidLabel else strings.markLoanReturnedLabel
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onReturnLoan)
                                .testTag("return_loan_${tx.id}")
                        ) {
                            Text(
                                text = "+ $actionText",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    isBkashTransfer -> LedgerFormatter.formatTaka(tx.amount)
                    isIncome -> "+" + LedgerFormatter.formatTaka(tx.amount)
                    else -> "-" + LedgerFormatter.formatTaka(tx.amount)
                },
                style = TabularAmountSmall,
                color = amountColor
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_personal_${tx.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteLabel,
                    tint = ExpenseRose.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun MessEntryCard(
    entry: MessLedgerEntry,
    memberName: String,
    strings: AppStrings,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val (icon, badgeColor, badgeTextColor) = when (entry.messType) {
        MessEntryType.BAZAR -> Triple(
            Icons.Rounded.ShoppingBasket,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        MessEntryType.FIXED_BILL -> Triple(
            Icons.AutoMirrored.Rounded.ReceiptLong,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        MessEntryType.DEPOSIT -> Triple(
            Icons.Rounded.Savings,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSoftPressScale(interactionSource)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interactionSource, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .testTag("mess_entry_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${strings.messTypeLabel(entry.messType)} • ${LedgerFormatter.formatShortDateTime(entry.dateMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = LedgerFormatter.formatTaka(entry.amount),
                style = TabularAmountSmall,
                color = if (entry.messType == MessEntryType.DEPOSIT) IncomeGreen else MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_mess_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteLabel,
                    tint = ExpenseRose.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyLedgerState(
    title: String,
    body: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCtaClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_state_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(ctaLabel)
            }
        }
    }
}

@Composable
fun ProfileDialog(
    isGuestMode: Boolean,
    displayName: String?,
    email: String?,
    currentVersionLabel: String,
    isCheckingUpdate: Boolean,
    updateSourceSummary: String? = null,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSyncFromGoogle: (() -> Unit)? = null,
    onCheckForUpdate: () -> Unit,
    onConfigureUpdateSource: () -> Unit,
    onSignOutOrExitGuest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isGuestMode) strings.guestProfileTitle else (displayName ?: strings.appTitle))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isGuestMode) {
                    Text(
                        text = strings.guestModeHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onGoogleSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_upgrade_google_button")
                    ) {
                        Text(strings.signInWithGoogle)
                    }
                } else {
                    if (!email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.cloudSyncActiveTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = strings.cloudSyncActiveBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (onSyncFromGoogle != null) {
                                OutlinedButton(
                                    onClick = onSyncFromGoogle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("profile_google_sync_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.syncNowLabel)
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("profile_check_update_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCheckingUpdate) strings.checkingUpdateLabel else strings.checkUpdateLabel)
                }

                OutlinedButton(
                    onClick = onConfigureUpdateSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("profile_update_source_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.updateSourceSetupLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!updateSourceSummary.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = updateSourceSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_update_source_summary")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.creditLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("profile_credit_label")
                        )
                        Text(
                            text = currentVersionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("profile_version_label")
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isGuestMode) {
                TextButton(
                    onClick = onSignOutOrExitGuest,
                    modifier = Modifier.testTag("confirm_exit_guest_button")
                ) {
                    Text(strings.exitGuestLabel)
                }
            } else {
                Button(
                    onClick = onSignOutOrExitGuest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.signOutLabel)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}

@Composable
fun UpdateAvailableDialog(
    release: AppReleaseInfo,
    currentVersionName: String,
    strings: AppStrings,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val notes = if (strings.lang == AppLanguage.BN) {
        release.releaseNotesBn.ifBlank { release.releaseNotesEn }
    } else {
        release.releaseNotesEn.ifBlank { release.releaseNotesBn }
    }
    AlertDialog(
        onDismissRequest = { if (!release.mandatory) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(strings.updateAvailableTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${strings.appVersionPrefix} v$currentVersionName → v${release.latestVersionName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.updateAvailableSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("update_now_button")
            ) {
                Text(strings.updateNowLabel)
            }
        },
        dismissButton = if (!release.mandatory) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("update_later_button")
                ) {
                    Text(strings.updateLaterLabel)
                }
            }
        } else {
            null
        }
    )
}

@Composable
fun UpdateSourceDialog(
    initialGithubRepo: String,
    initialJsonUrl: String,
    strings: AppStrings,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var githubRepo by remember(initialGithubRepo) { mutableStateOf(initialGithubRepo) }
    var jsonUrl by remember(initialJsonUrl) { mutableStateOf(initialJsonUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(strings.updateSourceDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.updateSourceHelperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = githubRepo,
                    onValueChange = { githubRepo = it },
                    label = { Text(strings.updateGithubRepoLabel) },
                    placeholder = { Text(strings.updateGithubRepoPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_github_repo_input")
                )
                OutlinedTextField(
                    value = jsonUrl,
                    onValueChange = { jsonUrl = it },
                    label = { Text(strings.updateJsonUrlLabel) },
                    placeholder = { Text(strings.updateJsonUrlPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_json_url_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(githubRepo, jsonUrl) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_update_source_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(strings.cancelLabel)
            }
        }
    )
}

@Composable
fun rememberSoftPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.975f
): androidx.compose.runtime.State<Float> {
    val isPressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "soft_press_scale"
    )
}

@Composable
fun AnimatedTakaText(
    amount: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    showSign: Boolean = false,
    maxLines: Int = 1,
    fontWeight: FontWeight? = null
) {
    val formattedText = remember(amount, showSign) {
        LedgerFormatter.formatTaka(amount, showSign = showSign)
    }
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "animated_taka_color"
    )
    AnimatedContent(
        targetState = formattedText,
        transitionSpec = {
            fadeIn(tween(110, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(80, easing = FastOutSlowInEasing))
        },
        label = "animated_taka_text",
        modifier = modifier
    ) { text ->
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight ?: style.fontWeight,
            color = animatedColor,
            maxLines = maxLines
        )
    }
}

@Composable
fun AnimatedDecimalText(
    value: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    suffix: String = "",
    maxLines: Int = 1,
    fontWeight: FontWeight? = null
) {
    val formattedText = remember(value, suffix) {
        LedgerFormatter.formatDecimal(value) + suffix
    }
    AnimatedContent(
        targetState = formattedText,
        transitionSpec = {
            fadeIn(tween(110, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(80, easing = FastOutSlowInEasing))
        },
        label = "animated_decimal_text",
        modifier = modifier
    ) { text ->
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight ?: style.fontWeight,
            color = color,
            maxLines = maxLines
        )
    }
}

fun categoryIcon(cat: TransactionCategory): ImageVector = when (cat) {
    TransactionCategory.ALLOWANCE -> Icons.Rounded.ArrowDownward
    TransactionCategory.TUITION -> Icons.Rounded.AccountBalanceWallet
    TransactionCategory.FOOD_TEA -> Icons.Rounded.Fastfood
    TransactionCategory.RENT -> Icons.Rounded.Home
    TransactionCategory.COLLEGE -> Icons.Rounded.School
    TransactionCategory.COACHING -> Icons.AutoMirrored.Rounded.MenuBook
    TransactionCategory.UTILITY_BILLS -> Icons.Rounded.Bolt
    TransactionCategory.TRANSPORT -> Icons.Rounded.DirectionsBus
    TransactionCategory.STUDY -> Icons.Rounded.School
    TransactionCategory.MOBILE_NET -> Icons.Rounded.Smartphone
    TransactionCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    TransactionCategory.HEALTH -> Icons.Rounded.LocalHospital
    TransactionCategory.LOAN_GIVEN -> Icons.Rounded.SwapHoriz
    TransactionCategory.LOAN_RETURNED -> Icons.Rounded.ArrowDownward
    TransactionCategory.LOAN_TAKEN -> Icons.Rounded.ArrowDownward
    TransactionCategory.LOAN_REPAID -> Icons.Rounded.CheckCircle
    TransactionCategory.BKASH_CASHIN -> Icons.Rounded.SwapHoriz
    TransactionCategory.BKASH_CASHOUT -> Icons.Rounded.PhoneAndroid
    TransactionCategory.BKASH_SEND_MONEY -> Icons.AutoMirrored.Rounded.Send
    TransactionCategory.BKASH_RECHARGE -> Icons.Rounded.Smartphone
    TransactionCategory.BKASH_PAYMENT -> Icons.Rounded.ShoppingBag
    TransactionCategory.OTHER -> Icons.Rounded.ArrowUpward
}

@Composable
fun BkashWalletCard(
    bkash: BkashSummary,
    strings: AppStrings,
    onReceiveBkash: () -> Unit,
    onCashInBkash: () -> Unit,
    onCashOutBkash: () -> Unit,
    onSpendBkash: (TransactionCategory) -> Unit = {}
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BkashAccent.copy(alpha = 0.35f), MaterialTheme.shapes.large)
            .testTag("bkash_wallet_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BkashAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = strings.bkashSectionTitle,
                            tint = BkashAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.bkashSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.bkashBalanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AnimatedTakaText(
                    amount = bkash.balance,
                    style = TabularAmountMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (bkash.balance < 0.0) ExpenseRose else BkashAccent
                )
            }

            if (abs(bkash.openingBalance) > 0.5) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BkashAccent.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.openingBalanceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LedgerFormatter.formatTaka(bkash.openingBalance),
                            style = TabularAmountSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BkashAccent
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BkashMiniStat(
                    label = strings.bkashReceivedLabel,
                    amount = bkash.totalReceived,
                    color = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                BkashMiniStat(
                    label = strings.bkashCashInLabel,
                    amount = bkash.totalCashInFromHand,
                    color = Color(0xFFC026D3),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BkashMiniStat(
                    label = strings.bkashCashOutLabel,
                    amount = bkash.totalCashOutToHand,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                BkashMiniStat(
                    label = strings.bkashSpentLabel,
                    amount = bkash.totalDirectSpent,
                    color = ExpenseRose,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = strings.bkashWithdrawOnlyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onReceiveBkash,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("bkash_receive_btn")
                ) {
                    Text(
                        text = strings.bkashReceiveAction,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onCashInBkash,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("bkash_cashin_btn")
                ) {
                    Text(
                        text = strings.bkashCashInAction,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onCashOutBkash,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("bkash_cashout_btn")
                ) {
                    Text(
                        text = strings.bkashCashOutAction,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    TransactionCategory.BKASH_SEND_MONEY to strings.bkashSendMoneyShort,
                    TransactionCategory.BKASH_RECHARGE to strings.bkashRechargeShort,
                    TransactionCategory.BKASH_PAYMENT to strings.bkashPaymentShort
                ).forEach { (cat, chipLabel) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BkashAccent.copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, BkashAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { onSpendBkash(cat) }
                            .minimumInteractiveComponentSize()
                            .testTag("bkash_quick_${cat.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = chipLabel,
                                tint = BkashAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BkashAccent
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSpendBkash(TransactionCategory.BKASH_SEND_MONEY) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BkashAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("bkash_spend_btn")
            ) {
                Text(
                    text = strings.bkashSpendAction,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BkashMiniStat(
    label: String,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedTakaText(
                amount = amount,
                style = TabularAmountSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OverdueLoansNoticeCard(
    overdueLoans: List<PersonalTransaction>,
    strings: AppStrings,
    onSettleLoan: (PersonalTransaction) -> Unit
) {
    if (overdueLoans.isEmpty()) return
    val alertAmber = Color(0xFFD97706)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = alertAmber.copy(alpha = 0.11f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, alertAmber.copy(alpha = 0.6f), MaterialTheme.shapes.large)
            .testTag("overdue_loans_notice_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = strings.loanOverdueNoticeTitle,
                    tint = alertAmber,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${strings.loanOverdueNoticeTitle} (${overdueLoans.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            overdueLoans.forEach { loan ->
                val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
                val fallbackTitle = if (isBorrowed) strings.modeLoanTaken else strings.modeLoanGiven
                val typeTag = if (isBorrowed) strings.loanPayableDueLabel else strings.loanReceivableDueLabel
                val actionLabel = if (isBorrowed) strings.markLoanRepaidLabel else strings.markLoanReturnedLabel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = loan.note.ifBlank { fallbackTitle },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$typeTag • ${LedgerFormatter.formatTaka(loan.amount)} • ${LedgerFormatter.formatShortDateTime(loan.dueDateMillis)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ExpenseRose
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSettleLoan(loan) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("overdue_settle_${loan.id}")
                    ) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun LoanSummaryBanner(
    totalLent: Double,
    totalReturned: Double,
    strings: AppStrings,
    onLendClick: () -> Unit,
    onReturnClick: () -> Unit,
    totalBorrowed: Double = 0.0,
    totalRepaid: Double = 0.0,
    carriedCount: Int = 0,
    pendingReceivable: Double = (totalLent - totalReturned).coerceAtLeast(0.0),
    pendingPayable: Double = (totalBorrowed - totalRepaid).coerceAtLeast(0.0),
    onBorrowClick: (() -> Unit)? = null,
    onRepayClick: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("loan_summary_banner")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.loanSummaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (carriedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD97706).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${strings.loanCarriedBadge} ($carriedCount)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Lent / Receivable row
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.loanTotalGivenLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LedgerFormatter.formatTaka(totalLent),
                            style = TabularAmountSmall,
                            color = ExpenseRose
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.loanTotalReturnedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LedgerFormatter.formatTaka(totalReturned),
                            style = TabularAmountSmall,
                            color = IncomeGreen
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.loanReceivableDueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LedgerFormatter.formatTaka(pendingReceivable),
                            style = TabularAmountSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pendingReceivable > 0.5) Color(0xFFD97706) else IncomeGreen
                        )
                    }
                }
            }

            // Borrowed / Payable row
            if (totalBorrowed > 0.0 || totalRepaid > 0.0 || pendingPayable > 0.5) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFB45309).copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.loanTotalBorrowedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LedgerFormatter.formatTaka(totalBorrowed),
                                style = TabularAmountSmall,
                                color = Color(0xFFB45309)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.loanTotalRepaidLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LedgerFormatter.formatTaka(totalRepaid),
                                style = TabularAmountSmall,
                                color = IncomeGreen
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.loanPayableDueLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LedgerFormatter.formatTaka(pendingPayable),
                                style = TabularAmountSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (pendingPayable > 0.5) ExpenseRose else IncomeGreen
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = onLendClick,
                    modifier = Modifier.testTag("loan_banner_give_btn")
                ) {
                    Text("+ ${strings.modeLoanGiven}")
                }
                TextButton(
                    onClick = onReturnClick,
                    modifier = Modifier.testTag("loan_banner_return_btn")
                ) {
                    Text("+ ${strings.markLoanReturnedLabel}")
                }
                if (onBorrowClick != null) {
                    TextButton(
                        onClick = onBorrowClick,
                        modifier = Modifier.testTag("loan_banner_borrow_btn")
                    ) {
                        Text("+ ${strings.modeLoanTaken}")
                    }
                }
                if (onRepayClick != null) {
                    TextButton(
                        onClick = onRepayClick,
                        modifier = Modifier.testTag("loan_banner_repay_btn")
                    ) {
                        Text("+ ${strings.modeLoanRepaid}")
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodModeSwitcher(
    periodMode: PeriodMode,
    strings: AppStrings,
    onPeriodModeChange: (PeriodMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                PeriodMode.MONTHLY to strings.periodMonthlyLabel,
                PeriodMode.YEARLY to strings.periodYearlyLabel
            ).forEach { (mode, label) ->
                val selected = periodMode == mode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPeriodModeChange(mode) }
                        .minimumInteractiveComponentSize()
                        .testTag("period_switch_${mode.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettleLoanDialog(
    loan: PersonalTransaction,
    strings: AppStrings,
    onConfirm: (wallet: WalletType, settledAtMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
    var wallet by remember(loan.id) { mutableStateOf(loan.walletType) }
    var settledDateMillis by remember(loan.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val title = if (isBorrowed) strings.settleLoanDialogTitleRepay else strings.settleLoanDialogTitleReturn
    val name = loan.note.ifBlank { if (isBorrowed) strings.modeLoanTaken else strings.modeLoanGiven }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = LedgerFormatter.formatTaka(loan.amount),
                            style = TabularAmountSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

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
                        selected = wallet == WalletType.CASH,
                        onClick = { wallet = WalletType.CASH },
                        label = { Text(strings.walletCashLabel) },
                        modifier = Modifier.testTag("settle_wallet_cash")
                    )
                    FilterChip(
                        selected = wallet == WalletType.BKASH,
                        onClick = { wallet = WalletType.BKASH },
                        leadingIcon = {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null)
                        },
                        label = { Text(strings.walletBkashLabel) },
                        modifier = Modifier.testTag("settle_wallet_bkash")
                    )
                }

                Text(
                    text = "${strings.settleLoanDateLabel}: ${LedgerFormatter.formatShortDate(settledDateMillis)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = LedgerFormatter.dateKeyFromMillis(settledDateMillis) == LedgerFormatter.currentDateKey(),
                        onClick = { settledDateMillis = System.currentTimeMillis() },
                        label = { Text(strings.todayLabel) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = strings.pickDateLabel)
                        },
                        label = { Text(strings.pickDateLabel) },
                        modifier = Modifier.testTag("settle_pick_date_button")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(wallet, settledDateMillis) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_settle_loan_button")
            ) {
                Text(if (isBorrowed) strings.markLoanRepaidLabel else strings.markLoanReturnedLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LedgerFormatter.localMillisToUtcMidnight(settledDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            settledDateMillis = LedgerFormatter.utcMidnightToLocalMillis(utcMillis, settledDateMillis)
                        }
                        showDatePicker = false
                    }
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
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun DayGroupHeader(
    dateKey: String,
    daySpent: Double,
    strings: AppStrings
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = LedgerFormatter.formatDateKeyLabel(dateKey),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (daySpent > 0.0) {
            Text(
                text = "${strings.dayTotalSpentLabel}: ${LedgerFormatter.formatTaka(daySpent)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ExpenseRose
            )
        }
    }
}

fun categoryColor(catKey: String, primary: Color, tertiary: Color, secondary: Color): Color = when (catKey) {
    "MESS" -> Color(0xFF0F6B4E)
    TransactionCategory.FOOD_TEA.name -> Color(0xFFD97706)
    TransactionCategory.RENT.name -> Color(0xFF0284C7)
    TransactionCategory.COLLEGE.name -> Color(0xFF2563EB)
    TransactionCategory.COACHING.name -> Color(0xFF6366F1)
    TransactionCategory.TRANSPORT.name -> Color(0xFF0D9488)
    TransactionCategory.STUDY.name -> Color(0xFF06B6D4)
    TransactionCategory.MOBILE_NET.name -> Color(0xFF9333EA)
    TransactionCategory.SHOPPING.name -> Color(0xFFEC4899)
    TransactionCategory.HEALTH.name -> Color(0xFFDC2626)
    TransactionCategory.LOAN_GIVEN.name -> Color(0xFFF97316)
    TransactionCategory.LOAN_RETURNED.name -> Color(0xFF16A34A)
    TransactionCategory.LOAN_TAKEN.name -> Color(0xFFB45309)
    TransactionCategory.LOAN_REPAID.name -> Color(0xFF15803D)
    TransactionCategory.BKASH_CASHIN.name -> Color(0xFFC026D3)
    TransactionCategory.BKASH_CASHOUT.name -> Color(0xFFE2136E)
    TransactionCategory.BKASH_SEND_MONEY.name -> Color(0xFFBE185D)
    TransactionCategory.BKASH_RECHARGE.name -> Color(0xFF7C3AED)
    TransactionCategory.BKASH_PAYMENT.name -> Color(0xFFDB2777)
    TransactionCategory.ALLOWANCE.name -> Color(0xFF10B981)
    TransactionCategory.TUITION.name -> Color(0xFF0891B2)
    TransactionCategory.UTILITY_BILLS.name -> Color(0xFF78350F)
    else -> Color(0xFF64748B)
}
