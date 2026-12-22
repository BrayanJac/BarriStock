package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.InventoryFilter
import com.example.model.MovementType
import com.example.model.Product
import com.example.model.StockMovement
import com.example.ui.components.CenteredPageContainer
import com.example.ui.components.SearchBar
import com.example.ui.components.formatMoney
import com.example.ui.components.productIcon
import com.example.util.matchesSearch
import java.util.Locale

@Composable
fun InventoryScreen(
    products: List<Product>,
    filter: InventoryFilter,
    isSubmitting: Boolean,
    onFilterChange: (InventoryFilter) -> Unit,
    onProductClick: (String) -> Unit,
    onAddProduct: (
        name: String,
        category: String,
        iconKey: String,
        initialStock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val visibleProducts = products
        .filter { filter != InventoryFilter.LOW_STOCK || it.isLowStock }
        .filter { it.matchesSearch(searchQuery) }

    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Control de inventario",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${products.size} productos registrados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("inventory_add_product_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Nuevo",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            item {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Buscar por nombre, SKU o categoría",
                    tag = "inventory_search"
                )
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterTabButton(
                            label = "Productos",
                            selected = filter == InventoryFilter.ALL,
                            tag = "filter_all",
                            onClick = { onFilterChange(InventoryFilter.ALL) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTabButton(
                            label = "Stock bajo",
                            selected = filter == InventoryFilter.LOW_STOCK,
                            tag = "filter_low",
                            onClick = { onFilterChange(InventoryFilter.LOW_STOCK) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (visibleProducts.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "Sin resultados para \"${searchQuery.trim()}\""
                                    filter == InventoryFilter.LOW_STOCK -> "Sin productos con stock bajo"
                                    else -> "Aún no hay productos registrados"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                items(visibleProducts, key = { it.id }) { product ->
                    InventoryProductCard(
                        product = product,
                        onClick = { onProductClick(product.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        ProductFormDialog(
            product = null,
            isSubmitting = isSubmitting,
            onDismiss = { showAddDialog = false },
            onSave = { name, category, iconKey, stock, minStock, price, cost, onError ->
                onAddProduct(
                    name,
                    category,
                    iconKey,
                    stock,
                    minStock,
                    price,
                    cost,
                    { showAddDialog = false },
                    onError
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductFormDialog(
    product: Product?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        iconKey: String,
        initialStock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double,
        onError: (String) -> Unit
    ) -> Unit
) {
    val categoryOptions = listOf(
        "Despensa" to "oil",
        "Lácteos" to "milk",
        "Granos" to "rice",
        "Panadería" to "bread",
        "Bebidas" to "drinks",
        "Carnes" to "meat",
        "Frutas y verduras" to "produce",
        "Snacks" to "snacks",
        "Limpieza" to "cleaning",
        "Higiene" to "hygiene",
        "Ropa de mujer" to "clothing_women",
        "Ropa de hombre" to "clothing_men",
        "Ropa infantil" to "clothing_kids",
        "Ropa interior y medias" to "underwear",
        "Calzado" to "footwear",
        "Accesorios" to "accessories",
        "Otros" to "store"
    ).let { base ->
        // Keep categories created before this list existed selectable when editing.
        if (product != null && base.none { it.first == product.category }) {
            base + (product.category to product.iconKey)
        } else {
            base
        }
    }
    val isEditing = product != null

    var name by rememberSaveable { mutableStateOf(product?.fullName ?: "") }
    var selectedCategory by rememberSaveable { mutableStateOf(product?.category ?: "Despensa") }
    var selectedIconKey by rememberSaveable { mutableStateOf(product?.iconKey ?: "oil") }
    var stockText by rememberSaveable { mutableStateOf(product?.stock?.toString() ?: "0") }
    var minStockText by rememberSaveable { mutableStateOf(product?.minStock?.toString() ?: "5") }
    var salePriceText by rememberSaveable {
        mutableStateOf(product?.let { String.format(Locale.US, "%.2f", it.salePrice) } ?: "")
    }
    var costPriceText by rememberSaveable {
        mutableStateOf(product?.let { String.format(Locale.US, "%.2f", it.costPrice) } ?: "")
    }
    var formError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isEditing) "Editar producto" else "Agregar producto",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        formError = null
                    },
                    label = { Text("Nombre del producto") },
                    placeholder = { Text("Ej. Azúcar 1kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_product_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryOptions.forEach { (cat, icon) ->
                            val selected = selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategory = cat
                                    selectedIconKey = icon
                                },
                                label = { Text(cat) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = productIcon(icon),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { raw ->
                            stockText = raw.filter { it.isDigit() }.take(5)
                            formError = null
                        },
                        label = { Text(if (isEditing) "Stock actual" else "Stock inicial") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_product_stock_input")
                    )

                    OutlinedTextField(
                        value = minStockText,
                        onValueChange = { raw ->
                            minStockText = raw.filter { it.isDigit() }.take(4)
                            formError = null
                        },
                        label = { Text("Stock mínimo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_product_min_stock_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { raw ->
                            salePriceText = raw.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
                            formError = null
                        },
                        label = { Text("Precio venta ($)") },
                        placeholder = { Text("1.50") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_product_price_input")
                    )

                    OutlinedTextField(
                        value = costPriceText,
                        onValueChange = { raw ->
                            costPriceText = raw.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
                            formError = null
                        },
                        label = { Text("Costo ($)") },
                        placeholder = { Text("1.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_product_cost_input")
                    )
                }

                if (formError != null) {
                    Text(
                        text = formError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val stock = stockText.toLongOrNull() ?: 0L
                            val minStock = minStockText.toLongOrNull() ?: 5L
                            val salePrice = salePriceText.toDoubleOrNull()
                            val costPrice = costPriceText.toDoubleOrNull() ?: ((salePrice ?: 0.0) * 0.7)

                            when {
                                cleanName.isEmpty() -> formError = "Ingresa el nombre del producto."
                                salePrice == null || salePrice <= 0.0 -> formError = "Ingresa un precio de venta válido."
                                costPrice < 0.0 -> formError = "El costo no puede ser negativo."
                                else -> onSave(
                                    cleanName,
                                    selectedCategory,
                                    selectedIconKey,
                                    stock,
                                    minStock,
                                    salePrice,
                                    costPrice
                                ) { errMsg ->
                                    formError = errMsg
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_new_product_button")
                    ) {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTabButton(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = CircleShape,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun InventoryProductCard(
    product: Product,
    onClick: () -> Unit
) {
    val isLow = product.isLowStock
    val borderColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
    val iconBg = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val iconTint = if (isLow) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
    val countColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val trackColor = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val fillColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer
    val badgeBg = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val badgeFg = if (isLow) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("inventory_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = productIcon(product.iconKey),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.shortName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${product.stock} uds",
                        style = MaterialTheme.typography.titleMedium,
                        color = countColor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(product.stockFraction)
                            .clip(CircleShape)
                            .background(fillColor)
                    )
                }
            }

            Surface(
                color = badgeBg,
                contentColor = badgeFg,
                shape = CircleShape
            ) {
                Text(
                    text = product.statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    product: Product?,
    movements: List<StockMovement>,
    isSubmitting: Boolean,
    onRestockClick: (String) -> Unit,
    onUpdateProduct: (
        id: String,
        name: String,
        category: String,
        iconKey: String,
        stock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onDeleteProduct: (id: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (product == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Producto no encontrado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val productMovements = movements.filter { it.productId == product.id }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (product.isLowStock) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.secondaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = productIcon(product.iconKey),
                                contentDescription = null,
                                tint = if (product.isLowStock) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = product.fullName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (product.isLowStock) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (product.isLowStock) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = product.statusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${product.sku} · ${product.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Stock actual",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${product.stock} uds",
                                style = MaterialTheme.typography.displayLarge,
                                color = if (product.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Mínimo: ${product.minStock} uds",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Precio venta",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(product.salePrice),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Costo: ${formatMoney(product.costPrice)} (${product.marginPercent}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Editar")
                    }
                    OutlinedButton(
                        onClick = {
                            deleteError = null
                            showDeleteDialog = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar")
                    }
                }
            }

            if (product.isLowStock) {
                item {
                    Button(
                        onClick = { onRestockClick(product.id) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_restock_cta")
                    ) {
                        Text(
                            text = "Reabastecer ahora",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Movimientos recientes",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (productMovements.isEmpty()) {
                item {
                    Text(
                        text = "Sin movimientos registrados todavía.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(productMovements, key = { it.id }) { mov ->
                    MovementRowCard(movement = mov)
                }
            }
        }
    }
    if (showEditDialog) {
        ProductFormDialog(
            product = product,
            isSubmitting = isSubmitting,
            onDismiss = { showEditDialog = false },
            onSave = { name, category, iconKey, stock, minStock, price, cost, onError ->
                onUpdateProduct(
                    product.id,
                    name,
                    category,
                    iconKey,
                    stock,
                    minStock,
                    price,
                    cost,
                    { showEditDialog = false },
                    onError
                )
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showDeleteDialog = false },
            title = { Text("Eliminar producto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "¿Eliminar \"${product.fullName}\" del inventario? " +
                            "Esta acción no se puede deshacer."
                    )
                    if (deleteError != null) {
                        Text(
                            text = deleteError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(
                            product.id,
                            {
                                showDeleteDialog = false
                                onDeleted()
                            },
                            { msg -> deleteError = msg }
                        )
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !isSubmitting
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MovementRowCard(movement: StockMovement) {
    val isPositive = movement.quantityDelta > 0
    val icon = when (movement.movementType) {
        MovementType.PURCHASE -> Icons.Outlined.AddCircleOutline
        MovementType.VOICE_SALE -> Icons.Outlined.Mic
        MovementType.COUNTER_SALE -> Icons.Outlined.PointOfSale
        MovementType.ADJUSTMENT -> Icons.Outlined.Tune
    }
    val deltaText = if (isPositive) "+${movement.quantityDelta} uds" else "${movement.quantityDelta} uds"
    val deltaColor = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = movement.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = movement.timeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = deltaText,
                style = MaterialTheme.typography.titleMedium,
                color = deltaColor
            )
        }
    }
}
