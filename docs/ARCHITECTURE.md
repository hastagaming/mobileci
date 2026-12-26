# MobileCI Architecture

## Layers

- UI: Jetpack Compose, Material 3, Navigation Compose
- ViewModel: Home, Projects, Builds, Artifacts, Settings (StateFlow)
- Domain services: workflow, build, git, artifact, cache, monitor
- Data: Room (projects, builds, artifacts, workflows) behind repositories
- DI: Hilt modules (Database, Repository, Service, Dashboard)
- Background: WorkManager (BuildWorker, QueueWorker, GitWorker)
- Dashboard: Ktor embedded Netty server on port 8080

## Build flow

1. WorkflowEngine parses YAML with SnakeYAML.
2. Matrix jobs are expanded into one BuildEntity per combination.
3. BuildQueue runs exactly one build at a time.
4. BuildRunner starts a shell process and streams stdout/stderr.
5. LogCollector writes the log to internal storage.
6. On success, ArtifactManager scans APK, AAB and ZIP outputs.
7. MobileCINotificationManager posts the result.
8. RetryManager decides whether a failed build is queued again.

## Package layout

com.mobileci.{di, data, workflow, build, git, artifact, cache,
monitor, notification, dashboard, worker, ui}