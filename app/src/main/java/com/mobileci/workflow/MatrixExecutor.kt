package com.mobileci.workflow

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MatrixExecutor @Inject constructor(
    private val workflowExecutor: WorkflowExecutor
) {
    suspend fun executeMatrix(
        buildId: Long,
        projectPath: String,
        job: JobDefinition,
        combinations: List<Map<String, String>>,
        parallel: Boolean = false
    ): List<Pair<Map<String, String>, Boolean>> {

        return if (parallel) {
            coroutineScope {
                combinations.map { combination ->
                    async {
                        val success = runCombination(buildId, projectPath, job, combination)
                        combination to success
                    }
                }.awaitAll()
            }
        } else {
            combinations.map { combination ->
                val success = runCombination(buildId, projectPath, job, combination)
                combination to success
            }
        }
    }

    private suspend fun runCombination(
        buildId: Long,
        projectPath: String,
        job: JobDefinition,
        combination: Map<String, String>
    ): Boolean {
        var success = true
        workflowExecutor.executeJob(
            buildId = buildId,
            projectPath = projectPath,
            job = job,
            extraEnv = combination
        ).collect { line ->
            if (line.contains("failed with exit code") && !line.contains("exit code 0")) {
                success = false
            }
        }
        return success
    }
}