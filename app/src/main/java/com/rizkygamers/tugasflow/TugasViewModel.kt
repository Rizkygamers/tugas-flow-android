package com.rizkygamers.tugasflow

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

class TugasViewModel(application: Application) : AndroidViewModel(application) {
    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _workflows = MutableStateFlow<List<WorkflowItem>>(emptyList())
    val workflows: StateFlow<List<WorkflowItem>> = _workflows.asStateFlow()

    private val _filter = MutableStateFlow(TaskFilter.SEMUA)
    val filter: StateFlow<TaskFilter> = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _runningNodeId = MutableStateFlow<String?>(null)
    val runningNodeId: StateFlow<String?> = _runningNodeId.asStateFlow()

    private val _runningEdgeId = MutableStateFlow<String?>(null)
    val runningEdgeId: StateFlow<String?> = _runningEdgeId.asStateFlow()

    private val _completedNodeIds = MutableStateFlow<Set<String>>(emptySet())
    val completedNodeIds: StateFlow<Set<String>> = _completedNodeIds.asStateFlow()

    private val _executionLogs = MutableStateFlow<List<String>>(emptyList())
    val executionLogs: StateFlow<List<String>> = _executionLogs.asStateFlow()

    init {
        val data = Storage.load(application)
        _tasks.value = data.tasks
        _workflows.value = data.workflows
        ensureNotificationChannel()
    }

    private fun persist() {
        Storage.save(getApplication(), AppData(_tasks.value, _workflows.value))
    }

    fun setFilter(filter: TaskFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun filteredTasks(): List<TaskItem> {
        val q = _searchQuery.value.trim().lowercase()
        val nowCal = Calendar.getInstance()
        return _tasks.value.filter { task ->
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.notes.lowercase().contains(q)
            val matchesFilter = when (_filter.value) {
                TaskFilter.SEMUA -> true
                TaskFilter.HARI_INI -> task.dueDateMillis?.let { isSameDay(it, nowCal) } == true
                TaskFilter.PENTING -> task.isImportant
                TaskFilter.SELESAI -> task.isDone
            }
            matchesQuery && matchesFilter
        }.sortedWith(compareBy<TaskItem> { it.isDone }.thenByDescending { it.isImportant }.thenByDescending { it.createdAt })
    }

    private fun isSameDay(millis: Long, today: Calendar): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    }

    fun addTask(
        title: String,
        notes: String = "",
        isImportant: Boolean = false,
        dueDateMillis: Long? = null,
        subTasks: List<String> = emptyList(),
        linkedWorkflowId: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val newTask = TaskItem(
            title = cleanTitle,
            notes = notes.trim(),
            isImportant = isImportant,
            dueDateMillis = dueDateMillis,
            subTasks = subTasks.mapNotNull { s -> s.trim().takeIf { it.isNotEmpty() }?.let { SubTask(title = it) } },
            linkedWorkflowId = linkedWorkflowId
        )
        _tasks.value = listOf(newTask) + _tasks.value
        persist()
        triggerMatchingWorkflows(NodeActionType.TRIGGER_TASK_CREATED, newTask)
    }

    fun updateTask(updated: TaskItem) {
        _tasks.value = _tasks.value.map { if (it.id == updated.id) updated else it }
        persist()
    }

    fun toggleTaskDone(taskId: String) {
        var toggledTask: TaskItem? = null
        _tasks.value = _tasks.value.map {
            if (it.id == taskId) {
                val next = it.copy(isDone = !it.isDone)
                toggledTask = next
                next
            } else it
        }
        persist()
        if (toggledTask?.isDone == true) {
            triggerMatchingWorkflows(NodeActionType.TRIGGER_TASK_COMPLETED, toggledTask)
        }
    }

    fun toggleTaskImportant(taskId: String) {
        _tasks.value = _tasks.value.map {
            if (it.id == taskId) it.copy(isImportant = !it.isImportant) else it
        }
        persist()
    }

    fun toggleSubTask(taskId: String, subTaskId: String) {
        _tasks.value = _tasks.value.map { task ->
            if (task.id != taskId) task
            else task.copy(
                subTasks = task.subTasks.map { sub ->
                    if (sub.id == subTaskId) sub.copy(isDone = !sub.isDone) else sub
                }
            )
        }
        persist()
    }

    fun deleteTask(taskId: String) {
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        persist()
    }

    // --- Workflow CRUD ---

    fun createWorkflow(name: String): WorkflowItem {
        val trigger = WorkflowNode(
            title = "Pemicu Manual",
            subtitle = "Ketuk Jalankan Alur",
            category = NodeCategory.TRIGGER,
            actionType = NodeActionType.TRIGGER_MANUAL,
            x = 120f,
            y = 320f
        )
        val wf = WorkflowItem(
            name = name.trim().ifEmpty { "Alur Baru" },
            isActive = true,
            nodes = listOf(trigger)
        )
        _workflows.value = listOf(wf) + _workflows.value
        persist()
        return wf
    }

    fun toggleWorkflowActive(workflowId: String) {
        _workflows.value = _workflows.value.map {
            if (it.id == workflowId) it.copy(isActive = !it.isActive, updatedAt = System.currentTimeMillis()) else it
        }
        persist()
    }

    fun renameWorkflow(workflowId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        _workflows.value = _workflows.value.map {
            if (it.id == workflowId) it.copy(name = clean, updatedAt = System.currentTimeMillis()) else it
        }
        persist()
    }

    fun deleteWorkflow(workflowId: String) {
        _workflows.value = _workflows.value.filterNot { it.id == workflowId }
        persist()
    }

    fun addNodeToWorkflow(
        workflowId: String,
        actionType: NodeActionType,
        fromNodeId: String? = null,
        fromPort: String = "out"
    ) {
        _workflows.value = _workflows.value.map { wf ->
            if (wf.id != workflowId) wf
            else {
                val parent = fromNodeId?.let { id -> wf.nodes.find { it.id == id } }
                val posX = if (parent != null) parent.x + 340f else 180f + (wf.nodes.size % 3) * 140f
                val posY = when {
                    parent != null && fromPort == "true" -> parent.y - 140f
                    parent != null && fromPort == "false" -> parent.y + 140f
                    parent != null -> parent.y
                    else -> 240f + (wf.nodes.size * 80f)
                }
                val newNode = WorkflowNode(
                    title = actionType.label,
                    subtitle = actionType.defaultSubtitle,
                    category = actionType.category,
                    actionType = actionType,
                    x = posX,
                    y = posY
                )
                val newEdges = if (parent != null) {
                    wf.edges + WorkflowEdge(fromNodeId = parent.id, fromPort = fromPort, toNodeId = newNode.id)
                } else wf.edges
                wf.copy(
                    nodes = wf.nodes + newNode,
                    edges = newEdges,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }
        persist()
    }

    fun moveNode(workflowId: String, nodeId: String, dx: Float, dy: Float) {
        _workflows.value = _workflows.value.map { wf ->
            if (wf.id != workflowId) wf
            else wf.copy(
                nodes = wf.nodes.map { n ->
                    if (n.id == nodeId) n.copy(x = (n.x + dx).coerceAtLeast(16f), y = (n.y + dy).coerceAtLeast(16f)) else n
                }
            )
        }
    }

    fun savePositions() {
        persist()
    }

    fun connectNodes(workflowId: String, fromNodeId: String, fromPort: String, toNodeId: String) {
        if (fromNodeId == toNodeId) return
        _workflows.value = _workflows.value.map { wf ->
            if (wf.id != workflowId) wf
            else {
                val exists = wf.edges.any { it.fromNodeId == fromNodeId && it.fromPort == fromPort && it.toNodeId == toNodeId }
                if (exists) wf
                else wf.copy(
                    edges = wf.edges + WorkflowEdge(fromNodeId = fromNodeId, fromPort = fromPort, toNodeId = toNodeId),
                    updatedAt = System.currentTimeMillis()
                )
            }
        }
        persist()
    }

    fun updateNode(workflowId: String, updated: WorkflowNode) {
        _workflows.value = _workflows.value.map { wf ->
            if (wf.id != workflowId) wf
            else wf.copy(
                nodes = wf.nodes.map { if (it.id == updated.id) updated else it },
                updatedAt = System.currentTimeMillis()
            )
        }
        persist()
    }

    fun deleteNode(workflowId: String, nodeId: String) {
        _workflows.value = _workflows.value.map { wf ->
            if (wf.id != workflowId) wf
            else wf.copy(
                nodes = wf.nodes.filterNot { it.id == nodeId },
                edges = wf.edges.filterNot { it.fromNodeId == nodeId || it.toNodeId == nodeId },
                updatedAt = System.currentTimeMillis()
            )
        }
        persist()
    }

    fun clearExecutionLogs() {
        _executionLogs.value = emptyList()
    }

    // --- Execution Engine ---

    private fun triggerMatchingWorkflows(triggerType: NodeActionType, task: TaskItem) {
        val matching = _workflows.value.filter { wf ->
            wf.isActive && wf.nodes.any { it.actionType == triggerType }
        }
        matching.forEach { wf -> runWorkflow(wf.id, task) }
    }

    fun runWorkflow(workflowId: String, contextTask: TaskItem? = null) {
        val wf = _workflows.value.find { it.id == workflowId } ?: return
        val triggers = wf.nodes.filter { it.category == NodeCategory.TRIGGER }
        if (triggers.isEmpty()) return

        viewModelScope.launch {
            val logs = mutableListOf("Menjalankan \"${wf.name}\"...")
            _executionLogs.value = logs.toList()
            _completedNodeIds.value = emptySet()
            _runningEdgeId.value = null
            val activeTask = contextTask ?: _tasks.value.firstOrNull { !it.isDone } ?: _tasks.value.firstOrNull()
            val visited = mutableSetOf<String>()
            val queue = ArrayDeque<WorkflowNode>()
            queue.addAll(triggers)

            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (!visited.add(node.id)) continue
                _runningEdgeId.value = null
                _runningNodeId.value = node.id
                delay(320)

                val outPort = executeNode(node, activeTask, logs)
                _executionLogs.value = logs.toList()
                _completedNodeIds.value = _completedNodeIds.value + node.id

                val nextEdges = wf.edges.filter {
                    it.fromNodeId == node.id && (outPort == null || it.fromPort == outPort)
                }
                for (edge in nextEdges) {
                    _runningNodeId.value = null
                    _runningEdgeId.value = edge.id
                    delay(240)
                    wf.nodes.find { it.id == edge.toNodeId }?.let { queue.add(it) }
                }
            }
            _runningNodeId.value = null
            _runningEdgeId.value = null
            logs.add("Selesai.")
            _executionLogs.value = logs.toList()
            delay(800)
            _completedNodeIds.value = emptySet()
        }
    }

    private suspend fun executeNode(
        node: WorkflowNode,
        task: TaskItem?,
        logs: MutableList<String>
    ): String? {
        return when (node.actionType) {
            NodeActionType.TRIGGER_MANUAL,
            NodeActionType.TRIGGER_TASK_CREATED,
            NodeActionType.TRIGGER_TASK_COMPLETED -> {
                logs.add("• ${node.title}: dipicu${task?.let { " (${it.title})" } ?: ""}")
                "out"
            }
            NodeActionType.COND_IS_IMPORTANT -> {
                val res = task?.isImportant == true
                logs.add("• ${node.title} -> ${if (res) "Benar" else "Salah"}")
                if (res) "true" else "false"
            }
            NodeActionType.COND_HAS_DUE_DATE -> {
                val res = task?.dueDateMillis != null
                logs.add("• ${node.title} -> ${if (res) "Benar" else "Salah"}")
                if (res) "true" else "false"
            }
            NodeActionType.COND_TITLE_CONTAINS -> {
                val keyword = node.paramText.trim()
                val res = keyword.isNotEmpty() && task?.title?.contains(keyword, ignoreCase = true) == true
                logs.add("• ${node.title} (\"$keyword\") -> ${if (res) "Benar" else "Salah"}")
                if (res) "true" else "false"
            }
            NodeActionType.ACT_CREATE_TASK -> {
                val newTitle = node.paramText.trim().ifEmpty { "Tugas otomatis dari ${node.title}" }
                val created = TaskItem(title = newTitle, notes = "Dibuat otomatis oleh Alur")
                _tasks.value = listOf(created) + _tasks.value
                persist()
                logs.add("• Membuat tugas: \"$newTitle\"")
                "out"
            }
            NodeActionType.ACT_COMPLETE_TASK -> {
                if (task != null && !task.isDone) {
                    _tasks.value = _tasks.value.map { if (it.id == task.id) it.copy(isDone = true) else it }
                    persist()
                    logs.add("• Menandai selesai: \"${task.title}\"")
                } else {
                    logs.add("• Tidak ada tugas aktif untuk diselesaikan")
                }
                "out"
            }
            NodeActionType.ACT_MARK_IMPORTANT -> {
                if (task != null) {
                    _tasks.value = _tasks.value.map { if (it.id == task.id) it.copy(isImportant = true) else it }
                    persist()
                    logs.add("• Menandai penting: \"${task.title}\"")
                }
                "out"
            }
            NodeActionType.ACT_ADD_SUBTASK -> {
                val subTitle = node.paramText.trim().ifEmpty { "Langkah lanjutan" }
                if (task != null) {
                    _tasks.value = _tasks.value.map {
                        if (it.id == task.id) it.copy(subTasks = it.subTasks + SubTask(title = subTitle)) else it
                    }
                    persist()
                    logs.add("• Tambah sub-tugas \"$subTitle\" ke \"${task.title}\"")
                }
                "out"
            }
            NodeActionType.NOTIFY_REMINDER -> {
                val msg = node.paramText.trim().ifEmpty { task?.title ?: "Pengingat AlurTugas" }
                showNotification(node.title, msg)
                logs.add("• Notifikasi: \"$msg\"")
                "out"
            }
            NodeActionType.FLOW_DELAY -> {
                val secs = node.paramText.trim().toLongOrNull()?.coerceIn(1L, 10L) ?: 1L
                logs.add("• Jeda ${secs}d...")
                delay(secs * 1000L)
                "out"
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel("alurtugas_flow", "Alur Tugas", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
    }

    private fun showNotification(title: String, message: String) {
        runCatching {
            val ctx = getApplication<Application>()
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notif = NotificationCompat.Builder(ctx, "alurtugas_flow")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true)
                .build()
            nm.notify(UUID.randomUUID().hashCode(), notif)
        }
    }
}
