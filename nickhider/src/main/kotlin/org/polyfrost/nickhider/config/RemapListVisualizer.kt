@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package org.polyfrost.nickhider.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.annotations.Option
import org.polyfrost.oneconfig.api.ui.v1.components.ControlSize
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.IconButton
import org.polyfrost.oneconfig.api.ui.v1.components.IconButtonStyle
import org.polyfrost.oneconfig.api.ui.v1.components.Text
import org.polyfrost.oneconfig.api.ui.v1.components.TextButton
import org.polyfrost.oneconfig.api.ui.v1.components.TextField
import org.polyfrost.oneconfig.api.ui.v1.config.collectAsState
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme

private const val ENTRY_SEPARATOR = '\u001F'

/** OneConfig metadata for a list of paired Real IGN / Replacement text fields. */
@Option(display = RemapListVisualizer::class)
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class RemapEntriesOption(
    val title: String,
    val description: String = "",
    val category: String = "General",
    val subcategory: String = "General",
)

/** Draws each mapping as one horizontal row with two editable fields. */
object RemapListVisualizer : Visualizer {
    init {
        Visualizer.register(RemapListVisualizer::class.java, this)
    }

    /** Forces object initialization and registration before OneConfig collects config options. */
    @JvmStatic
    fun ensureRegistered() = Unit

    @Composable
    override fun visualize(prop: Property<*>) {
        @Suppress("UNCHECKED_CAST")
        val typed = prop as Property<Array<String>>
        val currentEntries by typed.collectAsState()
        val entries = currentEntries ?: emptyArray()
        val theme = OneConfigTheme.current

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "REAL IGN",
                    modifier = Modifier.weight(1f),
                    color = theme.textColorSecondary,
                    style = theme.typography.label,
                )
                Text(
                    "REPLACEMENT",
                    modifier = Modifier.weight(1f),
                    color = theme.textColorSecondary,
                    style = theme.typography.label,
                )
                TextButton(
                    text = "ADD ENTRY",
                    onClick = { typed.set(entries + encodeEntry("", "")) },
                    size = ControlSize.Compact,
                    style = ControlStyle.Secondary,
                )
            }

            entries.forEachIndexed { index, encoded ->
                val (realIgn, replacement) = decodeEntry(encoded)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = realIgn,
                        onValueChange = { next -> updateEntry(typed, entries, index, next, null) },
                        modifier = Modifier.weight(1f),
                        placeholder = "Real IGN",
                        maxLength = 16,
                    )
                    TextField(
                        value = replacement,
                        onValueChange = { next -> updateEntry(typed, entries, index, null, next) },
                        modifier = Modifier.weight(1f),
                        placeholder = "Replacement",
                        maxLength = 16,
                    )
                    IconButton(
                        icon = "x",
                        contentDescription = "Remove remap entry",
                        onClick = {
                            typed.set(entries.filterIndexed { row, _ -> row != index }.toTypedArray())
                        },
                        modifier = Modifier.size(28.dp),
                        size = ControlSize.Compact,
                        style = IconButtonStyle.Ghost,
                        tooltip = "Remove entry",
                    )
                }
            }
        }
    }

    private fun updateEntry(
        property: Property<Array<String>>,
        entries: Array<String>,
        index: Int,
        realIgn: String?,
        replacement: String?,
    ) {
        if (index !in entries.indices) return
        val (oldReal, oldReplacement) = decodeEntry(entries[index])
        val updated = entries.copyOf()
        updated[index] = encodeEntry(realIgn ?: oldReal, replacement ?: oldReplacement)
        property.set(updated)
    }

    private fun decodeEntry(entry: String?): Pair<String, String> {
        if (entry == null) return "" to ""
        val split = entry.indexOf(ENTRY_SEPARATOR)
        if (split < 0) return entry to ""
        return entry.substring(0, split) to entry.substring(split + 1)
    }

    private fun encodeEntry(realIgn: String, replacement: String): String =
        realIgn + ENTRY_SEPARATOR + replacement
}
