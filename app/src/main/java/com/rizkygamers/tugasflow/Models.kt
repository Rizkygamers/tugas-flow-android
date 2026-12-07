package com.rizkygamers.tugasflow

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class SubTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false
)

@Serializable
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val isDone: Boolean = false,
    val isImportant: Boolean = false,
    val dueDateMillis: Long? = null,
    val subTasks: List<SubTask> = emptyList(),
    val linkedWorkflowId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
enum class NodeCategory {
    TRIGGER, CONDITION, ACTION, NOTIFY
}

@Serializable
enum class NodeActionType(val label: String, val defaultSubtitle: String, val category: NodeCategory) {
    TRIGGER_MANUAL("Pemicu Manual", "Jalankan saat tombol ditekan", NodeCategory.TRIGGER),
    TRIGGER_TASK_CREATED("Tugas Dibuat", "Saat tugas baru ditambahkan", NodeCategory.TRIGGER),
    TRIGGER_TASK_COMPLETED("Tugas Selesai", "Saat tugas dicentang selesai", NodeCategory.TRIGGER),

    COND_IS_IMPORTANT("Cek Prioritas", "Apakah tugas penting?", NodeCategory.CONDITION),
    COND_HAS_DUE_DATE("Cek Tenggat", "Apakah punya batas waktu?", NodeCategory.CONDITION),
    COND_TITLE_CONTAINS("Cek Kata Kunci", "Judul mengandung kata", NodeCategory.CONDITION),

    ACT_CREATE_TASK("Buat Tugas Baru", "Tambah tugas lanjutan", NodeCategory.ACTION),
    ACT_COMPLETE_TASK("Selesaikan Tugas", "Tandai tugas pemicu selesai", NodeCategory.ACTION),
    ACT_MARK_IMPORTANT("Tandai Penting", "Set prioritas bintang", NodeCategory.ACTION),
    ACT_ADD_SUBTASK("Tambah Sub-tugas", "Sisipkan checklist baru", NodeCategory.ACTION),

    NOTIFY_REMINDER("Kirim Notifikasi", "Tampilkan pengingat lokal", NodeCategory.NOTIFY),
    FLOW_DELAY("Jeda Waktu", "Tunggu beberapa detik", NodeCategory.NOTIFY)
}

@Serializable
data class WorkflowNode(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val category: NodeCategory,
    val actionType: NodeActionType,
    val paramText: String = "",
    val x: Float,
    val y: Float
)

@Serializable
data class WorkflowEdge(
    val id: String = UUID.randomUUID().toString(),
    val fromNodeId: String,
    val fromPort: String = "out", // "out", "true", "false"
    val toNodeId: String
)

@Serializable
data class WorkflowItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isActive: Boolean = true,
    val nodes: List<WorkflowNode> = emptyList(),
    val edges: List<WorkflowEdge> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AppData(
    val tasks: List<TaskItem> = emptyList(),
    val workflows: List<WorkflowItem> = emptyList()
)

enum class TaskFilter(val label: String) {
    SEMUA("Semua"),
    HARI_INI("Hari Ini"),
    PENTING("Penting"),
    SELESAI("Selesai")
}
