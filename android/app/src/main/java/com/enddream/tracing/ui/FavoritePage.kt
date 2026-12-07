package com.enddream.tracing.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enddream.tracing.data.Favorite

private const val FOLD_THRESHOLD = 3

@Composable
fun FavoritePage(
    favorites: List<Favorite>,
    cards: List<FavoriteCard>,
    onOpen: (Favorite) -> Unit,
    onRemove: (Favorite) -> Unit,
    onPullRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    Box(
        modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        if (favorites.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = TextPrimary.copy(alpha = 0.35f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "还没有收藏的线路",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "在公交、地铁页进行收藏",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            val busCards = cards.filter { it.favorite.kind != "metro" }
            val metroCards = cards.filter { it.favorite.kind == "metro" }
            PullRefresh(
                refreshing = cards.isNotEmpty() && cards.any { it.loading },
                onRefresh = onPullRefresh
            ) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        top = LocalTopInset.current + 8.dp,
                        bottom = LocalBottomInset.current + 8.dp
                    )
                ) {
                    favoriteSection(
                        title = "公交",
                        cards = busCards,
                        expanded = expanded,
                        onOpen = onOpen,
                        onRemove = onRemove
                    )
                    favoriteSection(
                        title = "地铁",
                        cards = metroCards,
                        expanded = expanded,
                        onOpen = onOpen,
                        onRemove = onRemove
                    )
                    item { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.favoriteSection(
    title: String,
    cards: List<FavoriteCard>,
    expanded: MutableMap<String, Boolean>,
    onOpen: (Favorite) -> Unit,
    onRemove: (Favorite) -> Unit
) {
    if (cards.isEmpty()) return
    item(key = "head-$title") {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
        )
    }
    val fold = cards.size > FOLD_THRESHOLD
    if (!fold) {
        items(
            cards,
            key = { c -> "flat-$title-${c.favorite.city}-${c.favorite.line}-${c.favorite.direction}" }
        ) { card ->
            FavoriteCardItem(card = card, onOpen = onOpen, onRemove = onRemove)
            Spacer(Modifier.height(8.dp))
        }
        return
    }
    val cities = cards.map { it.favorite.city }.distinct()
    cities.forEach { city ->
        val key = "$title-$city"
        val open = expanded[key] ?: false
        item(key = "city-$key") {
            val count = cards.count { it.favorite.city == city }
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { expanded[key] = !open }
                        .padding(start = 16.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        city,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$count 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(if (open) 180f else 0f),
                        tint = TextMuted
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (open) {
            items(
                cards.filter { it.favorite.city == city },
                key = { c -> "card-$key-${c.favorite.line}-${c.favorite.direction}" }
            ) { card ->
                FavoriteCardItem(card = card, onOpen = onOpen, onRemove = onRemove)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun FavoriteCardItem(
    card: FavoriteCard,
    onOpen: (Favorite) -> Unit,
    onRemove: (Favorite) -> Unit
) {
    val fav = card.favorite
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(fav) {
                detectTapGestures(onLongPress = { onRemove(fav) })
            },
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 11.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Place,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    displayLine(fav.line),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (fav.kind == "metro") {
                Text(
                    "往${fav.to}方向",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 37.dp, end = 16.dp, top = 1.dp, bottom = 11.dp)
                )
            } else {
                LineTableHeader(showLineCol = false)
                TableDivider()
                LineTableRow(
                    line = fav.line,
                    from = fav.from,
                    current = card.current,
                    to = fav.to,
                    showLineCol = false,
                    onOpen = { onOpen(fav) }
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
