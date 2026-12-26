# Welcome to MobileCI

MobileCI is a local CI/CD system that runs directly on your Android device.

## Quick start

1. Open the Projects tab and add a project folder.
2. Create `.mobileci/workflow.yml` inside the project.
3. Tap Build on the project card.
4. Watch the log in the Logs tab.
5. Install the APK from the Artifacts tab.

## Notes

- Grant All files access in Settings so MobileCI can read project folders.
- Start the web dashboard from the Home tab, then open http://localhost:8080.
- Set retries per job with `max-retries` in the workflow file.