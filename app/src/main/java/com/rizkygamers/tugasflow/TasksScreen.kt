package com.rizkygamers.tugasflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    vm: TugasViewModel,
    onOpenWorkflow: (String) -> Unit
) {
    val tasks by vm.tasks.collectAsState()
    val workflows by vm.workflows.collectAsState()
    val filter by vm.filter.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()

    val filtered = remember(tasks, filter, searchQuery) { vm.filteredTasks() }
    val activeTasks = remember(filtered, filter) {
        if (filter == TaskFilter.SELESAI) emptyList() else filtered.filter { !it.isDone }
    }
    val doneTasks = remember(filtered, filter) {
        if (filter == TaskFilter.SELESAI) filtered else filtered.filter { it.isDone }
    }

    var showCompleted by remember { mutableStateOf(true) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Tugas",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { vm.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari tugas...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { vm.setSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { vm.setFilter(item) },
                            label = { Text(item.label) },
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Tugas")
            }
        }
    ) { innerPadding ->
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Belum ada tugas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Ketuk + untuk menambah tugas baru",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(activeTasks, key = { it.id }) { task ->
                    TaskCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            fadeOutSpec = tween(180),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                        task = task,
                        workflowName = workflows.find { it.id == task.linkedWorkflowId }?.name,
                        onToggleDone = { vm.toggleTaskDone(task.id) },
                        onToggleImportant = { vm.toggleTaskImportant(task.id) },
                        onClick = { editingTask = task },
                        onOpenWorkflow = { task.linkedWorkflowId?.let(onOpenWorkflow) }
                    )
                }

                if (doneTasks.isNotEmpty()) {
                    item(key = "done-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCompleted = !showCompleted }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (showCompleted) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Selesai (${doneTasks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (showCompleted) {
                        items(doneTasks, key = { it.id }) { task ->
                            TaskCard(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    fadeOutSpec = tween(180),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                task = task,
                                workflowName = workflows.find { it.id == task.linkedWorkflowId }?.name,
                                onToggleDone = { vm.toggleTaskDone(task.id) },
                                onToggleImportant = { vm.toggleTaskImportant(task.id) },
                                onClick = { editingTask = task },
                                onOpenWorkflow = { task.linkedWorkflowId?.let(onOpenWorkflow) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        TaskEditorSheet(
            initialTask = null,
            workflows = workflows,
            onDismiss = { showAddSheet = false },
            onSave = { title, notes, important, due, subs, wfId ->
                vm.addTask(title, notes, important, due, subs, wfId)
                showAddSheet = false
            }
        )
    }

    editingTask?.let { target ->
        val latest = tasks.find { it.id == target.id } ?: target
        TaskEditorSheet(
            initialTask = latest,
            workflows = workflows,
            onDismiss = { editingTask = null },
            onSave = { title, notes, important, due, _, wfId ->
                vm.updateTask(
                    latest.copy(
                        title = title.trim(),
                        notes = notes.trim(),
                        isImportant = important,
                        dueDateMillis = due,
                        linkedWorkflowId = wfId
                    )
                )
                editingTask = null
            },
            onToggleSubTask = { subId -> vm.toggleSubTask(latest.id, subId) },
            onAddSubTask = { subTitle ->
                if (subTitle.isNotBlank()) {
                    vm.updateTask(latest.copy(subTasks = latest.subTasks + SubTask(title = subTitle.trim())))
                }
            },
            onDelete = {
                vm.deleteTask(latest.id)
                editingTask = null
            }
        )
    }
}

@Composable
private fun TaskCard(
    modifier: Modifier = Modifier,
    task: TaskItem,
    workflowName: String?,
    onToggleDone: () -> Unit,
    onToggleImportant: () -> Unit,
    onClick: () -> Unit,
    onOpenWorkflow: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (task.isDone) MaterialTheme.colorScheme.surfaceContainerLow
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(260),
        label = "taskBg"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (task.isDone) 0.65f else 1f,
        animationSpec = tween(260),
        label = "taskAlpha"
    )
    val checkBg by animateColorAsState(
        targetValue = if (task.isDone) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "checkBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (task.isDone) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "checkBorder"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.isDone) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(contentAlpha)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Circular MIUI-style checkbox with bouncy animation
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(24.dp)
                    .scale(checkScale)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(width = 2.dp, color = checkBorder, shape = CircleShape)
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = task.isDone,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(tween(150)),
                    exit = scaleOut(tween(120)) + fadeOut(tween(120))
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selesai",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.notes.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (task.dueDateMillis != null || task.subTasks.isNotEmpty() || workflowName != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        task.dueDateMillis?.let { due ->
                            val isOverdue = !task.isDone && due < System.currentTimeMillis()
                            Surface(
                                color = if (isOverdue) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = formatDueShort(due),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        if (task.subTasks.isNotEmpty()) {
                            val doneCount = task.subTasks.count { it.isDone }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "$doneCount/${task.subTasks.size} sub",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (workflowName != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenWorkflow)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountTree,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = workflowName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleImportant,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (task.isImportant) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Penting",
                    tint = if (task.isImportant) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    initialTask: TaskItem?,
    workflows: List<WorkflowItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, Long?, List<String>, String?) -> Unit,
    onToggleSubTask: ((String) -> Unit)? = null,
    onAddSubTask: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var isImportant by remember { mutableStateOf(initialTask?.isImportant ?: false) }
    var dueMillis by remember { mutableStateOf(initialTask?.dueDateMillis) }
    var linkedWfId by remember { mutableStateOf(initialTask?.linkedWorkflowId) }
    var newSubText by remember { mutableStateOf("") }
    val draftSubs = remember { mutableStateListOf<String>() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialTask == null) "Tugas Baru" else "Detail Tugas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Apa yang perlu dikerjakan?") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan singkat (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp)
            )

            // Quick toggles: Important & Due date presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = isImportant,
                    onClick = { isImportant = !isImportant },
                    label = { Text("Penting") },
                    leadingIcon = {
                        Icon(
                            if (isImportant) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                FilterChip(
                    selected = dueMillis != null,
                    onClick = {
                        dueMillis = if (dueMillis == null) System.currentTimeMillis() + 3_600_000L * 4 else null
                    },
                    label = { Text(dueMillis?.let { formatDueShort(it) } ?: "Hari Ini") },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = { dueMillis = System.currentTimeMillis() + 86_400_000L },
                    label = { Text("Besok") }
                )
            }

            // Subtasks
            Text("Sub-tugas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (initialTask != null) {
                initialTask.subTasks.forEach { sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleSubTask?.invoke(sub.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = sub.isDone, onCheckedChange = { onToggleSubTask?.invoke(sub.id) })
                        Text(
                            sub.title,
                            textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            } else {
                draftSubs.forEachIndexed { idx, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SubdirectoryArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s, modifier = Modifier.weight(1f))
                        IconButton(onClick = { draftSubs.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newSubText,
                    onValueChange = { newSubText = it },
                    placeholder = { Text("Tambah langkah...") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                FilledTonalIconButton(
                    onClick = {
                        if (newSubText.isNotBlank()) {
                            if (initialTask != null) onAddSubTask?.invoke(newSubText)
                            else draftSubs.add(newSubText.trim())
                            newSubText = ""
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah langkah")
                }
            }

            // Link Workflow
            if (workflows.isNotEmpty()) {
                Text("Tautkan Alur (Workflow)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = linkedWfId == null,
                        onClick = { linkedWfId = null },
                        label = { Text("Tanpa Alur") }
                    )
                    workflows.forEach { wf ->
                        FilterChip(
                            selected = linkedWfId == wf.id,
                            onClick = { linkedWfId = wf.id },
                            label = { Text(wf.name) },
                            leadingIcon = { Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, notes, isImportant, dueMillis, draftSubs.toList(), linkedWfId)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                enabled = title.isNotBlank()
            ) {
                Text(if (initialTask == null) "Simpan Tugas" else "Perbarui")
            }
        }
    }
}

private fun formatDueShort(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    return if (cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    ) {
        "Hari ini, " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    } else {
        SimpleDateFormat("d MMM", Locale("id", "ID")).format(Date(millis))
    }
}
