package com.primecut.editor

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.primecut.editor.engine.ProjectStore
import com.primecut.editor.model.PrimeCutProject
import com.primecut.editor.ui.screens.EditorScreen
import com.primecut.editor.ui.screens.ExportSheet
import com.primecut.editor.ui.screens.LaunchScreen
import com.primecut.editor.ui.screens.TemplatesScreen
import com.primecut.editor.ui.theme.PrimeColors
import com.primecut.editor.ui.theme.PrimeCutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PrimeCutTheme {
                val context = LocalContext.current
                var showLaunch by remember { mutableStateOf(true) }
                var activeTab by remember { mutableIntStateOf(0) }
                var showExport by remember { mutableStateOf(false) }

                var project by remember { mutableStateOf(PrimeCutProject(name = "PrimeCut Edit")) }
                val undoStack = remember { mutableStateListOf<PrimeCutProject>() }
                val redoStack = remember { mutableStateListOf<PrimeCutProject>() }
                var customLuts by remember { mutableStateOf(ProjectStore.listLuts()) }

                fun commitProject(next: PrimeCutProject) {
                    undoStack.add(project)
                    if (undoStack.size > 30) undoStack.removeAt(0)
                    redoStack.clear()
                    project = next
                }

                if (showLaunch) {
                    LaunchScreen(onEnter = { showLaunch = false })
                } else {
                    Scaffold(
                        containerColor = PrimeColors.Bg,
                        bottomBar = {
                            NavigationBar(containerColor = PrimeColors.Surface) {
                                NavigationBarItem(
                                    selected = activeTab == 0,
                                    onClick = { activeTab = 0 },
                                    icon = { Icon(Icons.Rounded.Movie, "Studio") },
                                    label = { Text("Studio") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimeColors.AmberDark,
                                        selectedTextColor = PrimeColors.Amber,
                                        indicatorColor = PrimeColors.Amber,
                                        unselectedIconColor = PrimeColors.Muted,
                                        unselectedTextColor = PrimeColors.Muted
                                    )
                                )
                                NavigationBarItem(
                                    selected = activeTab == 1,
                                    onClick = { activeTab = 1 },
                                    icon = { Icon(Icons.Rounded.ColorLens, "Templates & LUTs") },
                                    label = { Text("Templates & LUTs") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimeColors.CyanDark,
                                        selectedTextColor = PrimeColors.Cyan,
                                        indicatorColor = PrimeColors.Cyan,
                                        unselectedIconColor = PrimeColors.Muted,
                                        unselectedTextColor = PrimeColors.Muted
                                    )
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            if (activeTab == 0) {
                                EditorScreen(
                                    project = project,
                                    canUndo = undoStack.isNotEmpty(),
                                    canRedo = redoStack.isNotEmpty(),
                                    customLuts = customLuts,
                                    onUpdateProject = { commitProject(it) },
                                    onUndo = {
                                        if (undoStack.isNotEmpty()) {
                                            redoStack.add(project)
                                            project = undoStack.removeAt(undoStack.lastIndex)
                                        }
                                    },
                                    onRedo = {
                                        if (redoStack.isNotEmpty()) {
                                            undoStack.add(project)
                                            project = redoStack.removeAt(redoStack.lastIndex)
                                        }
                                    },
                                    onReplayLaunch = { showLaunch = true },
                                    onOpenExport = { showExport = true }
                                )
                            } else {
                                TemplatesScreen(
                                    onApplyTemplate = { tpl ->
                                        val updatedClips = project.clips.map { clip ->
                                            clip.copy(colorGrade = tpl.colorGrade, transitionOut = tpl.transition)
                                        }
                                        commitProject(
                                            project.copy(
                                                aspectRatio = tpl.aspectRatio,
                                                clips = updatedClips,
                                                adjustmentGrade = tpl.colorGrade,
                                                textOverlays = tpl.textOverlays,
                                                updatedAtMs = System.currentTimeMillis()
                                            )
                                        )
                                        activeTab = 0
                                        Toast.makeText(context, "Applied template: ${tpl.name}", Toast.LENGTH_SHORT).show()
                                    },
                                    onLutsChanged = {
                                        customLuts = ProjectStore.listLuts()
                                    }
                                )
                            }
                        }
                    }

                    if (showExport) {
                        ExportSheet(
                            project = project,
                            onDismiss = { showExport = false }
                        )
                    }
                }
            }
        }
    }
}
