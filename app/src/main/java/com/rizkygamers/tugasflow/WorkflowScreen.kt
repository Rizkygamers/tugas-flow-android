package com.rizkygamers.tugasflow

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val NODE_WIDTH = 192.dp
private val NODE_HEIGHT = 82.dp
private val COND_NODE_HEIGHT = 100.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowScreen(
    vm: TugasViewModel,
    selectedWorkflowId: String?,
    onSelectWorkflow: (String?) -> Unit
) {
    val workflows by vm.workflows.collectAsState()
    val activeWf = workflows.find { it.id == selectedWorkflowId }

    if (activeWf != null) {
        WorkflowCanvasEditor(
            vm = vm,
            workflow = activeWf,
            onBack = { onSelectWorkflow(null) }
        )
    } else {
        WorkflowListView(
            vm = vm,
            workflows = workflows,
            onOpen = { onSelectWorkflow(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowListView(
    vm: TugasViewModel,
    workflows: List<WorkflowItem>,
    onOpen: (String) -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Alur Tugas", fontWeight = FontWeight.Bold)
                        Text(
                            "Otomasi visual gaya n8n",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Alur Baru") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(18.dp)
            )
        }
    ) { innerPadding ->
        if (workflows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada alur. Buat alur pertama Anda!", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(workflows, key = { it.id }) { wf ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onOpen(wf.id) },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (wf.isActive) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AccountTree,
                                    contentDescription = null,
                                    tint = if (wf.isActive) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    wf.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${wf.nodes.size} node • ${wf.edges.size} koneksi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(onClick = { vm.runWorkflow(wf.id) }) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Jalankan",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Switch(
                                checked = wf.isActive,
                                onCheckedChange = { vm.toggleWorkflowActive(wf.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Buat Alur Baru") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama Alur") },
                    placeholder = { Text("Misal: Pengingat Tugas Penting") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val created = vm.createWorkflow(newName)
                    newName = ""
                    showNewDialog = false
                    onOpen(created.id)
                }) {
                    Text("Buat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowCanvasEditor(
    vm: TugasViewModel,
    workflow: WorkflowItem,
    onBack: () -> Unit
) {
    val runningNodeId by vm.runningNodeId.collectAsState()
    val runningEdgeId by vm.runningEdgeId.collectAsState()
    val completedNodeIds by vm.completedNodeIds.collectAsState()
    val executionLogs by vm.executionLogs.collectAsState()

    val edgePulseProgress = remember { Animatable(0f) }
    LaunchedEffect(runningEdgeId) {
        if (runningEdgeId != null) {
            edgePulseProgress.snapTo(0f)
            edgePulseProgress.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        }
    }

    var pan by remember(workflow.id) { mutableStateOf(Offset(24f, 40f)) }
    var scale by remember(workflow.id) { mutableStateOf(0.85f) }

    var addFromNode by remember { mutableStateOf<Pair<String, String>?>(null) } // (nodeId, port)
    var showAddNodeSheet by remember { mutableStateOf(false) }
    var editingNode by remember { mutableStateOf<WorkflowNode?>(null) }
    var connectingFrom by remember { mutableStateOf<Pair<String, String>?>(null) } // (fromNodeId, port)
    var showRenameDialog by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val gridDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val edgeColor = MaterialTheme.colorScheme.outline
    val trueEdgeColor = MaterialTheme.colorScheme.primary
    val falseEdgeColor = MaterialTheme.colorScheme.tertiary

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = {
                        vm.clearExecutionLogs()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column(modifier = Modifier.clickable { showRenameDialog = true }) {
                        Text(
                            workflow.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (workflow.isActive) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (workflow.isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Switch(
                        checked = workflow.isActive,
                        onCheckedChange = { vm.toggleWorkflowActive(workflow.id) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            addFromNode = null
                            showAddNodeSheet = true
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Node")
                    }
                    IconButton(onClick = {
                        vm.deleteWorkflow(workflow.id)
                        onBack()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Alur")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .pointerInput(workflow.id) {
                    detectTransformGestures { _, panChange, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.45f, 1.8f)
                        pan += panChange
                    }
                }
        ) {
            // Dot grid background (n8n style)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 28.dp.toPx() * scale
                if (step > 8f) {
                    val startX = ((pan.x % step) + step) % step
                    val startY = ((pan.y % step) + step) % step
                    var x = startX
                    while (x < size.width) {
                        var y = startY
                        while (y < size.height) {
                            drawCircle(
                                color = gridDotColor,
                                radius = (1.5f * scale).coerceIn(1f, 3f),
                                center = Offset(x, y)
                            )
                            y += step
                        }
                        x += step
                    }
                }
            }

            // World layer (Edges + Nodes)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        translationX = pan.x,
                        translationY = pan.y,
                        scaleX = scale,
                        scaleY = scale,
                        transformOrigin = TransformOrigin(0f, 0f)
                    )
            ) {
                // Draw Bezier edges
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val wPx = NODE_WIDTH.toPx()
                    val stdHPx = NODE_HEIGHT.toPx()
                    val condHPx = COND_NODE_HEIGHT.toPx()
                    val dpToPx = density.density

                    workflow.edges.forEach { edge ->
                        val from = workflow.nodes.find { it.id == edge.fromNodeId } ?: return@forEach
                        val to = workflow.nodes.find { it.id == edge.toNodeId } ?: return@forEach

                        val fromH = if (from.category == NodeCategory.CONDITION) condHPx else stdHPx
                        val toH = if (to.category == NodeCategory.CONDITION) condHPx else stdHPx

                        val startYOffset = when (edge.fromPort) {
                            "true" -> fromH * 0.34f
                            "false" -> fromH * 0.68f
                            else -> fromH * 0.5f
                        }
                        val start = Offset(from.x * dpToPx + wPx, from.y * dpToPx + startYOffset)
                        val end = Offset(to.x * dpToPx, to.y * dpToPx + toH * 0.5f)
                        val dx = max(64.dp.toPx(), abs(end.x - start.x) * 0.5f)

                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            cubicTo(
                                start.x + dx, start.y,
                                end.x - dx, end.y,
                                end.x, end.y
                            )
                        }
                        val strokeColor = when {
                            edge.id == runningEdgeId -> trueEdgeColor
                            edge.fromPort == "true" -> trueEdgeColor
                            edge.fromPort == "false" -> falseEdgeColor
                            else -> edgeColor
                        }
                        val isActiveEdge = edge.id == runningEdgeId
                        drawPath(
                            path = path,
                            color = if (isActiveEdge) strokeColor else strokeColor.copy(alpha = 0.78f),
                            style = Stroke(
                                width = if (isActiveEdge) 4.dp.toPx() else 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                        drawCircle(color = strokeColor, radius = 4.5.dp.toPx(), center = end)
                        if (isActiveEdge) {
                            val pm = PathMeasure()
                            pm.setPath(path, false)
                            val pos = pm.getPosition(pm.length * edgePulseProgress.value)
                            drawCircle(
                                color = strokeColor.copy(alpha = 0.3f),
                                radius = 11.dp.toPx(),
                                center = pos
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 5.5.dp.toPx(),
                                center = pos
                            )
                        }
                    }
                }

                // Draw Node Cards
                workflow.nodes.forEach { node ->
                    val isRunning = runningNodeId == node.id
                    val isCompleted = node.id in completedNodeIds
                    val isConnectingTarget = connectingFrom != null && connectingFrom?.first != node.id
                    WorkflowNodeCard(
                        node = node,
                        isRunning = isRunning,
                        isCompleted = isCompleted,
                        isConnectingTarget = isConnectingTarget,
                        onDrag = { dx, dy ->
                            vm.moveNode(workflow.id, node.id, dx / density.density, dy / density.density)
                        },
                        onDragEnd = { vm.savePositions() },
                        onClick = {
                            val pending = connectingFrom
                            if (pending != null && pending.first != node.id) {
                                vm.connectNodes(workflow.id, pending.first, pending.second, node.id)
                                connectingFrom = null
                            } else {
                                editingNode = node
                            }
                        },
                        onQuickAdd = { port ->
                            addFromNode = node.id to port
                            showAddNodeSheet = true
                        }
                    )
                }
            }

            // Connecting mode banner
            if (connectingFrom != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Ketuk node tujuan untuk menyambung",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { connectingFrom = null }) {
                            Text("Batal")
                        }
                    }
                }
            }

            // Execution Log pill at top
            if (executionLogs.isNotEmpty() && connectingFrom == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .widthIn(max = 360.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Log Eksekusi",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            IconButton(
                                onClick = { vm.clearExecutionLogs() },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        executionLogs.takeLast(4).forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Bottom-left zoom controls (n8n style)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 3.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        scale = 0.85f
                        pan = Offset(24f, 40f)
                    }) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset")
                    }
                    IconButton(onClick = { scale = (scale - 0.15f).coerceAtLeast(0.45f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Perkecil")
                    }
                    IconButton(onClick = { scale = (scale + 0.15f).coerceAtMost(1.8f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Perbesar")
                    }
                }
            }

            // Bottom-center Run button (n8n style CTA)
            ExtendedFloatingActionButton(
                onClick = { vm.runWorkflow(workflow.id) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(24.dp),
                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                text = { Text("Jalankan Alur", fontWeight = FontWeight.SemiBold) }
            )
        }
    }

    if (showAddNodeSheet) {
        AddNodeSheet(
            onDismiss = { showAddNodeSheet = false },
            onSelect = { actionType ->
                val parent = addFromNode
                vm.addNodeToWorkflow(
                    workflowId = workflow.id,
                    actionType = actionType,
                    fromNodeId = parent?.first,
                    fromPort = parent?.second ?: "out"
                )
                showAddNodeSheet = false
                addFromNode = null
            }
        )
    }

    editingNode?.let { node ->
        val latest = workflow.nodes.find { it.id == node.id } ?: node
        EditNodeSheet(
            node = latest,
            onDismiss = { editingNode = null },
            onSave = { updated ->
                vm.updateNode(workflow.id, updated)
                editingNode = null
            },
            onStartConnect = { port ->
                connectingFrom = latest.id to port
                editingNode = null
            },
            onDelete = {
                vm.deleteNode(workflow.id, latest.id)
                editingNode = null
            }
        )
    }

    if (showRenameDialog) {
        var nameDraft by remember { mutableStateOf(workflow.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Ubah Nama Alur") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.renameWorkflow(workflow.id, nameDraft)
                    showRenameDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun WorkflowNodeCard(
    node: WorkflowNode,
    isRunning: Boolean,
    isCompleted: Boolean,
    isConnectingTarget: Boolean,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onClick: () -> Unit,
    onQuickAdd: (String) -> Unit
) {
    val density = LocalDensity.current
    val height = if (node.category == NodeCategory.CONDITION) COND_NODE_HEIGHT else NODE_HEIGHT
    val shape = if (node.category == NodeCategory.TRIGGER) {
        RoundedCornerShape(topStart = 34.dp, bottomStart = 34.dp, topEnd = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(18.dp)
    }

    val nodeScale by animateFloatAsState(
        targetValue = if (isRunning) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "nodeScale"
    )
    val cardElevation by animateDpAsState(
        targetValue = if (isRunning) 10.dp else 2.dp,
        animationSpec = tween(220),
        label = "nodeElev"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isRunning -> MaterialTheme.colorScheme.primary
            isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            isConnectingTarget -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(220),
        label = "nodeBorder"
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            isRunning -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(220),
        label = "nodeBg"
    )

    val accentColor = when (node.category) {
        NodeCategory.TRIGGER -> MaterialTheme.colorScheme.primary
        NodeCategory.CONDITION -> MaterialTheme.colorScheme.tertiary
        NodeCategory.ACTION -> MaterialTheme.colorScheme.secondary
        NodeCategory.NOTIFY -> MaterialTheme.colorScheme.primary
    }
    val iconContainerColor = when (node.category) {
        NodeCategory.TRIGGER -> MaterialTheme.colorScheme.primaryContainer
        NodeCategory.CONDITION -> MaterialTheme.colorScheme.tertiaryContainer
        NodeCategory.ACTION -> MaterialTheme.colorScheme.secondaryContainer
        NodeCategory.NOTIFY -> MaterialTheme.colorScheme.primaryContainer
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (node.x * density.density).roundToInt(),
                    (node.y * density.density).roundToInt()
                )
            }
            .width(NODE_WIDTH + 22.dp)
            .height(height)
    ) {
        Surface(
            modifier = Modifier
                .width(NODE_WIDTH)
                .height(height)
                .scale(nodeScale)
                .clip(shape)
                .border(
                    width = if (isRunning || isConnectingTarget || isCompleted) 2.5.dp else 1.dp,
                    color = borderColor,
                    shape = shape
                )
                .pointerInput(node.id) {
                    detectDragGestures(
                        onDragEnd = onDragEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .clickable(onClick = onClick),
            color = cardBg,
            shadowElevation = cardElevation,
            shape = shape
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForAction(node.actionType),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = node.paramText.ifBlank { node.subtitle },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Quick-add "+" port(s) on the right edge (n8n style)
        if (node.category == NodeCategory.CONDITION) {
            PortAddButton(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp),
                color = MaterialTheme.colorScheme.primary,
                onClick = { onQuickAdd("true") }
            )
            PortAddButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 18.dp),
                color = MaterialTheme.colorScheme.tertiary,
                onClick = { onQuickAdd("false") }
            )
        } else {
            PortAddButton(
                modifier = Modifier.align(Alignment.CenterEnd),
                color = MaterialTheme.colorScheme.secondary,
                onClick = { onQuickAdd("out") }
            )
        }
    }
}

@Composable
private fun PortAddButton(
    modifier: Modifier,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = "Tambah Node",
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNodeSheet(
    onDismiss: () -> Unit,
    onSelect: (NodeActionType) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pilih Node", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            NodeCategory.entries.forEach { cat ->
                val catTitle = when (cat) {
                    NodeCategory.TRIGGER -> "Pemicu (Trigger)"
                    NodeCategory.CONDITION -> "Kondisi (Cabang If)"
                    NodeCategory.ACTION -> "Aksi Tugas"
                    NodeCategory.NOTIFY -> "Notifikasi & Waktu"
                }
                Text(
                    catTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
                NodeActionType.entries.filter { it.category == cat }.forEach { act ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(act) },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(iconForAction(act), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(act.label, fontWeight = FontWeight.Medium)
                                Text(act.defaultSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditNodeSheet(
    node: WorkflowNode,
    onDismiss: () -> Unit,
    onSave: (WorkflowNode) -> Unit,
    onStartConnect: (String) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(node.title) }
    var paramText by remember { mutableStateOf(node.paramText) }

    val paramLabel = when (node.actionType) {
        NodeActionType.COND_TITLE_CONTAINS -> "Kata kunci judul"
        NodeActionType.ACT_CREATE_TASK -> "Judul tugas baru"
        NodeActionType.ACT_ADD_SUBTASK -> "Nama sub-tugas"
        NodeActionType.NOTIFY_REMINDER -> "Pesan notifikasi"
        NodeActionType.FLOW_DELAY -> "Durasi jeda (detik, 1-10)"
        else -> "Catatan parameter (opsional)"
    }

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
                Text("Edit Node", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Node", tint = MaterialTheme.colorScheme.error)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Label Node") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = paramText,
                onValueChange = { paramText = it },
                label = { Text(paramLabel) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (node.category == NodeCategory.CONDITION) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onStartConnect("true") }, modifier = Modifier.weight(1f)) {
                        Text("Hubungkan Benar")
                    }
                    OutlinedButton(onClick = { onStartConnect("false") }, modifier = Modifier.weight(1f)) {
                        Text("Hubungkan Salah")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { onStartConnect("out") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hubungkan ke Node Lain")
                }
            }

            Button(
                onClick = { onSave(node.copy(title = title.trim().ifEmpty { node.title }, paramText = paramText)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Simpan Node")
            }
        }
    }
}

private fun iconForAction(action: NodeActionType): ImageVector = when (action) {
    NodeActionType.TRIGGER_MANUAL -> Icons.Rounded.TouchApp
    NodeActionType.TRIGGER_TASK_CREATED -> Icons.Rounded.AddTask
    NodeActionType.TRIGGER_TASK_COMPLETED -> Icons.Rounded.TaskAlt
    NodeActionType.COND_IS_IMPORTANT -> Icons.Rounded.Star
    NodeActionType.COND_HAS_DUE_DATE -> Icons.Rounded.Schedule
    NodeActionType.COND_TITLE_CONTAINS -> Icons.Rounded.FilterAlt
    NodeActionType.ACT_CREATE_TASK -> Icons.Rounded.PostAdd
    NodeActionType.ACT_COMPLETE_TASK -> Icons.Rounded.DoneAll
    NodeActionType.ACT_MARK_IMPORTANT -> Icons.Rounded.Grade
    NodeActionType.ACT_ADD_SUBTASK -> Icons.Rounded.Checklist
    NodeActionType.NOTIFY_REMINDER -> Icons.Rounded.NotificationsActive
    NodeActionType.FLOW_DELAY -> Icons.Rounded.Timer
}
