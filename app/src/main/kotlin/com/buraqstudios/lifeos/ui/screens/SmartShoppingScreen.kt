package com.buraqstudios.lifeos.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.AffiliateTags
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.shopping.RankedDeal
import com.buraqstudios.lifeos.shopping.SmartShoppingEngine
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.GradientProgressBar
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LiquidGradientButton
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

@Composable
fun SmartShoppingScreen(
    state: LifeOsState,
    onUpdateAffiliateTags: (AffiliateTags) -> Unit,
    onLogPurchaseIntent: (Double, String, String) -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAffiliateDialog by remember { mutableStateOf(false) }

    val deals = remember(searchQuery, selectedCategory) {
        SmartShoppingEngine.analyzeDeals(searchQuery, selectedCategory)
    }

    fun openDealUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Life-Smart Shopping", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Text(
                    "Compares net price (coupons + bank offers) across Amazon, Flipkart, Myntra & Meesho",
                    fontSize = 11.sp,
                    color = tokens.textMuted
                )
            }
            IconButton(onClick = {
                haptics?.perform(HapticStyle.LIGHT, view)
                showAffiliateDialog = true
            }) {
                Icon(Icons.Rounded.Tune, "Affiliate Links Config", tint = tokens.accent)
            }
        }

        // Sample Data Notice Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tokens.accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                Text(
                    "Sample deals active — tap the gear icon anytime to plug in your live Amazon/Flipkart/Myntra/Meesho affiliate tags.",
                    fontSize = 11.sp,
                    color = tokens.textPrimary
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Shoe, Headphones, Kurta, Protein...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmartShoppingEngine.CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        selectedCategory = cat
                    },
                    label = { Text(cat, fontSize = 12.sp) }
                )
            }
        }

        deals.forEach { deal ->
            SmartDealCard(
                deal = deal,
                tags = state.affiliateTags,
                onBuyOnBest = {
                    haptics?.perform(HapticStyle.HEAVY, view)
                    val url = SmartShoppingEngine.buildAffiliateUrl(deal.bestListing, state.affiliateTags)
                    openDealUrl(url)
                },
                onOpenPlatform = { url ->
                    haptics?.perform(HapticStyle.MEDIUM, view)
                    openDealUrl(url)
                },
                onTrackBudget = {
                    haptics?.perform(HapticStyle.SUCCESS, view)
                    onLogPurchaseIntent(
                        deal.bestListing.effectivePrice,
                        "${deal.product.title} (${deal.bestListing.platform.label})",
                        if (deal.product.category == "Shoes" || deal.product.category == "Fashion") "Shopping" else "Other"
                    )
                }
            )
        }
    }

    if (showAffiliateDialog) {
        var amz by remember { mutableStateOf(state.affiliateTags.amazonTag) }
        var flp by remember { mutableStateOf(state.affiliateTags.flipkartAffId) }
        var myn by remember { mutableStateOf(state.affiliateTags.myntraUtm) }
        var mee by remember { mutableStateOf(state.affiliateTags.meeshoRef) }

        AlertDialog(
            onDismissRequest = { showAffiliateDialog = false },
            icon = { Icon(Icons.Rounded.Link, null, tint = tokens.accent) },
            title = { Text("Affiliate Link Tags") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Update your tracking IDs once your affiliate accounts are ready:", fontSize = 12.sp, color = tokens.textMuted)
                    OutlinedTextField(value = amz, onValueChange = { amz = it }, label = { Text("Amazon Tag (tag=...)") }, singleLine = true)
                    OutlinedTextField(value = flp, onValueChange = { flp = it }, label = { Text("Flipkart Aff ID (affid=...)") }, singleLine = true)
                    OutlinedTextField(value = myn, onValueChange = { myn = it }, label = { Text("Myntra UTM") }, singleLine = true)
                    OutlinedTextField(value = mee, onValueChange = { mee = it }, label = { Text("Meesho Ref") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAffiliateTags(AffiliateTags(amz.trim(), flp.trim(), myn.trim(), mee.trim()))
                    showAffiliateDialog = false
                }) { Text("Save Tags") }
            },
            dismissButton = {
                TextButton(onClick = { showAffiliateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SmartDealCard(
    deal: RankedDeal,
    tags: AffiliateTags,
    onBuyOnBest: () -> Unit,
    onOpenPlatform: (String) -> Unit,
    onTrackBudget: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val best = deal.bestListing
    val second = deal.secondBestListing
    val maxPrice = deal.allRanked.maxOf { it.listing.effectivePrice }.coerceAtLeast(1.0)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = Color(best.platform.accentHex).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (deal.isCustomSearchFallback) {
                                "SMART COMPARISON · ${best.platform.label.uppercase()} RECOMMENDED"
                            } else {
                                "CHEAPEST ON ${best.platform.label.uppercase()} · ${best.discountPercent}% OFF"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(best.platform.accentHex),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(deal.product.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.textPrimary)
                    if (best.offerNote.isNotBlank()) {
                        Text(best.offerNote, fontSize = 11.sp, color = tokens.success, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Winning net price vs MRP & Next best savings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "₹${"%.0f".format(best.effectivePrice)}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accent
                    )
                    if (!deal.isCustomSearchFallback) {
                        Text(
                            text = "₹${"%.0f".format(best.mrp)}",
                            fontSize = 13.sp,
                            color = tokens.textMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
                if (second != null && deal.savingsVsNextBest > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.success.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Save ₹${"%.0f".format(deal.savingsVsNextBest)} vs ${second.platform.label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.success,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Comparative platform price bars
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                deal.allRanked.forEachIndexed { idx, ranked ->
                    val item = ranked.listing
                    val isWinner = idx == 0
                    val ratio = (item.effectivePrice / maxPrice).toFloat().coerceIn(0.2f, 1f)
                    Surface(
                        onClick = { onOpenPlatform(SmartShoppingEngine.buildAffiliateUrl(item, tags)) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isWinner) tokens.pillFill else Color.Transparent,
                        border = BorderStroke(0.5.dp, if (isWinner) tokens.accent else tokens.cardBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(item.platform.accentHex))
                                    )
                                    Text(
                                        text = "${item.platform.label}${if (isWinner) " ★ Best" else ""}",
                                        fontSize = 12.sp,
                                        fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium,
                                        color = tokens.textPrimary
                                    )
                                }
                                Text(
                                    text = "₹${"%.0f".format(item.effectivePrice)} (${item.discountPercent}% off)",
                                    fontSize = 12.sp,
                                    fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isWinner) tokens.accent else tokens.textMuted
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            GradientProgressBar(
                                progress = ratio,
                                height = 5.dp,
                                isDanger = !isWinner && item.effectivePrice > best.effectivePrice * 1.25
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGradientButton(
                    text = "Buy on ${best.platform.label}",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = onBuyOnBest,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedButton(
                    onClick = onTrackBudget,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Spend", fontSize = 12.sp)
                }
            }
        }
    }
}
