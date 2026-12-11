
package com.lookupai

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ------------------------------------------------------------
// FENN APPEARANCE SETTINGS
// ------------------------------------------------------------

data class FennAppearance(
    val theme: String = "Dark",
    val accent: Long = 0xFFFF8A4C,
    val bubbleStyle: String = "Rounded",
    val background: String = "Gradient",
    val font: String = "Default",
    val fontSize: Float = 16f,
    val messageSpacing: Float = 16f,
    val showTimestamps: Boolean = false,
    val enterToSend: Boolean = true
) {
    val accentColor: Color
        get() = Color(accent)

    val isDark: Boolean
        get() = theme == "Dark"
}

// ------------------------------------------------------------
// SAVE AND LOAD SETTINGS
// ------------------------------------------------------------

object FennAppearanceStore {

    private const val PREFS = "fenn_appearance"

    fun load(context: Context): FennAppearance {
        val prefs = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val storedAccent = prefs.getLong("accent", 0xFFFF8A4C)
        val allowedAccents = setOf(
            0xFFFF8A4C,
            0xFFFFA45C,
            0xFFE9652A,
            0xFFFFC078,
            0xFFE5E5E5
        )
        val safeAccent = if (storedAccent in allowedAccents) storedAccent else 0xFFFF8A4C

        return FennAppearance(
            theme = prefs.getString("theme", "Dark") ?: "Dark",
            accent = safeAccent,
            bubbleStyle = prefs.getString(
                "bubble",
                "Rounded"
            ) ?: "Rounded",
            background = prefs.getString(
                "background",
                "Gradient"
            ) ?: "Gradient",
            font = prefs.getString(
                "font",
                "Default"
            ) ?: "Default",
            fontSize = prefs.getFloat("font_size", 16f),
            messageSpacing = prefs.getFloat(
                "message_spacing",
                16f
            ),
            showTimestamps = prefs.getBoolean(
                "timestamps",
                false
            ),
            enterToSend = prefs.getBoolean(
                "enter_to_send",
                true
            )
        )
    }

    fun save(
        context: Context,
        settings: FennAppearance
    ) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString("theme", settings.theme)
            .putLong("accent", settings.accent)
            .putString("bubble", settings.bubbleStyle)
            .putString("background", settings.background)
            .putString("font", settings.font)
            .putFloat("font_size", settings.fontSize)
            .putFloat("message_spacing", settings.messageSpacing)
            .putBoolean("timestamps", settings.showTimestamps)
            .putBoolean("enter_to_send", settings.enterToSend)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit().clear().apply()
    }
}

// ------------------------------------------------------------
// APPEARANCE SETTINGS SCREEN
// ------------------------------------------------------------

@Composable
fun FennAppearanceSettingsScreen(
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    var settings by remember {
        mutableStateOf(FennAppearanceStore.load(context))
    }

    fun update(newSettings: FennAppearance) {
        settings = newSettings
        FennAppearanceStore.save(context, newSettings)
    }

    val accentOptions = listOf(
        0xFFFF8A4C,
        0xFFFFA45C,
        0xFFE9652A,
        0xFFFFC078,
        0xFFE5E5E5
    )

    val pageBackground = when (settings.theme) {
        "Light" -> FennLightPalette.background
        else -> FennDarkPalette.background
    }

    val cardBackground = when (settings.theme) {
        "Light" -> FennLightPalette.surface
        else -> FennDarkPalette.surface
    }

    val mainText = when (settings.theme) {
        "Light" -> FennLightPalette.ink
        else -> FennDarkPalette.ink
    }

    val secondaryText = when (settings.theme) {
        "Light" -> FennLightPalette.muted
        else -> FennDarkPalette.muted
    }

    CompositionLocalProvider(
        LocalContentColor provides mainText
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBackground)
        ) {

            // HEADER

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        "Back",
                        color = settings.accentColor
                    )
                }

                Spacer(Modifier.width(12.dp))

                Text(
                    "Appearance",
                    style = FennType.TitleLarge,
                    color = mainText
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // THEME

                item {
                    AppearanceCard(
                        title = "App theme",
                        description = "Choose how Fenn looks."
                    ) {
                        ChoiceRow(
                            options = listOf(
                                "Dark",
                                "Light",
                                "System"
                            ),
                            selected = settings.theme,
                            accent = settings.accentColor
                        ) {
                            update(settings.copy(theme = it))
                        }
                    }
                }

                // ACCENT COLOUR

                item {
                    AppearanceCard(
                        title = "Accent colour",
                        description = "Choose your Fenn identity."
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            accentOptions.forEach { colorValue ->
                                val selected =
                                    settings.accent == colorValue

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            Color(colorValue),
                                            CircleShape
                                        )
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    3.dp,
                                                    mainText,
                                                    CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            update(
                                                settings.copy(
                                                    accent = colorValue
                                                )
                                            )
                                        }
                                )
                            }
                        }
                    }
                }

                // CHAT BUBBLES

                item {
                    AppearanceCard(
                        title = "Message style",
                        description = "Customize user message bubbles."
                    ) {
                        ChoiceRow(
                            options = listOf(
                                "Rounded",
                                "Square",
                                "Minimal"
                            ),
                            selected = settings.bubbleStyle,
                            accent = settings.accentColor
                        ) {
                            update(settings.copy(bubbleStyle = it))
                        }

                        Spacer(Modifier.height(12.dp))

                        // PREVIEW

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    pageBackground,
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        settings.accentColor,
                                        when (settings.bubbleStyle) {
                                            "Square" -> RoundedCornerShape(5.dp)
                                            "Minimal" -> RoundedCornerShape(8.dp)
                                            else -> RoundedCornerShape(20.dp)
                                        }
                                    )
                                    .padding(
                                        horizontal = 15.dp,
                                        vertical = 11.dp
                                    )
                            ) {
                                Text(
                                    "Your message",
                                    color = Color.White
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    "Fenn AI",
                                    color = settings.accentColor,
                                    fontSize = 13.sp
                                )

                                Text(
                                    "This is an AI response without a chat bubble.",
                                    color = mainText,
                                    fontSize = settings.fontSize.sp
                                )
                            }
                        }
                    }
                }

                // BACKGROUND

                item {
                    AppearanceCard(
                        title = "Chat background",
                        description = "Choose your conversation background."
                    ) {
                        ChoiceRow(
                            options = listOf(
                                "Gradient",
                                "Solid",
                                "Dots"
                            ),
                            selected = settings.background,
                            accent = settings.accentColor
                        ) {
                            update(settings.copy(background = it))
                        }
                    }
                }

                // FONT

                item {
                    AppearanceCard(
                        title = "Font style",
                        description = "Change the chat typography."
                    ) {
                        ChoiceRow(
                            options = listOf(
                                "Default",
                                "Modern",
                                "Mono"
                            ),
                            selected = settings.font,
                            accent = settings.accentColor
                        ) {
                            update(settings.copy(font = it))
                        }
                    }
                }

                // FONT SIZE

                item {
                    AppearanceCard(
                        title = "Text size",
                        description = "${settings.fontSize.toInt()} sp"
                    ) {
                        Slider(
                            value = settings.fontSize,
                            onValueChange = {
                                update(settings.copy(fontSize = it))
                            },
                            valueRange = 13f..23f,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = settings.accentColor,
                                activeTrackColor = settings.accentColor
                            )
                        )
                    }
                }

                // MESSAGE SPACING

                item {
                    AppearanceCard(
                        title = "Message spacing",
                        description = "${settings.messageSpacing.toInt()} dp"
                    ) {
                        Slider(
                            value = settings.messageSpacing,
                            onValueChange = {
                                update(
                                    settings.copy(messageSpacing = it)
                                )
                            },
                            valueRange = 8f..32f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = settings.accentColor,
                                activeTrackColor = settings.accentColor
                            )
                        )
                    }
                }

                // EXTRA OPTIONS

                item {
                    AppearanceCard(
                        title = "Chat preferences",
                        description = "Control how conversations work."
                    ) {
                        SettingSwitch(
                            title = "Show timestamps",
                            description = "Display message times.",
                            checked = settings.showTimestamps,
                            accent = settings.accentColor
                        ) {
                            update(
                                settings.copy(showTimestamps = it)
                            )
                        }

                        HorizontalDivider(
                            color = secondaryText.copy(alpha = 0.2f)
                        )

                        SettingSwitch(
                            title = "Enter to send",
                            description = "Send messages with the Enter key.",
                            checked = settings.enterToSend,
                            accent = settings.accentColor
                        ) {
                            update(
                                settings.copy(enterToSend = it)
                            )
                        }
                    }
                }

                // RESET

                item {
                    OutlinedButton(
                        onClick = {
                            FennAppearanceStore.reset(context)
                            settings = FennAppearance()
                            FennAppearanceStore.save(context, settings)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset all appearance settings")
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------
// REUSABLE COMPONENTS
// ------------------------------------------------------------

@Composable
private fun AppearanceCard(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val settings = remember {
        mutableStateOf(FennAppearance())
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    val current = remember {
        mutableStateOf(FennAppearanceStore.load(context))
    }

    val background = if (current.value.theme == "Light") {
        Color.White
    } else {
        Color(0xFF1B1D26)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                background,
                RoundedCornerShape(18.dp)
            )
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            title,
            style = FennType.BodyStrong
        )

        Text(
            description,
            style = FennType.Caption,
            color = Color.Gray
        )

        content()
    }
}

@Composable
private fun ChoiceRow(
    options: List<String>,
    selected: String,
    accent: Color,
    onSelect: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.chunked(3).forEach { group ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                group.forEach { option ->
                    val isSelected = selected == option

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (isSelected) accent.copy(alpha = 0.2f)
                                else Color.Gray.copy(alpha = 0.10f),
                                RoundedCornerShape(10.dp)
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        1.dp,
                                        accent,
                                        RoundedCornerShape(10.dp)
                                    )
                                } else Modifier
                            )
                            .clickable { onSelect(option) }
                            .padding(
                                horizontal = 5.dp,
                                vertical = 12.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option,
                            fontSize = 12.sp,
                            color = if (isSelected) accent else Color.Gray
                        )
                    }
                }

                repeat(3 - group.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(title, fontSize = 14.sp)

            Text(
                description,
                fontSize = 11.sp,
                color = Color.Gray
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}
