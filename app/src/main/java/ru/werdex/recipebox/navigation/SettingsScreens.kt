package ru.werdex.recipebox.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.ThemeMode
import kotlinx.coroutines.launch
import java.io.IOException
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.browseRim
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun SettingsMenu(
    themeMode: ThemeMode,
    onThemeChange: suspend (ThemeMode) -> Unit,
    onAllergens: () -> Unit,
    onAbout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
    ) {
        Text(stringResource(R.string.section_settings), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.settings_theme),
            Modifier.padding(top = Spacing.large),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        BrowsePanel(Modifier.fillMaxWidth()) {
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    val label = when (mode) {
                        ThemeMode.SYSTEM -> R.string.theme_system
                        ThemeMode.LIGHT -> R.string.theme_light
                        ThemeMode.DARK -> R.string.theme_dark
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = mode == themeMode,
                            enabled = !saving,
                            role = Role.RadioButton,
                            onClick = {
                                if (!saving && mode != themeMode) {
                                    saving = true
                                    saveFailed = false
                                    scope.launch {
                                        try {
                                            onThemeChange(mode)
                                        } catch (_: IOException) {
                                            saveFailed = true
                                        } finally {
                                            saving = false
                                        }
                                    }
                                }
                            }
                        ).padding(horizontal = Spacing.large, vertical = Spacing.small),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(label))
                        RadioButton(selected = mode == themeMode, onClick = null, enabled = !saving)
                    }
                }
            }
        }
        if (saveFailed) {
            Text(stringResource(R.string.theme_save_error), color = MaterialTheme.colorScheme.error)
        }
        Text(
            stringResource(R.string.settings_search_section),
            Modifier.padding(top = Spacing.large),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        SettingsRow(R.string.settings_allergens, R.string.settings_allergens_summary, onAllergens)
        Text(
            stringResource(R.string.settings_information_section),
            Modifier.padding(top = Spacing.large),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        SettingsRow(R.string.section_about, onClick = onAbout)
    }
}

@Composable
private fun SettingsRow(title: Int, summary: Int? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, browseRim())
    ) {
        ListItem(
            headlineContent = { Text(stringResource(title), fontWeight = FontWeight.Bold) },
            supportingContent = summary?.let { { Text(stringResource(it)) } },
            trailingContent = { Icon(painterResource(R.drawable.ic_forward), contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
internal fun AboutScreen() {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.about_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.about_sources),
            Modifier.padding(top = Spacing.large),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        BrowsePanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.extraLarge), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(stringResource(R.string.about_dataset_label), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.about_dataset), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.about_dataset_author))
                HorizontalDivider(Modifier.padding(vertical = Spacing.small))
                Text(stringResource(R.string.about_license_label), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.about_license), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.about_origin), Modifier.padding(top = Spacing.medium))
            }
        }
        Text(stringResource(R.string.about_project), Modifier.padding(top = Spacing.large))
    }
}

@PreviewLightDark
@Composable
private fun SettingsMenuPreview() {
    RecipeBoxTheme { Surface { SettingsMenu(ThemeMode.SYSTEM, {}, onAllergens = {}, onAbout = {}) } }
}

@PreviewLightDark
@Composable
private fun AboutScreenPreview() {
    RecipeBoxTheme { Surface { AboutScreen() } }
}
