# GREED development roadmap

This roadmap distinguishes the current starter baseline from features that still need implementation and verification.

## Current baseline
- Native Android Compose interface.
- Typed chat in demo mode.
- Optional HTTP backend for non-streaming AI responses.
- Android speech recognition and text-to-speech.
- GitHub Actions debug APK build.

## Planned milestones

### 1. Core chat quality
- Persistent local conversation history and clear-history controls.
- Multiple conversations and rename/delete.
- Retry and cancel controls, loading and error states.
- Streaming assistant output and robust network handling.

### 2. Voice
- Hold-to-talk and hands-free modes with explicit microphone indicators.
- Streaming audio response and interruption.
- Permission-aware behavior and clear privacy controls.

### 3. Vision and files
- User-selected image and document attachments.
- Preview and remove before sending.
- Supported backend image/document analysis.

### 4. Memory
- Explicit user-approved memories.
- Review, edit, and delete controls.
- No hidden background recording.

### 5. MCP and tools
- Server-side MCP client and allowlisted tools.
- Per-tool permission and confirmation UI.
- Audit trail and clear results.
- Never expose provider credentials or arbitrary unrestricted command execution to the app.

### 6. Android integration
- Android share-sheet intake.
- Optional notifications and shortcuts.
- Each sensitive capability gated by Android permissions and user action.

### 7. Release quality
- Automated unit and instrumentation tests.
- Dependency and vulnerability review.
- Release signing handled securely; never commit signing keys.
- Versioned APK release and installation instructions.

## Acceptance rule

A milestone is complete only after the code is committed, the GitHub Actions build passes, and the feature is tested on a supported Android device or an appropriate automated test environment. A successful compile alone does not prove full device functionality.
