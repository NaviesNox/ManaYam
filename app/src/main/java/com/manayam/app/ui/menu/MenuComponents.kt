package com.manayam.app.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import java.util.Locale

internal fun parseMenuDecimal(raw: String): Double? {
    val cleaned = raw.trim().replace(',', '.')
    if (cleaned.isEmpty()) return null
    return cleaned.toDoubleOrNull()
}

internal fun formatPlainDecimal(value: Double): String {
    if (value == value.toLong().toDouble()) {
        return value.toLong().toString()
    }
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

internal class MenuRupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val rawDigits = text.text.filter { it.isDigit() }
        if (rawDigits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val formatted = buildString {
            val len = rawDigits.length
            rawDigits.forEachIndexed { index, ch ->
                append(ch)
                val remaining = len - index - 1
                if (remaining > 0 && remaining % 3 == 0) {
                    append('.')
                }
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, rawDigits.length)
                if (safe == 0) return 0
                val digitsAfter = rawDigits.length - safe
                val dotsBefore = if (safe == 0) 0 else {
                    val totalDots = (rawDigits.length - 1) / 3
                    val dotsAfter = if (digitsAfter == 0) 0 else digitsAfter / 3
                    (totalDots - dotsAfter).coerceAtLeast(0)
                }
                return (safe + dotsBefore).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, formatted.length)
                var digitsCount = 0
                for (i in 0 until safe) {
                    if (formatted[i].isDigit()) digitsCount++
                }
                return digitsCount.coerceIn(0, text.text.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
internal fun rememberMenuStatusColors(): MenuStatusColors {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) {
        MenuStatusColors(
            profitBg = Color(0xFF144224),
            profitFg = Color(0xFFA7F0BA),
            warningBg = Color(0xFF4D3400),
            warningFg = Color(0xFFFFDF9E),
            lossBg = Color(0xFF641515),
            lossFg = Color(0xFFFFDAD6),
            packageBg = Color(0xFF5A3800),
            packageFg = Color(0xFFFFDF9E)
        )
    } else {
        MenuStatusColors(
            profitBg = ProfitGreenContainer,
            profitFg = ProfitGreen,
            warningBg = WarningAmberContainer,
            warningFg = WarningAmber,
            lossBg = LossRedContainer,
            lossFg = LossRed,
            packageBg = WarningAmberContainer,
            packageFg = Color(0xFF6D4000)
        )
    }
}

internal data class MenuStatusColors(
    val profitBg: Color,
    val profitFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val lossBg: Color,
    val lossFg: Color,
    val packageBg: Color,
    val packageFg: Color
)

@Composable
internal fun PackageBadge(
    modifier: Modifier = Modifier,
    text: String = "Paket Katering"
) {
    val statusColors = rememberMenuStatusColors()
    Surface(
        modifier = modifier,
        color = statusColors.packageBg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LunchDining,
                contentDescription = null,
                tint = statusColors.packageFg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = statusColors.packageFg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun MarginBadge(
    sellingPrice: Long,
    hppCost: Long,
    modifier: Modifier = Modifier
) {
    val statusColors = rememberMenuStatusColors()
    val marginAmount = sellingPrice - hppCost
    val marginPct = if (sellingPrice > 0L) (marginAmount * 100.0) / sellingPrice else 0.0
    val isLoss = marginAmount < 0L
    val (bg, fg) = when {
        isLoss -> statusColors.lossBg to statusColors.lossFg
        marginPct < 25.0 -> statusColors.warningBg to statusColors.warningFg
        else -> statusColors.profitBg to statusColors.profitFg
    }
    val label = if (isLoss) {
        "Rugi ${Formatters.formatRupiah(-marginAmount)}"
    } else {
        "Untung ${Formatters.formatRupiah(marginAmount)}"
    }
    val pctText = String.format(Formatters.INDONESIAN_LOCALE, "%.1f%%", marginPct)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isLoss) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "$label ($pctText)",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ManageCategoriesDialog(
    categories: List<MenuCategory>,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (MenuCategory, String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var editingCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var editingName by remember { mutableStateOf("") }
    var deleteConfirmCategory by remember { mutableStateOf<MenuCategory?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Atur Kelompok Menu",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Kelompokkan menu supaya lebih cepat dicari saat mencatat jualan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Kelompok baru") },
                        placeholder = { Text("Misal: Paket Nasi Box") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = newCategoryName.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddCategory(trimmed)
                                newCategoryName = ""
                            }
                        },
                        enabled = newCategoryName.trim().isNotEmpty(),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                if (categories.isEmpty()) {
                    Text(
                        text = "Belum ada kelompok menu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it.id }) { category ->
                            val isEditing = editingCategory?.id == category.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                if (isEditing) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = editingName,
                                            onValueChange = { editingName = it },
                                            singleLine = true,
                                            label = { Text("Ubah nama kelompok") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(onClick = { editingCategory = null }) {
                                                Text("Batal")
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Button(
                                                onClick = {
                                                    val trimmed = editingName.trim()
                                                    if (trimmed.isNotEmpty()) {
                                                        onRenameCategory(category, trimmed)
                                                        editingCategory = null
                                                    }
                                                },
                                                enabled = editingName.trim().isNotEmpty()
                                            ) {
                                                Text("Simpan")
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = category.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = {
                                                editingCategory = category
                                                editingName = category.name
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Ubah ${category.name}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { deleteConfirmCategory = category }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus ${category.name}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Selesai")
            }
        }
    )

    deleteConfirmCategory?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmCategory = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus Kelompok?") },
            text = {
                Text(
                    "Kelompok \"${target.name}\" akan dihapus. Semua menu di dalamnya tetap aman, hanya berubah menjadi Tanpa Kelompok."
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmCategory = null }) {
                    Text("Batal")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(target.id)
                        deleteConfirmCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Hapus")
                }
            }
        )
    }
}
