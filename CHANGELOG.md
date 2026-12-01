# Changelog

## v1.20.0 - 2026-12-01

A minor release about **seeing what an agent did**. Opt-in **agent trace recording** saves every agent turn, redacted, with its conversation. A new **agent run view** shows a run as a tree of steps and tool calls with their reasoning, timings and full results, offline and without an account. From there a run can be **saved as JSONL or uploaded to a Hugging Face dataset**, where it opens in the Hub's agent trace viewer. Long agent runs now show **live progress**, a stopped prompt is no longer lost, and `search_files`/`list_files` no longer freeze the IDE.

### Added
- feat(trace): **opt-in agent trace recording with redaction**. With **Record agent traces** on (Settings → DevoxxGenie → Debug, off by default), each agent/MCP turn is stored in a new `trace_events` table in `conversations.db`: the user message, each assistant step (text, reasoning, tool calls, model) and the tool results, matched by tool-call id. `parallel_explore` sub-agent steps are tagged with their sub-agent id. Every string is redacted before it is written: known secret formats, the home directory (`~`) and OS username (`<user>`), and custom regexes from Settings. An optional TruffleHog scan (**Auto** or **Required**) runs off the EDT and either redacts findings or drops the turn. Tool results are truncated at a configurable limit (default 50,000 characters), and trace rows are deleted with their conversation, by clear-all and by the 50 MB cleanup (task-279, #1448)
- feat(trace): **upload agent traces to Hugging Face**. A trace is converted to the Hub's Session Trace (STS) JSONL and committed to a dataset, by default a private `<user>/devoxxgenie-traces`, where it opens in the Hub's agent trace viewer. The token comes from the IDE credential store, `HF_TOKEN` or `hf auth login`; a first-use dialog asks for what's missing. Uploads can ask for confirmation and end with a notification linking to the file. Redaction runs again before upload, and TruffleHog **Required** mode holds back unscanned turns. Conversations without trace rows export as plain user/assistant pairs (task-280, #1449)
- feat(trace): **local agent run view**. Opens a recorded conversation in an editor tab with a summary line (model, turns, steps, tool calls, failures, duration, scan result), a single-line tree of turns, steps, tool calls and nested sub-agents, and a detail pane with a step's text and reasoning or a call's arguments and full result. Calls with the same tool and arguments as an earlier one are marked **⟳ repeated**, and calls that hit the tool-call limit are marked too. Works offline with no Hugging Face token. Conversation history rows get hover icons to view the run, export it, upload it or delete the conversation; they replace the right-click menu, which a macOS secondary click also used to open the conversation behind. The time column now shows a compact relative time ("30m ago") (task-283, #1453)
- feat(trace): **View agent run in the chat toolbar**, plus an **Export** menu in the run view with **Save as .jsonl…** and **Upload to Hugging Face…**. The button is hidden while recording is off and disabled while the conversation has no trace or a response is in flight (also for non-streaming runs and queued prompts). It refreshes on "+" and on history selection, and reopening a run replaces its tab with a fresh snapshot (task-284, #1457)
- feat(chat): **live progress while an agent run is in flight**. A line in the response footer ticks every second with the running tool and its step (n/max), "Waiting for the model · n/max tool calls" between calls, or "Working…", plus the elapsed time. It appears after about 5 s and disappears when the run completes, errors or is stopped. Sub-agent tool events don't change the main agent's count (task-288, #1458)
- feat(models): **Claude Fable 5.2 and Claude Haiku 5.5** for Anthropic and Bedrock. Haiku 5.5 rejects sampling parameters, so temperature is omitted for it; the current Claude models are also in the built-in fallback list used when the remote models.json is unavailable (#1444)

### Fixed
- fix(chat): **a stopped prompt is saved to the conversation history**. Stopping a run never published the conversation event, so the prompt, the partial answer and the agent trace buffered for the turn were lost. `stop()` now saves the run once, with the text streamed so far, on a pooled thread; a late completion or error doesn't save it again (task-286, #1460, #1461)
- fix(agent): **`search_files` and `list_files` no longer freeze the IDE**. They ran their whole walk inside one read action, so the EDT froze waiting for the write lock (18 s on this repository). Each VFS lookup now takes its own short read action and file contents are read without a lock. Both tools also skip folders the IDE excludes or ignores, plus `.intellijPlatform` (task-285, #1454)
- fix(rag): **incremental indexing without duplicate chunks**. Start Indexing re-embedded every file and appended new chunks next to the old ones (in this project's collection 56% of 50,393 chunks were copies). It now skips unchanged files, re-embeds changed and new ones and prunes deleted or newly excluded files. Re-indexing replaces a file's chunks on every path, embedding the new ones before removing the old, so an unreachable embedding server keeps the existing entries. A new **Rebuild Index** button wipes and re-embeds everything, which also cleans up duplicates from earlier versions (#1451)
- fix(chat): **chat tabs keep saving after a detach**. `PromptOutputPanel.removeNotify()` disposed the conversation panel on every Swing detach (hiding or re-docking the tool window, opening Settings during a run), so later turns weren't saved and no trace was written. The panel is now disposed only with its tab (#1450)
- fix(chromadb): the retry interceptor returned an already-closed response after the last failed attempt, surfacing as `IllegalStateException: closed` instead of the real HTTP status; an interrupted backoff now stops retrying (#1450)
- fix(settings): ChromaDB lookups in the Agent Mode settings page run off the EDT
- fix(chat): a run longer than a minute shows its time as `34m 15s` (or `1h 2m 5s`) instead of `2054.6s` (#1459)
- fix(spec): long Backlog.md task titles written as YAML block scalars (`title: >-`) show in the Task List instead of `>-`; plain values continued on the next line and quoted values are parsed correctly too (#1456)

### Documentation
- docs: new **Agent Traces** page (recording, redaction and TruffleHog, the agent run view, JSONL export and Hugging Face upload, with screenshots), linked from Agent Mode and Debug
- docs(blog): announce DevoxxGenie 1.20.0
- docs(tips): a tip about the free Keenable key (100K searches a month) (#1439)

### Dependencies
- build(deps): upgrade langchain4j 1.23.0 → 1.24.1 (beta 1.24.1-beta34), AWS SDK BOM 2.59.1 → 2.59.11, commonmark 0.32.0 → 0.33.0, logback-classic 1.6.7 → 1.6.8, Netty 4.2.20 → 4.2.21, Mockito 5.24.0 → 5.25.0 and the Gradle wrapper 9.9.1 → 9.9.3 (#1440, #1443, #1452, #1462, #1464)

### Contributors
- @stephanj

## v1.19.0 - 2026-11-18

A minor release about web search. **Web search providers now come from one registry**, so `/search`, the agent's `web_search` tool, the chat's Web toggle and Settings all use the same provider and readiness rules. **Keenable** (works without an API key) and **Parallel** join Tavily, and **Google Custom Search is marked as deprecated** ahead of Google's 2027-01-01 shutdown. `/search` answers now list their sources, and the Settings test searches for web search and RAG show readable results.

### Added
- feat(websearch): **one web search provider registry**. `WebSearchProviderRegistry` and `WebSearchService` replace seven copies of the Tavily/Google logic that disagreed (for example, `/search` accepted Tavily with no key). Settings → Web search gets a single **Provider** dropdown, migrated from the old checkboxes. A missing key never sends a request and shows a message naming the provider. Adding a provider takes one enum entry, one definition and one engine, and `everyDefinition_isFullyWired` checks the wiring (task-277.1, #1431)
- feat(websearch): **`/search` answers end with a Sources list** of numbered links to the results the answer used, for every provider. If the provider finds nothing, `/search` says so without calling the LLM. Links in every chat answer now open through IntelliJ's browser support, and only `http`, `https` and `mailto` links open (task-277.2, #1423, #1432)
- feat(websearch): **Keenable as a web search provider**, contributed by @KGKallasmaa. It works without an API key on Keenable's free endpoint (rate-limited per network); a free key switches to the authenticated endpoint with 100K searches per month. The key is dropped on any cross-origin redirect, requests use the IDE's proxy settings, and 429/401/403 errors get specific messages. Also fixes a latent credential-migration bug: a credential without a legacy settings field counted as a failed migration, which would have stopped plaintext keys from ever being wiped (task-277.3, #1428, #1430, #1433)
- feat(websearch): **Parallel as a web search provider** through its REST Search API, with an API key (task-277.5, #1423, #1436)
- feat(settings): **readable Test search results in Settings**. Web search's test used to print raw provider output, Markdown included, into one text box. It now lists each hit by title and site, previews the cleaned-up snippet with the URL as a link, and shows a status line with the provider, result count and time taken, or a clearly styled error. Double-click a result to open it. RAG's **Test semantic search** uses the same component: same rows and chunk preview, and double-clicking a match now opens the file at that chunk (task-277.7, #1437)

### Changed
- feat(websearch): **Google Custom Search is deprecated**. Google has closed its Custom Search JSON API to new customers and discontinues it on January 1, 2027. The Settings dropdown shows it as *Google Custom Search (deprecated)*, listed last, with a warning while it's selected. A failing Google search now explains the shutdown and suggests Keenable or Tavily, instead of showing a raw error. New setups default to no provider (task-277.4, #1428, #1434)

### Fixed
- fix(analytics): web search usage is counted per provider for `/search` and the agent's `web_search` tool; failed or unconfigured searches and Settings test searches are not counted (task-277.6, #1436)
- fix(spec): **Run All To Do lifecycle issues**. Chat memory is now reset per task in the tab that runs it (it used to keep history from earlier tasks). Both Run All actions ask whether to resume In Progress tasks. A task stopped by the agent action limit is set to In Progress with a note saying why, and the batch continues. A task marked Done during the grace period no longer hangs the run (#1424, #1426)
- fix(rag): RAG indexing works for projects whose name has no ASCII letters (e.g. Cyrillic), or is too short or too long for ChromaDB. Valid names are kept unchanged, so existing indexes keep working; other names get an ASCII part plus a hash (#1421, #1427)
- fix(router): the Requesty hint explains how to use the EU endpoint now that router base URLs are editable (#1416)

### Documentation
- docs: LLM providers are grouped like the settings tabs, with a new Routers page; router base URLs and the Routers and Sharding tabs are documented
- docs(websearch): provider choice, Keenable and Parallel setup, the Google deprecation, `/search` sources and the Settings test results; RAG docs gain a "Testing retrieval from Settings" section
- docs(blog): announce DevoxxGenie 1.18.0

### Dependencies
- build(deps): upgrade AWS SDK BOM 2.57.11 → 2.59.1, logback-classic 1.6.6 → 1.6.7 and the Gradle wrapper 9.9.0 → 9.9.1 (#1417, #1422, #1425, #1429)
- build(deps): docusaurus follow-redirects 1.16.1 → 1.16.3 and joi 17.13.8 → 17.13.9 (#1419, #1420)
- ci: skip Claude Code Review on Dependabot PRs, which it refuses to run on (#1418)

### Contributors
- @stephanj
- @KGKallasmaa

## v1.18.0 - 2026-11-12

A minor release about providers. **LLM routers now run on one generic provider with their own Routers settings tab**, and OrcaRouter, UberLLM, Requesty and DemonRoute join OpenRouter. **Local OpenAI-compatible servers get the same treatment**: Nativ, Rapid-MLX, GPT4All, llama.cpp and Jan now share one generic local provider that reads each server's real models and context window. It also fixes support for **IntelliJ IDEA 2026.3**, where the settings pages failed to load.

### Added
- feat(router): **LLM routers through one generic provider, on a new Routers settings tab**. `RouterDefinition`, `RouterRegistry` and a single `RouterChatModelFactory` replace the per-router classes, so a typical OpenAI-compatible router now takes one enum line and one definition. OpenRouter moves onto it, and **Requesty** (contributed by Thibault Jaigu in #1303) and **DemonRoute** (#1340, #1378) are added. The provider tabs become `Local | Cloud Direct | Routers | Sharding | Custom OpenAI`. The Routers tab opens with a privacy warning (routers forward your prompts and code to other providers), and each router has a checkbox controlling whether it appears in the chat's provider list. New routers are off by default and send no affiliate, referral or attribution data. A disabled router or one without a key sends no requests, failed catalog requests back off for 60 s, and a key is only written on Apply when it changed, so an empty keychain read can't delete it. Requesty and DemonRoute were not tested against the live services (#1384, #1386)
- feat(router): **OrcaRouter** as a router at `https://api.orcarouter.ai/v1`. Its catalog also lists image, video, embedding and speech models, so the catalog filter now accepts array fields and keeps only entries whose `endpoint_capabilities` include `chat_completions`. The README and docs describe the Local, Cloud Direct, Routers and Custom OpenAI tabs with a screenshot of each. Its model list was checked against the live service, but its chat requests were not tested (#1291, #1385)
- feat(router): **UberLLM** as a router at `https://api.uberllm.dev/v1`, with display names, context windows and prices read from its `/models` catalog and only text-output models kept (#1401)
- feat(router): **editable base URL per router**, pre-filled with the default. The model catalog and chat requests use the saved URL; a blank field falls back to the default, and only a changed URL is stored, so routers left on the default follow later changes to it. Changing the URL refreshes that router's model list. This makes alternative endpoints usable, such as Requesty's EU router (#1414)
- feat(local): **generic OpenAI-compatible local provider**. `LocalProviderRegistry`, `LocalProviderDefinition` and `OpenAiCompatibleChatModelFactory` share the router catalog parser, so a typical local server needs one enum line and one definition. Nativ moves onto it, and **Rapid-MLX** is added for Apple Silicon (off by default, `http://localhost:8000/v1/`, context from `max_model_len`). Thanks to @raullenchai for the original Rapid-MLX provider (#1404) and for Rapid-MLX itself (#1342, #1405)
- feat(local): **GPT4All on the generic local provider**. Its models now get a context window (8,000 tokens by default, with an optional fallback setting); before they had none. Saved GPT4All and Nativ settings migrate once, keeping a custom URL and a disabled state, and new users start on Ollama when it's available instead of landing on GPT4All (#1408)
- feat(local): **llama.cpp on the generic local provider**. It lists the models `llama-server` actually serves with their real context window (from `meta.n_ctx`, then `meta.n_ctx_train`), instead of a hard-coded `test-model` with an assumed 8k. It also gains streaming chat, "add project to context" and the "is not running" notice. Saved settings migrate once (#1409)
- feat(local): **Jan on the generic local provider**. The compact-JSON request workaround for older Jan versions (#1051) moves with it as a definition flag. Checked against Jan 0.8.8 (#1410)
- feat(ui): **full error text in the chat's error card, with Copy**. Errors over 300 characters used to be cut off before they reached the chat. The card now shortens them on screen with a **Show full error** / **Show less** link, the text is selectable, and a **Copy** button next to Retry copies the whole error (#1411)
- feat(settings): Exo moves to a new **Sharding** tab, which also lists planned distributed-inference options as "Coming soon" (#1405)

### Fixed
- fix: **DevoxxGenie settings load on IntelliJ IDEA 2026.3**. The settings pages stayed on "Loading" with `ClassNotFoundException: org.jdesktop.swingx.JXTitledSeparator`, because 2026.3 no longer gives plugins SwingX. They now use the platform's `TitledSeparator`, and a test keeps SwingX out. Commit automation is registered through an optional `vcs-features.xml`, since 2026.3 moved the VCS check-in API into the bundled Version Control plugin. The Plugin Verifier now also checks 2026.3 (#1412)
- fix: declare support for IntelliJ IDEA 2026.3 (build `263.*`), which disabled the plugin as incompatible (#1388)
- fix(local): **llama.cpp model dropdown, name and a blank chat**. The single-model rule hid llama.cpp's dropdown; local model servers now show it even with one model, while cloud providers and routers still hide a single choice. The provider is now shown as **llama.cpp**, and settings saved under the old name `LLaMA.c++` still load. A streamed reply with no visible text (a thinking model returning only reasoning) re-added the prompt bubble's id, so the chat threw `Key ... was already used` and stayed blank, hiding later prompts too (#1413)
- fix(agent): **file tools reach every module in multi-module projects**. When modules sit side by side with no root module, the file tools only saw the first module and `write_file` could write into the wrong one. File and semantic tools now share the opened folder as their root, and file tools accept absolute paths inside the project (#1316, #1383)
- fix(backlog): milestones added through `backlog_milestone_add` no longer disappear after an IDE restart. They were written to `config.yml` but dropped on the next read (#1391, #1392)
- fix(spec): folded and literal block scalar list items (`- >-`, `- |`) are read as their text instead of the `>-` marker, so a task's references reach the model's `<TaskSpec>` block (#1396)
- fix(spec): text after a blank line inside a block scalar is kept instead of dropped (#1403)
- fix(spec): a dependency listed twice in one task no longer causes a false "circular dependency" error that refused the whole agent loop run (#1394)
- fix(router): UberLLM's key button opens its API key page instead of the sign-up page (#1415)
- fix(docs): Nativ links point at its new website; the Nativ download button on the Local settings tab opened a dead page (#1387)

### Changed
- chore(release): the release build runs twice so the zip bundles the new version in `application.properties`
- chore(skills): merge the `pr` skill into `git-commit-push-pr`, and add a test gate to it and to `close-task-commit-push-pr` (#1407)

### Dependencies
- build(deps): upgrade langchain4j 1.22.0 → 1.23.0 (beta modules 1.22.0-beta32 → 1.23.0-beta33), jsoup 1.23.2 → 1.24.1 and netty 4.2.19 → 4.2.20 (#1389)
- build(deps): upgrade AWS SDK BOM 2.57.8 → 2.57.11 and the Gradle wrapper 9.8.2 → 9.9.0 (#1399)

### Documentation
- docs(agents): fix stale facts in `CLAUDE.md`, `AGENTS.md` and the project skills, and resolve conflicting instructions (#1406)
- docs: document the Routers and Sharding tabs, OrcaRouter, UberLLM, Requesty, DemonRoute and Rapid-MLX, and rename LLaMA.c++ to llama.cpp throughout (#1385, #1401, #1405, #1413)

### Contributors
- @omarmahamid
- @PSA-Team-source
- @raullenchai
- @SamyNassiem
- @stephanj
- @WMK666666

## v1.17.0 - 2026-11-04

A minor release focused on RAG: **embeddings can now run through your enabled LLM providers**, with query/document prefixes and an output dimension, and each index stays bound to the embedding setup that built it. The RAG settings page no longer freezes the IDE while validating, and the RAG and web search settings pages can now run a test query.

### Added
- feat(rag): **embed through enabled LLM providers, with prefixes and output dimension**. A new dropdown above the embedding model offers Ollama, Custom OpenAI, OpenAI, LM Studio and llama.cpp, using the URLs and keys from the LLM settings, and warns when code would leave the machine. New query prefix, document prefix and output dimension fields are available; `nomic-embed-text` gets its prefixes automatically, and prefixes are never stored or shown to the LLM. The index is now bound to provider, model, dimension and document prefix: search and the file watcher keep using the index's setup until a full index runs, and a full index test-embeds before wiping anything. Chunks that fail partway through a run no longer count as indexed. Existing nomic indexes get one **Re-index now** notice per project; nothing re-indexes by itself and search keeps working until then. Measured on this repository, the new nomic prefix default ranks the answer first more often (25% vs 14%) and finds more in the top 10 (82% vs 71%), but finds fewer in the top 5 (54% vs 64%). Truncating to 256 dimensions drops the top 10 to 61%. LM Studio, llama.cpp and OpenAI embedding have not yet been run against real servers (#1381)
- feat(settings): **test query on the RAG page and test search on the web search page**. The RAG settings page searches the project's index the way a prompt does and lists the best matches with their scores; the web search settings page runs a search with the configured provider (Tavily or Google) using the credentials in the form. Both run in the background and show results or errors on the settings page (#1326)
- feat(rag): `./gradlew ragBenchmark` (also `RagCli benchmark`) measures retrieval quality: it indexes this repository in memory with the plugin's own chunker, asks 28 checked-in questions with known answer files, and reports recall@1/5/10, MRR and per-question pass/fail, with optional JSON output. It never touches ChromaDB (#1373)

### Fixed
- fix(rag): **RAG settings validation no longer freezes the IDE**. Each refresh ran all validators three times on the EDT, and opening the panel started two refreshes, so a slow or unreachable service froze the IDE. Validation now runs one at a time on a pooled thread and updates the status rows and Start Indexing from a single result. The indexed projects table no longer calls ChromaDB on the EDT, and `OllamaValidator` has a 5 s read timeout, so a server that accepts the connection and never answers can't hang it. Status rows appear only once every check has finished, so a slow service (Docker can take 30-45 s to time out) holds up the rest (#1382)
- fix(settings): the settings page now shows the installed plugin version. It read the bundled `application.properties`, which the build packages before rewriting it, so every release showed the previous version. The version now comes from the installed plugin descriptor, falling back to `application.properties` only when the descriptor is unavailable (#1374, #1377)
- fix(ui): switching chat tabs no longer jumps to an earlier answer and scrolls back down (#1370, #1371)

### Changed
- refactor(rag): the `RagCli` and `WebSearchCli` developer tools move to the test sources, so they no longer ship inside the plugin; the `ragQuery` and `webSearch` Gradle tasks now use the test runtime classpath (#1326)
- refactor(rag): extract the IDE-independent `RagChunker`, with indexer behaviour pinned by a characterisation test, plus `ProjectScanDefaults`, `EmbeddingProfile` and `ProfiledEmbedder` (#1373)
- chore(task-207): close the GenieBuilder analytics dashboard task; the implementation lives in devoxx/GenieBuilder#336 (#1006)

### Dependencies
- build(deps): upgrade AWS SDK BOM 2.57.4 → 2.57.8, sqlite-jdbc 3.53.4.0 → 3.54.1.0 and commonmark 0.31.0 → 0.32.0 (#1375)

### Documentation
- docs(rag): update the RAG docs for configurable embeddings and add a blog post with screenshots (#1381)

### Contributors
- @MrLesk
- @omarmahamid
- @stephanj

## v1.16.0 - 2026-11-03

A minor release with one experimental headline feature and one long-session fix: **`run_script` ("code mode")** lets the agent batch many tool calls into a single sandboxed JavaScript step, and **"Add Project" context is now sent once, in the system prompt**, instead of being copied into every user message.

### Added
- feat(agent): **`run_script` batches tool calls in one JavaScript step (experimental, opt-in)**. In agent mode every tool call costs a model round trip, and every raw result stays in chat memory. With *Settings → DevoxxGenie → Agent → Built-in Tools → run_script* enabled, the model can instead write a short async JavaScript snippet that calls other tools as `await tools.read_file({ path })`, loops and filters over their results, and returns only what it prints with `text()` / `console.log`. The tool description lists every callable tool as a TypeScript-style signature, and `ALL_TOOLS` exposes the catalog at runtime. Scripts run in a fresh [quickjs4j](https://github.com/roastedroot/quickjs4j) engine (QuickJS compiled to WebAssembly and then to plain Java bytecode, so no native code): no Node.js, `require`, timers, file system or network; output capped at 20,000 characters; memory capped at 128 MiB; a 30 s JavaScript time budget that excludes time spent inside tool calls (such as waiting on an approval); cancelling the prompt stops the script. Every call inside a script goes through the same tool toggles, approval dialogs and activity rows as a direct call. `run_script` itself counts as one call toward *Max tool calls per prompt*, while the calls inside one script are limited by a new *Max tool calls per script* setting (default 100). Its description is editable like the other built-in tools. Off by default; when disabled the agent tool chain is unchanged (#1352, #1353)

### Fixed
- fix(memory): **"Add Project" context is sent once, via the system prompt, instead of being copied into every user message**. The full-project snapshot used to be appended to the text of each prompt and stored in chat memory with it, so after *n* prompts the history carried *n* stale copies of the project. Context windows filled far too early, every copy was re-sent (and billed) on each request, and with a large project the second prompt could fail outright with "prompt too long". The snapshot now lives in a single `<ProjectFilesContext>` section of the system prompt, which is updated in place when the project is added or removed mid-conversation. `prepareMemory` now keeps the system message in sync before every prompt, which also fixes **restored conversations running without a system prompt** (persona, DEVOXXGENIE.md, CLAUDE.md/AGENTS.md and tool instructions were silently lost after restoring from history). OpenAI o1 models, which take no system message, get the section in their per-message `<SystemPrompt>` block; the agent/MCP tool loop passes it through on every request; and CLI/ACP runners receive it once per request in a `<project_context>` block (#1363, #1364)

### Dependencies
- build: add quickjs4j 0.1.1 (~1.2 MB including its WebAssembly runtime); jackson-databind/core move 2.22.1 → 2.22.3 as a result (#1353)

### Documentation
- docs: align the plugin reference guides with the current UI and fill feature coverage gaps (#1367)
- docs: refresh token-cost and context-window examples, and update the pricing comparison (#1368, #1369)
- docs(blog): compare the Matt Pocock and Addy Osmani agent skills, and add settings discovery links (#1366)
- docs(tips): add tips for the v1.15.0 and v1.15.1 features and fixes (#1362)
- docs: document `run_script` in Agent Mode, and announce v1.16.0 with a dedicated `run_script` deep-dive post

### Contributors
- @omarmahamid
- @SamyNassiem
- @stephanj

## v1.15.1 - 2026-10-30

A bug-fix release: the editor selection reaches the LLM on the prompt it was made for, and the agent's `run_command` tool can no longer hang on commands that never exit or wait for input.

### Fixed
- fix(context): **the editor selection is sent on the same turn, and user-attached files no longer vanish**. The selection was attached *after* the attached-file list was collected, so it arrived one prompt late or not at all. It is now attached first. An explicit selection is always sent; *Include currently open file* now only governs whole files. A file with a selection is sent as the full file (marked *for reference only*) followed by a `<SelectedCode lines="X-Y">` block, with a note that "this code / this method" refers to the selection. Auto-attached files are sent in full only up to 8,000 characters or when the setting is on; otherwise the LLM gets the path to read more. Files you attach yourself are always sent in full. Since #942, every prompt also cleared all non-image attachments; now only the previously auto-attached editor file is replaced. *Add snippet* uses the same format (#1320, #1361)
- fix(agent): **`run_command` timeouts fire for long-running and interactive commands**. Output was read until the stream closed and only then was the timeout checked, so commands that don't exit (`npm run dev`, `./gradlew bootRun`, `cmd &`) or that wait for input hung the agent forever. Output is now read on a background thread so the timeout runs while the command is alive; stdin comes from the null device, so commands reading input get end-of-input instead of waiting; child processes are killed on timeout as well as the shell; and if a background child keeps the output open after the shell exits, the output read so far is returned after a 1 s grace period (#1317, #1318)

### Dependencies
- chore(deps): upgrade AWS SDK BOM 2.57.3 → 2.57.4 and logback-classic 1.6.5 → 1.6.6 (#1360)

### Documentation
- docs(blog): announce DevoxxGenie 1.15.0 (#1358)

### Contributors
- @stephanj
- @omarmahamid

## v1.15.0 - 2026-10-28

A community release: most of this version came from contributors outside the core team, including two features a Codex agent wrote live on stage during the Devoxx Belgium 2026 opening keynote. The headlines are **favorite models**, **per-project Scan & Copy settings**, a **`fetch_page` that returns real Markdown**, **Claude 5 model support**, and the move to the **langchain4j 1.20+ MCP client**.

### Added
- feat(chat): **favorite models and less dropdown clutter**. A star next to the model dropdown marks the selected model as a favorite, and a new *Favorites* entry lists the favorites from every provider and switches to the one you choose. Availability is checked in the background, and a favorite whose provider no longer offers that model stays visible but disabled. Favorites are stored as provider + model-name pairs, survive a restart, and can be removed from the LLM settings page (with Apply/Reset). The provider and model dropdowns are also hidden while they hold only one entry and reappear when there is a choice. Written live by a Codex agent during the Devoxx Belgium 2026 keynote (#1077, #1322, #1327)
- feat(settings): **Scan & Copy settings per project**. Included file extensions, excluded folders and files, `.gitignore` handling and the RAG directory exclusions used to be shared by every project. They are now stored per project in the project's workspace file. A project without its own settings starts from a copy of the current global values, so nothing changes until you edit a project. The settings page names the project it edits, and project scanning, *Copy project*, *Add project to prompt*, the token count and RAG indexing all use the settings of the project they run in. Scanner state is now kept per operation, and project-less scanners read the global settings on every call instead of a snapshot taken at construction. Also written live during the keynote (#287, #1329)
- feat(agent): **`fetch_page` returns Markdown and limits what it fetches**. It used to return `Jsoup.parse(body).text()`, which flattened a Docusaurus page into a single line, dropped line breaks from code samples, turned tables into a run of words and lost every link URL. HTML is now converted to Markdown (`HtmlToMarkdown`): headings, fenced code blocks with their language, tables, lists and absolute links are kept, while scripts, styles, `nav`/`aside`/`footer` and hidden elements are dropped, and `main` is used when the page has one. Text, JSON, XML and JS pass through using the declared charset, and binary content is described rather than decoded. The fetch is also bounded: a 10 MB / 60 s cap; same-host redirects only (a cross-host redirect is handed back to the model as a new URL); URLs that are too long, contain credentials, have dot-less hosts, or resolve to loopback/link-local addresses (e.g. `169.254.169.254`) are rejected; and pages are cached for 15 minutes (#1338, #1339)
- feat(models): **Claude 5 family**: Claude Fable 5.1, Opus 5.5, Opus 5, Sonnet 5 and Sonnet 5.5 added to `models.json` for both Anthropic and Bedrock. The Anthropic provider no longer sends `temperature` to Claude models that reject it, using a new shared `ClaudeModels` rule that Bedrock also uses (#1309, #1310, #1312, #1313)

### Fixed
- fix(agent): **the user's task is no longer evicted from memory during a long tool loop**. `MessageWindowChatMemory` evicts the oldest non-system message first, and every tool call adds two messages, so a long agent run could push the original prompt out of the window and keep calling the LLM without it. Sub-agents hit this after only 5 tool calls. A new `TaskPreservingMessageWindowChatMemory` evicts the oldest *finished* tool call and its results instead while the loop is still running, then returns to normal eviction once the final answer arrives. It is used by both `ChatMemoryService` and `SubAgentRunner` (#1307, #1308)
- fix(ollama): **Ollama models show up even when the `/api/show` probe fails**. Three bugs combined to leave the model list empty and report "LLM provider is not running" while `/api/tags` was succeeding. First, "provider running" depended on at least one per-model context probe succeeding. Second, a single model answering `/api/show` with HTTP 200 and an empty body (e.g. `gemma3n:e4b`) threw an NPE that aborted the whole fetch. Third, the probe used the shared retrying HTTP client, so it could take around 90 s per model. Now a successful listing call is enough to mark the provider as running, a failed probe falls back to a 4096-token context, and per-model failures skip only that model. The probe uses a fail-fast client (3 s connect / 5 s read, no retries), and a provider previously found down is re-probed after 15 s instead of staying "not running" for the rest of the session (#1331, #1324)
- fix(bedrock): **Bearer Token auth works, and Claude Opus 4.7+ no longer returns HTTP 400**. In `BEARER_TOKEN` mode the AWS SDK still picked SigV4, because it comes first in Bedrock's auth-scheme list, and failed with *"Unable to load credentials from any of the providers in the chain"*. `httpBearerAuth` is now forced on the runtime, async-runtime and control-plane clients. Separately, `temperature` is no longer sent to Opus 4.7/4.8, Opus 5/5.5, Sonnet 5, Fable and Mythos, which reject it (#1305, #1306)
- fix(ui): **answer bubbles no longer keep empty space after a resize** (#1332, #1333)
- fix(cli/acp): **attached images reach CLI and ACP runners, and follow-up prompts keep working afterwards**. Images were silently dropped because runners only receive plain text. History replay also called `UserMessage.singleText()`, which throws on the multimodal message an image turn leaves in memory, so every prompt after an image failed (#1280, #1282, #1284)

### Changed
- feat(mcp): **migrated to the langchain4j 1.20 MCP client**. langchain4j 1.19 removed the legacy 2024-11-05 HTTP+SSE transport with no replacement, so the earlier 1.18.1 pin is gone. Instead, `HTTP_SSE` is now a legacy alias for `HTTP` (Streamable HTTP with the subsidiary SSE channel), so existing configurations still load and are re-saved as HTTP when edited, and new servers choose STDIO or HTTP. **SSE-only MCP servers (#1151) are no longer supported.** The protocol version is no longer pinned: the client auto-detects 2026-07-28 and falls back to 2025-11-25, with detection bounded by your configured timeout. *Test Connection* in settings now goes through the same transport builders as real execution (#1298, #1301)
- refactor(mcp): stop using the `McpLogMessage` JsonNode API that langchain4j 1.20 deprecated. As a side effect, object and array log payloads now show as JSON text instead of an empty string (#1350)
- chore: remove a JVM crash log that was committed by accident and ignore `*.log` files (#1319)

### Tests
- fix(test): **platform fixtures are disposed, stopping a nested temp-dir leak**. JUnit 5 and `MockitoJUnitRunner` never call `LightPlatformTestCase.tearDown()`, so about 45 platform tests leaked their fixture and nested every later test's temp dir one level deeper, until `setUp()` failed with *"File name too long"*. This caused three order-dependent failures (e.g. `BedrockModelFactoryTest`, `OpenRouterChatModelFactoryTest`). `tearDown()` is now an EDT-wrapped `@AfterEach`, skipped when `setUp()` never ran (#1357)

### Documentation
- docs: add the Groma architecture map (`groma/`: actors, externals, flows, containers and components) and Groma agent instructions in `AGENTS.md`/`CLAUDE.md` (#1335)

### Dependencies
- chore(deps): upgrade langchain4j 1.18.1 → 1.20.0 → **1.22.0**, AWS SDK BOM 2.54.16 → 2.55.1, commonmark 0.30.0 → 0.31.0, Netty 4.2.17 → 4.2.19.Final, Logback 1.6.3 → 1.6.5, Mockito 5.23.0 → 5.24.0, mockwebserver 5.5.0 → 5.5.1, jsoup 1.23.1 → 1.23.2, sqlite-jdbc 3.53.2.1 → 3.53.4.0, Lombok 1.18.46 → 1.18.48, Kotlin plugins 2.4.10 → 2.4.21 and Gradle wrapper 9.6.1 → 9.8.2 (#1298, #1302, #1351)
- chore(deps): bump docs toolchain: body-parser 1.20.6 → 1.20.9, brace-expansion 1.1.18 → 1.1.21, browserslist 4.28.6 → 4.28.9, colord 2.9.3 → 2.10.0, compression 1.8.1 → 1.8.2, fast-uri 3.1.5 → 3.1.9, follow-redirects 1.16.0 → 1.16.1, image-size 2.0.2 → 2.0.4, joi 17.13.3 → 17.13.8, js-yaml 4.3.1 → 4.3.2, launch-editor 2.14.1 → 2.14.2, proxy-addr 2.0.7 → 2.0.8, qs 6.15.2 → 6.15.4, shell-quote 1.10.0 → 1.12.0, source-map-js 1.2.1 → 1.2.2, plus baseline-browser-mapping, http-proxy-middleware, postcss-selector-parser and svgo (#1287, #1290, #1292–#1295, #1297, #1299, #1304, #1336, #1341, #1343–#1349, #1354–#1356)

### Contributors
- @omarmahamid
- @MrLesk
- @SamyNassiem
- @dliubarskyi
- @stephanj

## v1.14.2 - 2026-08-26

A patch release for one freeze: the Activity Log tool window could lock up the IDE after a busy agent or MCP session, and the cost was paid by every window in the IDE, not just the log.

### Fixed
- fix(ui): **the Activity Log no longer freezes the IDE under sustained MCP and agent traffic**. The panel's `JList` was deliberately variable-height so multi-line tool output could grow its row, and each row's text was set as Swing HTML. Both decisions compound: a variable-height list has no cached row geometry, so Swing re-measures *every retained row* on each model change, and `JLabel` reparses its HTML on **both** `setText` and `setForeground` — which `DefaultListCellRenderer` calls for each cell, each pass. With 1,000 retained entries, some of them multi-megabyte MCP responses, a single new log line meant a full HTML re-layout of the whole backlog on the EDT; entries also arrived one `addElement`/`remove` at a time, each firing its own model event and its own layout pass, and `scrollToBottom` called `ensureIndexIsVisible`, which forces exactly the variable-row layout being avoided. Under a busy agent run that added up to tens of seconds of frozen EDT — the whole IDE, since it is one thread. Rows are now **fixed-height (24px) and single-line**: `formatForListRow` collapses a payload into a bounded 500-character preview with `↵` markers where line breaks were, and stops scanning as soon as the preview is full, so a multi-megabyte response is never copied merely to paint one row. The renderer sets plain text instead of HTML, a new `ActivityLogListModel` coalesces retention trimming and filter changes into **one** bulk event per update (`appendAllAndRemoveFirst`, `replaceAll`, `removeFirst`) instead of one per entry, and scrolling moves the scrollbar directly and **only when you are already at the bottom** — `isFollowingTail` leaves the view alone if you have scrolled up to read something, where before every new entry yanked you back to the tail. The pending-log timer is now a single reusable non-repeating `Timer` started on the EDT rather than a fresh one per batch, and it is stopped on dispose alongside a `disposed` guard so queued `invokeLater` work cannot touch a closed panel. Two user-visible changes come with this: **rows are single-line previews rather than growing multi-line blocks**, and **default retention drops from 1,000 to 250 entries** — the complete, untruncated payload is still one copy or double-click away, in the editor view. A new `AgentMcpLogPanelPerformanceTest` covers large payloads, pruning arithmetic under an active filter, and the tail-follow decision (task-260, #1279)

### Contributors
- @stephanj

## v1.14.1 - 2026-08-25

A patch release for one crash: a single fenced code block could stop the whole chat panel from rendering, and nothing about the failure pointed at the code block.

### Fixed
- fix(ui): **a code block containing an unmatched comment terminator no longer kills the conversation panel**. A reply whose fenced code contained a `*/` before the first `/*` — an LLM streaming a Javadoc excerpt, or showing a diff hunk that starts inside a comment — took the entire Compose panel down with `IllegalArgumentException: Reversed range is not supported`, not just the offending block. The cause is upstream in `dev.snipme:highlights`, whose `MultilineCommentLocator` pairs the Nth `/*` index with the Nth `*/` index **positionally**, never checking that the end follows the start: for text like `*/ /* */` it emits a highlight location of `(3, 2)`. `multiplatform-markdown-renderer` passed that straight to `AnnotatedString.Builder.addStyle`, which rejects a reversed range — and it threw from a `produceState` coroutine on `Dispatchers.Default` where nothing caught it, tearing down the Compose **frame clock** and with it every message on screen. Neither library could be upgraded out of the problem: both are pinned to the IntelliJ 253 Compose/Skiko toolchain for the ABI and classloader reasons documented in `build.gradle.kts`. A new `SafeHighlightedCode` reimplements the two highlighted-code composables on the renderer's public `MarkdownCodeFence`/`MarkdownCodeBlock`/`MarkdownCodeBackground` building blocks, clamping every highlight location into `[0, code.length]`, dropping whatever is left with `end <= start`, and falling back to **unstyled but intact** code on any `Throwable` (rethrowing `CancellationException` so `produceState` disposal still works) — so a future locator defect costs one code block its colours instead of the panel. Both the AI and user bubbles route through it. Eight regression tests cover it, including a characterization test that pins the upstream defect so a future dependency bump that fixes it fails loudly, and one asserting the *unguarded* path still throws the reported exception (task-258, #1277)

### Changed
- refactor(ui): **syntax highlights are built per code block**. `Highlights.Builder` is a data class with `var` fields — `code(...)` mutates it in place and `build()` snapshots whatever the fields hold at that instant — and the user bubble handed **one** builder to every code block in a message. Since each block highlights in its own `produceState` coroutine on `Dispatchers.Default`, two blocks could interleave and one could be styled with offsets computed from the other block's text; after the fix above those offsets are clamped away rather than fatal, so the visible effect was mis-colouring. The mutable builder no longer crosses a block boundary: the composables take an immutable `SyntaxTheme`, and a new `computeHighlights(code, language, theme)` constructs a builder per call that never escapes, making the isolation structural rather than a matter of discipline. It also drops builder allocation from composition entirely — one is created only when `produceState`'s `code` key changes, which is stricter than wrapping the old builder in `remember`. Pinned by a deterministic characterization of the interleaving plus a 200-iteration concurrency test, itself mutation-tested: reintroducing a shared builder makes it fail (task-259, #1278)

### Dependencies
- chore(deps): bump docs toolchain — brace-expansion 1.1.13 → 1.1.18 (#1275)

### Contributors
- @stephanj

## v1.14.0 - 2026-08-24

The headline is **editing what your tools tell the model**: the descriptions the agent reads when choosing a built-in tool are no longer compiled-in string literals — you can rewrite any of them from Settings.

### Added
- feat(agent): **user-editable built-in tool descriptions**. An agent picks a tool almost entirely from that tool's description, but those descriptions were string literals compiled into the plugin — you could switch a tool *off* via `disabledAgentTools`, yet say nothing about the tools that remained. A new `BuiltInToolDescriptions` catalog is the single source of truth for the LLM-facing text of the 20 tools `BuiltInToolProvider`/`ReadOnlyToolProvider` register inline (8 core, 9 PSI, `run_tests`, `parallel_explore`, `web_search`), and `effective(name)` returns your override when set and non-blank, otherwise the shipped default. The Agent settings panel gains a **pencil button per tool** opening an editor dialog with *Reset to Default*, a *custom description* marker on edited tools, and a **row tooltip showing the exact text sent to the model** — the short label beside each checkbox never was that text. Edits stay pending until Apply, honour `isModified`/`apply`/`reset`, and take effect from the next prompt with no IDE restart. Overrides resolve **inside the catalog** rather than in a `ToolProvider` decorator, which keeps MCP and Skills tools untouched by construction — their descriptions are their provider's contract — and also reaches `ReadOnlyToolProvider`, so `parallel_explore` sub-agents see the same text as the main agent; backlog and security-scan tools are excluded, having separate spec classes and no per-tool settings row. **Only tools you actually edit are stored**, so anything you leave alone keeps tracking the shipped wording and picks up improvements in future releases. Settings access is guarded and falls back to the default whenever no `Application` is available, so tool registration can never fail because of this. One consequence worth knowing before you rewrite a description to redirect work to the shell: `run_command` is **not** on `AgentApprovalProvider.READ_ONLY_TOOLS`, so routing file reads through it turns previously auto-approved reads into approval prompts (task-257, #1274)

### Fixed
- fix(mcp): **keep the SSE transport working — langchain4j held at 1.18.1**. Dependabot bumped langchain4j 1.18.1 → 1.19.0, which stopped the build compiling: upstream's *"MCP client according to 2026-07-28"* (langchain4j PR #5881) **removed the legacy SSE transport `HttpMcpTransport` outright**, and both `MCPExecutionService` and `HttpSseTransportPanel` depend on it. The obvious migration is a trap — upstream's new auto-detection negotiates only 2026-07-28 against 2025-11-25, *both* Streamable HTTP and both POSTing to a single URL, so the 2024-11-05 HTTP+SSE transport has no replacement at all. `StreamableHttpMcpTransport` does open a `GET text/event-stream` stream, but only as the optional `subsidiaryChannel` for the legacy protocol, never as the primary channel, and `initialize` is still a POST. Swapping `HTTP_SSE` over to it compiles cleanly and silently reintroduces **#1151**: SSE-only endpoints such as the JetBrains IDE MCP server on `http://127.0.0.1:64342/sse` answer that POST with **HTTP 405**. langchain4j is therefore pinned to 1.18.1/1.18.1-beta28 with an explanatory comment until upstream restores an SSE transport. Transport construction moves into package-private `buildHttpSseTransport`/`buildStreamableHttpTransport` so the choice is unit-testable, and four new regression tests pin it — verified by mutation, since swapping `HTTP_SSE` to the streamable transport turns three of them red while the HTTP-path test correctly stays green (#1151, #1273)

### Documentation
- docs(agent): new *Editing a Tool's Description* section in the Agent Mode guide, plus a blog post built around the verified end-to-end example — unchecking `read_file` and appending *"Use the sed command for reading parts of a source file"* to `run_command`, after which the agent reads files with `sed` and needs no per-prompt reminders (#1274)

### Dependencies
- chore(deps): upgrade AWS SDK BOM 2.50.3 → 2.53.1, commonmark 0.29.0 → 0.30.0, Netty 4.2.16 → 4.2.17.Final, Logback 1.6.1 → 1.6.3, JUnit 6.1.2 → 6.1.3 (api, engine, params, platform-launcher) and mockwebserver 5.4.0 → 5.5.0 (#1273)
- chore(deps): **langchain4j deliberately held at 1.18.1** and the **Gradle wrapper at 9.6.1** — see the Fixed entry above for langchain4j; Gradle 9.7.0 fails `instrumentCode` with `NoSuchMethodError` on `org.jetbrains.org.objectweb.asm.ClassReader` under IntelliJ Platform Gradle Plugin 2.13.1 (#1273)
- chore(deps): bump docs toolchain — postcss 8.5.20 → 8.5.26 (#1269)

### Contributors
- @stephanj

## v1.13.0 - 2026-08-11

The headline is **reviewing what the agent changed**: a real diff in the write-approval dialog before a file is touched, and a changed-files list with per-file diffs under the answer after a run finishes — so there is a diff to review whether or not you approve writes manually.

### Added
- feat(agent): **review agent file changes with diffs**. Two complementary answers to a long-standing gap (the Git Diff/Merge view was removed back in 0.4.x and never replaced). **Before the write**, the approval dialog for `edit_file`/`write_file` now renders IntelliJ's diff viewer — current vs. proposed, syntax-highlighted — instead of dumping the raw JSON tool arguments; `AgentDiffPreviewFactory` mirrors the executors' own file resolution and replacement logic, including `replace_all` and the LF normalization from #1144, so the preview cannot disagree with what actually gets written, and tools with no previewable file change (`run_command`, MCP tools) keep the existing arguments view. **After the run**, a finished agent run lists the files it changed under its chat response with `+N/-M` counts, each row opening an IDE diff of the file as it was before the run against its current state — this is the path that matters for most setups, since the approval dialog only appears when writes are approved manually. Controlled by *Settings → Agent → "Show changed files with diffs after an agent run"*, **on by default**. `AgentFileChangeTracker` snapshots content on the first write to each file per run, so a file edited five times shows one cumulative diff rather than five; snapshots are retained for the last 20 runs and capped at 1MB per file, and every tracker call site degrades silently because the review is a convenience that must never stop the agent from working. Both the streaming and non-streaming completion paths drain onto the finished message. Known limitations: a **cancelled** run shows no review section (the files were still changed, but the completion hook never fires), and the **CLI and ACP runners are not covered** since their edits do not go through the `edit_file`/`write_file` executors (#705, #1270)

### Documentation
- docs(agent): new *Reviewing What the Agent Changed* and *Reviewing Before a Write Happens* sections in the Agent Mode guide, plus the two approval settings added to its settings table — previously referenced but never documented — and a blog post announcing the feature with screenshots of both the approval dialog and the post-run list. Also removes the stale **Git Diff/Merge** references that still advertised the removed 0.4.x feature as current in `README.md`, the introduction, the chat-interface feature toggles and the `plugin.xml` description; the historical changelog entry recording the removal is left intact (#1270)
- docs: new **Success Stories** page collecting how people actually use DevoxxGenie, linked from the site footer and the README, alongside a blog post inviting users to share theirs (#1265, #1266)
- docs(blog): add tool window screenshots to the Personas post, so the v1.12.0 announcement shows the dropdown and persona selection rather than describing them (#1264)

### Dependencies
- chore(deps): bump docs toolchain — js-yaml 4.3.0 → 4.3.1 (#1268)

### Contributors
- @stephanj

## v1.12.0 - 2026-08-09

The headline is **Personas**: named system prompts you pick from a dropdown in the tool window, so each role gets a clean prompt instead of one system prompt full of conditionals. Alongside that, agent mode works again on Cloudflare Workers AI models, and the landing-page stats finally refresh on every deploy.

### Added
- feat(personas): **Personas — named system prompts with a tool window dropdown**. Selecting a persona *replaces* the system prompt for the conversation (it is not appended), so a Reviewer prompt is a reviewer prompt rather than your developer prompt with a review paragraph bolted on. Ships with four built-ins — **Developer** (your existing system prompt, unchanged and still the default), **Reviewer**, **Architect** and **Test Engineer** — and you can add, edit, remove or restore your own from a new Personas table in the prompt settings. The dropdown sits below the model selector and is only shown when "Show personas" is enabled; the selection is **per tab** and runtime-only, so every tab starts on the default persona after an IDE restart. `ChatMemoryManager.buildAugmentedSystemPrompt` resolves the active persona as the base system prompt, and changes broadcast on a new `PERSONAS_CHANGED_TOPIC`. A persona change applies to **new** conversations — an ongoing conversation keeps the persona it started with, since swapping the system prompt mid-conversation reliably confuses a model that has been answering as someone else (#1260)

### Fixed
- fix(cloudflare): **agent tool calls no longer rejected by the Workers AI schema**. Agent mode was broken on every `workers-ai/*` model: Workers AI's native message schema requires each message to carry a *string* `content`, but langchain4j builds the assistant message as `AssistantMessage.content(aiMessage.text())` and `text()` is `null` when the model returned only tool calls — so Jackson dropped the field entirely. Valid OpenAI, but exactly the reported `required properties at '/messages/11' are 'role,content'`, and the reason the first round trip succeeded while the one replaying the tool call 400'd. A new `CloudflareCompatRequestNormalizer` fills in an empty string and flattens text-only content arrays (arrays holding images are left alone so vision models keep working), applied through `CloudflareCompatHttpClient` on both the blocking and streaming paths — `.httpClientBuilder()` is the only seam langchain4j offers for touching the serialised request. Scoped to `workers-ai/*` ids, so other providers behind the same gateway are handed on byte for byte. The error was also unreadable: `ProviderErrorTranslator` only recognised the `AiGatewayError` envelope, so the `AiError` body from this failure — schema validation dump and all — landed raw in the chat; internal code 5006 now translates to actionable guidance (#1256, #1262)
- fix(cloudflare): **route bare Workers AI model ids** — the `/compat` endpoint addresses models as `provider/model`, but users copy Workers AI ids from the Cloudflare dashboard in their bare `@cf/...` form, which the gateway rejects with `400 AiGatewayError` code 2008 ("Invalid provider") because `@cf` is parsed as the provider segment; ids with no prefix at all (e.g. `kimi-k2.6`) fail as unroutable with code 2005. `CloudflareModelName.normalize()` now deterministically prefixes `@cf/...` ids with `workers-ai/` (that namespace is unambiguous) and never guesses a provider for other bare ids, applied on the chat and streaming paths and to the dropdown's model override. Code 2008 and unroutable-id errors now explain the `provider/model` format and the `/compat` URL requirement, with a matching hint under the Cloudflare Model setting and a "Model naming" docs section (#1254, #1255)
- fix(docs): **landing-page stats never refreshed** — every deploy since the stats band landed logged `[genie-stats] … unavailable (responded 403)` and silently baked the hardcoded fallback figures into the page, so the active-user and download numbers never moved. The GitHub-stars fetch in the same builds succeeded, pinning the 403 on devoxx.com's WAF rejecting Node's default `User-Agent: node` rather than on runner egress. All genie-stats fetches now send an explicit User-Agent, the download count comes from the JetBrains Marketplace public API (the authoritative source, no bot wall) with devoxx.com and the baked-in figure as fallbacks, and any fallback emits a GitHub Actions `::warning::` annotation so a stale stats band shows up in the run summary instead of being buried in a green build's log (#1258)

### Changed
- feat(docs): the landing-page stats band is **live** rather than hardcoded — a build-time Docusaurus plugin (`genie-stats`) reads the active-user and download figures from devoxx.com's GA4 + Marketplace-backed endpoint and publishes them as global data. Fetching at build time keeps the numbers in the static markup for crawlers, avoids a loading flash and sidesteps CORS (the endpoint sends no `Access-Control-Allow-Origin`). Every upstream failure mode falls back to baked-in figures rather than failing the build or rendering `NaN`, and `deploy-docs.yml` gains a cron plus `workflow_dispatch` since a rebuild is now what refreshes the figures (#1252)
- feat(docs): add a **GitHub Stars** card to the stats band, fetched from the GitHub API in the same build-time plugin, and move the docs deploy cron from weekly to daily so the count stays fresh. The GitHub and devoxx.com fetches run in parallel and fail independently to their own fallbacks, so one upstream being down never blanks the other (#1253)

### Documentation
- docs(tips): five new tips covering the mid-task queue/steer feature from v1.11.0 — Enter queues a message as the next prompt, **Steer** injects it into the running agent loop, submit becomes **Stop** while a task runs, queued prompts each get their own answer in order, and stopping a run discards them. Added to the live tips feed and to `TipService.FALLBACK_TIPS`, so cold-start installs see them before the first remote fetch (#1241, #1250)

### Tests
- fix(test): dispose the platform fixture in the two chat-model factory tests. `LocalChatModelFactoryTest` and `OpenRouterChatModelFactoryTest` were the only `BasePlatformTestCase` subclasses without a `tearDown`, so their fixture was never disposed — and `BasePlatformTestCase` points `java.io.tmpdir` at the temp directory it creates. With the redirect never undone, each following test nested its temp directory inside the previous one (~40 characters deeper each time) until the path crossed the OS limit and `setUp()` died with a `FileSystemException`, which is why three `LocalChatModelFactoryTest` methods failed on a full suite run but passed in isolation (#1261)

### Dependencies
- chore(deps): upgrade Langchain4J 1.18.0 → 1.18.1 (beta modules 1.18.0-beta28 → 1.18.1-beta28), AWS SDK 2.49.5 → 2.50.3 and jsoup 1.22.2 → 1.23.1 (#1257)
- chore(deps): bump docs toolchain — fast-uri 3.1.4 → 3.1.5 (security) (#1259)

### Contributors
- @stephanj

## v1.11.0 - 2026-07-29

The headline is **mid-task interaction**: the prompt input no longer locks up while a task runs — you can queue follow-up messages or steer the running agent loop. Streamed agent tool activity is visible again, and Custom OpenAI gateways that reject `top_p` are unblocked.

### Added
- feat(prompt): **queue and steer prompts while a task is running** — the prompt input stays enabled during a run. New messages are **queued** by default (FIFO, one per run, each executed as its own prompt with its own answer once the current run finishes), while **steering** is an explicit action that injects your message into the running agent loop's next round trip through a langchain4j `chatRequestTransformer`. Injection always happens *after* completed tool results so no dangling `tool_use` block is ever left behind, the steered message is persisted in chat memory, and it's framed so the model applies the correction while still completing the original request. While a run is active the submit button becomes **Stop** and **Queue** (clock icon; Enter does the same) and **Steer** (paper plane) buttons appear with explanatory tooltips. Steered messages render via freeze-and-split — streamed content freezes in place, your bubble follows, and output continues in a new area below; queued bubbles appear immediately and are swapped for the real prompt bubble when their turn starts; pressing Stop discards pending messages and their bubbles. New `service/prompt/steering/` package (`SteeringMessageQueue`, `SteeringMessageInjector`, `PendingPromptQueue`) wired into both the streaming and non-streaming execution paths, with 60+ new tests including round-trip injection verified against real langchain4j 1.18.0 (#1241, #1245, task-255)

### Fixed
- fix(agent): **show agent tool activity during streaming** — activity updates were being delivered off the EDT, so tool calls made during a streamed response never surfaced in the UI. Updates are now dispatched on the IntelliJ EDT, and queued activity belonging to an earlier prompt generation is dropped rather than rendered against the wrong response. Adds streaming, RAW-filtering and prompt-switch regression coverage (#1235)
- fix(custom-openai): **add a setting to omit `top_p` from requests** — some OpenAI-compatible endpoints and gateways (e.g. LiteLLM) reject `top_p` outright with `400 "Unsupported parameter: 'top_p' is not supported with this model."`, breaking every prompt against that endpoint — the same class of failure as `max_tokens` in #1225. A new **"Omit top_p"** checkbox under Settings → LLM Providers → Custom OpenAI leaves the parameter out of the request entirely on both the blocking and streaming paths (it's the parameter's *presence*, not its value, that servers reject); temperature keeps travelling. Off by default, and the model name is deliberately not sniffed since gateways expose arbitrary aliases no naming pattern can classify (#1240, #1244)

### Changed
- ci: stop link-checking Docusaurus images against the live site — lychee ran with `--base-url https://genie.devoxx.com`, so `/img/Foo.png` was fetched over HTTP against the deployed site. Because the link check and the docs deploy fire on the same push, every PR that added an image failed with false 404s until the deploy landed. No coverage is lost: the Docusaurus build already hard-errors on a markdown image with no matching file under `static/`, and that runs on every PR. Also adds `.lychee.toml` and the workflow itself to the `paths:` filter so changes to the link checker's own config re-run it (#1248)

### Documentation
- docs: new blog post announcing first-class **Nativ** support (the MIT-licensed local MLX inference engine for Apple Silicon shipped in v1.10.1), with screenshots of agent mode running against a Nativ-served Qwen3.6-27B on an M4 Max, plus setup notes, the port-8080 conflict with Llama.c++ and the Nativ Fallback Context setting. Landing-page and README stats refreshed to 112,000+ active users / 82,800 downloads (#1246)
- docs: mention **Nativ** in every docs page that enumerates the local providers — LLM providers overview and comparison table, local quick-start, introduction feature bullet, FAQ (visible list and JSON-LD answer), homepage feature card and site keyword meta (#1247)

### Dependencies
- chore(deps): upgrade AWS SDK 2.49.2 → 2.49.5 and Logback 1.6.0 → 1.6.1 (#1242)
- chore(deps): bump docs toolchain — body-parser 1.20.5 → 1.20.6 (security), shell-quote 1.8.4 → 1.10.0, fast-uri 3.1.2 → 3.1.4, webpack-dev-server 5.2.5 → 5.2.6 (#1236, #1237, #1239, #1243)

### Contributors
- @stephanj

## v1.10.1 - 2026-07-24

A local-provider and settings-usability release: **Nativ** joins the local providers, the LLM Providers settings page is split into tabs, and reasoning-model requests through Custom OpenAI gateways no longer fail on an unsupported token field.

### Added
- feat(llm): add **Nativ** as a local LLM provider — an MIT-licensed macOS app running MLX models on Apple Silicon behind an OpenAI-compatible server, wired into the model dropdown, agent/sub-agent provider selection and the settings UI. Nativ's `GET /v1/models` returns the bare OpenAI shape (ids are Hugging Face repo ids) with **no context-length field**, so the provider ships dedicated DTOs, strips the org prefix for display (`mlx-community/Qwen2.5-Coder-7B-Instruct-4bit` → `Qwen2.5-Coder-7B-Instruct-4bit`) and adds a configurable "Nativ Fallback Context" setting (default 8K) mirroring the existing LMStudio fallback. **Disabled by default on purpose:** Nativ listens on port `8080`, the same port Llama.c++ uses and Llama.c++ is enabled out of the box, so auto-enabling both would make one provider silently list the other's models — the settings hint, README and docs all call this out (#1234)
- feat(welcome): the **Explore Features** section on the welcome screen now renders expanded by default, so the feature chip grid is immediately discoverable instead of hidden behind a click. It stays collapsible and the choice is persisted via a new application-level `welcomeFeaturesExpanded` setting, so a collapse survives an IDE restart rather than resetting on every recomposition; existing settings files without the key deserialize as expanded (#1222)

### Fixed
- fix(customopenai): send **`max_completion_tokens`** instead of `max_tokens` for reasoning models — reasoning-family models (o1/o3/GPT-5) and gateways fronting them reject the legacy field outright (`Unsupported parameter: 'max_tokens' is not supported with this model`), which broke `gpt-chat-latest` on a LiteLLM endpoint while `gpt-4o` and `gpt-4.1` on the same endpoint kept working. `CustomOpenAIChatModelFactory.createChatModel()` called `.maxTokens(...)` unconditionally; a new **Custom OpenAI max_completion_tokens** setting (off by default) switches the builder over, and exactly one of the two fields is ever sent since the mere presence of the legacy field is what the model rejects. The model name is deliberately *not* sniffed — gateways expose arbitrary aliases that no naming pattern can classify — so this is an explicit setting rather than a heuristic. Streaming mode was never affected (it sets no token cap at all) (#1225, #1231)

### Changed
- refactor(ui): split the **LLM Providers** settings page into **Local / Cloud / Custom OpenAI** tabs, so the ever-growing provider list is navigable instead of one long scroll. Originally PR #1232, which was opened against `fix/issue-1225` rather than `master` and stranded on a dead branch after that base was squash-merged; re-landed as an identical cherry-pick (#1232, #1233)
- feat(settings): default **"include current open file"** to `false` — new installs no longer add the file open in the editor to the prompt context automatically. Existing users keep their persisted preference (#1221)
- ci: exclude the Cloudflare dashboard and Mistral console from the lychee link check (both reject automated requests), and fix `.lychee.toml` `include_fragments` for lychee 0.24.2 (#1227)

### Documentation
- docs: broaden the landing page and README from "IntelliJ IDEA" to all JetBrains IDEs, including the SEO keyword list, since the plugin runs on the whole IDE family (#1229)
- docs: promote the usage stats on the landing page and README to 107,000+ active users and 80k downloads, dated "As of July 2026" (#1226)

### Dependencies
- chore(deps): upgrade Langchain4J 1.17.2 → 1.18.0 (beta modules 1.17.2-beta27 → 1.18.0-beta28), AWS SDK 2.48.1 → 2.49.2, Logback 1.5.38 → 1.6.0 and sqlite-jdbc 3.53.2.0 → 3.53.2.1 (#1228, #1230)

### Contributors
- @stephanj

## v1.10.0 - 2026-07-19

Two headline features: a first-class **Cloudflare AI Gateway** provider, and a **command blacklist** that stops the agent silently running destructive shell commands when auto-approve is on.

### Added
- feat(cloudflare): add **Cloudflare AI Gateway** as a first-class cloud provider, targeting the OpenAI-compatible `/compat` endpoint. Previously the gateway could only be reached by hand-configuring the generic Custom OpenAI provider and assembling the URL yourself (the source of the #1210 confusion). Single-token BYOK auth (one Cloudflare API token as `Authorization: Bearer`; downstream provider keys stay in the Cloudflare dashboard), the base URL is assembled from Account ID + Gateway name so users never type raw URLs, and models are auto-discovered from `/compat/models` with a manual `provider/model` override that skips discovery. Note that `/compat/models` reports neither context length nor pricing, so the plugin assumes 128K and shows no cost estimate (#1211, #1217)
- feat(cloudflare): translate opaque `AiGatewayError` responses into actionable guidance — Cloudflare's raw JSON (e.g. code 2005 for an unroutable model) is rewritten by a new `ProviderErrorTranslator` into a message naming the model, the code and what to do about it, wired through `PromptErrorHandler` so both the toast and the inline chat card benefit. Unrecognised errors pass through unchanged (#1211, #1217)
- feat(agent): add a **`run_command` blacklist** with ask/block enforcement — destructive commands like `git reset --hard` could previously execute silently when write approvals were auto-approved, which cost the issue reporter an hour of uncommitted work. Every command is now matched against a configurable blacklist *before* the auto-approve short-circuit; on a match DevoxxGenie either forces the approval dialog (default — showing the matched pattern in red and hiding "Don't ask again", which wouldn't bypass the blacklist anyway) or blocks the command outright and tells the LLM not to retry variations. Matching is token-based and case-insensitive, so it catches compound commands (`cd x && git reset --hard`) and reordered/combined short flags (`rm -fr`, `-rfv`) and supports `*` wildcards, while avoiding substring false positives. Defaults: `git reset --hard`, `git clean -f`, `git push --force`, `git push -f`, `rm -rf` (#1209, #1218)
- feat(analytics): track twelve additional opt-in enablement signals — thinking, MCP/agent/raw-request debug logging, web search agent tool, RAG query expansion, parallel explore, PSI tools, security scan, spec browser, event automation and inline completion. All are enablement-only booleans read from `DevoxxGenieStateService`; no user content is ever read, and each new id is added to the closed `feature_id` allowlist in `AnalyticsEventBuilder` so the privacy contract (and the consent notice it backs) stays accurate (#1204)
- feat(welcome): replace the expired Devoxx Belgium CFP banner with a two-phase **registration banner** — before 17 Aug 09:00 CEST it announces the opening date and links to devoxx.be/faq; from then on it announces registration is open and links to reg.devoxx.be (#1219)

### Fixed
- fix(customopenai): send the API key on the `/models` probe and skip the probe entirely when a model name is explicitly set — authenticated OpenAI-compatible gateways returned 401 on the unauthenticated probe, and the resulting failure was logged at a noisy level for what is a harmless optional call (now DEBUG). Adds the `getModelsFromUrl(..., bearerToken)` overload the Cloudflare provider reuses, plus settings hints explaining when discovery is skipped (#1210, #1211)
- fix(test): exempt the AWS SDK `idle-connection-reaper` thread from the platform thread-leak detector — `BedrockModelFactoryTest` builds real `BedrockRuntimeClient` instances, and the first one starts the SDK's JVM-wide singleton reaper daemon that by design outlives the clients, failing CI on `master` since 11 July. Registered via `ThreadLeakTracker.longRunningThreadCreated(...)` on the *application* disposable, because the leak check runs after the test-root disposable is already gone (#1207)

### Changed
- chore(ui): drop the `(BETA)` label from the **Agent Mode**, **Spec Driven Development** and **Event Automations** settings menu items (#1217)
- refactor(settings): move the command blacklist editor out of the Approval section and into the `run_command` sub-section of Built-in Tools, so everything governing command execution lives in one place; the block message and approval dialog now point at the new path (#1220)

### Documentation
- docs: document the command blacklist (ask/block semantics, token matching rules, config table, safety cross-reference) in `features/agent-mode.md` and the Cloudflare AI Gateway provider (setup, BYOK model, assembled `/compat` URL, model override, context/pricing caveat) in `llm-providers/cloud-models.md`, with the provider added to every overview list and README (#1220)
- docs(blog): announce the Cloudflare AI Gateway provider and the command blacklist, both with screenshots (#1217, #1220)

### Dependencies
- chore(deps): upgrade Kotlin 2.4.0 → 2.4.10, AWS SDK 2.47.0 → 2.48.1, Logback 1.5.37 → 1.5.38, JUnit 6.1.1 → 6.1.2 (#1206, #1212, #1213)
- chore(deps): bump docs toolchain — `@docusaurus/*` → ^3.10.2, js-yaml 3.14.2 → 3.15.0, websocket-driver 0.7.4 → 0.7.5 (#1214, #1215, #1217)

### Contributors
- @stephanj

## v1.9.1 - 2026-07-09

A follow-up to the v1.9.0 Raw Request/Response viewer: three providers never captured any raw traffic, and the debug log settings were scattered across three settings pages with two of them auto-opening a tool window that no longer exists.

### Added
- feat(debug): mirror the **MCP** and **agent** debug log checkboxes on the Debug settings page, starting to centralise every debug log toggle in one place. Alongside the existing Raw Request/Response Logging option, the page now also offers "Enable MCP Logging" (`mcpDebugLogsEnabled`) and "Enable agent debug logs" (`agentDebugLogsEnabled`), each describing what it logs and which Activity Log filter surfaces it. The original checkboxes on the MCP Settings and Agent Mode pages stay for now — both edit the same underlying state — and applying the Debug page auto-opens the Activity Log tool window when *any* of the three logging options is enabled, not just raw logging (#1202)

### Fixed
- fix(debug): attach the raw request/response listener to **Ollama streaming, Mistral and Bedrock** models — enabling "Raw Request/Response Logging" (#1197) produced no `[RAW]` entries in the Activity Log for these providers. The viewer captures traffic through a `RawTrafficListenerService` registered in `ChatModelFactory.getListener()`, but three factories never wired that listener into the models they built: Ollama's `createStreamingChatModel()` omitted `.listeners(...)` while its non-streaming variant had it, Mistral omitted it on both chat and streaming models, and Bedrock omitted it on every model variant. All builders now call `.listeners(getListener())` like every other provider factory, with regression tests asserting the listener is present on the built models when the setting is on (#1202)
- fix(settings): auto-open the Activity Log tool window using its **correct id** — the MCP Settings and Agent Mode pages still referenced the stale ids `DevoxxGenieMCPLogs` and `DevoxxGenieAgentLogs` after enabling debug logging. Those tool windows no longer exist (the log panels were merged into the unified Activity Log, `DevoxxGenieActivityLogs`), so the auto-open silently did nothing. Both pages now point at the correct id, matching the Debug settings page (#1202)

### Contributors
- @stephanj

## v1.9.0 - 2026-07-09

### Added
- feat(debug): add an opt-in **Raw Request/Response viewer** for LLM traffic (Settings → DevoxxGenie → Debug, off by default) — captures the full request and response exchanged with the provider (messages, tool calls, token usage) and renders it in the Activity Log tool window, filterable via "Show Raw Only", with double-click-to-JSON and copy-all for pasting into bug reports. The capture listener hooks into `ChatModelFactory.getListener()`, the single choke point every provider factory already attaches listeners through, so it works across all providers at once. Provider API keys are never in scope (factories set `.apiKey(...)` on the model builder, so the key lives in the HTTP client, not in the serialized `ChatRequest`/`ChatResponse`), and `SecretRedactor` masks Bearer tokens, known key shapes (`sk-`, `sk-ant-`, `AKIA`, `AIza`, `gsk_`) and secret-looking JSON fields as defence in depth. Raw captures stay in the Activity Log tool window and are never appended to the in-chat activity timeline (#1197, #1198)

### Fixed
- fix(customopenai): honour the configured **context window** instead of falling back to the 4096 default — setting a large window (e.g. 262000) had no effect: the conversation footer kept reporting a 4K window and drove the usage bar red. Three defects on the Custom OpenAI path, all fixed: `CustomOpenAIChatModelFactory` cached fully-built `LanguageModel` objects whose `inputMaxTokens`/`inputCost`/`outputCost` are *settings* rather than properties of the `/models` response, so the first probe froze the fresh-install default and nothing invalidated it when settings changed (it now caches only the model ids and rebuilds the settings-derived fields on every `getModels()` call, keeping the network probe a single shot); re-selection after Apply silently switched the user's model, because `LanguageModel` is a Lombok `@Data` value type whose `equals()` covers `inputMaxTokens` and a non-editable `JComboBox` *rejects* a `setSelectedItem()` argument absent from its model (re-selection is now by model name); and the persisted-model restore path synthesised a model with `inputMaxTokens = 0`, hiding the context indicator entirely for providers whose `/models` endpoint need not enumerate the configured model (#1201)

### Documentation
- docs(blog): add "MTPLX: 2x Faster Local LLMs on Apple Silicon, Wired Into DevoxxGenie" — how MTPLX uses a model's built-in multi-token prediction heads for speculative decoding (no draft model, unchanged output distribution) and how to point DevoxxGenie at it through the Custom OpenAI provider (#1200)

### Dependencies
- chore(deps): upgrade Langchain4J 1.17.1 → 1.17.2 (and beta 1.17.1-beta27 → 1.17.2-beta27), AWS SDK 2.46.20 → 2.47.0, Netty 4.2.15.Final → 4.2.16.Final (#1191)

### Contributors
- @stephanj

## v1.8.14 - 2026-07-07

### Added
- feat(settings): block saving LLM settings when an enabled cloud provider has no credential — the Settings UI previously let you enable a cloud provider without entering its API key, persisting a half-configured provider that could never work and only failed later at prompt time. `LLMProvidersConfigurable.apply()` now validates before persisting and raises the standard IntelliJ `ConfigurationException` (dialog shows the error and stays open, nothing is saved), aggregating all violations into one message. Covers the 12 key-field providers (blank/whitespace-only keys), Azure OpenAI (key, endpoint, deployment) and AWS Bedrock (credential for the selected auth mode) (task-253, #1196)

### Fixed
- fix(agent): prevent dangling `tool_calls` from corrupting agent conversations — Langchain4j writes the `AiMessage(tool_calls)` to chat memory *before* tool results, so any throw in between (hallucinated/unavailable tool name, malformed tool arguments, round-trip limit) left an orphaned `tool_calls` tail that made OpenAI-compatible providers (DeepSeek, OpenAI, …) reject every subsequent request in the conversation. Two-layer fix: `ToolErrorRecovery` configures all tool-using `AiServices` builders to return hallucinated-tool-name and bad-argument errors as tool results (letting the model self-correct), and `ChatMemoryManager.prepareMemory()` now self-heals by sanitizing any orphaned tool tail before each new prompt instead of only on explicit cancellation (#1193, #1194)
- fix(providers): gracefully handle a missing API key at prompt submission — submitting with a cloud provider selected but no key configured crashed on the EDT with an unhandled `IllegalArgumentException: apiKey cannot be null or blank`, surfaced as an "IDE error occurred" balloon. A submit-time guard in `ActionButtonsPanelController` now shows a friendly notification pointing to Settings and aborts the submission, backed by a new `LLMProviderService.requiresApiKey()` covering all key-based providers including Bedrock, Grok, Kimi and GLM (task-252, #1195)

### Documentation
- docs(blog): add a growth milestone blog post — 75K JetBrains Marketplace downloads and the active-user growth curve, with dashboard screenshots (#1192)

### Contributors
- @stephanj

## v1.8.13 - 2026-07-03

### Added
- feat(customopenai): configurable **context window** and **input/output cost** for the Custom OpenAI provider (Settings → Large Language Models) — internal/OpenAI-compatible models no longer assume a hardcoded 4096-token window, so the token-usage bar reflects the real window instead of showing a false red "context exceeded" warning, and setting costs (dollars per 1M tokens) makes the estimated cost appear in each AI response bubble; leaving costs at 0 keeps them hidden as before (#1186, #1187)

### Fixed
- fix(agent): respect user-configured agent tool-call limits above 100 — Langchain4j's `ToolService` defaults `maxToolCallingRoundTrips` to 100 and throws when exceeded, so limits raised above 100 (allowed up to 500 since #1163) still died at tool call 100 with "exceeded 100 tool calling round trips". The plugin's own graceful `AgentLoopTracker` limit (which asks the LLM to wrap up instead of throwing) now always fires first: all three tool-using `AiServices` builders (non-streaming, streaming, and sub-agents) override the Langchain4j round-trip limit to the configured max plus a small grace margin, keeping it as a hard backstop against runaway loops (#1188, #1189)

### Contributors
- @stephanj

## v1.8.12 - 2026-07-02

### Added
- feat(thinking): add an opt-in **"Show Thinking"** setting (default off) that renders a reasoning model's chain of thought in a dedicated, theme-aware bubble above the final answer, in both streaming and non-streaming mode. Closes the non-streaming gap by having the AiServices `Assistant` return `AiMessage` instead of `String` (langchain4j drops `AiMessage.thinking()` for `String` returns) and calling `ChatModel.chat(...)` directly on the no-tool path. Applies `returnThinking` across all OpenAI-compatible factories (LMStudio, Jan, GPT4All, Exo, llama.cpp, CustomOpenAI, OpenAI, DeepSeek, DeepInfra, OpenRouter, Groq, Grok, GLM, Kimi, NVIDIA) and Mistral; Anthropic/Gemini/Bedrock are excluded for now (extended thinking there needs a token budget → cost impact) (task-240, #1181)
- feat(tips): add a new rotating tip to the prompt-input tip line

### Fixed
- fix(models): prevent a foreign provider's model being restored after an IDE restart — restarting could restore the **Ollama** provider yet show an **Anthropic** model as selected. The persisted provider/model pair could become cross-provider inconsistent (`processModelNameSelection` persisted the model on programmatic combo events, a transient auto-select of the first provider persisted its models when the async fetch landed, provider switches persisted only the provider, and concurrent fetches had no stale-response guard), and the not-in-list restore path then presented the foreign model under Ollama. Adds a programmatic-update guard, pair-writes, a fetch generation token, and a safer restore fallback (#1184)
- fix(providers): handle null-text AI responses from OpenAI-compatible providers so a final assistant message with `null` content (e.g. reasoning models, or empty replies after tool-call file edits) no longer silently drops in the Compose UI, persists `null` to history, or crashes `ConversationHistoryManager` with `IllegalArgumentException` on reopen — "Provider unavailable: text cannot be null" (#1176, #1182)
- fix(history): persist a conversation to history when a run fails **after** an answer has already streamed — previously an error late in the turn (seen intermittently with the NVIDIA provider in agent + streaming mode) left the correct answer unsaved and absent from conversation history (#1177)
- fix(shutdown): guard thread-pool shutdown against a null `Application` during JVM exit. `ThreadPoolShutdownManager`'s JVM shutdown hook could fire after the IntelliJ `Application` was torn down, so `ThreadPoolManager.getInstance()` NPE'd inside `getApplication().getService(...)` (#1178)

### Dependencies
- chore(deps): bump AWS SDK BOM 2.46.19 → 2.46.20 (#1180)

### Documentation
- docs(blog): add a blog post on the visible LLM thinking feature — the Show Thinking setting surfacing a reasoning model's chain of thought before the final answer, with screenshots of the live thinking block and the settings toggle (#1183)
- docs(web): add a Mailjet newsletter signup section to the landing page and a dedicated welcome page for confirmed subscribers (#1179)
- docs(readme): add NVIDIA to the cloud provider list in the README

### Contributors
- @stephanj

## v1.8.11 - 2026-07-01

### Added
- feat(nvidia): add **NVIDIA NIM** (build.nvidia.com) as a first-class, OpenAI-compatible cloud LLM provider — base URL `https://integrate.api.nvidia.com/v1`, a single free `nvapi` key unlocks 100+ models. `NvidiaChatModelFactory` fetches the full catalogue (~120 models) live from `/v1/models` rather than a hardcoded subset; since NVIDIA's model listing carries no context length, each model is assigned a best-effort context-window heuristic (default 128K). Adds a Settings row with an enable checkbox, API-key field, and a link to `https://build.nvidia.com` (#1171)
- feat(ui): make the model-name dropdown type-to-filter via a new reusable `FilteringComboBox<T>` — typing narrows the list to matching models, essential now that a provider like NVIDIA can list 100+ entries. The combo stays editable but a custom `ComboBoxEditor` guarantees `getSelectedItem()` always returns a `T` (or `null`), never the typed String, so existing `(LanguageModel) getSelectedItem()` call sites keep working unchanged (#1172)
- feat(skills): add **NVIDIA Build Skills** to the "Browse skills online" links on the Skills settings page (#1174)

### Fixed
- fix(customopenai): stop the IDE freezing when the **CustomOpenAI** provider is selected with a slow or unreachable URL. The provider-selection handler was calling `getModels()` on the EDT, doing a blocking `/models` GET (10s connect timeout × 3 retries). Model loading now runs off the EDT on a pooled thread and applies results via `invokeLater`, with a fast-fail probe; the previously-selected model is also correctly restored on restart (#1169)
- fix(providers): only show **ACP Runners** / **CLI Runners** in the LLM provider dropdown when a corresponding tool is actually enabled. Both were declared as `Type.LOCAL`, so `getLocalModelProviders()` added them unconditionally via `fromType(Type.LOCAL)`, bypassing the enabled-tool guards. They're now filtered out of `getLocalModelProviders()` so the guards are the single source of truth (#1173)

### Dependencies
- chore(deps): bump the gradle-dependencies group (17 updates) — Langchain4J 1.17.0 → 1.17.1 (beta27 for the chroma/mcp/web-search/reactor/skills modules) and AWS SDK BOM 2.46.18 → 2.46.19 (#1170)

### Documentation
- docs(blog): announce NVIDIA free model support — one free `nvapi` key → 100+ OpenAI-compatible models, 2-minute setup, the type-to-filter dropdown, and the context-window heuristic (#1175)

### Contributors
- @stephanj

## v1.8.10 - 2026-06-30

### Added
- feat(skills): add a "Browse skills online" section to the Skills settings page with curated, clickable links to where users can find and download `SKILL.md` skills — Anthropic Skills, the agentskills.io open standard, the Claude Code Marketplace and SkillsMP — each paired with a short description, plus a hint to drop a downloaded skill folder into a scanned directory and hit Reload. A lightweight first step toward in-plugin skill discovery (#1168)
- feat(agent): raise the agent's max tool-calls ceiling from 100 to 500 and bump the default from 25 to 50 so discovery + implementation on larger codebases no longer stalls mid-run. The limit was already a soft stop (`AgentLoopTracker` returns a wrap-up message to the LLM rather than aborting); existing users keep their stored spinner value, only the selectable ceiling and the new-install default change (#1163)

### Fixed
- fix(agent): dedupe agent tools by name in `CompositeToolProvider` so an explicitly enabled MCP tool now overrides a built-in tool of the same name instead of crashing. Enabling both the built-in `read_file` and the JetBrains MCP server's `read_file` blew up agent execution with `IllegalConfigurationException: Duplicated definition for tool: read_file`; the merge now keeps first-seen ordering, lets the later (MCP) provider win, and logs the clash at INFO (#1159)
- fix(agent): classify a non-zero `run_command` exit as a tool error so the Activity panel renders a red ✗ instead of a green ✓. The icon is decided by `AgentLoopTracker.isErrorResult()` (results starting with `"Error:"`); a non-zero command returned `"Exit code: N"` and slipped through as success. Non-zero results are now prefixed `"Error: Command exited with code N"`, preserving the exit code for the LLM (#1164)

### Changed
- refactor(models): drop the deprecated OpenAI models (GPT-4, GPT-4o, GPT-4o mini, GPT-4 Turbo, GPT-3.5 Turbo) from the model registry in favour of the newer GPT-4.1 family
- build: pin the Gradle wrapper to 9.6.0 (later bumped to 9.6.1 by Dependabot, see Dependencies)

### Dependencies
- chore(deps): bump the gradle-dependencies group — Langchain4J 1.16.3 → 1.17.0 (beta26 → beta27 for the chroma/mcp/web-search/reactor/skills modules), logback-classic 1.5.36 → 1.5.37, and JUnit 6.1.0 → 6.1.1 (#1162)
- chore(deps): bump logback-classic 1.5.35 → 1.5.36 (#1161)
- chore(deps): bump AWS SDK BOM 2.46.17 → 2.46.18 and the Gradle wrapper 9.6.0 → 9.6.1 (#1166)

### Documentation
- docs(blog): add a DevoxxGenie plugin analytics post (#1167)

### Contributors
- @stephanj

## v1.8.9 - 2026-06-24

### Fixed
- fix(chat): stop the Compose chat from crashing with `NoSuchMethodError: kotlinx.coroutines.Job.cancel$default` after MCP or streamed responses. A Dependabot group bump had pulled `multiplatform-markdown-renderer` up to 0.43.0, which links against a newer kotlinx-coroutines ABI than the IntelliJ platform ships, so syntax-highlighted code blocks blew up at render time. The renderer is now pinned to the `0.38.x` line (0.38.1 — the newest build that still runs on the bundled coroutines), with an explicit Gradle guard so Dependabot can't push it past 0.38.x again (#1158)
- fix(mcp): use the SSE transport for `HTTP_SSE` MCP servers so "Test Connection" and live tool calls work against SSE endpoints such as the JetBrains built-in MCP server (`http://127.0.0.1:64342/sse`). Both the test-connection and runtime paths were using the streamable-HTTP transport against an SSE endpoint, which the server rejected with `Unexpected status code: 405` (#1151)
- fix(cost): guard against null token counts when calculating cost so agent runs no longer abort with `NullPointerException` from `TokenUsage.inputTokenCount()`. Some providers (reported with Ollama + cloud models) return a `TokenUsage` whose input/output counts are null; the cost calculation now treats missing counts as zero instead of unboxing them (#1149)
- fix(ui): replace the deprecated `ComponentPanelBuilder` comment with a `JBLabel` hint, removing a deprecation warning while keeping the same inline help text (#1154)

### Dependencies
- chore(deps): bump the gradle-dependencies group — AWS SDK BOM 2.46.10 → 2.46.17, commonmark 0.28.0 → 0.29.0, logback-classic 1.5.34 → 1.5.35, Kotlin (jvm/lombok/compose) 2.2.20 → 2.4.0, and the Gradle wrapper 9.5.1 → 9.6.0 (#1153)
- chore(deps): bump docusaurus dev dependencies — webpack-dev-server 5.2.4 → 5.2.5 (#1155), launch-editor 2.12.0 → 2.14.1 (#1147), and `ws` (#1152)

### Documentation
- docs(tips): add rotating tips promoting the companion SpotBugs and SonarLint DevoxxGenie plugins, and remove obsolete docs (#1148)

### Contributors
- @stephanj

## v1.8.8 - 2026-06-19

### Fixed
- fix(edit): make the agent's edit tool match multiline `old_string` blocks on Windows files. `EditFileToolExecutor` compared `old_string` against the file's raw on-disk bytes with an exact `indexOf`, but Windows files use CRLF line endings while the LLM emits `old_string` with LF, so any multi-line block (e.g. several imports) could never match and surfaced "The specified old_string was not found". Single-line edits were unaffected, matching the reported symptom. Matching and replacement now normalize line endings to LF, and the file's detected original separator is restored on write (#1144, #1145)

### Changed
- chore(build): repoint the documented JDK 21 path to the available SDKMAN `21-zulu` JDK (the old `azul-21.0.5` path no longer existed, so Gradle silently fell back to JDK 25) and silence the `buildSearchableOptions` shutdown noise that made a passing `clean buildPlugin` look like it was failing (#1146)

### Contributors
- @stephanj

## v1.8.7 - 2026-06-19

### Added
- feat(logs): surface the exact system prompt each chat sends to the model so users can inspect what the LLM actually received. It is published once per conversation (when the system message is first added to memory) under a new `AgentType.SYSTEM_PROMPT`: the inline chat **Activity** panel shows it as `[SYSTEM PROMPT]` with the full, untruncated prompt (collapsed by default, click to expand) and the standalone **DevoxxGenie Logs** panel shows a `📋 System prompt` entry (double-click → open the full prompt in an editor tab). The Logs tool window is now always available, so the prompt is inspectable even in plain chat mode (no agent/MCP/CLI/RAG required) (#1138)

### Fixed
- fix(webserver): replace the embedded `WebServer`'s IntelliJ-bundled Netty implementation with the JDK built-in `com.sun.net.httpserver.HttpServer`, eliminating all 9 Plugin Verifier "internal API" flags (`ByteBuf`, `Unpooled`, `ByteBufHolder`, `readableBytes`, `copiedBuffer`). The public API is preserved exactly, so the only caller (`SpecKanbanPanel`) is unaffected; resource serving, `/health-check`, CORS, content-type detection and 404 handling all carry over (#1141)
- fix(storage): make conversation history safe under concurrent access so closing two chats at almost the same time no longer drops a conversation. `ConversationStorageService.getInstance()` was returning a new instance (and its own JDBC connection) on every call, and the SQLite connection had no busy timeout or WAL mode, so concurrent saves failed instantly with `SQLITE_BUSY` and lost that conversation. It is now a real double-checked singleton, the connection sets `PRAGMA busy_timeout = 5000` and `PRAGMA journal_mode = WAL`, and a shared `ReentrantLock` serializes all mutating operations (`addConversation`, `removeConversation`, `clearAllConversations`, `cleanupOldConversations`) (#1140)
- fix(chat): stop the Compose chat viewport from teleporting while scrolling up. Two distinct bugs caused jumps: every bubble's `MessageEntrance` always placed an `AnimatedVisibility` in each `LazyColumn` item's measurement path, so recycled items reporting a transient zero size reset `firstVisibleItemIndex` to `0`; and an assistant bubble scrolling in at the top edge was first measured short (lazy `Markdown`/syntax rendering) then grew, snapping the viewport to the start of the message. `MessageEntrance` now renders content directly unless a bubble is genuinely playing its one-shot entrance (`shouldPlayEntrance(...)` extracted and unit-tested), finished AI bubbles reserve their measured height via a per-message cache, and auto-follow is guarded against re-pinning the view while the user scrolls (#1139)

### Contributors
- @coradead
- @stephanj

## v1.8.6 - 2026-06-18

### Added
- feat(welcome): add setup nudges that guide new users to configure skills and/or MCP servers. When either capability is unconfigured, a "Get Started" `SetupCard` appears on the Welcome screen with contextual messaging and "Add Skill" / "Add MCP" buttons that open the matching settings panels directly. The `Welcome` state gains a `hasMcpServers` flag (`ConversationViewModel.loadHasMcpServers()`) threaded through to the Compose UI (#1130)

### Fixed
- fix(agent/skills): make tool-provider wrappers honor langchain4j's `executeWithContext` contract so skill-backed tools work. langchain4j 1.16.2 added `ToolExecutor.executeWithContext(...)`, and `AbstractSkillToolExecutor` throws `IllegalStateException("executeWithContext must be called instead")` from the legacy `execute(...)`. Our wrappers (`AgentLoopTracker`, `AgentApprovalProvider`, `ApprovalRequiredToolProvider`, `InstrumentedMcpToolProvider`) only overrode the legacy method, so `activate_skill` and other skill tools surfaced `"Error: executeWithContext must be called instead"`. They now implement both methods and thread the invocation context through the whole wrapper chain (#1135)
- fix(mcp): pass user-entered environment variables to the STDIO connection test in the *Add MCP Server* dialog. The test previously spawned the server process without the env-var table values (e.g. API tokens), so any MCP server needing them to authenticate failed the test and couldn't be created. `TransportPanel` gains a `createClient(headers, env)` method, `StdioTransportPanel` merges the user env on top of the inherited system environment (user values win, mirroring `MCPExecutionService#initStdioClient`), and `MCPServerDialog` captures the env-var table on the EDT and threads it into the test client (#1137)
- fix(mcp-marketplace): page the MCP Marketplace registry instead of loading the entire list up front. The dialog previously fetched every page into memory and filtered client-side, hanging on open as the registry grew to thousands of entries — and the Cancel button did nothing because the fetch loop never polled progress. It now lazily loads the first page with a "Load More" cursor button, moves search server-side (debounced, with a generation counter discarding stale responses), and runs fetches on a pooled thread updating the table via `invokeLater(ModalityState.any())`. Also fixes a latent bug where the search query was sent as `q` instead of the registry's `search` parameter (#1128, #1129)

### Dependencies
- build(deps): bump the gradle-dependencies group with 20 updates — langchain4j `1.16.2` → `1.16.3` (and beta artifacts `1.16.2-beta26` → `1.16.3-beta26`), Kotlin `2.2.20` → `2.4.0`, AWS SDK BOM `2.46.10` → `2.46.12` (#1125, #1133)

### Contributors
- @coradead
- @stephanj

## v1.8.5 - 2026-06-16

### Added
- feat(ui): show how much of the selected model's context window the ongoing conversation occupies. A persistent "Context window: used / max (pct%)" label with a thin colored bar sits near the prompt input (`ActionButtonsPanel`), updating after every completed response and resetting on a new conversation; each AI bubble also appends the running used/max context to its metadata line. The `TokenUsageBar` now colors by fill ratio (green/yellow/red) so it actually warns near overflow (#1126)

### Fixed
- fix(streaming): record `TokenUsage` on the streaming path. Streaming responses (the default) previously reported no token metrics because `onCompleteResponse` never called `setTokenUsageAndCost`; it now derives input/output tokens and cost from the final `ChatResponse`, guarded for local providers that return null usage (#1126)

### Changed
- refactor(ui): clean up the AI response bubble token display. The header now reads `1.8s ~ 10.5K in / 179 out` — input/output are labelled, large counts are abbreviated via a shared K/M/B `formatTokens` helper, the duplicated context-window readout is dropped (it's already shown under the prompt), and time/cost/token decimals render with `Locale.US` so the separator is always a period. The summary logic is extracted into a Compose-free, unit-tested `formatMetadataSummary()` (#1127)

### Documentation
- docs: README updates (7aa5189a)

### Contributors
- @stephanj

## v1.8.4 - 2026-06-15

### Fixed
- fix(cli-runner): refresh the IntelliJ VFS after a CLI Runner (Copilot, Claude, …) finishes so edits made by the external process appear in open editors immediately. CLI Runners write directly to disk while the IDE works against its in-memory snapshot, so changes previously only showed after closing/reopening the file or running "Reload from disk". `CliPromptStrategy` now calls `VfsUtil.markDirtyAndRefresh` on the project root on both success and error exit codes, forcing a re-stat so externally-changed files are actually detected (#1119)
- fix(settings): stop the "Tools > DevoxxGenie" LLM settings panel from overflowing the dialog width and clipping the input-field borders. A long stored API key (e.g. a ~150-char OpenAI `sk-proj-…` key) made an unbounded `JPasswordField`/`JTextField` size its preferred width to the full string, pushing the GridBag column and the whole auto-sized dialog past the screen edge. Fields are now capped to a fixed column count, the input column absorbs width via `weightx`, and hints word-wrap — dropping the form's minimum width from ~728px to ~625px (#1121)
- fix(devoxxgenie-md): DEVOXXGENIE.md generation no longer hangs. The "Tree depth" setting was never wired through, so generation always walked the entire project; depth is now honored with bounded recursion, the task is cancellable, and per-file progress is shown. "Analyzing project structure…" is also dramatically faster — `ProjectAnalyzer` collapsed ~11+ full project-tree walks into one and fixed a `.gitignore` skip that descended into `node_modules`/`.git`/`build` instead of skipping them (#1122)

### Changed
- refactor(quality): apply SonarQube code-quality fixes across LLM providers and services — extract duplicated string literals to constants (S1192), make `ModelVersionComparator` `Serializable`, add exhaustive `default` switch branches, replace a provider switch with an `EnumMap` registry, use pattern-matching `instanceof`, swap null-body checks for `Objects.requireNonNull`, and register `BlogFeedService` as an IntelliJ application service (#1120)
- build: pin the Kotlin and IntelliJ Platform Gradle plugins to known-working versions for reproducible builds (188441d1)

### Documentation
- docs(tips): add an agent debug-log tip to the rotating prompt tips (543089cd)

### Tests
- test(settings): stop the `LLMProvidersConfigurable` tests from building the real Swing panel, which failed under a mocked `Application` that can't resolve the platform `ExperimentalUI` service — fixing two long-standing pre-existing test failures (#1123)

### Dependencies
- build(deps): bump the gradle-dependencies group with 24 updates (#1112)
- build(deps): bump shell-quote 1.8.3 → 1.8.4 in /docusaurus (#1102)

### Contributors
- @stephanj
- @dependabot

## v1.8.3 - 2026-06-15

### Added
- feat(welcome): the welcome screen now leads with **Latest from the Blog** instead of burying it below a long Features scroll. The RSS-fed blog section moved up under the greeting/CFP banner so fresh posts are visible first, and **Explore Features** became a collapsible section (new `CollapsibleSectionHeader` with chevron + item count), collapsed by default so the 14-chip grid no longer dominates the page and Skills/Quick Commands stay reachable (#1118)
- feat(ui): chat output font zoom via **Cmd +/-** (macOS) / **Ctrl +/-** (Windows/Linux) — scales both prose and code font sizes together (clamped 8–24) and persists across IDE restarts via `DevoxxGenieStateService`. The actions are scoped to the DevoxxGenie tool window so the shortcuts pass through to the editor everywhere else (task-237, #1113)

### Fixed
- fix(customopenai): resolve the Custom OpenAI model name and populate its model list. When the "Custom OpenAI Model Name" override was disabled (the default), the factory sent an empty `model` field and servers rejected the request; `resolveModelName()` now falls through explicit override → selected dropdown model → `"default"` so a non-blank value is always sent. `getModels()` was a hardcoded empty list and now queries the server's `/models` endpoint to populate the picker, degrading gracefully to an empty list on a missing URL, unreachable server, or unparseable response (#1116)

### Documentation
- docs: add Algolia Experiences documentation search to the Docusaurus site, with clickable search results (#1114, #1115)
- docs: add the Engram persistent-memory blog post (9869d3c7)

### Contributors
- @stephanj

## v1.8.2 - 2026-06-11

### Added
- feat(ui): live agent activity timeline — `TOOL_REQUEST`/`TOOL_RESPONSE`/`TOOL_ERROR` events are paired into single Activity-section rows with per-row status (pulsing spinner while running, ✓ on success, ✗ on error, ⏸ while awaiting approval), click-to-expand arguments/result, and nested sub-agent rows under `parallel_explore`. Adds an always-on one-line live status in the AI bubble ("Running search_files… (step 4/25)" / "Waiting for your approval…") so a multi-minute agent run is never dead-silent, plus an "Open Logs" link to the Logs tool window. Approval lifecycle events (`APPROVAL_REQUESTED/GRANTED/DENIED`) are now published (task-233, #1109)
- feat(ui): explicit terminal states in chat — abnormal completions now leave durable in-chat feedback instead of failing silently. Stopped responses show a muted "⏹ Stopped by user" footer, errors render a red-tinted card with a one-shot Retry that re-submits the original prompt, and hitting the agent loop limit shows a "Reached max tool calls (N)" notice linking to Settings → Agent Mode (task-234, #1107)
- feat(ui): chat input/output text now scales with IntelliJ's Appearance → Zoom IDE factor and applies live (no tool-window reopen). Compose typography and Markdown heading offsets multiply by the sanitized IDE scale, and the Swing prompt input derives its editor font from the scaled size (task-237, #1106)
- feat(ui): UI transitions and micro-animations — Welcome ↔ Chat crossfade, message-entrance fade-and-slide, and submit-glow polish, with animations disabled in power-save mode and remote-desktop sessions (task-235, #1105)
- feat(ui): long-running feedback polish — Activity rows running over 2s show a live "running… Ns" elapsed ticker, RAG indexing now runs as a determinate, cancellable background task with per-file progress, and conversation-history deletion is undo-deferred with a 5s grace window and an Undo notification action (task-236, #1110)

### Changed
- feat(streaming): batched token updates — `StreamingResponseHandler` now flushes on a 75ms one-shot instead of one EDT post per token (immediate first paint, lossless final flush), fixing EDT flooding and jank with fast providers. Adds a blinking caret while streaming, true tail-follow via a bottom-anchor item, and a floating scroll-to-bottom button when scrolled up mid-stream; removes flickering hover popups in the Agent/MCP log panel (detail stays on double-click) and de-duplicates tool-call rows (task-232, #1104)

### Fixed
- fix(settings): open the settings dialog without blocking the EDT — fixes the intermittent PyCharm `IllegalStateException: This method is forbidden on EDT` crash when opening DevoxxGenie settings. `SettingsDialogUtil` now collects configurable groups on a pooled thread and shows the dialog on the EDT, mirroring the platform's own ShowSettingsAction; the "Open Web search settings" / "Open RAG settings" links route through the same utility (task-238, #1108)

### Dependencies
- chore(deps): bump software.amazon.awssdk:bom 2.46.6 → 2.46.7 (#1111)

### Contributors
- @stephanj

## v1.8.1 - 2026-06-10

### Fixed
- fix(agent): agent mode no longer crashes on non-Java IDEs (PyCharm, WebStorm, GoLand, …) — toggling agent mode threw `NoClassDefFoundError: com/intellij/psi/PsiModifierListOwner` because four PSI agent-tool executors reference Java-plugin PSI types in their signatures, and `BuiltInToolProvider` constructed them unconditionally even though `com.intellij.modules.java` is an optional dependency. The classes failed to link before the existing runtime guard could run. Registration of the four Java-only tools (`find_callees`, `trace_call_chains`, `calculate_complexity`, `find_dead_code`) is now gated on `PsiToolUtils.isJavaAvailable()`; non-Java IDEs keep the five language-agnostic PSI tools and agent mode works again (#1100, #1101)

### Contributors
- @stephanj

## v1.8.0 - 2026-06-10

### Added
- feat(tips): rotating "Tip:" line under the prompt input — shows a hint below the placeholder while the field is empty and rotates to a fresh tip after each submit/clear. Tips are fetched from `genie.devoxx.com/api/tips.json` (same mechanism as `models.json`), so the set of 28 tips can change without a plugin release; selection is weighted-random and never repeats the previous tip. Offline-safe via a 24h persistent cache, schema-version guard, and a hardcoded fallback list kept in parity with the published JSON (#1099)

### Changed
- refactor: replace deprecated future-removal APIs across agent tools, MCP tool providers, PSI executors, the project analyzer, and theme utilities — removes the compiler deprecation warnings with no behavioral change (4c9b5ac)

### Documentation
- docs(tips): add design and implementation plan for the rotating prompt-input tips (#1099)

### Tests
- test(tips): weighted-distribution, never-repeat-previous, and edge-case coverage for TipService; Gson round-trip for TipConfig; and a TipsJsonTest verifying the published tips.json parses and stays in parity with the fallback list (#1099)

### Contributors
- @stephanj

## v1.7.4 - 2026-06-10

### Fixed
- fix(credentials): don't read API keys from the OS keychain at IDE startup — populating the provider combo box previously called `PasswordSafe.get()` for every cloud provider on project open, triggering macOS keychain password dialogs at every startup. Provider availability is now derived solely from the non-secret per-provider enabled flags; API keys are read lazily via `getApiKey()` only when a prompt is executed. Behavior change: an enabled provider with no stored key now appears in the combo box and fails at prompt time instead of being silently hidden (#1097)

### Changed
- chore(models): refresh static models.json from provider sources (#1096)

### Contributors
- @stephanj

## v1.7.3 - 2026-06-09

### Added
- feat(agent): add PSI call-graph navigation agent tools — lets the LLM traverse caller/callee and type hierarchies for more accurate code navigation (task-229, #1093)
- feat(agent): fine-grained enable/disable per PSI tool in Settings, so each PSI navigation tool can be toggled individually (task-229, #1093)

### Fixed
- fix(agent): keep intermediate reasoning visible in streaming chat — agent thinking/tool steps were silently dropped from the chat view (#1095)
- fix(agent): gate tool-activity entries in chat output behind the "show tool activity" setting (#1095)

### Changed
- build: migrate to platform-bundled Compose and raise minimum supported IDE to 2025.3.3 (#1089)
- build: remove duplicate Netty version declaration (#1091)
- refactor(chatmodel): replace provider switch-statement with EnumMap registry for cleaner factory lookup (#1094)
- refactor(agent): extract system-prompt section builders and implementation formatting helper for readability

### Documentation
- docs(task-229): add design spec for fine-grained PSI tool control

### Contributors
- @stephanj

## v1.7.2 - 2026-06-09

### Fixed
- fix(rag): migrate ChromaDB REST client from v1 to v2 API — fixes collection/embedding endpoints for ChromaDB 0.6.x (#1085, #1086)
- fix(rag): convert Windows volume path for WSL Linux Docker daemon
- fix(credentials): skip PasswordSafe in headless mode during `buildSearchableOptions` to eliminate repeated OS keychain prompts; add empty-read cache so non-headless sessions don't re-query the keychain for unset keys

### Dependencies
- chore: upgrade langchain4j 1.15.0 → 1.16.1 (stable) and 1.15.0-beta25 → 1.16.1-beta26 (mcp, chroma, reactor, skills, web-search modules)
- chore: upgrade software.amazon.awssdk:bom 2.44.1 → 2.46.6
- chore: upgrade sqlite-jdbc 3.53.0.0 → 3.53.2.0
- chore: upgrade netty-all 4.2.13.Final → 4.2.15.Final
- chore: upgrade logback-classic 1.5.32 → 1.5.34
- chore: upgrade junit-jupiter 6.1.0-RC1 → 6.1.0 (release)
- chore: upgrade junit-platform 6.0.3 → 6.1.0
- chore: upgrade mockwebserver 5.3.2 → 5.4.0

### Tests
- test(rag): add e2e tests for ChromaDB v2 API and Docker volume path

### Contributors
- @stephanj

## v1.7.1 - 2026-06-08

### Added
- feat(agent): add `web_search` built-in tool to agent mode — the LLM can search the web via the configured search engine when agent mode is on; treated as read-only for approval (task-223, #1079)
- feat(commands): add `/search` slash command for ad-hoc web searches (requires Web Search enabled in settings) (#1079)

### Changed
- feat(commands): remove the obsolete `/tdg` command; removed defaults are pruned and new defaults merged on `loadState` so existing users see the change automatically (#1079)

### Security
- fix: migrate API keys from plaintext `DevoxxGenieSettingsPlugin.xml` to IntelliJ PasswordSafe (OS keychain) — keys are no longer stored in plaintext on disk (#1046)
- API key getters/setters are now `@Transient` so secrets are never re-serialized back into the settings XML

### Fixed
- fix: correct `@Transient` migration bug, add partial-failure guard and thread safety to the credential migration
- fix: address PR #1046 review findings — idempotent retry via startup activity and an all-or-nothing `credentialsMigratedV1` flag
- fix(websearch): correct the Web switch visibility in `SearchOptionsPanel` and fix `isModified()` always returning false for the Web Search enable toggle (#1078)
- fix(openai): correct GPT-5.5 temperature validation (#1074, #1075)

### Contributors
- @stephanj
- @mihaibuba

## v1.7.0 - 2026-05-29

### Added
- feat(rag): expose `semantic_search` as an agent tool, so the LLM retrieves semantically when agent mode is on (task-221)
- feat(rag): query expansion + reciprocal-rank fusion for meta queries (task-222)
- feat(rag): settings UI for query expansion (enable checkbox + variants spinner)
- feat(rag): user-configurable directory exclusion list (task-220)
- feat(rag): auto-reindex tracked files on save (debounced `BulkFileListener`)
- feat(rag): structured retrieval log + "Show RAG Only" filter in the Logs panel
- feat(rag): per-extension splitter selection
- feat(rag): drop low-content chunks at index time
- feat(rag): replace mtime/metadata-filter index check with a content-hash manifest
- feat(rag): add `RagCli` + `ragQuery` Gradle task for offline diagnosis
- feat: add support for IntelliJ 2026.2 EAP (build 262.*)
- Add Claude Opus 4.8 to models.json

### Changed
- refactor(rag): collapse RAG toggles into a single `ragEnabled` switch and polish `/find`
- perf(rag): cache the embedding model and batch embeddings via `embedAll`
- perf(rag): index files in a small bounded thread pool during bulk indexing
- perf(rag): place `SemanticContext` adjacent to the user prompt and skip RAG on short follow-ups
- Drop support for IntelliJ IDEA versions < 2026 and update dependencies (#1065)

### Fixed
- fix: restore IntelliJ 2025.x compatibility
- fix: enable debugging in IntelliJ 2026.1 (#1065)
- fix: stop bundling the platform coroutines jar; restore the plugin build (#1054)
- fix: update to `gemini-3.1-flash-lite` from the deprecated `gemini-3.1-flash-lite-preview` model (#1057)
- fix(prompt): cap agent/MCP wall-clock execution to prevent silent hangs
- fix(rag): embed chunk content (not file paths) and preserve per-chunk results
- fix(rag): unblock the loading indicator during query expansion
- fix(rag): unfreeze ChromaDB Settings actions and clean up the Logs panel
- fix(rag): wrap help text reliably in RAG settings
- fix(ui): switch the on-state color from orange to green for clarity
- fix: update jacoco version (#1065)

### Contributors
- @stephanj
- @mihaibuba

## v1.6.0 - 2026-05-24

### Added
- feat(ap): add Docker Agentic Platform CLI integration (preview)
- Add Gemini 3.5 Flash model to models.json
- feat: Add copy button to user prompt bubble (#1024)
- feat: add shell env file and shell selector for run_command tool

### Fixed
- fix(jan): support Jan v0.8.0 — model list crash and chat hang (#1051)
- fix: surface multi-line run_command output in agent log preview
- fix: support CJK characters in chat input field (#1034)

### Contributors
- @stephanj

## [1.5.0] - 2026-05-18

### Added
- feat: Introduce langchain4j Skills and rename Custom Prompts → Commands (#1040)
  - New `Skills` settings tab listing skills detected under `~/.devoxxgenie/skills/`, `<project>/.devoxxgenie/skills/`, `.claude/skills/` and `.agents/skills/`, with enable/disable, source, open-folder and reload actions
  - `SkillRegistry` project service loads `SKILL.md` definitions; project skills override user skills (with warning)
  - Skills are wired into the agent tool chain via `AgentToolProviderFactory` and the system prompt fragment is appended by `ChatMemoryManager` when agent mode is on
  - Legacy `customPrompts` XML state is migrated to `commands` on load (settings tab renamed from `Custom Prompts` to `Commands`)
- feat(welcome): show active Skills on the welcome page above Quick Commands (#1041)
- feat(settings): replace six per-source `Open folder` buttons with a single button + source dropdown (#1041)
- feat(skills): scan `.claude/skills` and `.agents/skills` alongside `.devoxxgenie/skills` (#1041)

### Fixed
- fix: fire `onCustomPromptsChanged` from `SkillsSettingsConfigurable` on apply so the welcome page refreshes immediately (#1040)

### Docs
- Add `Commands vs Skills` blog post and screenshot (#1040)
- Update Commands rename and add Skills documentation (#1040)
- Fix duplicate footnote markers in `overview.md` (#1040)

### CI
- ci(claude-review): skip job on fork PRs (OIDC unavailable from forks)
- ci(lychee): exclude `intel.com` from link check (403 on automated crawlers)

### Contributors
- @stephanj

## [1.4.5] - 2026-05-18

### Added
- feat: Add copy button to user prompt bubble (#1024) (#1037)
- feat: add shell env file and shell selector for run_command tool (#1036)
- Add task-211: persistent semantic conversation memory backed by ChromaDB (#1028)

### Fixed
- fix: surface multi-line run_command output in agent log preview (#1038)
- fix: support CJK characters in chat input field (#1034) (#1035)
- fix: destroy process tree in AcpTransport.close() to prevent thread leak (#1031)
- fix: revert Compose/Kotlin ecosystem bump that broke the UI (#1030)

### Dependencies

### Contributors
- @app/dependabot
- @knekrasov
- @stephanj

## [1.4.4] - 2026-05-14

### Added
- Persistent semantic conversation memory backed by ChromaDB (task-211) (#1028)

### Fixed
- Revert Compose/Kotlin/Skiko ecosystem bump to known-good versions and align JVM target to 21 (#1030)
- Restore last selected model state on restart (#1021) (#1022)
- Correct Devstral 2 model name (#1019)
- Apply IDE Editor font to prompt input field (#1013)
- Prevent ACP reader thread leak on transport close

### Dependencies
- Bump the gradle-dependencies group with 38 updates (#1023)
- Bump @babel/plugin-transform-modules-systemjs in /docusaurus (#1026)
- Bump fast-uri from 3.0.6 to 3.1.2 in /docusaurus (#1025)
- Bump follow-redirects from 1.15.11 to 1.16.0 in /docusaurus (#1011)

### Contributors
- @app/dependabot
- @flobo3
- @mihaibuba
- @stephanj

## [1.4.3] - $(date +%Y-%m-%d)

### Added
- feat(welcome): blog feed on welcome screen + friendlier analytics copy (#1010)
- feat(analytics): track feature enablement & usage (task-209) (#1008)
- feat(analytics): anonymous LLM provider/model usage analytics (#1005)
- feat: add Exo distributed AI cluster as LLM provider (#1002)

### Fixed
- fix(analytics): harden offline tracking delivery (#1007)

### Dependencies

### Contributors
- @app/dependabot
- @stephanj
## [1.4.2] - $(date +%Y-%m-%d)

### Added
- feat(analytics): track feature enablement & usage (task-209) (#1008)
- feat(analytics): anonymous LLM provider/model usage analytics (#1005)
- feat: add Exo distributed AI cluster as LLM provider (#1002)

### Fixed
- fix(analytics): harden offline tracking delivery (#1007)

### Dependencies

### Contributors
- @app/dependabot
- @stephanj

## [Unreleased]

### Added
- Anonymous LLM provider/model usage analytics (opt-out). Helps guide which providers and models receive engineering investment. The plugin sends a minimal payload — anonymous install ID (UUID), per-launch session ID, plugin version, IDE version, LLM provider name, LLM model name — when you run a prompt or change models. **Never sent**: prompt text, response text, file content, file paths, project names, conversation history, API keys, or anything that could identify you. A first-launch notification asks for consent; you can disable it any time in *Settings → DevoxxGenie → General*.

## [1.4.1]

### Updated
- Upgrade 40 Gradle dependencies including Langchain4J to 1.12.2
- Update LLM models.json with latest provider model names (Anthropic 1M context for 4.6 models, new Grok 4.20 lineup, Groq gpt-oss models, Bedrock Claude 4.6/4.5/4.1 and Llama 4)
- Add ModelConfigJsonTest to validate models.json schema and parsing

### Fixed
- Rollback Kotlin/Compose/Skiko versions to fix Compose UI rendering crash (UnsatisfiedLinkError in Metal renderer, NoSuchMethodError in Kotlin Duration stdlib)
- Fix SafeComposeContainer to call super.addNotify() before adding children so native init errors are caught properly
- Fix Kotlin compilation errors for multiplatform-markdown-renderer API changes
- Fix AnthropicChatModelTest for removed model name constant in Langchain4J 1.12.2

## [1.4.0]

### Added
- Exo distributed AI cluster as new local LLM provider — run large AI models across multiple Apple Silicon devices connected via Thunderbolt (#1002)
- Exo auto-discovery of downloaded models from /state API
- Automatic Exo instance creation with placement preview across cluster
- Background progress bar during Exo model loading with cancellation support
- Auto-recovery when Exo instances disconnect or get recycled
- Collapsible cluster status panel above chat showing nodes, memory, GPU usage, temperature, and active instance status
- Exo Docusaurus documentation page

### Fixed
- MarkdownConversationRenderer missing createConversationJEditorPane method

## [1.3.3]

### Fixed
- Catch NoClassDefFoundError for CompilerTopics in non-Java IDEs (PhpStorm, WebStorm, etc.) (#990)

## [1.3.2]

### Added
- Integrate Spec-to-Code panels into main DevoxxGenie tool window instead of separate sidebar (#987)
- Force Skiko software rendering on Windows via AppLifecycleListener (#986)
- Include archived tasks in backlog duplicate detection (#985)

### Fixed
- File attachment double-click not adding file to window context (#988)
- Remove flaky OpenRouterChatModelFactory tests
- Defensive copy in ProcessedCompletion record constructor
- Refactor Kotlin Compose compiler arg filter to use compilerOptions API

### Changed
- Centralize system prompt construction in ChatMemoryManager

### Documentation
- Update FAQ and troubleshooting for automatic Windows software rendering

## [1.3.1]

### Added
- Bedrock bearer token authentication support (#983)
- 'Force software rendering' setting for Skiko/GPU issues (#981)

### Fixed
- Separate Ollama context window override from discovered metadata (#979) — `num_ctx` is now only sent when explicitly enabled via new "Ollama Request Context Override" setting
- Catch Skiko/Direct3D init errors to prevent chat UI crash (#981)

### Documentation
- Add troubleshooting guide and FAQ entry for GPU rendering issues (#981)
- Add confirmation popup screenshot to Event Automations docs page

## [1.3.0]

### Added
- Event Automations (BETA) — AI agents triggered by IDE events (file open/save, build failure, test failure, commit, process crash)
- Built-in agents: Code Review, Build Fix, Debug, Test Generator, Code Explainer, plus Custom agents
- Event Automation settings panel with enable/disable, custom prompts, and auto-run per mapping
- Template engine for agent prompts with `{{context}}`, `{{content}}`, `{{files}}`, `{{event}}`, `{{timestamp}}`, `{{meta.KEY}}` variables
- Before-commit automation includes full staged diff (before/after file content) for line-level code review
- "More Info" help link in Event Automations settings panel linking to documentation
- Event Automations Docusaurus documentation page with settings screenshot

### Fixed
- Event automations ensure DevoxxGenie tool window is initialized before dispatching prompts (prevents silent prompt loss)
- `TestExecutionListener` uses project-aware `testSuiteFinished(root, project)` overload for correct project in multi-project sessions
- Removed 10 unsupported `IdeEventType` enum values and 3 `AgentType` entries that had no backing listeners
- CLI runner error message readability on test connection failure (#971)

### Testing
- `IdeEventTypeTest` validates enum values match wired listeners to catch future drift
- `EventAutomationSettingsTest` validates default mappings, agent/event type integrity, and boundary checks
- Compose theme state retention test coverage

## [1.2.0]

### Added
- Conversation tabs for parallel model usage across independent chat sessions
- DevoxxGenie Workshop link to welcome page banner

### Fixed
- Tab name not updating when restoring conversation from history (stayed "New Chat")
- Theme-aware syntax highlighting to prevent invisible mark characters in code blocks
- Theme change detection using `StartupUiUtil.isUnderDarcula()` with EDT-safe propagation
- Chat memory initialization before restoring conversation from history
- CLI runner conversations not persisting to conversation history
- Duplicate response text in Claude CLI runner
- ANSI escape codes in CLI test connection errors
- `top_p` parameter omitted for GPT-5 models in OpenAI provider
- Conversation DB moved to durable config directory with legacy migration

## [1.1.0]

### Changed
- Raise minimum IDE version to 2025.1, add support up to 2026.1.* (#972, #963)
- Update Compose Desktop to 1.10.1 and markdown-renderer to 0.39.2
- Bundle Compose runtime for 251+ IDEs and add configurable IDE version property
- Exclude bundled markdown plugin and add it as bundled dependency

### Fixed
- Adapt markdown renderer API to v0.28.0 breaking changes
- Correct markdown renderer exclude group coordinates
- Compose runtime packaging for 251+ IDEs

### Removed
- Unused logo rendering from WelcomeScreen

### Testing
- Mock `LLMModelRegistryService` for deterministic cloud factory tests

## [1.0.0]

### Added
- Native Compose Desktop conversation UI replacing JCEF WebView (#961)
- New Compose UI components: chat bubbles (AI & user), activity section, thinking indicator, copy button, file references section
- Dynamic fonts and markdown rendering in user message bubbles

### Fixed
- Hide loading indicator on successful prompt completion
- Restore correct `shouldIncludeSystemMessage` logic for o1 models
- Filter raw JSON from CLI Runner output — show only human-readable text

### Removed
- JCEF WebView implementation, handlers, templates, and all associated CSS/JS/HTML resources
- Dead code: `WelcomeContentService`, `CodeGeneratorService` (TDG), `NodeProcessorFactory`, `FillerPanel`, `HelpPanel`

### Refactored
- Improve thread safety, error handling, and code clarity across prompt strategies and conversation panels
- Apply Lombok annotations and enforce field modifiers for cleaner Java code

## [0.10.2]

### Fixed
- Agent intermediate reasoning text now reliably appears below "Thinking..." indicator in chat webview with fallback DOM lookup (#958)
- Added info-level logging throughout the activity message flow for easier debugging (#958)

### Testing
- Comprehensive test suite for `WebViewActivityHandler` covering lifecycle, intermediate response display, tool call filtering, MCP messages, and JS content validation (18 tests) (#958)

## [0.10.1]

### Changed
- Unified MCP and Agent activity logging into single `ActivityMessage` system, eliminating duplicated handler logic (#957)

### Fixed
- DevoxxGenie Logs panel now shows full log text with horizontal scrolling instead of truncating tool arguments and results (#957)

## [0.10.0]

### Added
- Show agent intermediate reasoning messages in the chat output panel below "Thinking..." with full markdown rendering
- New "Show tool activity in chat output" setting in Agent Mode settings to optionally display tool call details in the chat panel
- Preserve agent reasoning text when final AI response replaces the loading area
- Show actual LLM text in Agent Activity panel instead of hardcoded "LLM intermediate response" placeholder

### Documentation
- Security Scanning feature blog post
- Security Scanning announcement in README and welcome.json

## [0.9.17]

### Added
- Security Scanning feature — Gitleaks (secret detection), OpenGrep (SAST) and Trivy (SCA/CVE) exposed as LLM agent tools (`run_gitleaks_scan`, `run_opengrep_scan`, `run_trivy_scan`) (#954)
- Dedicated Security Scanning settings panel with per-scanner path browser, Test button and install guidance (#954)
- Security scan findings auto-created as prioritised Backlog.md tasks (gated by "Create Spec Tasks" toggle) (#954)
- Security Scan toolbar action in Spec Browser with live progress indicator (#954)
- Security Scanning documentation page and homepage feature block (#954)

### Fixed
- SonarLint: use explicit assertions instead of implicit no-throw checks (#953)
- Backlog task naming prefix normalisation (#952)
- WebView aggressive repaint after long idle in CEF rendering pipeline (#808)

### Documentation
- Add GEMINI.md with Backlog.md workflow instructions for Gemini AI

### Chore
- Add Lychee link checker CI workflow (#950, #951)

## [0.9.16]

### Fixed
- Conversation history popup now closes after selecting an old chat (#946)
- Remove EDT-blocking sleep calls during conversation restoration (#946)
- Prevent IDE freezes when searching/attaching large files (#942)

### Added
- Prefer value of num_ctx for context length of Ollama models (#936)

## [0.9.15]

### Added
- Externalize cloud model config (names, costs, context windows) to remote models.json with 24h TTL caching (#943)
- Refresh button now works for cloud providers (Anthropic, OpenAI, Google, etc.) with model diff notification (#943)
- Add Gemini 3.1 Pro Preview model

### Fixed
- Prevent IDE freezes when searching/attaching large files (#942)

### Changed
- Token Cost settings table is now read-only and refreshes from remote models.json on open (#944)

## [0.9.14]

### Added
- Compact icon-only toolbar footer: all buttons uniform 28x28 with tooltips, FlowLayout eliminates gaps when buttons are hidden (#941)
- Distinct folder-with-plus icon for Add Project button to differentiate from Add File (#941)
- Toggleable Add File button in footer via Settings > Token Cost & Context Window (#941)
- "More Info" help links added to all settings panels (#940)

### Changed
- Merge Agent and MCP log panels into unified Activity Logs panel (#938)
- Vertically centered Agent/MCP labels in footer right panel (#941)
- Replace unicode escapes with literal characters in AgentMcpLogPanel

## [0.9.13]

### Added
- Add claude-sonnet-4-6 to Anthropic model selection (#932)
- Parallel execution for independent tasks in SDD Spec Browser dependency graph (#927)
- Green parallel Run buttons added to Spec Browser toolbar (#927)
- Individual and bulk archive/unarchive for done tasks in SDD Spec Browser (#933)
- Project statistics/overview panel in SDD Spec Browser (#933)
- Project-wide Definition of Done defaults for SDD backlog (#933)
- Fuzzy search replaces simple text matching in SDD backlog (#933)

### Changed
- Make ChatModelFactoryProvider a final utility class (#934)

### Fixed
- ACP client Set iteration using for-each loop for JsonNode.properties() (#929)
- Replace deprecated JsonNode.fields() with properties() (#927)
- Implicit narrowing conversion in compound assignment (security alert)
- Improve AcpTransportTest assertions and remove unused import (#934)

### Dependencies
- Bump gradle dependencies (#930)

## [0.9.12]

### Added
- ExternalPromptService: new project service for programmatic prompt submission from external components
- JaCoCo code coverage plugin with proper IntelliJ plugin classloading support
- Comprehensive test suite: 2100+ unit tests across services, UI, chatmodel factories, and utilities

### Changed
- ACP Client rewritten with builder pattern, lifecycle management, configurable timeouts, and typed exception hierarchy
- Attached files context now included in prompt history for ACP/CLI runners
- MCP services refactored for testability with dependency injection (MCPExecutionService, MCPListenerService, MCPRegistryService, ApprovalRequiredToolProvider, FilteredMcpToolProvider)
- ACP protocol: JsonRpcMessage fields encapsulated with proper getters/setters, AgentRequestHandler uses typed exceptions
- ActionButtonsPanelController: extract createDefaultLanguageModel into focused helper methods

### Fixed
- Resolve jar duplicate entry for `META-INF/DevoxxGenie.kotlin_module`
- Replace deprecated `Query.forEach` with `findAll` iteration

## [0.9.11]

### Added
- PSI Tools: 5 new IDE-powered code intelligence tools for agent mode — `find_symbols`, `document_symbols`, `find_references`, `find_definition`, `find_implementations` (#921)
- Semantic code navigation: agent can jump to definitions, find usages, and discover implementations using IntelliJ's Program Structure Interface
- PSI tools work across all IDE-supported languages (Java, Kotlin, Python, JS/TS, Go, Rust, etc.)
- New PSI Tools toggle in Agent Settings (enabled by default)

### Documentation
- Add PSI Tools (Code Intelligence) section to Agent Mode documentation with tool descriptions, example prompts, and architecture diagrams

## [0.9.10]

### Added
- ACP Runners: communicate with external agents (Kimi, Gemini CLI, Kilocode, Claude Code, Copilot) via the Agent Communication Protocol (JSON-RPC 2.0 over stdin/stdout) with structured streaming and capability negotiation (#920)
- Conversation history for CLI and ACP runners: prior exchanges are formatted as a text preamble so external tools can recall earlier messages (#920)
- Per-tool enable/disable for MCP servers and agent mode built-in tools (#919)
- New `fetch_page` built-in agent tool for web page fetching (#919)
- Claude and Copilot as new ACP tool types with configurable ACP flags (#920)

### Changed
- Move CLAUDE.md/AGENTS.md and DEVOXXGENIE.md content injection from per-user-message to system prompt, set once per conversation (#920)
- Dedicated CLI/ACP Runners settings page, extracted from Spec Driven Development settings (#920)

### Dependencies
- Bump software.amazon.awssdk:bom (#918)

## [0.9.9]

### Added
- CLI Runners as a chat-mode provider: execute prompts via external CLI tools (Claude Code, GitHub Copilot, Codex, Gemini CLI, Kimi) directly from the chat interface (#916)
- CLI tool execution for spec tasks: run selected or all To Do tasks through CLI runners (Claude, Copilot, Codex, Gemini, Kimi) (#874, #875)
- Kimi CLI runner with `--prompt` flag support and `--quiet` mode for clean output (#875, #916)

### Changed
- Refactor CLI runners to dedicated `com.devoxx.genie.service.cli` package with Command pattern (GoF) (#874, #875)

### Fixed
- Defer `scrollTo` in JCEF WebView to fix auto-scroll after DOM updates (#916)

### Dependencies
- Bump the gradle-dependencies group with 3 updates (#873)

## [0.9.8]

### Added
- Automated test execution: new `run_tests` agent tool that auto-detects build systems (Gradle, Maven, npm, Cargo, Go, Make), runs tests, and returns structured results to the LLM (#863)
- Agent iterates on test failures: system prompt instructs the LLM to run tests after code changes and fix until they pass
- Configurable test execution settings: enable/disable toggle, timeout (default 5 min), custom test command with `{target}` placeholder
- Test output parsing for Gradle, Maven Surefire, and Jest with pass/fail counts and failed test names
- Agent Loop: batch task execution with dependency-aware topological sort, progress tracking, and automatic task advancement (#872)
- Spec task runner service with batch execution UI for running selected or all To Do tasks

### Fixed
- Prevent agent and MCP logs from leaking across projects (#867)
- Defer task advancement until prompt execution completes (#872)
- Downgrade Kotlin to 2.0.21 to match IDE runtime and remove dead activeTaskSpec code
- Prompts settings dialog text overflows viewport

### Documentation
- Add "Automated Test Execution" section to Agent Mode docs with build system table, configuration, and troubleshooting
- Add Agent Loop batch task execution page for SDD
- Add references, documentation, and CLI board sections to SDD docs
- Reorder docs sidebar: Agent Mode after Features Overview, then Spec-driven Development, then Agent Loop
- Add Agent Loop cross-references to Agent Mode and Spec-driven Development pages

## [0.9.7]

### Added
- Spec Driven Development (SDD) feature with Backlog.md integration, Kanban board, and enhanced Spec Browser (#862)
- 17 granular backlog tools replacing manage_spec for full CRUD operations on tasks, documents, and milestones
- Init Backlog button for quick project setup

### Changed
- Remove deprecated o1-mini model from OpenAI registry

### Dependencies
- Bump the gradle-dependencies group across 1 directory with 18 updates (#861)

## [0.9.6]

### Added
- Inline code completion using Fill-in-the-Middle (FIM) models with configurable provider/model settings (#857)

### Changed
- Migrate Gradle IntelliJ Plugin from 1.x to 2.x (#858)

### Documentation
- Update contributing guidelines
- Add CLAUDE.md/AGENTS.md feature to v0.9.5 changelog

## [0.9.5]

### Added
- Add CLAUDE.md and AGENTS.md support: automatically include project instructions in prompts with priority logic (CLAUDE.md first, then AGENTS.md) (#856, #854)
- Improve agent logging and MCP tool provider integration (#855)
- Replace parallelism spinner with dynamic add/remove sub-agent rows for more flexible agent configuration (#855)

### Fixed
- Add null-safety to welcome template rendering with fallback to local content
- Use correct announcement fields (type/message) in welcome.json

### Documentation
- Update Agent Mode docs to reflect add/remove sub-agent UI
- Add Agent Mode and Parallel Sub-Agents sections to homepage and README
- Update MCP documentation and fix GitHub issue template links

## [0.9.4]

### Added
- Agent mode with built-in tool execution: read_file, write_file, edit_file, list_files, search_files, run_command, parallel_explore (#849)
- Parallel sub-agents for concurrent codebase exploration, each configurable with a different LLM provider/model (#850)
- MCP configuration JSON import/export for easy sharing of MCP server setups (#852, #786)

### Fixed
- Clear selection metadata when removing files from context (#847, #783)

### Documentation
- Rename Sub-Agents documentation to Agent Mode

## [0.9.3]

### Added
- Externalize welcome text with remote fetching from `genie.devoxx.com/api/welcome.json` (#845)
- Support for announcements, dynamic feature lists, and social links in welcome screen without plugin release (#845)
- Analytics tracking pixel for welcome view metrics via Cloudflare Worker + GA4 Measurement Protocol (#845)
- Schema versioning for remote welcome content with graceful local fallback (#845)

### Fixed
- Replace deprecated `URL(String)` constructor with `java.net.URI` in `WebViewExternalLinkHandler` (#841)

### Documentation
- Refresh documentation for v0.9.2 and deploy to `genie.devoxx.com` (#842)

## [0.9.2]

### Added
- Add dedicated **Skills** settings dialog for custom user-defined skills
- Add `$ARGUMENT` placeholder support in custom skill templates (injects everything typed after `/skill-name`)

### Changed
- Keep **Prompts** settings focused on system instruction, DEVOXXGENIE.md options, and keyboard shortcuts
- Update welcome screen wording to Skills terminology and highlight MCP Marketplace first

### Fixed
- Show resolved custom skill prompt in the user message bubble instead of raw `/command`
- Migrate legacy HTTP/SSE MCP transport usage to `StreamableHttpMcpTransport` (removes deprecated-for-removal API usage)
- Issue #809: Fix LM Studio API URL compatibility - changed default from `http://localhost:1234/api/v1/` to `http://localhost:1234/v1/` to match OpenAI-compatible chat completions endpoint, while preserving rich metadata endpoint access for context length detection
- Issue #809: Fix LM Studio context length detection so model metadata no longer defaults to 8K when larger context values are available
- Issue #809: Add optional LM Studio fallback context setting in the GUI when model metadata does not expose context length
- Replace deprecated `Project.getBaseDir()` with `ProjectUtil.guessProjectDir()` across all scanner extensions (#838)
- Replace deprecated `NioEventLoopGroup` with `MultiThreadIoEventLoopGroup` + `NioIoHandler` for Netty 4.2.x compatibility (#839)
- Resolve plugin verifier warnings for experimental and deprecated API usage (#840)
- Add Kotlin K2 plugin mode declaration (`supportsKotlinPluginMode`) in plugin.xml, required since IntelliJ 2024.2.1 (#840)

## [0.9.1]

### Added
- Add MCP server marketplace for browsing and installing MCP servers (#835)
- Add location and type filters to the MCP marketplace dialog (#835)
- Add support for custom headers in HTTP MCP transports for authentication (#835)

### Changed
- Refactor MCP integration to remove the core sub-module and use the official `langchain4j-mcp` artifact (#835)
- Remove legacy GitHub MCP and FileSystem MCP quick-action buttons from settings in favor of marketplace-driven setup (#835)

### Fixed
- Issue #791: Escape triple braces in user content to prevent template variable exception (#834)

## [0.9.0]

### Added
- Add Claude Code GitHub Workflow (#827)

### Improved
- Reposition MCP Activity in conversation view: shown between user prompt and AI response in non-streaming mode, at the top of the response in streaming mode
- Filter MCP Activity to only show tool calls and log messages, excluding redundant full AI responses

### Fixed
- Fix image attachments not sent to LLM: images were stripped at multiple points (FileListManager cleared prematurely, multimodal content dropped by chat memory and AiServices text-only interface)
- Issue #698: Fix black screen after idle — WebView sleep/wake recovery with proper resource disposal (#824)
- Issue #804: Pass context window (numCtx) to Ollama to use model's full context instead of 4096 default
- MCP "Test Connection & Fetch Tools" no longer blocks the IDE; runs with cancellable progress dialog and fixes MCP client resource leak on error (#826)
- Fix MCP debug logging: show JSON-RPC traffic in MCP Logs panel (#829)
- Fix welcome text not cleared on first chat message (#825)

### Dependencies
- Bump gradle-dependencies group with 12 updates (#823)
  - dev.langchain4j beta dependencies from 1.10.0-beta18 to 1.11.0-beta19 (web-search-engine-google-custom, web-search-engine-tavily, chroma, mcp, reactor)
  - software.amazon.awssdk:bom from 2.41.0 to 2.41.23
  - org.commonmark:commonmark from 0.27.0 to 0.27.1
  - io.netty:netty-all from 4.2.9.Final to 4.2.10.Final
  - ch.qos.logback:logback-classic from 1.5.23 to 1.5.27
  - org.junit.platform:junit-platform-launcher from 6.0.1 to 6.0.2
  - org.junit.jupiter:junit-jupiter-params from 6.0.1 to 6.0.2
  - org.assertj:assertj-core from 3.27.6 to 3.27.7
  - gradle-wrapper from 8.11.1 to 8.13

## [0.8.0]

### Added
- Update models for Anthropic, OpenAI and Gemini
- Add support for MCP streamable HTTP

### Fixed
- Issue #796: Web search doesn't work (null error)

### Dependencies
- Issue #689: Upgrade to langchain4j 1.10.0(-beta18)

## [0.7.1]

### Added
- Issue #767: MCP approval timeout should be configurable
- Issue #771: Enable streaming responses for Bedrock Anthropic models
- Added Claude Sonnet 4 to the available Amazon Bedrock models

### Fixed
- Issue #806: Plugin 'DevoxxGenie' (version '0.7.0') is not compatible with the current version of the IDE

### Dependencies
- Bump the gradle-dependencies

## [0.7.0]

### Added
- Added Claude Sonnet 3.5 v2 to Amazon Bedrock models (#761)
- Added configuration setting to enable/disable regional inference for Amazon Bedrock models (i.e. prefixing model names with 'us', 'eu', or 'apac') (#759)
- Configure Dependabot for Gradle dependencies (#749)

### Fixed
- Fixed issue where the entire file was added in the context when adding code snippet (#761)
- Fixed fallback for empty submit and newline shortcuts on macOS 15.5 with IntelliJ IDEA 2025.1.3 (#753)
- Fixed duplicated user message issue (#748)

### Dependencies
- Bump the gradle-dependencies group with 22 updates (#765)
  - software.amazon.awssdk:sts from 2.25.6 to 2.32.16
  - software.amazon.awssdk:sso from 2.31.64 to 2.32.16
  - software.amazon.awssdk:ssooidc from 2.31.64 to 2.32.16
  - com.squareup.retrofit2:converter-gson from 2.11.0 to 3.0.0
  - org.xerial:sqlite-jdbc from 3.48.0.0 to 3.50.3.0
  - com.github.docker-java:docker-java from 3.4.0 to 3.5.3
  - com.github.docker-java:docker-java-transport-httpclient5 from 3.4.0 to 3.5.3
  - com.knuddels:jtokkit from 1.0.0 to 1.1.0
  - org.commonmark:commonmark from 0.22.0 to 0.25.1
  - io.netty:netty-all from 4.1.100.Final to 4.2.3.Final
  - ch.qos.logback:logback-classic from 1.4.12 to 1.5.18
  - nl.basjes.gitignore:gitignore-reader from 1.6.0 to 1.12.0
  - org.junit.jupiter:junit-jupiter-api from 5.11.0-M2 to 6.0.0-M2
  - org.junit.jupiter:junit-jupiter-engine from 5.11.0-M2 to 6.0.0-M2
  - org.junit.platform:junit-platform-launcher from 1.11.3 to 1.13.4
  - org.projectlombok:lombok from 1.18.34 to 1.18.38
  - org.junit.jupiter:junit-jupiter-params from 5.10.3 to 5.13.4
  - org.mockito:mockito-core from 5.11.0 to 5.18.0
  - org.mockito:mockito-junit-jupiter from 5.15.2 to 5.18.0
  - org.assertj:assertj-core from 3.26.0 to 3.27.3
  - org.jetbrains.intellij from 1.17.2 to 1.17.4
  - org.gradle.toolchains.foojay-resolver-convention from 0.5.0 to 1.0.0
- Bump brace-expansion from 1.1.11 to 1.1.12 in /docusaurus (#764)
- Bump on-headers and compression in /docusaurus (#752)

### Contributors
- @mydeveloperplanet
- @jaginn
- @ffeifel
- @aivantsov
- @teramawi
- @fchill
- @dependabot[bot]
