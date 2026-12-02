---
id: TASK-306
title: Java call-graph PSI tools are auto-approved like the other read-only tools
status: To Do
assignee: []
created_date: '2026-11-30T12:55:00Z'
labels:
  - agent
  - psi
  - approval
dependencies: []
references:
  - >-
    backlog/tasks/task-289 -
    Improve-parallel-sub-agents-based-on-Codex-multi-agent-architecture.md
  - src/main/java/com/devoxx/genie/service/agent/AgentApprovalProvider.java
priority: low
type: bug
ordinal: 53000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by the TASK-289 review (side defect 6).

With "Auto-approve read-only tools" enabled, the agent runs read-only tools without a confirmation dialog. The read-only list in `AgentApprovalProvider` was not updated when TASK-229 added four Java-only PSI tools (`find_callees`, `trace_call_chains`, `calculate_complexity`, `find_dead_code`), so the main agent still asks for approval each time it uses one, although they only read code.

Nothing checks that every read-only built-in tool is in that list, so the next read-only tool can be missed the same way. Settling this is also a prerequisite for giving sub-agents PSI tools (TASK-289.8), since sub-agents have no approval layer.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A test reproduces the current failure first: with auto-approve enabled, each of the four Java call-graph tools asks for approval
- [ ] #2 With auto-approve enabled, the four tools run without an approval dialog
- [ ] #3 With auto-approve disabled, they still ask for approval
- [ ] #4 A test fails if a read-only built-in tool is registered but missing from the auto-approve list
- [ ] #5 The agent-mode documentation's description of the auto-approve setting covers these tools
<!-- AC:END -->
