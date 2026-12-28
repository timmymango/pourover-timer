package com.timmymango.pourover.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListAnchorType
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.timmymango.pourover.wear.data.Recipe
import com.timmymango.pourover.wear.ui.theme.CardBrown
import com.timmymango.pourover.wear.ui.theme.Cream
import com.timmymango.pourover.wear.ui.theme.Mute
import com.timmymango.pourover.wear.ui.theme.OledBlack
import com.timmymango.pourover.wear.ui.theme.Sand

@Composable
fun PresetScreen(
    recipes: List<Recipe>,
    vibrationOn: Boolean,
    onToggleVibration: () -> Unit,
    onSelect: (Recipe) -> Unit,
) {
    val listState = rememberScalingLazyListState()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack),
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            anchorType = ScalingLazyListAnchorType.ItemStart,
            autoCentering = null,
        ) {
            item {
                ListHeader {
                    Text(
                        text = "手沖計時",
                        color = Sand,
                        style = MaterialTheme.typography.title1,
                    )
                }
            }
            item {
                Text(
                    text = "選擇沖法 · 錶冠捲動",
                    color = Mute,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            items(recipes, key = { it.id }) { recipe ->
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(recipe) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = CardBrown,
                        contentColor = Cream,
                        secondaryContentColor = Sand,
                    ),
                    label = {
                        Text(
                            text = recipe.name,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp,
                        )
                    },
                    secondaryLabel = {
                        Column {
                            Text(
                                text = recipe.summary,
                                color = Sand,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = recipe.stages.joinToString(" → ") { "${it.cumulativeMl}g" },
                                color = Mute,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                )
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onToggleVibration,
                    colors = ChipDefaults.chipColors(
                        backgroundColor = if (vibrationOn) Sand else CardBrown,
                        contentColor = if (vibrationOn) OledBlack else Cream,
                    ),
                    label = {
                        Text(if (vibrationOn) "震動：開" else "震動：關")
                    },
                    secondaryLabel = {
                        Text("預設開啟，沖煮中也可切換")
                    },
                )
            }
        }
    }
}
