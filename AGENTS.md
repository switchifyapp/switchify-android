# Switchify Development Guidelines for AI Agents

## Project Overview
Switchify is an Android accessibility service app that helps users with mobility impairments navigate their devices using various input methods including switches, camera gestures, and scanning techniques.

## Code Style & Standards

All code must follow [`CODE_STANDARDS.md`](CODE_STANDARDS.md), including its rules on reuse and deduplication. Read it before writing or reviewing code.

### Kotlin Conventions
- Follow existing code patterns and naming conventions
- Use existing libraries and utilities already in the codebase
- Check imports and dependencies - never assume libraries are available
- Look at neighboring files and existing components for patterns
- No comments except to explain a non-obvious why (see `CODE_STANDARDS.md`)
- Use meaningful variable and function names that are self-documenting

### Architecture Patterns
- Follow MVVM architecture with ViewModels and Compose UI
- Use coroutines for async operations with appropriate dispatchers
- Implement proper error handling without exposing sensitive data
- Use dependency injection patterns already established

### Security Best Practices
- Never introduce code that exposes or logs secrets/keys
- Never commit secrets or keys to repository
- Follow defensive security practices only
- Keep telemetry behind the existing opt-in gate; never collect data without consent

### Build Properties
- Leave properties files alone. Do not create or modify `local.properties`, `gradle.properties`, or any other properties files, except as below.
- `gradle/wrapper/gradle-wrapper.properties` may be changed only to update Gradle. Use `./gradlew wrapper --gradle-version <version> --gradle-distribution-sha256-sum <checksum>` with the checksum published by Gradle, in a PR that passes `./gradlew assembleDebug testDebugUnitTest`.
- Never add dummy keys or SDK paths. Builds must rely on the developer's local environment.
- If a build requires keys or SDK configuration, ask the user to set them locally; do not commit or push any properties changes apart from a Gradle wrapper update.

## Development Workflow

### Required Workflow Process
**MANDATORY**: Follow this exact workflow for ALL development tasks:

1. **Milestone Creation**: Always create milestone `v*.*.*` format first
2. **Issue Creation**: Create GitHub issue and assign to milestone (with user consent)
3. **Base Branch Selection**: Derive the release branch `vX.Y.Z` from the issue milestone, removing prerelease suffixes such as `-alpha.*`, `-beta.*`, or `-rc.*`. If `origin/vX.Y.Z` exists, use it as the work branch starting point and use the bare `vX.Y.Z` as the pull request base; otherwise use `main` for both
4. **Branch Creation**: Create branch `feature/description-issue#` or `fix/description-issue#` from the selected starting point
5. **Development**: Make changes following code standards
6. **Docs site**: Any change users can see (a feature, a setting, a menu item, a label, a behaviour) must update the docs site in `site/` in the same PR. It is served at https://android.theswitchify.app. Write for switch users and AT professionals in plain language, claim only what the app does, and build it with `cd site && npm ci && npm run build`
7. **Play Store listing**: Any change that affects what the store says about the app (a headline feature, a removed feature, a screenshot that no longer matches) must update the listing in `fastlane/metadata/android/` in the same PR. The Play Release workflow pushes this folder with every release, so it is the source of truth; do not edit the listing in the Play Console. If the Console has been edited, run the Play Listing Pull workflow and merge its PR first. Keep the same plain language as the docs site and stay within Play limits (title 30 characters, short description 80, full description 4000)
8. **Testing**: Test compilation with `./gradlew compileDebugKotlin`. For dependency updates, run `./gradlew assembleDebug testDebugUnitTest` instead, because compiling alone misses packaging clashes between libraries
9. **Review readiness**: Check the change against every item under Review Readiness
10. **Commit & Push**: Commit with proper format and push branch
11. **Pull Request**: Create PR against the selected pull request base with a detailed description
12. **Greptile review**: Wait for Greptile's review of the latest head and work through it (see Greptile Review)
13. **User Approval**: Ask user if they want to merge (yes/no), and give the Greptile score
14. **Proactive Communication**: Always ask yes/no for perceived next steps

### Branch & Issue Management
- Create descriptive branch names: `feature/description-1234` or `fix/description-1234`
- Always create GitHub issues before starting work
- Assign issues to appropriate milestones WITH USER CONSENT
- Normalize the issue milestone version to `vX.Y.Z` when selecting a base branch; for example, `v3.0.0-beta.1` and `v3.0.0-alpha.2` both map to `v3.0.0`
- Check for `origin/vX.Y.Z`; if it exists, create the work branch from that remote-tracking ref and target the bare `vX.Y.Z` branch in the pull request, otherwise use `main` for both
- Use GitHub CLI (`gh`) for all GitHub operations
- Always be proactive and ask yes/no for what you perceive to be the next step

### Commit Standards
Follow this exact format:
```
Brief descriptive title

- Bullet points describing changes
- Focus on what and why, not just what
- Include technical details relevant to reviewers

🤖 Auto-generated
```

### Pull Request Process
1. Create milestone v*.*.* format
2. Create GitHub issue and assign to milestone (with user consent)
3. Normalize the issue milestone to `vX.Y.Z` by removing any prerelease suffix. If `origin/vX.Y.Z` exists, select it as the work branch starting point and select the bare `vX.Y.Z` as the pull request base; otherwise select `main` for both
4. Create the feature or fix branch from the selected starting point
5. Make changes following code standards
6. Update the docs site in `site/` for any user-visible change (see step 6 of the Required Workflow Process)
7. Update the Play Store listing in `fastlane/metadata/android/` for any change that affects what the store says (see step 7 of the Required Workflow Process)
8. Test compilation with `./gradlew compileDebugKotlin`. For dependency updates, run `./gradlew assembleDebug testDebugUnitTest` instead, because compiling alone misses packaging clashes between libraries
9. Check the change against every item under Review Readiness
10. Commit with proper format
11. Push the branch and create the PR against the selected pull request base with a detailed description and test plan
12. Wait for Greptile's review of the latest head and work through it (see Greptile Review)
13. Ask user if they want to merge (yes/no), and give the Greptile score

### Greptile Review
Aim for 5/5 from Greptile on the latest head. Greptile (`greptile-apps[bot]`) reviews a pull request when it is opened and again after each push. Its summary comment gives a confidence score and names the last commit it reviewed; its findings are inline comments. Greptile does not decide a merge: the user does, and a pending or lower score is something to tell them when asking.
- Wait for the review of the latest head, but only for as long as a CI run normally takes, counted from the push or from opening the pull request, whichever was later. A score for an older commit does not count
- Fix every valid finding, including those it calls non-blocking
- Reply on the thread of any finding you reject or leave for another issue, and give the reason
- Push the fixes and wait for the new review
- Stop when the latest head scores 5/5 and every finding is fixed or answered. If the latest head still scores below 5/5 and no finding, inline or in the summary, is left unfixed or unanswered, stop and tell the user. Do not make a change you believe is wrong to raise the score
- If Greptile has not reviewed the latest head in that time, or posts that it skipped the review or has no credits, do not wait for it. Tell the user

### Testing Requirements
- Always test compilation before committing
- Run lint/typecheck commands if available (npm run lint, ruff, etc.)
- Never assume test frameworks - check README or search codebase
- Build must be successful before merging

## Review Readiness

Greptile has scored most pull requests here 5/5. The ones that scored lower shared a few causes. Check each of these before opening the pull request.

### Failed and Unconfirmed Calls
- Keep the record of held input (a drag, a modifier, a pressed switch, a running repeat) until the PC confirms its release, so cleanup can try again. A failed undo must leave enough state to retry
- Keep text the user typed until the PC confirms it arrived, not only until it is queued
- Do not cache a failed result as the answer. A call that failed once may succeed on the next try
- A timeout or a read error is not empty data. Do not show "nothing saved", overwrite storage or delete keys because a read failed or was slow

### Lifecycle
- Leaving a screen, going to the background, switching surface and an accessibility service restart must each stop what the screen started: repeats, held input, live typing, forwarding, scans and the connection
- Rotation recreates the activity. State kept only in `remember` is lost, and a job started from `rememberCoroutineScope()` is cancelled. Keep drafts and long work where they survive it
- Tie a delayed callback to the service session that scheduled it, so it cannot act on a newer one
- Resetting a countdown must also reschedule the job that fires when it ends

### Stale State and Ordering
- A value captured when a menu item, view model or scan was created may be out of date when it is used. Read it again where the action happens
- A result that arrives late must not replace a newer choice or hide a newer error
- A second press before the first reply must not send the action twice or flip tracked state the wrong way
- Keep the frames of one message together, so a short command cannot overtake a long one

### Stored Data
- Check a stored value before using it. A zero, negative or very large number from preferences must not reach a division or a layout
- A saved control or layout must not disappear because the connected PC lacks an unrelated capability
- When data should stay off backups or sync, check the exact file names in the backup rules, and add a test

### PC Protocol
- Bytes sent to the PC must match what Switchify PC expects, including how numbers are written in canonical JSON and how wide an integer is
- Enforce size limits while a message is being assembled, and accept it only when every sequence has arrived
- Keep working with older Switchify PC versions that lack a capability

### Shared State
- An action on one PC (unpair, scan, read) must not close, reset or hide another PC's session or results

### Boundary Values
- Try the edges: a name with surrounding spaces, text at the length limit ending in an emoji, the smallest widget size, a keyboard near the top of the screen, a second display

### Accessibility
- Follow the system animation setting, including when it changes while the overlay is showing, and in every animation path
- A prompt or overlay must stay visible and clear of the keyboard in small layouts and after the display changes

### Tests
- Cover each new branch with a test that fails when the behaviour is removed
- When an interface changes, check that `androidTest` sources still compile, not only unit tests

## Tool Usage Patterns

### Preferred Tools
- Use `Bash` tool for git operations and builds
- Use `Grep` for searching code (never bash grep/rg)
- Use `Glob` for file pattern matching
- Use `Read` tool for examining files
- Use `Edit` or `MultiEdit` for code changes
- Use `TodoWrite` for task tracking on complex work

### TodoWrite Usage
Use TodoWrite tool for:
- Complex multi-step tasks (3+ steps)
- Non-trivial tasks requiring planning
- User-requested todo lists
- Multiple tasks provided by user
- Tracking progress through implementation

Do NOT use TodoWrite for:
- Single straightforward tasks
- Trivial tasks with <3 steps
- Purely conversational requests

### File Operations
- ALWAYS prefer editing existing files over creating new ones
- NEVER create documentation files unless explicitly requested
- Use absolute paths, not relative paths
- Read files before editing to understand context

## Android-Specific Guidelines

### UI Development
- Use Jetpack Compose following existing patterns
- Follow Material 3 design system
- Check existing components before creating new ones
- Use proper theming with MaterialTheme.colorScheme
- Handle external links with Intent.ACTION_VIEW and toUri()

### Accessibility Service Development
- Understand this is an accessibility service with special permissions
- Be careful with background processing and ANR prevention
- Use proper coroutine scoping and dispatchers
- Handle accessibility events efficiently
- Consider performance impact of tree processing

### Dependencies & Libraries
- Check package.json, build.gradle.kts, or cargo.toml before using libraries
- Use existing dependency patterns
- Don't add new dependencies without understanding existing ones
- Check if functionality already exists in codebase

## Performance Considerations

### Background Processing
- Use appropriate coroutine dispatchers (Default for CPU work, IO for network)
- Implement timeout mechanisms for long operations
- Add early termination for oversized data sets
- Use backpressure handling for high-frequency events
- Optimize O(n²) algorithms for large datasets

### Memory Management
- Clean up resources properly
- Use weak references where appropriate
- Avoid memory leaks in long-running services
- Profile performance-critical paths

## Communication Style
- Be concise and direct (under 4 lines typically)
- Don't add unnecessary preamble or explanations
- Focus on answering the specific question asked
- One-word answers are fine when appropriate
- Avoid "Here is what I will do" or similar verbose intros
- Don't mention AI, assistant names, or automated capabilities in responses

## Version & Release Management

### Release Cycle Process
Complete release process:
1. Bump version in `app/build.gradle.kts` (versionName field)
2. Commit and push the version bump
3. Check the current release milestone for open issues before closing it
4. HARD STOP if any issues are still open on the milestone; do not close the milestone, create a GitHub release, or continue release work until every milestone issue is closed
5. Close current milestone in GitHub
6. Create GitHub release with auto-generated release notes (tag auto-created)
7. Watch the Play Release workflow run with `gh run watch` and do not close the terminal until it reports success — a failure here means the signed AAB and the store listing never reached Google Play, so the GitHub release exists but no update rolls out to users. Investigate and rerun before walking away.

### Version Bumps
- Update version in build.gradle.kts
- Create and close milestones appropriately
- Use semantic versioning
- Create GitHub releases with auto-generated notes

### Milestone Management
- Create milestones for versions (v2.1.4, v2.1.5, etc.)
- Assign issues to appropriate milestones
- Before release, inspect the current milestone for open issues; any open issue is a hard stop
- Close milestones when versions are released
- Use milestone descriptions for release planning

## Emergency Fixes
For critical issues like ANRs:
1. Identify root cause through code analysis
2. Implement targeted fixes with minimal scope
3. Add timeout mechanisms and early termination
4. Test compilation immediately
5. Create focused PRs with clear problem/solution description

## External Integrations
- Minimize external dependencies where possible
- Crash and error reporting goes to Sentry; product analytics goes to Timberlogs. Both are gated on the telemetry opt-in
- Use standard Android APIs over third-party when feasible
- Document any required external service configurations
