package com.timmymango.pourover.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.timmymango.pourover.wear.timer.BrewSnapshot
import com.timmymango.pourover.wear.timer.BrewStatus
import com.timmymango.pourover.wear.timer.PourPhase
import com.timmymango.pourover.wear.ui.theme.CardBrown
import com.timmymango.pourover.wear.ui.theme.Cream
import com.timmymango.pourover.wear.ui.theme.GoGreen
import com.timmymango.pourover.wear.ui.theme.Mute
import com.timmymango.pourover.wear.ui.theme.OledBlack
import com.timmymango.pourover.wear.ui.theme.RestAmber
import com.timmymango.pourover.wear.ui.theme.RingTrack
import com.timmymango.pourover.wear.ui.theme.Sand
import com.timmymango.pourover.wear.ui.theme.UrgentRed

@Composable
fun BrewScreen(
    snapshot: BrewSnapshot,
    vibrationOn: Boolean,
    confirmExit: Boolean,
    onPlayPause: () -> Unit,
    onPrimary: () -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit,
    onToggleVibration: () -> Unit,
    onConfirmExit: () -> Unit,
    onCancelExit: () -> Unit,
) {
    val ringColor = when {
        snapshot.status == BrewStatus.Finished -> GoGreen
        snapshot.urgent -> UrgentRed
        snapshot.phase == PourPhase.Resting -> RestAmber
        else -> Sand
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack),
        contentAlignment = Alignment.Center,
    ) {
        BezelProgressRing(
            progress = if (snapshot.status == BrewStatus.Idle) 1f else snapshot.countdownProgress,
            color = ringColor,
            track = RingTrack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 40.dp, end = 40.dp, top = 22.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = snapshot.headline,
                    color = if (snapshot.phase == PourPhase.Resting) RestAmber else Sand,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = snapshot.countdownLabel,
                    color = if (snapshot.urgent) UrgentRed else Cream,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "總時 ${snapshot.elapsedLabel}",
                    color = Cream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = snapshot.subhead,
                    color = Mute,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.height(4.dp))
            StageDots(snapshot)
            Spacer(Modifier.height(6.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundAction(
                        label = when (snapshot.status) {
                            BrewStatus.Running -> "暫停"
                            BrewStatus.Paused -> "繼續"
                            BrewStatus.Finished -> "完成"
                            BrewStatus.Idle -> "開始"
                        },
                        background = if (snapshot.status == BrewStatus.Running) RestAmber else GoGreen,
                        onClick = onPlayPause,
                    )
                    RoundAction(
                        label = snapshot.primaryAction,
                        background = if (snapshot.phase == PourPhase.Pouring && snapshot.status == BrewStatus.Running) {
                            RestAmber
                        } else {
                            GoGreen
                        },
                        onClick = onPrimary,
                        wide = true,
                    )
                    RoundAction(
                        label = "下段",
                        background = Sand,
                        onClick = onNext,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniAction(label = "重設", color = UrgentRed, onClick = onReset)
                    MiniAction(
                        label = if (vibrationOn) "震動開" else "震動關",
                        color = if (vibrationOn) Sand else Mute,
                        onClick = onToggleVibration,
                    )
                }
            }
        }

        if (confirmExit) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .clickable(onClick = onCancelExit),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardBrown)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("沖煮進行中", color = Sand, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("離開會停止計時，確定？", color = Cream, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniAction(label = "繼續沖", color = GoGreen, onClick = onCancelExit)
                        MiniAction(label = "離開", color = UrgentRed, onClick = onConfirmExit)
                    }
                }
            }
        }
    }
}

@Composable
private fun BezelProgressRing(progress: Float, color: Color, track: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 12.dp.toPx()
        val inset = stroke / 2f + 1.dp.toPx()
        val diameter = size.minDimension - inset * 2f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        drawArc(
            color = track,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(diameter, diameter),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = topLeft,
            size = Size(diameter, diameter),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun StageDots(snapshot: BrewSnapshot) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val showRest = snapshot.stageRestSec.any { it != null }
        snapshot.recipe.stages.forEachIndexed { index, _ ->
            val done = snapshot.stageIndex > index || snapshot.status == BrewStatus.Finished
            val here = snapshot.stageIndex == index && snapshot.status != BrewStatus.Finished
            val rest = snapshot.stageRestSec.getOrNull(index)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showRest) {
                    Text(
                        text = rest?.toString() ?: " ",
                        color = if (here && snapshot.phase == PourPhase.Resting) RestAmber else Mute,
                        fontSize = if (here && snapshot.phase == PourPhase.Resting) 11.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (here) 11.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                here && snapshot.phase == PourPhase.Resting -> RestAmber
                                here -> GoGreen
                                done -> Color(0xFF4A3A2E)
                                else -> Color(0xFFCFE0EF)
                            },
                        ),
                )
                Text(
                    text = if (index == 0) "悶" else "$index",
                    color = if (here) GoGreen else Mute,
                    fontSize = 9.sp,
                )
            }
        }
    }
}

@Composable
private fun RoundAction(
    label: String,
    background: Color,
    onClick: () -> Unit,
    wide: Boolean = false,
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .width(if (wide) 56.dp else 44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = OledBlack,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun MiniAction(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBrown)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
