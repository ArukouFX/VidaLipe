package io.github.arukoufx.vidalipe.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Source

private val sidePadding = 20.dp

/** Estructura común: volver arriba a la izquierda, ícono con título y contenido en una sola columna. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)?,
    @DrawableRes icon: Int? = null,
    brand: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .readAloud(true)
            .padding(horizontal = sidePadding)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeader(title, onBack, icon, brand)
        content()
    }
}

/** Igual que [Page], para listas largas: solo dibuja lo visible. */
@Composable
fun ListPage(title: String, onBack: () -> Unit, @DrawableRes icon: Int, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().readAloud(true),
        contentPadding = PaddingValues(start = sidePadding, end = sidePadding, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { PageHeader(title, onBack, icon) }
        content()
    }
}

@Composable
private fun PageHeader(title: String, onBack: (() -> Unit)?, @DrawableRes icon: Int?, brand: Boolean = false) {
    Column(Modifier.padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().readAloud(false), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (onBack != null) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 56.dp),
                    contentPadding = PaddingValues(end = 16.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = null, Modifier.size(24.dp))
                    Text(stringResource(R.string.back), Modifier.padding(start = 4.dp))
                }
            } else if (brand) Brand() else Box(Modifier)
            ListenButton()
        }
        Row(
            Modifier.padding(top = if (onBack == null) 12.dp else 0.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
        ) {
            if (icon != null) SectionIcon(icon, 34.dp)
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

/** Símbolo y nombre de la app. */
@Composable
fun Brand() = Row(
    Modifier.padding(top = 12.dp),
    Arrangement.spacedBy(10.dp),
    Alignment.CenterVertically,
) {
    Image(painterResource(R.drawable.ic_logo), contentDescription = null, Modifier.size(39.dp, 36.dp))
    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
}

/** Violeta: indica de qué trata. El naranja queda para lo que se puede tocar. Va siempre junto a un texto. */
@Composable
fun SectionIcon(@DrawableRes icon: Int, size: Dp = 30.dp) =
    Icon(painterResource(icon), contentDescription = null, Modifier.size(size), MaterialTheme.colorScheme.secondary)

/** Encabezado de una tarjeta: ícono, título y de dónde sale el dato. */
@Composable
fun CardTitle(@DrawableRes icon: Int, text: String, origin: Origin? = null, tappable: Boolean = false) {
    // Con letra grande, la etiqueta baja un renglón para no apretar el título.
    val beside = LocalDensity.current.fontScale <= 1.15f
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionIcon(icon)
        Text(
            text, Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary,
        )
        if (origin != null && beside) OriginTag(origin)
        if (tappable) OpensIcon()
    }
    if (origin != null && !beside) OriginTag(origin)
}

/** Flecha naranja: la tarjeta abre otra pantalla. */
@Composable
private fun OpensIcon() =
    Icon(painterResource(R.drawable.ic_next), contentDescription = null, Modifier.size(28.dp), MaterialTheme.colorScheme.primary)

@Composable
fun SectionTitle(text: String, @DrawableRes icon: Int? = null) {
    Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        if (icon != null) SectionIcon(icon)
        Text(
            text,
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

/** Detalle plegado. Los avisos de seguridad y el origen del dato nunca van aquí. */
@Composable
fun Details(label: String = stringResource(R.string.more), content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(
        onClick = { open = !open },
        modifier = Modifier.heightIn(min = 52.dp),
        contentPadding = PaddingValues(end = 16.dp),
    ) {
        Text(if (open) stringResource(R.string.less) else label)
    }
    if (open) Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/**
 * Dónde cae un valor respecto del rango de referencia. Usa posición y texto, no colores de alarma.
 * [value], [low] y [high] están en la misma unidad que la escala de [min] a [max].
 */
@Composable
fun RangeBar(value: Double, low: Double, high: Double, min: Double, max: Double, description: String) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val zone = MaterialTheme.colorScheme.secondary
    val marker = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.surfaceVariant
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            fun x(v: Double) = ((v.coerceIn(min, max) - min) / (max - min)).toFloat() * size.width
            val y = size.height / 2
            val stroke = 10.dp.toPx()
            val radius = 11.dp.toPx()
            drawLine(track, Offset(stroke / 2, y), Offset(size.width - stroke / 2, y), stroke, StrokeCap.Round)
            drawLine(zone, Offset(x(low), y), Offset(x(high), y), stroke, StrokeCap.Butt)
            val center = Offset(x(value).coerceIn(radius, size.width - radius), y)
            drawCircle(ring, radius + 3.dp.toPx(), center)
            drawCircle(marker, radius, center)
        }
        Row(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(16.dp)) {
            Legend(marker, stringResource(R.string.range_you))
            Legend(zone, stringResource(R.string.range_reference))
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) =
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(color, CircleShape))
        Note(text)
    }

@Composable
fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge)

@Composable
fun Note(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun MainButton(text: String, enabled: Boolean = true, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 60.dp), enabled, shape = MaterialTheme.shapes.medium) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.padding(end = 10.dp).size(26.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun OtherButton(
    text: String, enabled: Boolean = true, @DrawableRes icon: Int? = null, modifier: Modifier = Modifier, onClick: () -> Unit,
) {
    OutlinedButton(
        onClick,
        modifier.fillMaxWidth().heightIn(min = 60.dp),
        enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.padding(end = 10.dp).size(26.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Fila grande que abre otra pantalla. */
@Composable
fun NavRow(title: String, detail: String?, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            Arrangement.spacedBy(14.dp),
            Alignment.CenterVertically,
        ) {
            if (icon != null) SectionIcon(icon)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (detail != null) Note(detail)
            }
            OpensIcon()
        }
    }
}

/** Una opción entre pocas. El borde violeta marca la elegida. */
@Composable
fun SegmentButton(text: String, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .heightIn(min = 54.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.primaryContainer else colors.background)
            .border(2.dp, if (selected) colors.secondary else colors.outlineVariant, MaterialTheme.shapes.medium)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(8.dp),
        Alignment.Center,
    ) {
        Text(
            text, color = if (selected) colors.onPrimaryContainer else colors.onBackground,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** Tarjeta. Con [onClick], toda la tarjeta abre otra pantalla. */
@Composable
fun Panel(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val color = MaterialTheme.colorScheme.surfaceVariant
    val ink = MaterialTheme.colorScheme.onSurface
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val body = @Composable { Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), content = content) }
    if (onClick == null) Surface(Modifier.fillMaxWidth(), shape, color, ink, border = border, content = body)
    else Surface(onClick, Modifier.fillMaxWidth(), shape = shape, color = color, contentColor = ink, border = border, content = body)
}

/** Aviso importante: borde naranja y título, para no depender solo del color. */
@Composable
fun Callout(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(18.dp), Arrangement.spacedBy(8.dp)) {
            CardTitle(R.drawable.ic_warning, title)
            content()
        }
    }
}

/** Un resultado: ícono, número, de dónde sale y una frase. La explicación larga y la fuente se abren con «Ver más». */
@Composable
fun ResultPanel(
    title: String,
    value: String,
    origin: Origin,
    @DrawableRes icon: Int,
    summary: String?,
    details: List<String>,
    vararg sources: Source,
    visual: (@Composable () -> Unit)? = null,
) {
    Panel {
        CardTitle(icon, title, origin)
        Text(value, style = MaterialTheme.typography.displaySmall)
        visual?.invoke()
        if (summary != null) Body(summary)
        Details {
            details.forEach { Body(it) }
            sources.forEach { Note(stringResource(R.string.source, it.citation)) }
        }
    }
}

/** De dónde sale el dato. El borde cortado y la palabra distinguen lo estimado de lo medido. */
@Composable
fun OriginTag(origin: Origin) {
    val color = MaterialTheme.colorScheme.outline
    val dashed = origin == Origin.ESTIMATED
    Text(
        stringResource(origin.label()),
        Modifier.drawBehind {
            drawRoundRect(
                color,
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(
                    1.5.dp.toPx(),
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null,
                ),
            )
        }.padding(horizontal = 9.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Avance hacia una cantidad. El número va siempre escrito al lado. */
@Composable
fun ProgressBar(fraction: Float) {
    val track = MaterialTheme.colorScheme.primaryContainer
    val fill = MaterialTheme.colorScheme.secondary
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val width = size.width * fraction.coerceIn(0f, 1f)
        if (width > 0) drawRoundRect(fill, size = Size(width.coerceAtLeast(size.height), size.height), cornerRadius = radius)
    }
}

@Composable
fun NumberField(label: String, value: String, error: String?, help: String? = null, onChange: (String) -> Unit) {
    val support = error ?: help
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.take(7)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        isError = error != null,
        supportingText = support?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.small,
    )
}

@Composable
fun ChoiceRow(
    text: String, detail: String? = null, selected: Boolean, @DrawableRes icon: Int? = null, onSelect: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = null, Modifier.padding(horizontal = 12.dp))
        if (icon != null) {
            Icon(
                painterResource(icon), contentDescription = null,
                Modifier.padding(end = 12.dp).size(28.dp), MaterialTheme.colorScheme.primary,
            )
        }
        Column {
            Body(text)
            if (detail != null) Note(detail)
        }
    }
}

@Composable
fun CheckRow(
    text: String, detail: String? = null, checked: Boolean, crossed: Boolean = false, onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, Modifier.padding(horizontal = 12.dp))
        Column {
            Text(
                text, style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (crossed && checked) TextDecoration.LineThrough else null,
            )
            if (detail != null) Note(detail)
        }
    }
}

@Composable
fun ErrorText(text: String) = Text(
    text,
    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.error,
)

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Body(text) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }, Modifier.heightIn(min = 56.dp)) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.cancel)) }
        },
    )
}
