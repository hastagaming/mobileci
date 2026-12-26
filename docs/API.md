# Dashboard API

Base URL: http://localhost:8080

## Pages

- GET /           dashboard summary
- GET /builds     build list
- GET /logs?id=N  live log for build N
- GET /artifacts  artifact list
- GET /download/{id}  download an artifact file
- GET /favicon.svg
- GET /health

## JSON

- GET /api/summary
- GET /api/builds
- GET /api/builds/{id}
- GET /api/builds/project/{projectId}
- GET /api/artifacts
- GET /api/artifacts/{id}
- GET /api/artifacts/build/{buildId}
- GET /api/artifacts/project/{projectId}
- GET /api/artifacts/type/{type}
- GET /api/logs/{buildId}                plain text
- GET /api/logs/{buildId}/lines?offset=N