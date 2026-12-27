package com.mobileci.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.data.entity.ProjectEntity
import com.mobileci.ui.theme.*
import com.mobileci.ui.viewmodel.ProjectsViewModel
import com.mobileci.project.ProjectLocation
import com.mobileci.project.ProjectLocations

@Composable
fun ProjectsScreen(
    navController: NavController,
    viewModel: ProjectsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf<ProjectEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Projects",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { viewModel.showAddDialog() }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Project", tint = Primary)
                }
            }

            // Search
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search projects...", color = TextDisabled) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Border,
                    focusedContainerColor = CardBackground,
                    unfocusedContainerColor = CardBackground
                ),
                shape = RoundedCornerShape(10.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Error
            uiState.error?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusFailedBackground),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(error, color = StatusFailed, style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { viewModel.clearError() }) {
                            Icon(Icons.Filled.Close, null, tint = StatusFailed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Projects List
            if (uiState.projects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Folder, null, tint = TextDisabled, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No projects yet", color = TextDisabled, style = MaterialTheme.typography.bodyLarge)
                        Text("Tap + to add your first project", color = TextDisabled, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.projects, key = { it.id }) { project ->
                        ProjectCard(
                            project = project,
                            onBuild = { viewModel.triggerBuild(project) },
                            onEdit = { viewModel.setEditingProject(project) },
                            onDelete = { showDeleteConfirm = project }
                        )
                    }
                }
            }
        }

        // Add Project Dialog
        if (uiState.showAddDialog) {
            AddEditProjectDialog(
                project = null,
                onDismiss = { viewModel.hideAddDialog() },
                onConfirm = { name, path, desc, workflowPath, branch, autoBuild ->
                    viewModel.addProject(name, path, desc, workflowPath, branch, autoBuild)
                }
            )
        }

        // Edit Project Dialog
        uiState.editingProject?.let { project ->
            AddEditProjectDialog(
                project = project,
                onDismiss = { viewModel.setEditingProject(null) },
                onConfirm = { name, path, desc, workflowPath, branch, autoBuild ->
                    viewModel.updateProject(
                        project.copy(
                            name = name, path = path, description = desc,
                            workflowPath = workflowPath, gitBranch = branch, autoBuild = autoBuild
                        )
                    )
                }
            )
        }

        // Delete Confirmation
        showDeleteConfirm?.let { project ->
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = null },
                title = { Text("Delete Project", color = TextPrimary) },
                text = { Text("Delete '${project.name}'? This will also delete all associated builds and artifacts.", color = TextSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteProject(project)
                        showDeleteConfirm = null
                    }) {
                        Text("Delete", color = StatusFailed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = null }) {
                        Text("Cancel", color = TextSecondary)
                    }
                },
                containerColor = CardBackground
            )
        }
    }
}

@Composable
fun ProjectCard(
    project: ProjectEntity,
    onBuild: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (project.lastBuildStatus) {
        "SUCCESS" -> StatusSuccess
        "FAILED" -> StatusFailed
        "RUNNING" -> StatusRunning
        else -> TextSecondary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = project.path,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when (project.lastBuildStatus) {
                                "SUCCESS" -> StatusSuccessBackground
                                "FAILED" -> StatusFailedBackground
                                "RUNNING" -> StatusRunningBackground
                                else -> Surface
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = project.lastBuildStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (project.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Border, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmallInfoChip(icon = Icons.Filled.Code, text = project.gitBranch)
                    if (project.autoBuild) {
                        SmallInfoChip(icon = Icons.Filled.AutoMode, text = "Auto", color = StatusSuccess)
                    }
                    SmallInfoChip(icon = Icons.Filled.Numbers, text = "${project.totalBuilds}")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, null, tint = StatusFailed, modifier = Modifier.size(16.dp))
                    }
                    Button(
                        onClick = onBuild,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Build", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun SmallInfoChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color = TextSecondary
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Surface)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(10.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun AddEditProjectDialog(
    project: ProjectEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(project?.name ?: "") }
    var customPath by remember { mutableStateOf(project?.path ?: "") }
    var description by remember { mutableStateOf(project?.description ?: "") }
    var gitBranch by remember { mutableStateOf(project?.gitBranch ?: "main") }
    var autoBuild by remember { mutableStateOf(project?.autoBuild ?: false) }

    var workflowPath by remember {
        mutableStateOf(project?.workflowPath ?: ".mobileci/workflow.yml")
    }

    var location by remember {
        mutableStateOf(
            if (project == null) {
                ProjectLocation.DOCUMENTS
            } else {
                ProjectLocation.CUSTOM
            }
        )
    }

    val path = if (location == ProjectLocation.CUSTOM) {
        customPath
    } else {
        ProjectLocations.resolve(location, name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        title = {
            Text(
                text = if (project == null) "Add Project" else "Edit Project",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MobileCITextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Project Name *"
                )

                if (project == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProjectLocation.values().forEach { option ->
                            FilterChip(
                                selected = location == option,
                                onClick = { location = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                if (location == ProjectLocation.CUSTOM) {
                    MobileCITextField(
                        value = customPath,
                        onValueChange = { customPath = it },
                        label = "Project Path *",
                        placeholder = "/storage/emulated/0/MyApp"
                    )
                } else {
                    Text(
                        text = path,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                MobileCITextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description"
                )

                MobileCITextField(
                    value = workflowPath,
                    onValueChange = { workflowPath = it },
                    label = "Workflow Path"
                )

                MobileCITextField(
                    value = gitBranch,
                    onValueChange = { gitBranch = it },
                    label = "Git Branch"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Build on git commit",
                        color = TextPrimary
                    )

                    Switch(
                        checked = autoBuild,
                        onCheckedChange = { autoBuild = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name,
                        path,
                        description,
                        workflowPath,
                        gitBranch,
                        autoBuild
                    )
                }
            ) {
                Text(if (project == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun MobileCITextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, color = TextSecondary) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = TextDisabled) }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedBorderColor = Primary,
            unfocusedBorderColor = Border,
            focusedContainerColor = Surface,
            unfocusedContainerColor = Surface,
            focusedLabelColor = Primary
        ),
        shape = RoundedCornerShape(8.dp)
    )
}