package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductVariantEntity
import com.example.ui.components.*
import com.example.ui.state.ShopFilterState
import com.example.ui.state.SortOption
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSearchScreen(
    categories: List<CategoryEntity>,
    allProducts: List<ProductEntity>,
    filteredProducts: List<ProductEntity>,
    variantsByProduct: Map<Long, List<ProductVariantEntity>>,
    filterState: ShopFilterState,
    recentSearches: List<String>,
    wishlistedIds: Set<Long>,
    onUpdateFilter: ((ShopFilterState) -> ShopFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onRecordSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onQuickView: (ProductEntity) -> Unit,
    onToggleWishlist: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }

    val allBrands = remember(allProducts) { allProducts.map { it.brand }.distinct().sorted() }
    val allColors = remember(variantsByProduct) {
        variantsByProduct.values.flatten().map { it.colorName }.distinct().sorted()
    }
    val allSizes = remember(variantsByProduct) {
        variantsByProduct.values.flatten().map { it.sizeLabel }.distinct().sorted()
    }

    val autocompleteMatches = remember(filterState.query, allProducts) {
        if (filterState.query.length < 2) emptyList()
        else filteredProducts.take(4)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = { q ->
                        onUpdateFilter { it.copy(query = q) }
                        searchFocused = true
                    },
                    placeholder = { Text("Search name, brand, SKU (typo-tolerant)…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (filterState.query.isNotEmpty()) {
                            IconButton(onClick = {
                                onUpdateFilter { it.copy(query = "") }
                                searchFocused = false
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_search_input")
                )

                // Instant Search Suggestions / Recent Searches
                if (searchFocused && filterState.query.isNotBlank() && autocompleteMatches.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Column {
                            autocompleteMatches.forEach { prod ->
                                ListItem(
                                    headlineContent = { Text(prod.title, maxLines = 1) },
                                    supportingContent = { Text("${prod.brand} • ${prod.sku} • ${FormatUtils.formatPrice(prod.priceCents)}") },
                                    leadingContent = {
                                        AtelierImage(
                                            imageKey = prod.imageKeysCsv.split(",").first(),
                                            contentDescription = prod.title,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        onRecordSearch(filterState.query)
                                        searchFocused = false
                                        onOpenProduct(prod.id)
                                    }
                                )
                            }
                        }
                    }
                } else if (filterState.query.isBlank() && recentSearches.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Recent & Popular", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onClearSearchHistory, contentPadding = PaddingValues(0.dp)) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches) { recent ->
                            AssistChip(
                                onClick = { onUpdateFilter { it.copy(query = recent) } },
                                label = { Text(recent) },
                                leadingIcon = { Icon(Icons.Filled.History, null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        items(listOf("Headphones", "Leather", "Titanium", "Sneakers")) { pop ->
                            AssistChip(
                                onClick = {
                                    onUpdateFilter { it.copy(query = pop) }
                                    onRecordSearch(pop)
                                },
                                label = { Text(pop) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Category Horizontal Filter Bar
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterState.selectedCategoryId == null,
                            onClick = { onUpdateFilter { it.copy(selectedCategoryId = null) } },
                            label = { Text("All Categories") }
                        )
                    }
                    items(categories.filter { it.parentCategoryId == null }, key = { it.id }) { cat ->
                        FilterChip(
                            selected = filterState.selectedCategoryId == cat.id,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(selectedCategoryId = if (it.selectedCategoryId == cat.id) null else cat.id)
                                }
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Filter, Sort, View Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = { showFilterSheet = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("open_filters_btn")
                        ) {
                            Icon(Icons.Filled.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Filters")
                        }

                        Box {
                            OutlinedButton(
                                onClick = { showSortMenu = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.SwapVert, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(filterState.sortBy.label, maxLines = 1)
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            onUpdateFilter { it.copy(sortBy = option) }
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${filteredProducts.size} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = { onUpdateFilter { it.copy(isGridView = !it.isGridView) } }) {
                            Icon(
                                imageVector = if (filterState.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                                contentDescription = "Toggle grid or list view"
                            )
                        }
                    }
                }

                // Active Filter Chips
                val hasActiveFilters = filterState.selectedBrand != null || filterState.selectedColor != null ||
                    filterState.selectedSize != null || filterState.minRating > 0f ||
                    filterState.inStockOnly || filterState.discountedOnly || filterState.expressOnly ||
                    filterState.selectedCondition != null || filterState.maxPriceCents < 100_000L

                if (hasActiveFilters) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        item {
                            AssistChip(
                                onClick = onClearFilters,
                                label = { Text("Clear all") },
                                leadingIcon = { Icon(Icons.Filled.Close, null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        filterState.selectedBrand?.let { b ->
                            item { InputChip(selected = true, onClick = { onUpdateFilter { it.copy(selectedBrand = null) } }, label = { Text(b) }) }
                        }
                        filterState.selectedColor?.let { c ->
                            item { InputChip(selected = true, onClick = { onUpdateFilter { it.copy(selectedColor = null) } }, label = { Text(c) }) }
                        }
                        filterState.selectedSize?.let { s ->
                            item { InputChip(selected = true, onClick = { onUpdateFilter { it.copy(selectedSize = null) } }, label = { Text(s) }) }
                        }
                        if (filterState.inStockOnly) {
                            item { InputChip(selected = true, onClick = { onUpdateFilter { it.copy(inStockOnly = false) } }, label = { Text("In Stock") }) }
                        }
                        if (filterState.discountedOnly) {
                            item { InputChip(selected = true, onClick = { onUpdateFilter { it.copy(discountedOnly = false) } }, label = { Text("On Sale") }) }
                        }
                    }
                }
            }
        }

        // Results List / Grid
        if (filteredProducts.isEmpty()) {
            AtelierEmptyState(
                icon = Icons.Filled.SearchOff,
                title = "No matching pieces found",
                subtitle = "Try adjusting your price ceiling, brand filter, or search terms.",
                actionLabel = "Reset Filters",
                onAction = onClearFilters,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filterState.isGridView) {
                    items(filteredProducts.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            for (product in pair) {
                                ProductCardGrid(
                                    product = product,
                                    variants = variantsByProduct[product.id].orEmpty(),
                                    isWishlisted = wishlistedIds.contains(product.id),
                                    onProductClick = {
                                        if (filterState.query.isNotBlank()) onRecordSearch(filterState.query)
                                        onOpenProduct(product.id)
                                    },
                                    onWishlistToggle = { onToggleWishlist(product) },
                                    onQuickView = { onQuickView(product) },
                                    onAddToCart = { onAddToCart(product) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductCardList(
                            product = product,
                            variants = variantsByProduct[product.id].orEmpty(),
                            isWishlisted = wishlistedIds.contains(product.id),
                            onProductClick = { onOpenProduct(product.id) },
                            onWishlistToggle = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Refine Collection", style = MaterialTheme.typography.headlineMedium)
                        TextButton(onClick = onClearFilters) { Text("Reset") }
                    }
                }
                item {
                    Text("Max Price: ${FormatUtils.formatPrice(filterState.maxPriceCents)}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = filterState.maxPriceCents.toFloat(),
                        onValueChange = { v -> onUpdateFilter { it.copy(maxPriceCents = v.toLong()) } },
                        valueRange = 5000f..100_000f
                    )
                }
                item {
                    Text("Brand", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allBrands) { brand ->
                            FilterChip(
                                selected = filterState.selectedBrand == brand,
                                onClick = {
                                    onUpdateFilter { it.copy(selectedBrand = if (it.selectedBrand == brand) null else brand) }
                                },
                                label = { Text(brand) }
                            )
                        }
                    }
                }
                item {
                    Text("Color", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allColors) { color ->
                            FilterChip(
                                selected = filterState.selectedColor == color,
                                onClick = {
                                    onUpdateFilter { it.copy(selectedColor = if (it.selectedColor == color) null else color) }
                                },
                                label = { Text(color) }
                            )
                        }
                    }
                }
                item {
                    Text("Size / Edition", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allSizes) { sz ->
                            FilterChip(
                                selected = filterState.selectedSize == sz,
                                onClick = {
                                    onUpdateFilter { it.copy(selectedSize = if (it.selectedSize == sz) null else sz) }
                                },
                                label = { Text(sz) }
                            )
                        }
                    }
                }
                item {
                    Text("Minimum Rating", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0f to "Any", 4.0f to "4.0+", 4.5f to "4.5+", 4.8f to "4.8+").forEach { (r, label) ->
                            FilterChip(
                                selected = filterState.minRating == r,
                                onClick = { onUpdateFilter { it.copy(minRating = r) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                item {
                    Text("Condition & Availability", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterState.inStockOnly,
                            onClick = { onUpdateFilter { it.copy(inStockOnly = !it.inStockOnly) } },
                            label = { Text("In Stock Only") }
                        )
                        FilterChip(
                            selected = filterState.discountedOnly,
                            onClick = { onUpdateFilter { it.copy(discountedOnly = !it.discountedOnly) } },
                            label = { Text("On Sale") }
                        )
                        FilterChip(
                            selected = filterState.expressOnly,
                            onClick = { onUpdateFilter { it.copy(expressOnly = !it.expressOnly) } },
                            label = { Text("Express 1-Day") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("New", "Limited Edition").forEach { cond ->
                            FilterChip(
                                selected = filterState.selectedCondition == cond,
                                onClick = {
                                    onUpdateFilter { it.copy(selectedCondition = if (it.selectedCondition == cond) null else cond) }
                                },
                                label = { Text(cond) }
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = { showFilterSheet = false },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text("Apply Filters (${filteredProducts.size} results)")
                    }
                }
            }
        }
    }
}
