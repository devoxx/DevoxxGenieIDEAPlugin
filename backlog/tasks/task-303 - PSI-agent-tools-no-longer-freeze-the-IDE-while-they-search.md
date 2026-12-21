---
id: TASK-303
title: PSI agent tools no longer freeze the IDE while they search
status: To Do
assignee: []
created_date: '2026-11-30T12:55:00Z'
labels:
  - agent
  - psi
  - threading
dependencies: []
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - >-
    backlog/tasks/task-285 -
    Agent-search_files-holds-the-read-lock-for-the-whole-search-and-freezes-the-IDE.md
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/psi/FindSymbolsToolExecutor.java
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/psi/FindReferencesToolExecutor.java
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/psi/FindImplementationsToolExecutor.java
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/psi/TraceCallChainsToolExecutor.java
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/psi/FindDeadCodeToolExecutor.java
priority: high
type: bug
ordinal: 50000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (question Q2, side defect 3). It affects the main agent today, not only sub-agents.

Five PSI agent tools (`find_symbols`, `find_references`, `find_implementations`, `trace_call_chains`, `find_dead_code`) each run their whole search inside one blocking read action, and none of them waits for indexing (smart mode). Read actions do not block each other, but any write action (for example the user typing in the editor) waits for the longest read action in flight. A large project-wide search therefore freezes typing for as long as the search runs, and searching during indexing can fail or return incomplete results.

TASK-285 fixed exactly this pattern for `search_files`; the PSI tools were explicitly out of its scope. The reads are safe against data races; the problem is IDE responsiveness.

Expanding sub-agents to these tools (TASK-289.8) is blocked on this fix, because up to ten sub-agents could hold such read actions at once.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A test reproduces the current failure first: a pending write action is blocked for the full duration of a PSI tool search
- [ ] #2 While any of the five tools is searching, a write action (such as typing) is not blocked for the length of the search
- [ ] #3 Each tool still returns the same results as before on an indexed project (existing tests pass)
- [ ] #4 A search started while the IDE is indexing waits for indexing or returns a clear message, instead of a partial result presented as complete
- [ ] #5 A cancelled agent run stops an in-flight PSI search
- [ ] #6 Agent-mode documentation states how PSI tools behave during indexing
<!-- AC:END -->
