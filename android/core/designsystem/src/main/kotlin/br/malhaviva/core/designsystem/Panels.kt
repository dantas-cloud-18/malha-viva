package br.malhaviva.core.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Componentes da repaginacao (prototipo "Malha Viva em 3D"). Cores so dos tokens; transparencia sobre eles.
private val PILL_BORDER = 1.5.dp
private val RING_OUTLINE = 2.dp
private const val CARD_LINE = 0.25f
private const val RING_GROW = 1.04f
private const val RING_SUB = 0.8f
private const val MAX_FACTS = 3
private val RingOuter = 190.dp
private val RingInner = 170.dp
private const val RING_MS = 1300
private val CardShape = RoundedCornerShape(12.dp)
private val SheetShape = RoundedCornerShape(16.dp)

/**
 * Pilula de status (E2): fundo `surfaceRaised`, glifo e borda de 1,5 dp na cor do estado, texto SEMPRE em `text`
 * (texto na cor do estado nao chega a 4,5:1 em todos os estados). Estado = glifo + texto, nunca so cor.
 */
@Composable
fun StatusPill(
    status: TrainStatus,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    val color = colors.status.colorOf(status)
    Row(
        modifier =
            modifier
                .clearAndSetSemantics { contentDescription = label }
                .background(colors.surfaceRaised, CircleShape)
                .border(PILL_BORDER, color, CircleShape)
                .padding(horizontal = MalhaVivaSpacing.s, vertical = MalhaVivaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(10.dp)) { drawGlyph(status, color) }
        Text(
            text = label,
            color = colors.text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = MalhaVivaSpacing.xs),
        )
    }
}

/** Numero grande alinhado (minutos, ETA) com a unidade pequena ao lado. */
@Composable
fun BigNumber(
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(value, style = TimeTextStyle, color = MalhaVivaTheme.colors.text)
        Text(
            unit,
            style = MaterialTheme.typography.labelMedium,
            color = MalhaVivaTheme.colors.textMuted,
            modifier = Modifier.padding(start = MalhaVivaSpacing.xs, bottom = 2.dp),
        )
    }
}

@Composable
private fun Modifier.card(): Modifier {
    val colors = MalhaVivaTheme.colors
    return this
        .fillMaxWidth()
        .background(colors.surface, CardShape)
        .border(1.dp, colors.textMuted.copy(alpha = CARD_LINE), CardShape)
        .padding(horizontal = MalhaVivaSpacing.l, vertical = MalhaVivaSpacing.m)
}

/** Conteudo do [TrainCard]; [minutes] nulo esconde o numero (ex.: trem parado no terminal). */
data class TrainCardModel(
    val title: String,
    val status: TrainStatus,
    val statusLabel: String,
    val detail: String,
    val station: String? = null,
    val minutes: String? = null,
    val unit: String = "",
)

/** Cartao de trem: para onde vai, status, proxima estacao, minutos e de onde vem o sinal. */
@Composable
fun TrainCard(
    model: TrainCardModel,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    val title = model.title
    val status = model.status
    val statusLabel = model.statusLabel
    val detail = model.detail
    val station = model.station
    val minutes = model.minutes
    val unit = model.unit
    Column(modifier.card().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.text,
                fontWeight = FontWeight.SemiBold,
            )
            StatusPill(status, statusLabel)
        }
        if (station != null || minutes != null) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(station.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                if (minutes != null) BigNumber(minutes, unit)
            }
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

/** Linha do quadro de estacao. */
data class BoardRow(
    val destination: String,
    val status: TrainStatus,
    val statusLabel: String,
    val minutes: String,
)

/** Quadro de estacao no estilo das plataformas: destino, status e minutos grandes alinhados. */
@Composable
fun StationBoard(
    rows: List<BoardRow>,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, CardShape)
            .border(1.dp, colors.textMuted.copy(alpha = CARD_LINE), CardShape),
    ) {
        rows.forEachIndexed { i, row ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.textMuted.copy(alpha = CARD_LINE)))
            Row(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = MalhaVivaSpacing.m, vertical = MalhaVivaSpacing.m),
                horizontalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    row.destination,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(row.status, row.statusLabel)
                Text(row.minutes, style = TimeTextStyle, color = colors.text)
            }
        }
    }
}

/** Fato curto do painel do mapa (ex.: "Velocidade" / "48 km/h"). */
data class SheetFact(
    val label: String,
    val value: String,
)

/** Conteudo do [MapInfoSheet]. */
data class MapSheetModel(
    val title: String,
    val status: TrainStatus,
    val statusLabel: String,
    val nextLabel: String,
    val nextStation: String,
    val eta: String,
    val etaUnit: String,
    val facts: List<SheetFact> = emptyList(),
)

/** Painel inferior do mapa: trem escolhido, status, proxima estacao com ETA e ate [MAX_FACTS] fatos. */
@Composable
fun MapInfoSheet(
    model: MapSheetModel,
    modifier: Modifier = Modifier,
) {
    val colors = MalhaVivaTheme.colors
    val title = model.title
    val status = model.status
    val statusLabel = model.statusLabel
    val nextLabel = model.nextLabel
    val nextStation = model.nextStation
    val eta = model.eta
    val etaUnit = model.etaUnit
    val facts = model.facts
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, SheetShape)
            .border(1.dp, colors.textMuted.copy(alpha = CARD_LINE), SheetShape)
            .padding(MalhaVivaSpacing.l),
        verticalArrangement = Arrangement.spacedBy(MalhaVivaSpacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            StatusPill(status, statusLabel)
        }
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.SpaceBetween, Alignment.Bottom) {
            Column {
                Text(nextLabel, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(nextStation, style = MaterialTheme.typography.bodyLarge, color = colors.text)
            }
            BigNumber(eta, etaUnit)
        }
        if (facts.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = MalhaVivaSpacing.xs)) {
                facts.take(MAX_FACTS).forEach { fact ->
                    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                        Text(
                            fact.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Text(fact.value, style = MaterialTheme.typography.bodyMedium, color = colors.text)
                    }
                }
            }
        }
    }
}

/**
 * Anel de "compartilhando" (E2): circulo na cor primaria com borda `live` a 100% de opacidade e contorno `surface`
 * de 2 dp, que respira. [animate] = false com movimento reduzido (o anel fica parado).
 */
@Composable
fun SharingRing(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val colors = MalhaVivaTheme.colors
    val grow =
        if (animate) {
            val pulse by rememberInfiniteTransition(label = "sharing").animateFloat(
                initialValue = 1f,
                targetValue = RING_GROW,
                animationSpec = infiniteRepeatable(tween(RING_MS), RepeatMode.Reverse),
                label = "sharingScale",
            )
            pulse
        } else {
            1f
        }
    Box(
        modifier.size(RingOuter).clearAndSetSemantics { contentDescription = "$title, $subtitle" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(RingOuter).scale(grow)) {
            drawCircle(colors.surface, style = Stroke(3.dp.toPx() + 2 * RING_OUTLINE.toPx()))
            drawCircle(colors.live, style = Stroke(3.dp.toPx()))
        }
        Box(Modifier.size(RingInner).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.surface)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.surface.copy(alpha = RING_SUB),
                )
            }
        }
    }
}
