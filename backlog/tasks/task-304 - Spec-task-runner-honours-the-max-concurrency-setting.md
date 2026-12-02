---
id: TASK-304
title: Spec task runner honours the "max concurrency" setting
status: To Do
assignee: []
created_date: '2026-11-30T12:55:00Z'
labels:
  - spec
  - threading
dependencies: []
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - src/main/java/com/devoxx/genie/service/spec/SpecTaskRunnerService.java
  - >-
    src/main/java/com/devoxx/genie/service/prompt/threading/ThreadPoolManager.java
priority: medium
type: bug
ordinal: 51000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (side defect 1).

The Spec-to-Code runner has a user-visible "max concurrency" setting, but it is never enforced: `SpecTaskRunnerService` launches every CLI task of a dependency layer at once, however many there are. A dedicated pool for spec tasks (`specTaskPool` in `ThreadPoolManager`) exists but nothing uses it. A user who lowers the setting to limit load on their machine or on a paid CLI/provider still gets all tasks of a layer running in parallel.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A test reproduces the current failure first: with max concurrency 1 and a layer of 3 tasks, more than one task runs at the same time
- [ ] #2 No more tasks run at once than the configured max concurrency, for both CLI tasks and chat-prompt tasks
- [ ] #3 Tasks beyond the limit start as earlier ones finish, and every task of the layer still runs
- [ ] #4 The next layer still starts only after the current layer has finished
- [ ] #5 Cancelling a run stops queued tasks from starting
- [ ] #6 No unused spec-task pool remains in the code
- [ ] #7 The setting's help text and the Spec-to-Code documentation describe the limit as it now behaves
<!-- AC:END -->
