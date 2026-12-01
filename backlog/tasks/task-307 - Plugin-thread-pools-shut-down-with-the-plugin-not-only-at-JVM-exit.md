---
id: TASK-307
title: Plugin thread pools shut down with the plugin, not only at JVM exit
status: To Do
assignee: []
created_date: '2026-11-30T12:55:00Z'
labels:
  - threading
  - lifecycle
dependencies: []
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - >-
    src/main/java/com/devoxx/genie/service/prompt/threading/ThreadPoolManager.java
priority: low
type: chore
ordinal: 54000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (side defect 7, under B4).

`ThreadPoolManager` owns the plugin's shared pools (including the one sub-agents run on), but it is not tied to the IntelliJ disposal lifecycle: it forces non-daemon threads, its message-bus listener connection has no parent disposable, and `shutdown()` is only called from a JVM shutdown hook. Unloading or updating the plugin without restarting the IDE leaves its threads and listener behind, and non-daemon threads can delay IDE exit.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A test reproduces the current failure first: disposing the plugin's application services leaves ThreadPoolManager threads or its listener connection alive
- [ ] #2 Disposing the plugin shuts down its pools and disconnects its listener
- [ ] #3 Work submitted after shutdown fails clearly instead of hanging
- [ ] #4 Pools still serve work normally while the plugin is loaded (existing tests pass)
- [ ] #5 The plugin's threads do not keep the JVM from exiting
<!-- AC:END -->
