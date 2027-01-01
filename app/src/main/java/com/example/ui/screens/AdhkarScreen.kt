package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.AdhkarFavoritesStore
import com.example.data.content.AdhkarLibrary
import com.example.data.content.AllahNameItem
import com.example.data.content.AuthenticContent
import com.example.data.content.DhikrCategory
import com.example.data.content.LibraryDhikrItem
import com.example.data.model.QuranSearchMatch
import com.example.data.remote.QuranNetworkClient
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.StatusOnTimeGreen

@Composable
fun AdhkarScreen(
    tasbihLifetimeCount: Long,
    onTasbihIncrement: () -> Unit,
    onDhikrCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val dailyCounts by AdhkarFavoritesStore.dailyCounts.collectAsStateWithLifecycle()
    val favoriteIds by AdhkarFavoritesStore.favoriteIds.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AdhkarFavoritesStore.ensureLoaded(context)
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("الأذكار (${AdhkarLibrary.allAdhkar.size})") },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "مكتبة الأذكار الشاملة",
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.testTag("adhkar_tab_library")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("السبحة") },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = "السبحة الإلكترونية",
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.testTag("adhkar_tab_tasbih")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("أسماء الله") },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "أسماء الله الحسنى",
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.testTag("adhkar_tab_names")
            )
        }

        when (selectedTab) {
            0 -> AdhkarLibraryView(
                counts = dailyCounts,
                favoriteIds = favoriteIds,
                onSetCount = { id, nextCount -> AdhkarFavoritesStore.setDailyCount(context, id, nextCount) },
                onResetCategory = { ids -> AdhkarFavoritesStore.resetDailyCounts(context, ids) },
                onToggleFavorite = { id -> AdhkarFavoritesStore.toggleFavorite(context, id) },
                onDhikrCompleted = onDhikrCompleted
            )

            1 -> ElectronicTasbihView(
                lifetimeCount = tasbihLifetimeCount,
                onIncrement = onTasbihIncrement
            )

            else -> NamesOfAllahView()
        }
    }
}

@Composable
private fun AdhkarLibraryView(
    counts: Map<String, Int>,
    favoriteIds: Set<String>,
    onSetCount: (String, Int) -> Unit,
    onResetCategory: (Collection<String>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDhikrCompleted: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
    var searchQuery by remember { mutableStateOf("") }

    val categoryBaseItems = remember(selectedCategory, favoriteIds) {
        when (selectedCategory) {
            DhikrCategory.ALL -> AdhkarLibrary.allAdhkar
            DhikrCategory.FAVORITES -> AdhkarLibrary.allAdhkar.filter { it.id in favoriteIds }
            else -> AdhkarLibrary.allAdhkar.filter { it.category == selectedCategory }
        }
    }

    val filteredItems = remember(categoryBaseItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            categoryBaseItems
        } else {
            AdhkarLibrary.allAdhkar.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.text.contains(q, ignoreCase = true) ||
                    it.benefit.contains(q, ignoreCase = true) ||
                    it.category.labelAr.contains(q, ignoreCase = true)
            }
        }
    }

    val completedInCategory = categoryBaseItems.count { (counts[it.id] ?: 0) >= it.targetCount }
    val progressFraction = if (categoryBaseItems.isEmpty()) 0f
    else completedInCategory.toFloat() / categoryBaseItems.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث في الأذكار والأدعية والفضل...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "بحث")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adhkar_search_input")
            )
        }

        // Category Chips with Item Counts
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DhikrCategory.entries) { category ->
                    val count = when (category) {
                        DhikrCategory.ALL -> AdhkarLibrary.allAdhkar.size
                        DhikrCategory.FAVORITES -> favoriteIds.size
                        else -> AdhkarLibrary.allAdhkar.count { it.category == category }
                    }
                    FilterChip(
                        selected = searchQuery.isBlank() && selectedCategory == category,
                        onClick = {
                            searchQuery = ""
                            selectedCategory = category
                        },
                        label = { Text("${category.labelAr} ($count)") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dhikr_category_${category.id}")
                    )
                }
            }
        }

        // Category Progress Summary Card
        if (searchQuery.isBlank() && categoryBaseItems.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedCategory.labelAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "أنجزت $completedInCategory من ${categoryBaseItems.size} أذكار",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            if (completedInCategory > 0 || categoryBaseItems.any { (counts[it.id] ?: 0) > 0 }) {
                                TextButton(
                                    onClick = {
                                        onResetCategory(categoryBaseItems.map { it.id })
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dhikr_reset_category_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("إعادة ضبط")
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }

        // Empty State (Favorites or Search)
        if (filteredItems.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedCategory == DhikrCategory.FAVORITES) Icons.Rounded.FavoriteBorder else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (selectedCategory == DhikrCategory.FAVORITES) {
                                "لم تضف أذكاراً إلى المفضلة بعد"
                            } else {
                                "لا توجد نتائج مطابقة لـ «$searchQuery»"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (selectedCategory == DhikrCategory.FAVORITES) {
                                "اضغط على أيقونة القلب في أي ذكر لحفظه هنا والرجوع إليه سريعاً."
                            } else {
                                "جرّب البحث بكلمة أخرى مثل: الرزق، النوم، الكرب، أو الاستغفار."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { dhikr ->
                LibraryDhikrCard(
                    dhikr = dhikr,
                    currentCount = counts[dhikr.id] ?: 0,
                    isFavorite = dhikr.id in favoriteIds,
                    showCategoryTag = selectedCategory == DhikrCategory.ALL ||
                        selectedCategory == DhikrCategory.FAVORITES ||
                        searchQuery.isNotBlank(),
                    onTapIncrement = {
                        val current = counts[dhikr.id] ?: 0
                        if (current < dhikr.targetCount) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = current + 1
                            onSetCount(dhikr.id, next)
                            if (next == dhikr.targetCount) {
                                onDhikrCompleted()
                            }
                        }
                    },
                    onResetSingle = { onSetCount(dhikr.id, 0) },
                    onToggleFavorite = { onToggleFavorite(dhikr.id) },
                    onCopy = {
                        val shareText = "${dhikr.title}\n${dhikr.text}\n\n${dhikr.benefit} (${dhikr.source})"
                        clipboard.setText(AnnotatedString(shareText))
                        Toast.makeText(context, "تم نسخ الذكر بنجاح", Toast.LENGTH_SHORT).show()
                    },
                    onShare = {
                        val shareText = "${dhikr.title}\n${dhikr.text}\n\n${dhikr.benefit} (${dhikr.source})\n— من تطبيق سكينة"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة الذكر"))
                    }
                )
            }
        }
    }
}

@Composable
private fun LibraryDhikrCard(
    dhikr: LibraryDhikrItem,
    currentCount: Int,
    isFavorite: Boolean,
    showCategoryTag: Boolean,
    onTapIncrement: () -> Unit,
    onResetSingle: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val completed = currentCount >= dhikr.targetCount

    Card(
        onClick = onTapIncrement,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (completed) StatusOnTimeGreen.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (completed) StatusOnTimeGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${dhikr.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dhikr.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (completed) StatusOnTimeGreen else MaterialTheme.colorScheme.primary
                    )
                    if (showCategoryTag) {
                        Text(
                            text = dhikr.category.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (completed) StatusOnTimeGreen else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (completed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = "$currentCount / ${dhikr.targetCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Text(
                text = dhikr.text,
                fontFamily = AmiriFontFamily,
                fontSize = 21.sp,
                lineHeight = 36.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${dhikr.benefit} (${dhikr.source})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (completed) "تقبّل الله منك ✓" else "اضغط على البطاقة للعدّ",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (completed) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentCount > 0) {
                        IconButton(
                            onClick = onResetSingle,
                            modifier = Modifier.testTag("dhikr_reset_${dhikr.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "إعادة عدّ ${dhikr.title}",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("dhikr_fav_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("dhikr_copy_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ الذكر",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("dhikr_share_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "مشاركة الذكر",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NamesOfAllahView() {
    var query by remember { mutableStateOf("") }
    var selectedName by remember { mutableStateOf<AllahNameItem?>(null) }

    val filteredNames = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) AdhkarLibrary.ninetyNineNames
        else AdhkarLibrary.ninetyNineNames.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.meaningAr.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "«إِنَّ لِلَّهِ تِسْعَةً وَتِسْعِينَ اسْمًا مِائَةً إِلَّا وَاحِدًا، مَنْ أَحْصَاهَا دَخَلَ الْجَنَّةَ» — متفق عليه",
                        fontFamily = AmiriFontFamily,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "اضغط على أي اسم لعرض معناه وكل الآيات القرآنية التي ذُكر فيها",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث باسم من أسماء الله أو معناه...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("allah_names_search_input")
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredNames, key = { it.number }) { item ->
                Card(
                    onClick = { selectedName = item },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("allah_name_card_${item.number}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${item.number}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = item.nameAr,
                            fontFamily = AmiriFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = item.meaningAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = "عرض الآيات ←",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    selectedName?.let { nameItem ->
        AllahNameVersesBottomSheet(
            nameItem = nameItem,
            onDismiss = { selectedName = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllahNameVersesBottomSheet(
    nameItem: AllahNameItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember(nameItem.number) { mutableStateOf(true) }
    var matches by remember(nameItem.number) { mutableStateOf<List<QuranSearchMatch>>(emptyList()) }
    var errorMsg by remember(nameItem.number) { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(nameItem.number, retryTick) {
        isLoading = true
        errorMsg = null
        try {
            val (_, list) = QuranNetworkClient.searchAllahNameVerses(nameItem.nameAr)
            matches = list
        } catch (_: Exception) {
            errorMsg = "تعذر جلب الآيات الآن. تأكد من اتصالك بالإنترنت وحاول مجدداً."
        } finally {
            isLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "الاسم رقم ${nameItem.number} من 99",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = nameItem.nameAr,
                        fontFamily = AmiriFontFamily,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "المعنى والتدبّر",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = nameItem.meaningAr,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "ادعُ الله بهذا الاسم: «يا ${nameItem.nameAr}» بقلب موقن — ﴿وَلِلَّهِ الْأَسْمَاءُ الْحُسْنَىٰ فَادْعُوهُ بِهَا﴾",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الآيات القرآنية التي ذُكر فيها الاسم",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLoading && matches.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "${matches.size} آية",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            when {
                isLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "جاري البحث في القرآن الكريم عن اسم ${nameItem.nameAr}...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                errorMsg != null -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WifiOff, contentDescription = null)
                                Text(errorMsg.orEmpty(), textAlign = TextAlign.Center)
                                Button(onClick = { retryTick++ }, modifier = Modifier.height(48.dp)) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        }
                    }
                }

                matches.isEmpty() -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "هذا الاسم ثابت من السنة النبوية أو ورد بصيغة فعل/صفة مشتقة في القرآن الكريم؛ ومعناه: ${nameItem.meaningAr}. تأكد من اتصالك بالإنترنت لإظهار البحث المباشر.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                else -> {
                    items(matches, key = { it.number }) { verse ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${verse.surah.name} • الآية ${verse.numberInSurah}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val txt = "﴿${verse.text}﴾\n[${verse.surah.name} — الآية ${verse.numberInSurah}]"
                                                clipboard.setText(AnnotatedString(txt))
                                                Toast.makeText(context, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "نسخ الآية",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val txt = "اسم الله ${nameItem.nameAr}: ${nameItem.meaningAr}\n\n﴿${verse.text}﴾\n[${verse.surah.name} — الآية ${verse.numberInSurah}]\n— من تطبيق سكينة"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, txt)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "مشاركة الآية"))
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = "مشاركة الآية",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "﴿${verse.text}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 36.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElectronicTasbihView(
    lifetimeCount: Long,
    onIncrement: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var phraseIndex by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) }
    var sessionCount by remember { mutableIntStateOf(0) }

    val (phrase, virtue) = AuthenticContent.tasbihPhrases[phraseIndex]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AuthenticContent.tasbihPhrases.indices.toList()) { idx ->
                    val title = AuthenticContent.tasbihPhrases[idx].first
                    FilterChip(
                        selected = phraseIndex == idx,
                        onClick = {
                            phraseIndex = idx
                            sessionCount = 0
                        },
                        label = { Text(title, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(33, 99, 100, 0).forEach { goal ->
                    FilterChip(
                        selected = target == goal,
                        onClick = { target = goal },
                        label = { Text(if (goal == 0) "مفتوح" else "هدف $goal") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = phrase,
                        fontFamily = AmiriFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = virtue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sessionCount = if (target > 0 && sessionCount >= target) 1 else sessionCount + 1
                            onIncrement()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(176.dp)
                            .testTag("tasbih_tap_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$sessionCount",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = if (target > 0) "من $target" else "اضغط للتسبيح",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إجمالي تسبيحاتك المحفوظة: $lifetimeCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        IconButton(
                            onClick = { sessionCount = 0 },
                            modifier = Modifier.testTag("tasbih_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "تصفير عداد الجلسة"
                            )
                        }
                    }
                }
            }
        }
    }
}
