package com.mobileci.workflow

import com.mobileci.build.BuildRunner
import com.mobileci.build.LogCollector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

data class StepResult(
    val stepName: String,
    val exitCode: Int,
    val output: String,
    val durationMs: Long,
    val success: Boolean
)

data class JobResult(
    val jobName: String,
    val steps: List<StepResult>,
    val exitCode: Int,
    val totalDurationMs: Long,
    val success: Boolean
)

@Singleton
class WorkflowExecutor @Inject constructor(
    private val buildRunner: BuildRunner,
    private val logCollector: LogCollector
) {

    fun executeJob(
        buildId: Long,
        projectPath: String,
        job: JobDefinition,
        extraEnv: Map<String, String> = emptyMap()
    ): Flow<String> = flow {
        val combinedEnv = job.env + extraEnv
        var overallSuccess = true

        job.steps.forEachIndexed { index, step ->
            emit("=== Step ${index + 1}: ${step.name} ===\n")
            val stepEnv = combinedEnv + step.env
            val workDir = if (job.workingDir.isNotBlank()) job.workingDir else projectPath

            val result = buildRunner.runCommand(
                command = step.run,
                workingDir = workDir,
                env = stepEnv,
                buildId = buildId
            )

            result.collect { line ->
                emit(line)
            }

            if (!step.continueOnError) {
                val exitCode = buildRunner.getLastExitCode()
                if (exitCode != 0) {
                    overallSuccess = false
                    emit("Step '${step.name}' failed with exit code $exitCode\n")
                    if (!job.continueOnError) {
                        emit("=== Job '${job.name}' aborted ===\n")
                        return@flow
                    }
                }
            }

            emit("Step '${step.name}' completed\n")
        }

        emit(if (overallSuccess) "=== Job completed successfully ===\n" else "=== Job completed with errors ===\n")
    }
}