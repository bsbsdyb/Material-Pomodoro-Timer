package com.material.pomodorotimer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material.pomodorotimer.R
import com.material.pomodorotimer.data.CountdownEventEntity
import com.material.pomodorotimer.util.formatDateDot
import com.material.pomodorotimer.util.weekdayCN
import java.time.LocalDate

@Composable
fun CountdownDaysScreen(
    events: List<CountdownEventEntity>,
    onAdd: () -> Unit,
    onEdit: (CountdownEventEntity) -> Unit,
    onDelete: (CountdownEventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val upcoming = events.filter { it.targetEpochDay - todayEpoch >= 0L }.sortedBy { it.targetEpochDay }
    val past = events.filter { it.targetEpochDay - todayEpoch < 0L }.sortedByDescending { it.targetEpochDay }
    val sorted = upcoming + past
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (sorted.isEmpty()) 24.dp else 96.dp)
    ) {
        if (sorted.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 46.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .padding(0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_calendar),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("还没有倒数日", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    "记下一个期待的日子，它会告诉你还有多久。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAdd,
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("添加倒数日", fontWeight = FontWeight.Bold)
                }
            }
            return@Column
        }

        Text(
            text = "${upcoming.size} 个即将到来 · ${past.size} 个已过去",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow
        ) {
            Column {
                sorted.forEachIndexed { index, event ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 12.dp),
                            color = colors.outlineVariant
                        )
                    }
                    EventRow(
                        event = event,
                        todayEpoch = todayEpoch,
                        onEdit = { onEdit(event) },
                        onDelete = { onDelete(event) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EventRow(
    event: CountdownEventEntity,
    todayEpoch: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val date = LocalDate.ofEpochDay(event.targetEpochDay)
    val diff = event.targetEpochDay - todayEpoch
    Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(width = 36.dp, height = 40.dp),
                shape = RoundedCornerShape(10.dp),
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("${date.monthValue}月", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp)
                    Text("${date.dayOfMonth}", fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "${formatDateDot(date)} · ${weekdayCN(date)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            when {
                diff == 0L -> Text("今天", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                diff > 0 -> Row(verticalAlignment = Alignment.Bottom) {
                    Text("$diff", fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                    Spacer(Modifier.width(2.dp))
                    Text("天后", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                }
                else -> Row(verticalAlignment = Alignment.Bottom) {
                    Text("${-diff}", fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Spacer(Modifier.width(2.dp))
                    Text("天前", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = event.note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
            )
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = "编辑倒数日：${event.title}",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_trash),
                    contentDescription = "删除倒数日：${event.title}",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
