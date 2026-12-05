package com.esgi_4al1_grp_9.backlogs.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(state, modifier)
}

@Composable
private fun StatsContent(state: StatsUiState, modifier: Modifier = Modifier) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(state.total, "Jeux dans le backlog", Modifier.weight(1f))
            StatTile(state.done, "Jeux terminés", Modifier.weight(1f))
        }
        if (state.total == 0) {
            Text(
                "Ajoute des jeux à ton backlog pour voir tes statistiques.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
            return@Column
        }
        BarSection("Par statut", state.byStatus, MaterialTheme.colorScheme.onSurface)
        if (state.byGenre.isNotEmpty()) {
            BarSection("Par genre", state.byGenre, MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun StatTile(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .border(1.dp, MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall)
            .padding(12.dp)
            .clearAndSetSemantics { contentDescription = "$label : $value" },
    ) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val LABEL_WIDTH = 88.dp
private val COUNT_WIDTH = 32.dp
private val BAR_HEIGHT = 12.dp
private val BAR_END_SHAPE = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)

@Composable
private fun BarSection(title: String, bars: List<StatBar>, barColor: Color) {
    val max = bars.maxOf { it.count }.coerceAtLeast(1)
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bars.forEach { bar ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = "${bar.label} : ${bar.count}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    bar.label,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(LABEL_WIDTH),
                )
                Box(Modifier.weight(1f).height(BAR_HEIGHT)) {
                    if (bar.count > 0) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(bar.count.toFloat() / max)
                                .background(barColor, BAR_END_SHAPE),
                        )
                    }
                }
                Text(
                    bar.count.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(COUNT_WIDTH),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsPreview() {
    BacklogsTheme {
        StatsContent(
            StatsUiState(
                loading = false,
                total = 24,
                done = 9,
                byStatus = listOf(
                    StatBar("À faire", 8),
                    StatBar("En cours", 3),
                    StatBar("Terminé", 9),
                    StatBar("Abandonné", 1),
                ),
                byGenre = listOf(StatBar("Action", 12), StatBar("RPG", 9), StatBar("Indie", 5)),
            ),
        )
    }
}
