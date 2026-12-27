package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.BsDate
import com.example.util.NepaliDateConverter

@Composable
fun BsDatePickerDialog(
    initialDate: BsDate,
    title: String = "Select Nepali Date (वि.सं.)",
    onDismiss: () -> Unit,
    onDateSelected: (BsDate) -> Unit,
) {
    val todayBs = remember { NepaliDateConverter.todayBs() }
    var displayYear by remember { mutableIntStateOf(initialDate.year.coerceIn(NepaliDateConverter.MIN_BS_YEAR, NepaliDateConverter.MAX_BS_YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month.coerceIn(1, 12)) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }

    val selectedAd = remember(selectedDate) { NepaliDateConverter.bsToAd(selectedDate) }
    val selectedDow = remember(selectedAd) { NepaliDateConverter.dayOfWeek(selectedAd) }

    val daysInDisplayMonth = remember(displayYear, displayMonth) {
        NepaliDateConverter.daysInMonth(displayYear, displayMonth)
    }
    val startDayOfWeek = remember(displayYear, displayMonth) {
        NepaliDateConverter.dayOfWeek(BsDate(displayYear, displayMonth, 1))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
        ) {
            Column {
                // Header banner showing both BS & AD live
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = NepaliDateConverter.formatBsPrettyNe(selectedDate),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${NepaliDateConverter.formatBsPrettyEn(selectedDate)} BS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        )
                        Text(
                            text = "•",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                        )
                        Text(
                            text = "${NepaliDateConverter.WEEKDAYS_FULL_NE[selectedDow]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        )
                    }
                    Text(
                        text = "AD: ${NepaliDateConverter.formatAdPretty(selectedAd)} (${NepaliDateConverter.WEEKDAYS_FULL_EN[selectedDow]})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                    )
                }

                // Month & Year controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 1) {
                                if (displayYear > NepaliDateConverter.MIN_BS_YEAR) {
                                    displayYear--
                                    displayMonth = 12
                                }
                            } else {
                                displayMonth--
                            }
                        },
                        modifier = Modifier.testTag("bs_prev_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Month selector
                        Box {
                            Surface(
                                onClick = { showMonthMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.testTag("bs_month_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${NepaliDateConverter.MONTHS_NE[displayMonth - 1]} (${NepaliDateConverter.MONTHS_EN[displayMonth - 1]})",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                                (1..12).forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("${NepaliDateConverter.MONTHS_NE[m - 1]} — ${NepaliDateConverter.MONTHS_EN[m - 1]}") },
                                        onClick = {
                                            displayMonth = m
                                            showMonthMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        // Year selector
                        Box {
                            Surface(
                                onClick = { showYearMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.testTag("bs_year_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayYear.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(expanded = showYearMenu, onDismissRequest = { showYearMenu = false }) {
                                (NepaliDateConverter.MIN_BS_YEAR..NepaliDateConverter.MAX_BS_YEAR).forEach { y ->
                                    DropdownMenuItem(
                                        text = { Text("$y (${NepaliDateConverter.toDevanagariDigits(y.toString())})") },
                                        onClick = {
                                            displayYear = y
                                            showYearMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (displayMonth == 12) {
                                if (displayYear < NepaliDateConverter.MAX_BS_YEAR) {
                                    displayYear++
                                    displayMonth = 1
                                }
                            } else {
                                displayMonth++
                            }
                        },
                        modifier = Modifier.testTag("bs_next_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                // Weekday Header Row (Saturday highlighted crimson like Nepali Patro)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    NepaliDateConverter.WEEKDAYS_SHORT_NE.forEachIndexed { idx, w ->
                        Text(
                            text = w,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (idx == 6) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Calendar Days Grid
                val totalCells = startDayOfWeek + daysInDisplayMonth
                val rows = (totalCells + 6) / 7
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - startDayOfWeek + 1
                                if (dayNum in 1..daysInDisplayMonth) {
                                    val cellBs = BsDate(displayYear, displayMonth, dayNum)
                                    val cellAd = remember(cellBs) { NepaliDateConverter.bsToAd(cellBs) }
                                    val isSelected = cellBs == selectedDate
                                    val isToday = cellBs == todayBs
                                    val isSaturday = c == 6

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isToday && !isSelected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { selectedDate = cellBs },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = NepaliDateConverter.toDevanagariDigits(dayNum.toString()),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    lineHeight = 14.sp,
                                                ),
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    isSaturday -> MaterialTheme.colorScheme.secondary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            Text(
                                                text = "${cellAd.day}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    lineHeight = 10.sp,
                                                ),
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            selectedDate = todayBs
                            displayYear = todayBs.year
                            displayMonth = todayBs.month
                        },
                        modifier = Modifier.testTag("bs_today_btn")
                    ) {
                        Text("आज (Today)")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        TextButton(
                            onClick = { onDateSelected(selectedDate) },
                            modifier = Modifier.testTag("bs_confirm_btn")
                        ) {
                            Text("Select", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
