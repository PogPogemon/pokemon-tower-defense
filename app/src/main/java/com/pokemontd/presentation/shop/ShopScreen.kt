package com.pokemontd.presentation.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pokemontd.ui.theme.PokemonTDTheme

@Composable
fun ShopScreen(
    viewModel: ShopViewModel,
    onClose: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        androidx.compose.foundation.Box(
            modifier = Modifier.fillMaxSize().background(ComposeColor(0xFF0D1B2A))
        )
        
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            // Top bar
            androidx.compose.material3.TopAppBar(
                title = {
                    Text(
                        text = "Cosmetic Shop",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineMedium
                    )
                },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onClose) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            )
            
            // Content
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 100.dp)
                ) {
                    // Categories
                    item {
                        CategorySection(
                            title = "Tower Skins",
                            products = uiState.products.filter { it.id.startsWith("skin_") },
                            ownedItems = uiState.ownedItems,
                            onPurchase = { product ->
                                activity?.let { viewModel.purchaseProduct(product.id, it) }
                            }
                        )
                    }
                    item {
                        CategorySection(
                            title = "UI Themes",
                            products = uiState.products.filter { it.id.startsWith("theme_") },
                            ownedItems = uiState.ownedItems,
                            onPurchase = { product ->
                                activity?.let { viewModel.purchaseProduct(product.id, it) }
                            }
                        )
                    }
                    item {
                        CategorySection(
                            title = "Particle Effects",
                            products = uiState.products.filter { it.id.startsWith("particle_") },
                            ownedItems = uiState.ownedItems,
                            onPurchase = { product ->
                                activity?.let { viewModel.purchaseProduct(product.id, it) }
                            }
                        )
                    }
                    item {
                        CategorySection(
                            title = "Bundles",
                            products = uiState.products.filter { it.id.startsWith("bundle_") },
                            ownedItems = uiState.ownedItems,
                            onPurchase = { product ->
                                activity?.let { viewModel.purchaseProduct(product.id, it) }
                            }
                        )
                    }
                }
            }
        }
        
        // Error banner
        uiState.billingError?.let { error ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.BottomCenter
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Text(
                        text = error,
                        modifier = Modifier.padding(16.dp),
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun CategorySection(
    title: String,
    products: List<ShopProduct>,
    ownedItems: Set<String>,
    onPurchase: (ShopProduct) -> Unit
) {
    if (products.isEmpty()) return
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
        )
        
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) {
            items(products) { product ->
                ProductCard(
                    product = product,
                    isOwned = ownedItems.contains(product.id),
                    onPurchase = { onPurchase(product) }
                )
            }
        }
    }
}

@Composable
fun ProductCard(
    product: ShopProduct,
    isOwned: Boolean,
    onPurchase: () -> Unit
) {
    val color = getProductColor(product.id)
    
    Card(
        modifier = Modifier
            .width(160.dp)
            .height(220.dp),
        elevation = if (isOwned) 4.dp else 8.dp,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isOwned) 
                androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant 
            else 
                androidx.compose.material3.MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Product icon placeholder
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            ) {
                // Would show actual icon/image here
                androidx.compose.foundation.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                )
            }
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = product.name,
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = product.description,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            
            if (isOwned) {
                Text(
                    text = "OWNED",
                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                )
            } else {
                Button(
                    onClick = onPurchase,
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(product.price, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun getProductColor(productId: String): ComposeColor {
    return when {
        productId.startsWith("skin_") -> ComposeColor(0xFFF08030) // Fire/Orange
        productId.startsWith("theme_") -> ComposeColor(0xFF6890F0) // Water/Blue
        productId.startsWith("particle_") -> ComposeColor(0xFFF8D030) // Electric/Yellow
        productId.startsWith("bundle_") -> ComposeColor(0xFFEE99AC) // Fairy/Pink
        else -> ComposeColor(0xFFB8B8D0) // Steel/Gray
    }
}