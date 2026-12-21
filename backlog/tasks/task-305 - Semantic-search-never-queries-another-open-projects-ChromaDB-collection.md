---
id: TASK-305
title: Semantic search never queries another open project's ChromaDB collection
status: To Do
assignee: []
created_date: '2026-11-30T12:55:00Z'
labels:
  - rag
  - threading
dependencies: []
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - src/main/java/com/devoxx/genie/service/chromadb/ChromaEmbeddingService.java
priority: medium
type: bug
ordinal: 52000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (side defect 5, roadmap R3).

`ChromaEmbeddingService` is an application-level service shared by all open projects. Its `init()` runs again on every search and reassigns the active collection in an unsynchronised field. With two projects open and searching at the same time (RAG context injection, the `semantic_search` agent tool, or a future sub-agent), one project's search can run against the other project's collection, returning code from the wrong project to the LLM.

This is also a prerequisite for ever giving sub-agents `semantic_search` (TASK-289.8). It does not settle the separate question of whether sub-agent queries may be sent to a remote embedding endpoint.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A test reproduces the current failure first: two projects searching concurrently can receive results from the other project's collection
- [ ] #2 Concurrent searches from two projects each return results only from their own project's collection
- [ ] #3 Indexing one project while another searches does not redirect either operation to the wrong collection
- [ ] #4 Single-project search and indexing behave as before (existing RAG tests pass)
- [ ] #5 Searching does not reinitialise the ChromaDB connection on every call when nothing has changed
<!-- AC:END -->
