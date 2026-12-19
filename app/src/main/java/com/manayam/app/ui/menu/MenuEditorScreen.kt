package com.manayam.app.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.MenuAddon
import com.manayam.app.core.model.RecipeIngredientLink
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.util.CommissionCalculator
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuEditorScreen(
    viewModel: MenuViewModel,
    menuItemId: Long? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val snackbarHostState = remember { SnackbarHostState() }
    val rupiahTransformation = remember { MenuRupiahVisualTransformation() }

    val isEditMode = menuItemId != null && menuItemId > 0L
    var isLoadingItem by remember(menuItemId) { mutableStateOf(isEditMode) }
    var initializedForId by remember(menuItemId) { mutableStateOf<Long?>(null) }

    var name by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var description by remember { mutableStateOf("") }
    var isPackage by remember { mutableStateOf(false) }
    var packageContents by remember { mutableStateOf("") }
    var basePriceDigits by remember { mutableStateOf("") }
    var hppCostDigits by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    val channelPriceDigitsMap = remember { mutableStateMapOf<String, String>() }
    var addons by remember { mutableStateOf<List<MenuAddon>>(emptyList()) }
    var recipeLinks by remember { mutableStateOf<List<RecipeIngredientLink>>(emptyList()) }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var showAddonDialog by remember { mutableStateOf(false) }
    var editingAddonIndex by remember { mutableStateOf<Int?>(null) }
    var showRecipeDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(menuItemId) {
        if (isEditMode && initializedForId != menuItemId) {
            isLoadingItem = true
            val existing = viewModel.getMenuItemById(menuItemId!!)
            if (existing != null) {
                name = existing.name
                sku = existing.sku
                selectedCategoryId = existing.categoryId
                description = existing.description
                isPackage = existing.isPackage
                packageContents = existing.packageContents
                basePriceDigits = if (existing.basePrice > 0L) existing.basePrice.toString() else ""
                hppCostDigits = if (existing.hppCost > 0L) existing.hppCost.toString() else ""
                isActive = existing.isActive
                channelPriceDigitsMap.clear()
                existing.channelPrices.forEach { (key, price) ->
                    if (price > 0L) channelPriceDigitsMap[key.uppercase()] = price.toString()
                }
                addons = existing.addons
                recipeLinks = existing.recipeLinks
            }
            initializedForId = menuItemId
            isLoadingItem = false
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MenuUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is MenuUiEvent.MenuSaved, MenuUiEvent.MenuDeleted -> onNavigateBack()
            }
        }
    }

    val basePrice = Formatters.parseRupiahDigits(basePriceDigits)
    val hppCost = Formatters.parseRupiahDigits(hppCostDigits)
    val sortedChannels = remember(uiState.channels) {
        uiState.channels.sortedWith(
            compareByDescending<SalesChannel> { it.type == ChannelType.ONLINE_PLATFORM }
                .thenBy { it.sortOrder }
        )
    }
    val recipeEstimatedHpp = remember(recipeLinks, uiState.stockItems) {
        recipeLinks.sumOf { link ->
            val currentCost = uiState.stockItems.firstOrNull { it.id == link.stockItemId }?.costPerUnit
                ?: link.unitCostSnapshot
            (currentCost * link.quantityRequired).roundToLong()
        }
    }

    fun triggerSave() {
        var valid = true
        if (name.trim().isEmpty()) {
            nameError = "Nama menu wajib diisi"
            valid = false
        } else {
            nameError = null
        }
        if (basePrice <= 0L) {
            priceError = "Masukkan harga jual dasar"
            valid = false
        } else {
            priceError = null
        }
        if (!valid) return

        val resolvedChannelPrices = mutableMapOf<String, Long>()
        sortedChannels.forEach { ch ->
            val raw = channelPriceDigitsMap[ch.code.uppercase()]
                ?: channelPriceDigitsMap[ch.id.toString()]
            val parsed = raw?.let { Formatters.parseRupiahDigits(it) } ?: 0L
            if (parsed > 0L) {
                resolvedChannelPrices[ch.code.uppercase()] = parsed
            }
        }

        viewModel.saveMenuItem(
            existingId = if (isEditMode) menuItemId else null,
            categoryId = selectedCategoryId,
            sku = sku,
            name = name,
            description = description,
            isPackage = isPackage,
            packageContents = packageContents,
            basePrice = basePrice,
            hppCost = hppCost,
            channelPrices = resolvedChannelPrices,
            addons = addons,
            recipeLinks = recipeLinks,
            isActive = isActive
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Menu" else "Tambah Menu Baru",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus Menu",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = adaptive.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.weight(0.35f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = ::triggerSave,
                        modifier = Modifier.weight(0.65f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEditMode) "Simpan Perubahan" else "Simpan Menu")
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isLoadingItem) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val leftContent: @Composable () -> Unit = {
            // Section 1: Informasi Dasar & Paket Catering
            EditorSectionCard(title = "Informasi Dasar") {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("Nama Menu *") },
                    placeholder = { Text("Contoh: Paket Nasi Box Ayam Bakar Madu") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val selectedCategoryName = uiState.categories
                    .firstOrNull { it.id == selectedCategoryId }?.name ?: "Tanpa Kategori"

                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategoryName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Tanpa Kategori") },
                            onClick = {
                                selectedCategoryId = null
                                categoryDropdownExpanded = false
                            }
                        )
                        uiState.categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name) },
                                onClick = {
                                    selectedCategoryId = category.id
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("Kode SKU (Opsional)") },
                    placeholder = { Text("Contoh: PKT-ABM-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Singkat (Opsional)") },
                    placeholder = { Text("Catatan rasa, porsi, atau tingkat pedas") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Paket Catering Toggle
                Surface(
                    color = if (isPackage) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isPackage) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "Paket Catering",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tampilkan rincian isi paket di invoice & dapur",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isPackage,
                                onCheckedChange = { isPackage = it }
                            )
                        }

                        if (isPackage) {
                            OutlinedTextField(
                                value = packageContents,
                                onValueChange = { packageContents = it },
                                label = { Text("Isi Paket (dicetak di invoice katering)") },
                                placeholder = {
                                    Text("• 1 Nasi Putih Pulen\n• 1 Ayam Bakar Madu\n• Sambal Korek & Lalapan\n• Air Mineral 220ml")
                                },
                                minLines = 3,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Active Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status Menu Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Menu nonaktif disembunyikan dari layar Rekap Cepat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }
            }

            // Section 2: Harga Dasar & HPP
            EditorSectionCard(title = "Harga Dasar & Modal (HPP)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = basePriceDigits,
                        onValueChange = {
                            basePriceDigits = it.filter { ch -> ch.isDigit() }.take(12)
                            if (priceError != null) priceError = null
                        },
                        label = { Text("Harga Dasar *") },
                        prefix = { Text("Rp ") },
                        visualTransformation = rupiahTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = priceError != null,
                        supportingText = priceError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hppCostDigits,
                        onValueChange = {
                            hppCostDigits = it.filter { ch -> ch.isDigit() }.take(12)
                        },
                        label = { Text("Modal / HPP") },
                        prefix = { Text("Rp ") },
                        visualTransformation = rupiahTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Harga dasar dipakai untuk kanal Direct / Catering / WhatsApp bila tidak ada override kanal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MarginBadge(sellingPrice = basePrice, hppCost = hppCost)
                    if (recipeEstimatedHpp > 0L) {
                        TextButton(
                            onClick = { hppCostDigits = recipeEstimatedHpp.toString() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Pakai HPP Resep (${Formatters.formatRupiah(recipeEstimatedHpp)})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        val rightContent: @Composable () -> Unit = {
            // Section 3: Harga per Kanal Penjualan
            EditorSectionCard(
                title = "Harga per Kanal (Override)",
                action = {
                    if (basePrice > 0L && sortedChannels.any { it.type == ChannelType.ONLINE_PLATFORM }) {
                        TextButton(
                            onClick = {
                                sortedChannels
                                    .filter { it.type == ChannelType.ONLINE_PLATFORM && it.defaultCommissionPct > 0.0 }
                                    .forEach { channel ->
                                        val suggested = viewModel.suggestChannelPrice(
                                            basePrice = basePrice,
                                            commissionPct = channel.defaultCommissionPct
                                        )
                                        channelPriceDigitsMap[channel.code.uppercase()] = suggested.toString()
                                    }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Markup Semua",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            ) {
                Text(
                    text = "Kosongkan bila ingin mengikuti Harga Dasar. Untuk kanal ojol, gunakan tombol markup agar pendapatan bersih tetap utuh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                sortedChannels.forEach { channel ->
                    val key = channel.code.uppercase()
                    val overrideDigits = channelPriceDigitsMap[key]
                        ?: channelPriceDigitsMap[channel.id.toString()].orEmpty()
                    val overrideAmount = Formatters.parseRupiahDigits(overrideDigits)
                    val effectivePrice = if (overrideAmount > 0L) overrideAmount else basePrice
                    val brandColor = ChannelColors.forChannel(channel.code, channel.colorHex)
                    val commissionPreview = if (effectivePrice > 0L && channel.defaultCommissionPct > 0.0) {
                        CommissionCalculator.calculate(
                            grossSubtotal = effectivePrice,
                            commissionPct = channel.defaultCommissionPct
                        )
                    } else null

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(brandColor)
                                    )
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (channel.defaultCommissionPct > 0.0) {
                                        Surface(
                                            color = brandColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Komisi ${formatPlainDecimal(channel.defaultCommissionPct)}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (overrideDigits.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            channelPriceDigitsMap.remove(key)
                                            channelPriceDigitsMap.remove(channel.id.toString())
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = overrideDigits,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter { it.isDigit() }.take(12)
                                        channelPriceDigitsMap.remove(channel.id.toString())
                                        if (cleaned.isEmpty()) {
                                            channelPriceDigitsMap.remove(key)
                                        } else {
                                            channelPriceDigitsMap[key] = cleaned
                                        }
                                    },
                                    label = { Text("Harga ${channel.name}") },
                                    placeholder = {
                                        Text(
                                            if (basePrice > 0L) Formatters.formatRupiah(basePrice, withPrefix = false)
                                            else "Ikuti dasar"
                                        )
                                    },
                                    prefix = { Text("Rp ") },
                                    visualTransformation = rupiahTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )

                                if (channel.defaultCommissionPct > 0.0) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (basePrice > 0L) {
                                                val suggested = viewModel.suggestChannelPrice(
                                                    basePrice = basePrice,
                                                    commissionPct = channel.defaultCommissionPct
                                                )
                                                channelPriceDigitsMap[key] = suggested.toString()
                                            }
                                        },
                                        enabled = basePrice > 0L,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoFixHigh,
                                            contentDescription = "Hitung Harga Markup Otomatis",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (channel.defaultCommissionPct > 0.0 && basePrice > 0L) {
                                val suggested = viewModel.suggestChannelPrice(basePrice, channel.defaultCommissionPct)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = commissionPreview?.let {
                                            "Cair bersih ~ ${Formatters.formatRupiah(it.netPayoutAmount)}"
                                        } ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Saran markup: ${Formatters.formatRupiah(suggested)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: Add-on / Varian
            EditorSectionCard(
                title = "Add-on / Varian (Opsional)",
                action = {
                    TextButton(
                        onClick = {
                            editingAddonIndex = null
                            showAddonDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah")
                    }
                }
            ) {
                if (addons.isEmpty()) {
                    Text(
                        text = "Belum ada add-on. Contoh: Ekstra Sambal Korek, Telur Balado, upgrade porsi jumbo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    addons.forEachIndexed { index, addon ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = addon.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!addon.isAvailable) {
                                            Text(
                                                text = "(Habis)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+${Formatters.formatRupiah(addon.price)} • Modal ${Formatters.formatRupiah(addon.hppCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingAddonIndex = index
                                        showAddonDialog = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Ubah ${addon.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        addons = addons.filterIndexed { i, _ -> i != index }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${addon.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Resep Bahan / Kemasan (Opsional)
            EditorSectionCard(
                title = "Resep Bahan & Kemasan (Opsional)",
                action = {
                    TextButton(
                        onClick = { showRecipeDialog = true },
                        enabled = uiState.stockItems.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tautkan Bahan")
                    }
                }
            ) {
                if (uiState.stockItems.isEmpty()) {
                    Text(
                        text = "Belum ada data stok bahan/kemasan. Tambahkan dulu di tab Keuangan → Stok untuk menghubungkan resep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (recipeLinks.isEmpty()) {
                    Text(
                        text = "Opsional: tautkan ayam, box nasi, atau sambal agar stok otomatis terpotong saat penjualan & diproyeksikan di Rekap Produksi Catering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recipeLinks.forEachIndexed { index, link ->
                        val stock = uiState.stockItems.firstOrNull { it.id == link.stockItemId }
                        val unitCost = stock?.costPerUnit ?: link.unitCostSnapshot
                        val lineCost = (unitCost * link.quantityRequired).roundToLong()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stock?.name ?: link.stockItemName.ifBlank { "Bahan #${link.stockItemId}" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${Formatters.formatQuantity(link.quantityRequired)} ${stock?.unit ?: link.unit} / porsi • ~${Formatters.formatRupiah(lineCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        recipeLinks = recipeLinks.filterIndexed { i, _ -> i != index }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus bahan",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimasi modal dari resep",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatRupiah(recipeEstimatedHpp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = adaptive.horizontalPadding,
                    vertical = 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (adaptive.isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { leftContent() }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { rightContent() }
                }
            } else {
                leftContent()
                rightContent()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddonDialog) {
        val initial = editingAddonIndex?.let { addons.getOrNull(it) }
        AddonEditorDialog(
            initial = initial,
            rupiahTransformation = rupiahTransformation,
            onSave = { updatedAddon ->
                addons = if (editingAddonIndex != null && editingAddonIndex!! in addons.indices) {
                    addons.mapIndexed { idx, old ->
                        if (idx == editingAddonIndex) updatedAddon else old
                    }
                } else {
                    addons + updatedAddon
                }
                showAddonDialog = false
                editingAddonIndex = null
            },
            onDismiss = {
                showAddonDialog = false
                editingAddonIndex = null
            }
        )
    }

    if (showRecipeDialog) {
        RecipeLinkPickerDialog(
            stockItems = uiState.stockItems,
            existingStockIds = recipeLinks.map { it.stockItemId }.toSet(),
            onAddLink = { stock, qty ->
                val newLink = RecipeIngredientLink(
                    stockItemId = stock.id,
                    stockItemName = stock.name,
                    unit = stock.unit,
                    quantityRequired = qty,
                    unitCostSnapshot = stock.costPerUnit
                )
                val existingIdx = recipeLinks.indexOfFirst { it.stockItemId == stock.id }
                recipeLinks = if (existingIdx >= 0) {
                    recipeLinks.mapIndexed { idx, item ->
                        if (idx == existingIdx) newLink.copy(id = item.id) else item
                    }
                } else {
                    recipeLinks + newLink
                }
                showRecipeDialog = false
            },
            onDismiss = { showRecipeDialog = false }
        )
    }

    if (showDeleteDialog && menuItemId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Menu?") },
            text = {
                Text("Menu \"${name.ifBlank { "ini" }}\" akan dihapus permanen dari katalog. Riwayat transaksi lama tetap tersimpan.")
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteMenuItem(menuItemId)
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

@Composable
private fun EditorSectionCard(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                action?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun AddonEditorDialog(
    initial: MenuAddon?,
    rupiahTransformation: MenuRupiahVisualTransformation,
    onSave: (MenuAddon) -> Unit,
    onDismiss: () -> Unit
) {
    var addonName by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var extraPriceDigits by remember(initial) {
        mutableStateOf(if ((initial?.price ?: 0L) > 0L) initial!!.price.toString() else "")
    }
    var extraHppDigits by remember(initial) {
        mutableStateOf(if ((initial?.hppCost ?: 0L) > 0L) initial!!.hppCost.toString() else "")
    }
    var isAvailable by remember(initial) { mutableStateOf(initial?.isAvailable ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Add-on / Varian" else "Ubah Add-on / Varian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = addonName,
                    onValueChange = { addonName = it },
                    label = { Text("Nama Add-on / Varian *") },
                    placeholder = { Text("Contoh: Sambal Korek Ekstra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = extraPriceDigits,
                        onValueChange = { extraPriceDigits = it.filter(Char::isDigit).take(10) },
                        label = { Text("Harga Tambahan") },
                        prefix = { Text("Rp ") },
                        visualTransformation = rupiahTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = extraHppDigits,
                        onValueChange = { extraHppDigits = it.filter(Char::isDigit).take(10) },
                        label = { Text("Modal (HPP)") },
                        prefix = { Text("Rp ") },
                        visualTransformation = rupiahTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tersedia", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MenuAddon(
                            id = initial?.id ?: 0L,
                            menuItemId = initial?.menuItemId ?: 0L,
                            name = addonName.trim(),
                            price = Formatters.parseRupiahDigits(extraPriceDigits),
                            hppCost = Formatters.parseRupiahDigits(extraHppDigits),
                            isAvailable = isAvailable
                        )
                    )
                },
                enabled = addonName.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeLinkPickerDialog(
    stockItems: List<StockItem>,
    existingStockIds: Set<Long>,
    onAddLink: (StockItem, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedStock by remember {
        mutableStateOf(
            stockItems.firstOrNull { it.id !in existingStockIds } ?: stockItems.firstOrNull()
        )
    }
    var qtyInput by remember { mutableStateOf("1") }
    val parsedQty = parseMenuDecimal(qtyInput)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tautkan Bahan / Kemasan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedStock?.let { "${it.name} (${it.unit})" } ?: "Pilih bahan",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Stok Bahan / Kemasan") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        stockItems.forEach { stock ->
                            val alreadyLinked = stock.id in existingStockIds
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = buildString {
                                            append("${stock.name} (${stock.unit})")
                                            if (alreadyLinked) append(" • sudah ditautkan")
                                        }
                                    )
                                },
                                onClick = {
                                    selectedStock = stock
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { raw ->
                        qtyInput = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = {
                        Text("Takaran per 1 porsi (${selectedStock?.unit ?: "unit"})")
                    },
                    placeholder = { Text("Contoh: 0,25 atau 1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                selectedStock?.let { stock ->
                    if (parsedQty != null && parsedQty > 0.0 && stock.costPerUnit > 0L) {
                        val est = (parsedQty * stock.costPerUnit).roundToLong()
                        Text(
                            text = "Estimasi biaya per porsi: ${Formatters.formatRupiah(est)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stock = selectedStock
                    val qty = parsedQty
                    if (stock != null && qty != null && qty > 0.0) {
                        onAddLink(stock, qty)
                    }
                },
                enabled = selectedStock != null && (parsedQty ?: 0.0) > 0.0
            ) {
                Text("Tautkan")
            }
        }
    )
}
