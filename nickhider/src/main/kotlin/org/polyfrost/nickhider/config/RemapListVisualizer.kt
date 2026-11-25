@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package org.polyfrost.nickhider.config

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.annotations.Option
import java.util.function.Predicate

private const val ENTRY_SEPARATOR = '\u001F'

private val remapFieldBackground = Color(0xFF111B2B)
private val remapFieldBorder = Color(0xFF39475B)
private val remapText = Color(0xFFF4F6FA)
private val remapMutedText = Color(0xFF9AA8BA)
private val remapAccent = Color(0xFFFFBFC2)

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

/**
 * Draws every mapping as one horizontal row. This deliberately uses the Compose foundation
 * widgets already provided by Nick Hider's OneConfig 1.6.0 dependency, avoiding newer OneConfig
 * component APIs that are not present in that runtime.
 */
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
        var entries by remember(typed) {
            mutableStateOf(typed.get()?.clone() ?: emptyArray())
        }

        // Keep the displayed rows in sync with config loads or external property updates.
        DisposableEffect(typed) {
            val callback = Predicate<Array<String>> { next ->
                entries = next?.clone() ?: emptyArray()
                false
            }
            typed.addCallback(callback)
            onDispose { typed.removeCallback(callback) }
        }

        fun commit(next: Array<String>) {
            entries = next
            typed.set(next)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    "REAL IGN",
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = remapMutedText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                )
                BasicText(
                    "REPLACEMENT",
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = remapMutedText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                )
                BasicText(
                    "ADD ENTRY",
                    modifier = Modifier
                        .background(remapAccent, RoundedCornerShape(6.dp))
                        .clickable { commit(entries + encodeEntry("", "")) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    style = TextStyle(color = Color(0xFF182131), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                )
            }

            entries.forEachIndexed { index, encoded ->
                val (realIgn, replacement) = decodeEntry(encoded)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RemapTextInput(
                        value = realIgn,
                        placeholder = "Real IGN",
                        modifier = Modifier.weight(1f),
                        onValueChange = { next ->
                            val updated = entries.copyOf()
                            updated[index] = encodeEntry(next, replacement)
                            commit(updated)
                        },
                    )
                    RemapTextInput(
                        value = replacement,
                        placeholder = "Replacement",
                        modifier = Modifier.weight(1f),
                        onValueChange = { next ->
                            val updated = entries.copyOf()
                            updated[index] = encodeEntry(realIgn, next)
                            commit(updated)
                        },
                    )
                    BasicText(
                        "×",
                        modifier = Modifier
                            .size(30.dp)
                            .clickable {
                                commit(entries.filterIndexed { row, _ -> row != index }.toTypedArray())
                            }
                            .padding(top = 2.dp),
                        style = TextStyle(
                            color = remapMutedText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                }
            }
        }
    }

    @Composable
    private fun RemapTextInput(
        value: String,
        placeholder: String,
        modifier: Modifier,
        onValueChange: (String) -> Unit,
    ) {
        val shape = RoundedCornerShape(6.dp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .height(34.dp)
                .background(remapFieldBackground, shape)
                .border(1.dp, remapFieldBorder, shape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            singleLine = true,
            textStyle = TextStyle(color = remapText, fontSize = 12.sp),
            cursorBrush = SolidColor(remapAccent),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        BasicText(
                            placeholder,
                            style = TextStyle(color = remapMutedText, fontSize = 12.sp),
                        )
                    }
                    innerTextField()
                }
            },
        )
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
