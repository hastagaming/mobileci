package com.mobileci.workflow

import org.yaml.snakeyaml.Yaml
import javax.inject.Inject
import javax.inject.Singleton

data class WorkflowDefinition(
    val name: String,
    val triggers: List<String>,
    val jobs: Map<String, JobDefinition>
)

data class JobDefinition(
    val name: String,
    val steps: List<StepDefinition>,
    val matrix: Map<String, List<String>> = emptyMap(),
    val workingDir: String = "",
    val env: Map<String, String> = emptyMap(),
    val continueOnError: Boolean = false,
    val maxRetries: Int = 0,
    val timeout: Long = 0L
)

data class StepDefinition(
    val name: String,
    val run: String,
    val env: Map<String, String> = emptyMap(),
    val continueOnError: Boolean = false
)

@Singleton
class WorkflowParser @Inject constructor() {

    private val yaml = Yaml()

    fun parse(content: String): WorkflowDefinition {
        @Suppress("UNCHECKED_CAST")
        val map = yaml.load<Map<String, Any>>(content) ?: emptyMap<String, Any>()

        val name = map["name"] as? String ?: "Unnamed Workflow"

        val triggers = parseTriggers(map["on"])

        val jobsMap = map["jobs"] as? Map<String, Any> ?: emptyMap()
        val jobs = jobsMap.entries.associate { (jobKey, jobValue) ->
            jobKey to parseJob(jobKey, jobValue)
        }

        return WorkflowDefinition(name = name, triggers = triggers, jobs = jobs)
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseTriggers(onValue: Any?): List<String> {
        return when (onValue) {
            is Map<*, *> -> (onValue as Map<String, Any>).keys.map { it.toString() }
            is List<*> -> onValue.map { it.toString() }
            is String -> listOf(onValue)
            null -> listOf("manual")
            else -> listOf("manual")
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseJob(name: String, jobValue: Any): JobDefinition {
        val jobMap = jobValue as? Map<String, Any> ?: emptyMap()

        val steps = mutableListOf<StepDefinition>()

        // Handle single run shorthand
        val singleRun = jobMap["run"] as? String
        if (singleRun != null) {
            steps.add(StepDefinition(name = "Run", run = singleRun))
        }

        // Handle steps array
        val stepsRaw = jobMap["steps"] as? List<*>
        stepsRaw?.forEach { stepRaw ->
            val stepMap = stepRaw as? Map<String, Any> ?: return@forEach
            val stepName = stepMap["name"] as? String ?: "Step"
            val run = stepMap["run"] as? String ?: ""
            val env = (stepMap["env"] as? Map<String, String>) ?: emptyMap()
            val continueOnError = stepMap["continue-on-error"] as? Boolean ?: false
            steps.add(StepDefinition(name = stepName, run = run, env = env, continueOnError = continueOnError))
        }

        // Parse matrix
        val matrix = mutableMapOf<String, List<String>>()
        val matrixRaw = jobMap["matrix"] as? Map<String, Any>
        matrixRaw?.forEach { (key, value) ->
            when (value) {
                is List<*> -> matrix[key] = value.map { it.toString() }
                else -> matrix[key] = listOf(value.toString())
            }
        }

        val workingDir = jobMap["working-directory"] as? String ?: ""
        val env = (jobMap["env"] as? Map<String, String>) ?: emptyMap()
        val continueOnError = jobMap["continue-on-error"] as? Boolean ?: false
        val maxRetries = (jobMap["max-retries"] as? Int) ?: 0
        val timeout = (jobMap["timeout-minutes"] as? Int)?.let { it * 60_000L } ?: 0L

        return JobDefinition(
            name = name,
            steps = steps,
            matrix = matrix,
            workingDir = workingDir,
            env = env,
            continueOnError = continueOnError,
            maxRetries = maxRetries,
            timeout = timeout
        )
    }

    fun generateSampleWorkflow(): String {
        return """
name: Android Build

on:
  manual:
  commit:

jobs:
  build:
    run: ./gradlew assembleDebug
    max-retries: 2
    timeout-minutes: 30

  test:
    steps:
      - name: Run Unit Tests
        run: ./gradlew test
      - name: Run Lint
        run: ./gradlew lint
        continue-on-error: true
""".trimIndent()
    }

    fun generateMatrixWorkflow(): String {
        return """
name: Matrix Build

on:
  manual:

jobs:
  build:
    matrix:
      java:
        - 17
        - 21
    steps:
      - name: Assemble Debug
        run: ./gradlew assembleDebug
""".trimIndent()
    }
}