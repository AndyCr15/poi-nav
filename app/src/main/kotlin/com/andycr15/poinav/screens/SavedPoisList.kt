package com.andycr15.poinav.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andycr15.poinav.R
import com.andycr15.poinav.ride.Poi
import com.andycr15.poinav.ride.PoiFilterCategory
import com.andycr15.poinav.ride.SavedPoiRow
import com.andycr15.poinav.ride.filteredBy

private val FilterOnBackground = Color(0xFF58C597)
private val FilterOffBackground = Color(0xFF1A1A1A)
private val FilterOffBorder = Color(0xFF555555)

@Composable
fun SavedPoisList(
    rows: List<SavedPoiRow>,
    onBack: () -> Unit,
    onPoiSelected: (Poi) -> Unit,
) {
    val availableCategories = remember(rows) { PoiFilterCategory.presentIn(rows) }
    // Start with nothing selected → show all. Tap a category to filter to it;
    // tap again to clear and return to all. At most one category is active.
    var selectedCategory by remember(availableCategories) {
        mutableStateOf<PoiFilterCategory?>(null)
    }
    val activeCategories = remember(selectedCategory) {
        selectedCategory?.let { setOf(it) } ?: emptySet()
    }
    // rows are already nearest-first; filteredBy preserves that order.
    val visibleRows = remember(rows, activeCategories) { rows.filteredBy(activeCategories) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        TextButton(onClick = onBack) {
            Text(
                text = stringResource(R.string.back),
                color = Color.White,
                fontSize = 18.sp,
            )
        }
        Text(
            text = stringResource(R.string.saved_pois_title),
            color = Color.White,
            fontSize = 22.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (availableCategories.isNotEmpty()) {
            PoiFilterRow(
                categories = availableCategories,
                activeCategories = activeCategories,
                onToggle = { category ->
                    selectedCategory = if (selectedCategory == category) null else category
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        if (visibleRows.isEmpty()) {
            Text(
                text = stringResource(
                    if (rows.isEmpty()) R.string.saved_pois_empty else R.string.saved_pois_empty_filter,
                ),
                color = Color.White,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(visibleRows, key = { "${it.poi.id}:${it.poi.latitude}:${it.poi.longitude}" }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPoiSelected(row.poi) }
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.name,
                            color = Color.White,
                            fontSize = 20.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = row.distanceText,
                            color = Color.White,
                            fontSize = 18.sp,
                            maxLines = 1,
                        )
                    }
                    HorizontalDivider(color = Color(0xFF333333))
                }
            }
        }
    }
}

@Composable
private fun PoiFilterRow(
    categories: List<PoiFilterCategory>,
    activeCategories: Set<PoiFilterCategory>,
    onToggle: (PoiFilterCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(72.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        categories.forEach { category ->
            PoiFilterButton(
                category = category,
                active = category in activeCategories,
                onClick = { onToggle(category) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PoiFilterButton(
    category: PoiFilterCategory,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(category.labelRes())
    Box(
        modifier = modifier
            .height(72.dp)
            .background(
                color = if (active) FilterOnBackground else FilterOffBackground,
                shape = RoundedCornerShape(12.dp),
            )
            .border(
                width = 2.dp,
                color = if (active) FilterOnBackground else FilterOffBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(category.iconRes()),
            contentDescription = null,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(34.dp),
        )
    }
}

@DrawableRes
private fun PoiFilterCategory.iconRes(): Int {
    return when (this) {
        PoiFilterCategory.FOOD -> R.drawable.ic_filter_food
        PoiFilterCategory.BIKE -> R.drawable.ic_filter_bike
        PoiFilterCategory.MEDICAL -> R.drawable.ic_filter_medical
        PoiFilterCategory.STAY -> R.drawable.ic_filter_stay
        PoiFilterCategory.PLACES -> R.drawable.ic_filter_places
    }
}

@StringRes
private fun PoiFilterCategory.labelRes(): Int {
    return when (this) {
        PoiFilterCategory.FOOD -> R.string.filter_food
        PoiFilterCategory.BIKE -> R.string.filter_bike
        PoiFilterCategory.MEDICAL -> R.string.filter_medical
        PoiFilterCategory.STAY -> R.string.filter_stay
        PoiFilterCategory.PLACES -> R.string.filter_places
    }
}
