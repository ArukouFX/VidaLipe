package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.Origin
import io.github.arukoufx.vidalipe.core.Source

private val sidePadding = 20.dp

/** Estructura común: volver siempre arriba a la izquierda, título y contenido en una sola columna. */
@Composable
fun Page(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = sidePadding)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeader(title, onBack)
        content()
    }
}

/** Igual que [Page], para listas largas: solo dibuja lo visible. */
@Composable
fun ListPage(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        contentPadding = PaddingValues(start = sidePadding, end = sidePadding, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { PageHeader(title, onBack) }
        content()
    }
}

@Composable
private fun PageHeader(title: String, onBack: (() -> Unit)?) {
    Column(Modifier.padding(top = 8.dp)) {
        if (onBack != null) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 56.dp),
                contentPadding = PaddingValues(end = 16.dp),
            ) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = null, Modifier.size(24.dp))
                Text(stringResource(R.string.back), Modifier.padding(start = 4.dp))
            }
        }
        Text(
            title,
            Modifier.semantics { heading() }.padding(top = if (onBack == null) 16.dp else 0.dp),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        Modifier.semantics { heading() }.padding(top = 8.dp),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.secondary,
    )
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
fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 60.dp), enabled, shape = MaterialTheme.shapes.medium) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun OtherButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 60.dp),
        enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Fila grande que abre otra pantalla. */
@Composable
fun NavRow(title: String, detail: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (detail != null) Note(detail)
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(18.dp), Arrangement.spacedBy(8.dp), content = content)
    }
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
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Un resultado: nombre, número, de dónde sale, qué significa y su fuente. */
@Composable
fun ResultPanel(title: String, value: String, origin: Origin, explanation: String, vararg sources: Source) {
    Panel {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text(value, style = MaterialTheme.typography.displaySmall)
        OriginTag(origin)
        Body(explanation)
        sources.forEach { Note(stringResource(R.string.source, it.citation)) }
    }
}

@Composable
fun OriginTag(origin: Origin) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            stringResource(origin.label()),
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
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
fun ChoiceRow(text: String, detail: String? = null, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = null, Modifier.padding(horizontal = 12.dp))
        Column {
            Body(text)
            if (detail != null) Note(detail)
        }
    }
}

@Composable
fun CheckRow(text: String, detail: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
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
            Body(text)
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
