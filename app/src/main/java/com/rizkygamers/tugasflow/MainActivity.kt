package com.rizkygamers.tugasflow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setContent {
            AlurTugasTheme {
                val vm: TugasViewModel = viewModel()
                var currentTab by remember { mutableIntStateOf(0) }
                var selectedWorkflowId by remember { mutableStateOf<String?>(null) }

                val hideBottomBar = currentTab == 1 && selectedWorkflowId != null

                Scaffold(
                    bottomBar = {
                        if (!hideBottomBar) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentTab == 0,
                                    onClick = { currentTab = 0 },
                                    icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null) },
                                    label = { Text("Tugas") }
                                )
                                NavigationBarItem(
                                    selected = currentTab == 1,
                                    onClick = { currentTab = 1 },
                                    icon = { Icon(Icons.Rounded.AccountTree, contentDescription = null) },
                                    label = { Text("Alur") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        if (currentTab == 0) {
                            TasksScreen(
                                vm = vm,
                                onOpenWorkflow = { wfId ->
                                    selectedWorkflowId = wfId
                                    currentTab = 1
                                }
                            )
                        } else {
                            WorkflowScreen(
                                vm = vm,
                                selectedWorkflowId = selectedWorkflowId,
                                onSelectWorkflow = { selectedWorkflowId = it }
                            )
                        }
                    }
                }
            }
        }
    }
}
