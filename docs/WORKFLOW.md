# Workflow YAML

File location per project: `.mobileci/workflow.yml`

## Example

    name: Android Build

    on:
      manual:
      commit:

    jobs:
      build:
        run: ./gradlew assembleDebug
        max-retries: 2
        timeout-minutes: 30

## Fields

- name: workflow name
- on: triggers (manual, commit)
- jobs.<id>.run: single command shorthand
- jobs.<id>.steps: list of steps with name, run, env, continue-on-error
- jobs.<id>.matrix: key with list of values, expanded as combinations
- jobs.<id>.env: environment variables for the job
- jobs.<id>.working-directory: override working directory
- jobs.<id>.max-retries: automatic retry count
- jobs.<id>.timeout-minutes: job timeout

## Matrix

    matrix:
      java:
        - 17
        - 21

Each value is exported to the process as an environment variable
(for example `java=17`).