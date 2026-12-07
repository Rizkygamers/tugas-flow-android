package com.rizkygamers.tugasflow

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object Storage {
    private const val FILE_NAME = "alurtugas_data.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(context: Context): AppData {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return defaultData()
        return runCatching {
            json.decodeFromString<AppData>(file.readText())
        }.getOrElse { defaultData() }
    }

    fun save(context: Context, data: AppData) {
        runCatching {
            File(context.filesDir, FILE_NAME).writeText(json.encodeToString(data))
        }
    }

    private fun defaultData(): AppData {
        val wfId = "wf-default-1"
        val n1 = WorkflowNode(
            id = "n1",
            title = "Tugas Dibuat",
            subtitle = "Saat tugas baru masuk",
            category = NodeCategory.TRIGGER,
            actionType = NodeActionType.TRIGGER_TASK_CREATED,
            x = 80f,
            y = 320f
        )
        val n2 = WorkflowNode(
            id = "n2",
            title = "Cek Prioritas",
            subtitle = "Apakah penting?",
            category = NodeCategory.CONDITION,
            actionType = NodeActionType.COND_IS_IMPORTANT,
            x = 420f,
            y = 320f
        )
        val n3 = WorkflowNode(
            id = "n3",
            title = "Kirim Notifikasi",
            subtitle = "Ingatkan segera!",
            category = NodeCategory.NOTIFY,
            actionType = NodeActionType.NOTIFY_REMINDER,
            paramText = "Tugas penting baru ditambahkan",
            x = 770f,
            y = 180f
        )
        val n4 = WorkflowNode(
            id = "n4",
            title = "Tambah Sub-tugas",
            subtitle = "Review santai",
            category = NodeCategory.ACTION,
            actionType = NodeActionType.ACT_ADD_SUBTASK,
            paramText = "Cek detail tugas",
            x = 770f,
            y = 460f
        )
        val sampleWorkflow = WorkflowItem(
            id = wfId,
            name = "Otomasi Tugas Penting",
            isActive = true,
            nodes = listOf(n1, n2, n3, n4),
            edges = listOf(
                WorkflowEdge(fromNodeId = "n1", fromPort = "out", toNodeId = "n2"),
                WorkflowEdge(fromNodeId = "n2", fromPort = "true", toNodeId = "n3"),
                WorkflowEdge(fromNodeId = "n2", fromPort = "false", toNodeId = "n4")
            )
        )
        val now = System.currentTimeMillis()
        val sampleTasks = listOf(
            TaskItem(
                id = "t1",
                title = "Siapkan materi presentasi klien",
                notes = "Fokus di poin timeline & budget",
                isImportant = true,
                dueDateMillis = now + 3_600_000L * 4,
                subTasks = listOf(
                    SubTask(title = "Rapikan slide ringkasan", isDone = true),
                    SubTask(title = "Export PDF untuk dibagikan", isDone = false)
                ),
                linkedWorkflowId = wfId
            ),
            TaskItem(
                id = "t2",
                title = "Belanja kebutuhan mingguan",
                isImportant = false,
                dueDateMillis = now + 3_600_000L * 24,
                subTasks = listOf(
                    SubTask(title = "Kopi & susu", isDone = false),
                    SubTask(title = "Buah segar", isDone = false)
                )
            )
        )
        return AppData(tasks = sampleTasks, workflows = listOf(sampleWorkflow))
    }
}
