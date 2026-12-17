package com.example.ui.tile

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLauncherComplicationConfig
import com.example.model.AppLauncherShortcut
import com.example.system.ComplicationDataHub
import com.example.system.ComplicationSnapshot
import com.example.ui.theme.ExpressiveTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CardTopShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val CardMidShape = RoundedCornerShape(4.dp)
private val CardBottomShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val CardSingleShape = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(percent = 50)

// =============================================================================
// 1. Notes Micro-Window Editor
// =============================================================================

@Composable
fun NotesMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit
) {
    val config = snapshot.notesFor(instanceId)
    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var bodyText by remember(instanceId) { mutableStateOf(config.body) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_title_input")
                )
                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { bodyText = it },
                    label = { Text("Note Content") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_body_input")
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        bodyText = ""
                        ComplicationDataHub.updateNote(instanceId, titleText, "")
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.nestedElementSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("notes_clear_btn")
                ) {
                    Text("Clear", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        ComplicationDataHub.updateNote(instanceId, titleText, bodyText)
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("notes_save_btn")
                ) {
                    Text("Save Note", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =============================================================================
// 2. Checklist / Daily Tasks Micro-Window Editor
// =============================================================================

@Composable
fun ChecklistMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit
) {
    val config = snapshot.checklistFor(instanceId)
    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var newTaskText by remember(instanceId) { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = {
                            titleText = it
                            ComplicationDataHub.updateChecklistTitle(instanceId, it)
                        },
                        label = { Text("List Title") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_title_input")
                    )
                    Surface(
                        shape = PillShape,
                        color = ExpressiveTheme.colors.nestedElementSurface
                    ) {
                        Text(
                            text = config.compactSubline,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = ExpressiveTheme.colors.buttonPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { config.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(PillShape),
                    color = ExpressiveTheme.colors.buttonPrimary,
                    trackColor = ExpressiveTheme.colors.nestedElementSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskText,
                        onValueChange = { newTaskText = it },
                        label = { Text("Add a task") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_new_task_input")
                    )
                    Button(
                        onClick = {
                            if (newTaskText.isNotBlank()) {
                                ComplicationDataHub.addChecklistItem(instanceId, newTaskText)
                                newTaskText = ""
                            }
                        },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("checklist_add_task_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add task",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (config.items.isEmpty()) {
                    Text(
                        text = "No tasks yet. Add your first daily task above.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                } else {
                    config.items.forEach { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { ComplicationDataHub.toggleChecklistItem(instanceId, item.id) }
                                .testTag("checklist_row_${item.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = ExpressiveTheme.colors.nestedElementSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (item.isChecked) ExpressiveTheme.colors.buttonPrimary
                                            else ExpressiveTheme.colors.cardSurface
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Completed",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.text,
                                    fontSize = 13.5.sp,
                                    color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { ComplicationDataHub.removeChecklistItem(instanceId, item.id) },
                                    modifier = Modifier.testTag("checklist_delete_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete task",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (config.completedCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { ComplicationDataHub.clearCompletedChecklistItems(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("checklist_clear_done_btn")
                    ) {
                        Text("Clear Completed (${config.completedCount})", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// =============================================================================
// 3. App Launcher Micro-Window Configurator
// =============================================================================

@Composable
fun AppLauncherMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val config = snapshot.appLauncherFor(instanceId)
    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<AppLauncherShortcut>>(emptyList()) }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            runCatching {
                val pm = context.packageManager
                val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                pm.queryIntentActivities(mainIntent, 0)
                    .mapNotNull { ri ->
                        val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                        val cls = ri.activityInfo?.name
                        val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                        AppLauncherShortcut(
                            packageName = pkg,
                            label = label,
                            activityClassName = cls
                        )
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
        }
    }

    val selectedPackages = remember(config.normalizedApps) {
        config.normalizedApps.map { it.packageName }.toSet()
    }
    val filteredApps = remember(installedApps, searchQuery, selectedPackages) {
        val q = searchQuery.trim().lowercase()
        installedApps.filter { app ->
            app.packageName !in selectedPackages &&
                (q.isEmpty() || app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }.take(24)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = {
                        titleText = it
                        ComplicationDataHub.updateAppLauncherTitle(instanceId, it)
                    },
                    label = { Text("Launcher Group Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_launcher_title_input")
                )

                Text(
                    text = "Grid Style",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val launcherStyles = com.example.model.TileGridComplicationStyle.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    launcherStyles.forEachIndexed { idx, styleOption ->
                        val isSelected = config.style == styleOption
                        val segShape = if (isSelected) {
                            RoundedCornerShape(percent = 50)
                        } else if (idx == 0) {
                            RoundedCornerShape(
                                topStart = androidx.compose.foundation.shape.CornerSize(50),
                                bottomStart = androidx.compose.foundation.shape.CornerSize(50),
                                topEnd = androidx.compose.foundation.shape.CornerSize(4.dp),
                                bottomEnd = androidx.compose.foundation.shape.CornerSize(4.dp)
                            )
                        } else {
                            RoundedCornerShape(
                                topStart = androidx.compose.foundation.shape.CornerSize(4.dp),
                                bottomStart = androidx.compose.foundation.shape.CornerSize(4.dp),
                                topEnd = androidx.compose.foundation.shape.CornerSize(50),
                                bottomEnd = androidx.compose.foundation.shape.CornerSize(50)
                            )
                        }
                        Surface(
                            onClick = {
                                ComplicationDataHub.setAppLauncherStyle(instanceId, styleOption)
                            },
                            shape = segShape,
                            color = if (isSelected) {
                                ExpressiveTheme.colors.selectorSelected
                            } else {
                                ExpressiveTheme.colors.nestedElementSurface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("app_launcher_style_${styleOption.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = styleOption.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Assigned Shortcuts (${config.normalizedApps.size}/${AppLauncherComplicationConfig.MAX_APPS})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (config.normalizedApps.isEmpty()) {
                    Text(
                        text = "Pick up to ${AppLauncherComplicationConfig.MAX_APPS} apps below for one-tap launching.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        config.normalizedApps.forEach { shortcut ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ExpressiveTheme.colors.nestedElementSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                ComplicationDataHub.launchAppShortcut(context, shortcut)
                                                onDismiss()
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Apps,
                                            contentDescription = null,
                                            tint = ExpressiveTheme.colors.buttonPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = shortcut.label,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            ComplicationDataHub.removeAppLauncherShortcut(instanceId, shortcut.packageName)
                                        },
                                        modifier = Modifier.testTag("app_launcher_remove_${shortcut.packageName}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove ${shortcut.label}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search installed apps") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_launcher_search_input")
                )

                val canAddMore = config.normalizedApps.size < AppLauncherComplicationConfig.MAX_APPS
                if (!canAddMore) {
                    Text(
                        text = "Maximum of ${AppLauncherComplicationConfig.MAX_APPS} apps reached. Remove one above to swap.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (filteredApps.isEmpty()) {
                    Text(
                        text = "No matching launchable apps found.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredApps.forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ExpressiveTheme.colors.nestedElementSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        ComplicationDataHub.addAppLauncherShortcut(instanceId, app)
                                    }
                                    .testTag("app_launcher_pick_${app.packageName}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add ${app.label}",
                                        tint = ExpressiveTheme.colors.buttonPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 4. Repetition Counter / Habit Tracker Micro-Window Editor
// =============================================================================

@Composable
fun HabitCounterMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit
) {
    val config = snapshot.habitCounterFor(instanceId)
    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var stepText by remember(instanceId) { mutableStateOf(config.safeStep.toString()) }
    var unitText by remember(instanceId) { mutableStateOf(config.unit) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = config.formattedValue,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ExpressiveTheme.colors.buttonPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { ComplicationDataHub.decrementHabitCounter(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.nestedElementSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("habit_micro_dec_btn")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrement", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = { ComplicationDataHub.incrementHabitCounter(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .testTag("habit_micro_inc_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+${config.safeStep}", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { ComplicationDataHub.resetHabitCounter(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("habit_micro_reset_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset counter", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_title_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { stepText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Step") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_step_input")
                    )
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("Unit (e.g. reps)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("habit_unit_input")
                    )
                }
                Button(
                    onClick = {
                        val parsedStep = stepText.toIntOrNull()?.coerceIn(1, 1000) ?: 1
                        ComplicationDataHub.updateHabitCounterConfig(
                            instanceId = instanceId,
                            title = titleText,
                            step = parsedStep,
                            unit = unitText
                        )
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("habit_save_btn")
                ) {
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =============================================================================
// 5. Progress Bar / Goal Micro-Window Editor
// =============================================================================

@Composable
fun GoalProgressMicroContent(
    instanceId: String,
    snapshot: ComplicationSnapshot,
    onDismiss: () -> Unit
) {
    val config = snapshot.goalProgressFor(instanceId)
    var titleText by remember(instanceId) { mutableStateOf(config.title) }
    var targetText by remember(instanceId) { mutableStateOf(config.safeTarget.toString()) }
    var stepText by remember(instanceId) { mutableStateOf(config.safeStep.toString()) }
    var unitText by remember(instanceId) { mutableStateOf(config.unit) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardTopShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = config.formattedRatio,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ExpressiveTheme.colors.buttonPrimary
                )
                Text(
                    text = "${config.percent}% complete",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { config.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(PillShape),
                    color = ExpressiveTheme.colors.buttonPrimary,
                    trackColor = ExpressiveTheme.colors.nestedElementSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { ComplicationDataHub.decrementGoalProgress(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.nestedElementSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("goal_micro_dec_btn")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease progress", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("-${config.safeStep}", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { ComplicationDataHub.incrementGoalProgress(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("goal_micro_inc_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase progress", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+${config.safeStep}", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { ComplicationDataHub.resetGoalProgress(instanceId) },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpressiveTheme.colors.buttonTertiarySubtle,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("goal_micro_reset_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset goal", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardBottomShape,
            color = ExpressiveTheme.colors.cardSurface
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_target_input")
                    )
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { stepText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Step") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_step_input")
                    )
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_unit_input")
                    )
                }
                Button(
                    onClick = {
                        val parsedTarget = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                        val parsedStep = stepText.toIntOrNull()?.coerceIn(1, 10000) ?: 1
                        ComplicationDataHub.updateGoalProgressConfig(
                            instanceId = instanceId,
                            title = titleText,
                            target = parsedTarget,
                            step = parsedStep,
                            unit = unitText
                        )
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpressiveTheme.colors.buttonPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("goal_save_btn")
                ) {
                    Text("Save Goal", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
