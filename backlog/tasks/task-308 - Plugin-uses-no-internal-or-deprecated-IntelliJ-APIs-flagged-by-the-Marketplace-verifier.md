---
id: TASK-308
title: >-
  Plugin uses no internal or deprecated IntelliJ APIs flagged by the Marketplace
  verifier
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-01T14:41:09Z'
updated_date: '2026-12-01T15:29:15Z'
labels: []
dependencies: []
references:
  - https://plugins.jetbrains.com/plugin/24169-devoxxgenie
modified_files:
  - src/test/java/com/devoxx/genie/service/PropertiesServiceTest.java
  - build.gradle.kts
  - src/main/java/com/devoxx/genie/service/PropertiesService.java
  - src/test/java/com/devoxx/genie/service/trace/hf/StsConverterTest.java
  - src/main/java/com/devoxx/genie/service/trace/hf/StsConverter.java
  - src/test/java/com/devoxx/genie/ui/util/EditorOpenerTest.java
  - src/main/java/com/devoxx/genie/ui/util/EditorOpener.java
  - src/main/java/com/devoxx/genie/ui/trace/TraceExportActions.java
  - src/main/java/com/devoxx/genie/ui/trace/view/AgentRunViewer.java
  - src/main/java/com/devoxx/genie/ui/panel/spec/SpecBrowserPanel.java
  - src/main/java/com/devoxx/genie/ui/panel/spec/SpecKanbanPanel.java
  - src/main/java/com/devoxx/genie/ui/panel/spec/SpecPreviewPanel.java
  - src/main/java/com/devoxx/genie/ui/panel/log/AgentMcpLogPanel.java
  - src/main/java/com/devoxx/genie/ui/component/FileEntryComponent.java
  - >-
    src/main/kotlin/com/devoxx/genie/ui/compose/ComposeConversationViewController.kt
  - .claude/skills/release/SKILL.md
  - CLAUDE.md
  - AGENTS.md
priority: medium
type: chore
ordinal: 56000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The JetBrains Marketplace verification of DevoxxGenie 1.19.0 against IntelliJ IDEA 2026.3.1 EAP (263.8311.30) reported 10 usages of deprecated API and 1 usage of internal API. A local `./gradlew verifyPlugin` run on v1.20.0 (2026-12-01) reports, against IU-263.7307.200, 13 deprecated usages and 1 internal usage:

- Internal: `PluginManagerCore.getPlugin(PluginId)` in `PropertiesService.installedPluginVersion()`.
- Deprecated in 2026.3 ("Use non-blocking variant"): `FileEditorManager.openFile(VirtualFile, boolean)` (10 call sites), `openFile(VirtualFile, boolean, boolean)` (1, via `FileEditorManagerEx`) and `openTextEditor(OpenFileDescriptor, boolean)` (1, Kotlin).
- Deprecated on every supported IDE: Jackson `ObjectMapper.setSerializationInclusion` in `StsConverter` (new in 1.20.0).

Internal APIs can change or disappear without notice, and deprecated ones are scheduled for removal, so leaving them risks breakage in a future IDE. The replacements JetBrains suggests for the editor calls (`requestOpenFile(file, FileEditorOpenRequest)`, `requestOpenTextEditor`) only exist from 263; on 2025.3/2026.1 `requestOpenFile(VirtualFile)` returns void and `FileEditorOpenRequest` doesn't exist. The plugin supports 253–263, so the replacement must work on all of them.

Separately, the local verifier reports 2 compatibility problems on 263.7307.200: `com.intellij.openapi.vcs.checkin` classes unresolved for `VcsCheckinHandlerFactory`. In 2026.3 VCS moved into the bundled `com.intellij.platform.vcs` plugin, which provides the `com.intellij.modules.vcs` alias the plugin already depends on optionally (`vcs-features.xml`), and the Marketplace reported the same code as Compatible on 263.8311.30. This task does not change that code; it only records the finding.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The plugin verifier reports no internal API usages against 2025.3, 2026.1 and 2026.3
- [ ] #2 The plugin verifier reports no deprecated API usages from DevoxxGenie code against 2025.3, 2026.1 and 2026.3
- [ ] #3 Opening files from the chat, Spec Browser, Kanban, spec preview, activity log, trace preview and agent run view still opens and focuses the same editors as before
- [ ] #4 Opening a file attached with a code selection still highlights that selection
- [ ] #5 The installed plugin version is still read correctly
- [ ] #6 STS trace export output is unchanged (null fields still omitted)
- [ ] #7 Existing tests pass, with tests updated or added for the changed call sites
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Research (2026-12-01, platform jars 2025.3.3 / 2026.1 / 2026.3 in the Gradle cache):
- `FileEditorManager.openFile(VirtualFile, boolean)`, `openFile(VirtualFile, boolean, boolean)` and `openTextEditor(OpenFileDescriptor, boolean)` are deprecated only in 263 ("Use non-blocking variant"). Their suggested replacements `requestOpenFile(file, FileEditorOpenRequest)` / `requestOpenTextEditor` don't exist before 263 (253/261 `requestOpenFile(VirtualFile)` returns void), so they can't be used while sinceBuild is 253.
- `OpenFileDescriptor.navigate()` is not deprecated, but `FileNavigatorImpl.navigate` calls `FileTypeManager.getKnownFileTypeOrAssociate`, which can show the "register file type" dialog for in-memory files with an unusual name (e.g. an `AgentRunFile` titled "v1.2 notes"), or open native-typed files externally.
- `FileNavigator.getInstance().navigateInEditor(OpenFileDescriptor, boolean)` is public, not deprecated and not experimental in 253 and 263. It reuses an open editor for the same file, otherwise opens one via the file editor providers (so `AgentRunEditorProvider` still applies), and skips the file-type association prompt.
- `PluginManagerCore.getPlugin(PluginId)` is internal in 263. `PluginManager.getPlugin(PluginId)` is deprecated; `PluginManager.getPluginByClass(Class)` is public and not deprecated in 253 and 263.

Plan:
1. Add a small `EditorOpener` util (`ui/util`) with `open(Project, VirtualFile, boolean focus)` that calls `FileNavigator.getInstance().navigateInEditor(new OpenFileDescriptor(project, file), focus)` and returns whether an editor opened. One place to switch to `requestOpenFile` once sinceBuild ≥ 263.
2. Replace the 12 editor-open calls (FileEntryComponent x4 incl. the FileEditorManagerEx 3-arg one, TraceExportActions, AgentRunViewer, SpecBrowserPanel (focus=false), SpecKanbanPanel, SpecPreviewPanel, AgentMcpLogPanel x3, ComposeConversationViewController.openFileInEditor). FileEntryComponent keeps highlighting the selection on the selected text editor after opening.
3. `PropertiesService.installedPluginVersion()` → `PluginManager.getPluginByClass(PropertiesService.class)`.
4. `StsConverter`: `setSerializationInclusion(NON_NULL)` → `setDefaultPropertyInclusion(JsonInclude.Value.construct(NON_NULL, NON_NULL))` (same null-omission output).
5. Tests: unit test for EditorOpener (delegates to FileNavigator with the given focus, mocked statics) and an StsConverter assertion that null fields are omitted (if not already covered). Run affected test classes + full suite, then `./gradlew verifyPlugin` and confirm 0 internal / 0 DevoxxGenie deprecated usages on all three IDEs.

Out of scope: the VCS checkin "compatibility problems" the local verifier reports on 263.7307.200 (see description).

Revision (2026-12-01, after checking 2026.3 annotations): `PluginManager.getPluginByClass` and `findEnabledPlugin` are `@ApiStatus.Internal` in 263, `PluginManager.getPlugin` is deprecated, so step 3 changes. Decision (user, 2026-12-01): fix the build instead. `processResources` depends on `updateProperties`, so every jar bundles the current `application.properties` (the root cause of #1374 and of the release skill's 'build twice' step). `PropertiesService.getVersion()` then reads `application.properties` only, with no plugin-manager API. Update the release skill to a single build. Also confirmed: 2026.3 `FileNavigatorImpl.navigateInEditor` still opens synchronously through `FileEditorManager.openFileEditor` (only the decompiler case runs a modal progress first), so the FileEntryComponent highlight can follow it; look the editor up for the opened file rather than the selected one. The Compose `openFileInEditor` call site hops to the EDT before opening.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-01 implementation:
- Version: `processResources` now depends on `updateProperties`. Verified: with `application.properties` reset to 1.19.0, a single `./gradlew buildPlugin` bundles `version=1.20.0`. `PropertiesService` reads only application.properties (no plugin-manager API). `PropertiesServiceTest` asserts it equals the Gradle project version, passed as a test system property; it failed with the stale file before the build change. The release skill now builds once.
- `EditorOpener` (ui/util): `open` → `FileNavigator.navigateInEditor(new OpenFileDescriptor(project, file), focus)`; `openAndSelect` opens, then selects a clamped range in that file's TextEditor. Replaces all 12 openFile/openTextEditor calls. FileEntryComponent's selection highlight now targets the opened file's editor, not the selected one. The Compose `openFileInEditor` hops to the EDT (it is also passed straight to Compose as onFileClick).
- `EditorOpenerTest` (light platform test) opens real editors. The headless DataManager can return a disposed editor from an earlier test, so the test sets an empty test data provider; it also closes opened files before teardown. Mutation check: swapping in `OpenFileDescriptor.navigate()` still passes, because headless tests never show the file-type association dialog. Avoiding that dialog rests on reading `FileNavigatorImpl` bytecode in 253 and 263.
- StsConverter: `setDefaultPropertyInclusion(NON_NULL)`. New `nullFields_areLeftOutOfTheJsonl` fails when the inclusion is removed.
- Results: full `./gradlew test` BUILD SUCCESSFUL. `./gradlew verifyPlugin`: IU-253.31033.145 Compatible, IU-261.22158.277 Compatible, IU-263.7307.200 only the 2 pre-existing VCS checkin compatibility problems, 0 deprecated and 0 internal usages on all three (it was 1/1/13 deprecated and 1 internal).
- Still open: AC #3/#4 need a manual runIde pass on 2025.3.3 and 2026.3 (agent run tab, activity log entry, image attachment, code-selection attachment, spec/kanban open).
<!-- SECTION:NOTES:END -->
