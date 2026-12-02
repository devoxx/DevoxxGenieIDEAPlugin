---
id: TASK-289.8
title: Sub-agents can use more read-only code tools, with prompts that describe them
status: To Do
assignee: []
created_date: '2026-11-30T12:56:00Z'
labels:
  - agent
  - sub-agents
  - psi
dependencies:
  - TASK-289.3
  - TASK-303
  - TASK-306
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - src/main/java/com/devoxx/genie/service/agent/tool/ReadOnlyToolProvider.java
  - src/main/java/com/devoxx/genie/service/agent/tool/BuiltInToolProvider.java
  - >-
    src/main/java/com/devoxx/genie/service/agent/tool/BuiltInToolDescriptions.java
  - src/main/java/com/devoxx/genie/service/agent/SubAgentRunner.java
  - docusaurus/docs/features/agent-mode.md
parent_task_id: TASK-289
priority: medium
type: enhancement
ordinal: 55000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (roadmap R3 and R4, step 6 of its proposed split).

Sub-agents started by `parallel_explore` can only use `read_file`, `list_files` and `search_files`. To understand code they fall back on text search, even though the main agent has PSI tools that answer "where is this defined / who calls this" precisely from the IDE index. Giving sub-agents the safe PSI tools should make exploration more accurate; whether it also saves round trips and tokens is a hypothesis to measure, not a given.

Constraints decided in the review:
- Sub-agents get only tools that read code and have no network or process side effects: no `fetch_page`, web search, MCP, Skills or security scans, because sub-agents have no approval layer.
- A tool the user disabled must never reach a sub-agent (delivered by TASK-289.3 for the existing three tools; it must hold for every added tool).
- Java-only PSI tools are offered only when Java support is available in the IDE (issue #1100).
- `semantic_search` stays out by default. Offering it needs both per-project ChromaDB isolation (TASK-305) and an explicit decision that sub-agent queries may be sent to the configured, possibly remote, embedding endpoint.
- The tool set and the prompts change together: the `parallel_explore` description and the sub-agent system/user prompt name the tools sub-agents have. The parent prompt asks for concrete, non-overlapping, self-contained queries; the sub-agent prompt asks for exact paths, symbols and line numbers and to stay in scope. Decide deliberately whether `parallel_explore` stays proactive or becomes opt-in.
- A user-stored description override hides new default text; account for that.

Depends on: TASK-289.3 (disabled-tool filtering in the sub-agent provider), TASK-303 (PSI searches no longer hold the read lock for the whole search; up to ten sub-agents could otherwise freeze typing), TASK-306 (the read-only/approval list covers every PSI tool).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Sub-agents are offered the read-only PSI tools that the main agent has enabled, and no tool with network, process or write side effects
- [ ] #2 A PSI tool disabled in Settings (individually or via the PSI master toggle) is not offered to sub-agents
- [ ] #3 Java-only PSI tools are offered to sub-agents only when Java support is available, and their absence causes no error otherwise
- [ ] #4 semantic_search is not offered to sub-agents by default
- [ ] #5 A test fails if a tool's specification differs between the main agent and sub-agents
- [ ] #6 The parallel_explore description and the sub-agent prompts name exactly the tools sub-agents have, and are updated in the same change
- [ ] #7 Exploration quality and tool-call/token counts are compared before and after on a fixed set of queries, and the result is recorded in the task notes
- [ ] #8 The agent-mode documentation lists the tools sub-agents have, consistently with the code
<!-- AC:END -->
