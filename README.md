## DevoxxGenie 

<img height="128" src="src/main/resources/icons/pluginIcon.svg" width="128"/>

[![X](https://img.shields.io/twitter/follow/DevoxxGenie)](https://x.com/devoxxgenie)
![GitHub Repo stars](https://img.shields.io/github/stars/devoxx/DevoxxGenieIDEAPlugin)
![JetBrains Plugin Rating](https://img.shields.io/jetbrains/plugin/r/stars/24169-devoxxgenie)
[![Documentation](https://img.shields.io/badge/docs-genie.devoxx.com-blue)](https://genie.devoxx.com)

Devoxx Genie is a fully Java-based LLM Code Assistant plugin for IntelliJ IDEA, designed to integrate with local LLM providers such as [Ollama](https://ollama.com/), [LMStudio](https://lmstudio.ai/), [GPT4All](https://gpt4all.io/index.html), [Llama.cpp](https://github.com/ggerganov/llama.cpp), [Nativ](https://neywa-labs.github.io/nativ/), [Exo](https://github.com/exo-explore/exo), [Rapid-MLX](https://github.com/raullenchai/Rapid-MLX) and [Magnitude](https://github.com/magnitudedev/magnitude) but also cloud based LLM's such as [OpenAI](https://openai.com), [Anthropic](https://www.anthropic.com/), [Mistral](https://mistral.ai/), [Groq](https://groq.com/), [Gemini](https://aistudio.google.com/app/apikey), [DeepInfra](https://deepinfra.com/dash/deployments), [DeepSeek](https://www.deepseek.com/), [Kimi](https://platform.moonshot.ai/), [GLM](https://open.bigmodel.cn/), [OpenRouter](https://www.openrouter.ai/), [OrcaRouter](https://www.orcarouter.ai/), [UberLLM](https://uberllm.dev), [Requesty](https://requesty.ai/), [DemonRoute](https://demonroute.com), [Cloudflare AI Gateway](https://www.cloudflare.com/products/ai-gateway/), [Azure OpenAI](https://azure.microsoft.com/en-us/products/ai-services/openai-service), [Amazon Bedrock](https://aws.amazon.com/bedrock) and [NVIDIA](https://build.nvidia.com/)

**🆕 [Agent Traces](https://genie.devoxx.com/docs/features/agent-traces)** *(v1.20.0+)* — See exactly what your agent did. Turn on **Record agent traces** and every agent turn is saved, redacted, with its reasoning, tool calls, timings and full results. Open it with **View agent run** to find out why an answer went wrong, where the time went, or where the agent looped, all offline. Save a run as JSONL, or upload it to a private Hugging Face dataset and open it in the Hub's agent trace viewer to share it.

<img width="800" alt="Agent run view" src="docusaurus/static/img/agent-run-view.png">

**🆕 [Skills](https://genie.devoxx.com/blog/commands-and-skills)** — Drop portable `SKILL.md` files into `~/.devoxxgenie/skills/`, `<project>/.devoxxgenie/skills/`, `.claude/skills/` or `.agents/skills/` and the LLM activates them mid-conversation when relevant. The same files work in Claude Code, Codex and Gemini — and Custom Prompts have been renamed to **Commands** to make the distinction clear.

**🆕 [Security Scanning](https://genie.devoxx.com/docs/features/security-scanning)** — Run **Gitleaks** (secret detection), **OpenGrep** (SAST) and **Trivy** (dependency CVEs) directly from the LLM agent. Findings are automatically created as prioritised tasks in the Spec Browser for tracking and remediation!

**🆕 [Spec Driven Development (SDD)](https://genie.devoxx.com/docs/features/spec-driven-development)** — Define tasks in `Backlog.md`, browse them in the Spec Browser with Task List and Kanban Board views, then let the Agent implement them autonomously! Use the **Agent Loop** to run multiple tasks in a single batch with dependency ordering and automatic advancement.

**🆕 [AI-powered Inline Code Completion](https://genie.devoxx.com/docs/features/inline-completion)** — Get context-aware code suggestions as you type using Fill-in-the-Middle (FIM) models via Ollama or LM Studio!

**🆕 [ACP Runners](https://genie.devoxx.com/docs/features/acp-runners)** — Communicate with external agents (Kimi, Gemini CLI, Kilocode, Claude Code, Copilot) via the Agent Communication Protocol (JSON-RPC 2.0 over stdin/stdout) with structured streaming, conversation history, and capability negotiation!

**🆕 [CLI Runners](https://genie.devoxx.com/docs/features/acp-runners)** — CLI Runners let you execute prompts and spec tasks directly from DevoxxGenie's chat interface or Spec Browser using external CLI tools like Claude Code, GitHub Copilot, Codex, Gemini CLI, and Kimi.

**🆕 [Plugin Integration API](https://genie.devoxx.com/blog/devoxxgenie-plugin-integrations)** — Other IntelliJ plugins can integrate with DevoxxGenie at runtime via a reflection-based `ExternalPromptService` — no compile-time dependency required. Two real-world POCs show it in action: a [SonarLint fork](https://github.com/stephanj/sonarlint-devoxxgenie-intellij) and a [SpotBugs fork](https://github.com/stephanj/spotbugs-devoxxgenie-plugin) that each send code-quality findings to DevoxxGenie with a single click, or defer them as Backlog tasks for the SDD workflow.

With [Agent Mode](https://genie.devoxx.com/docs/features/agent-mode), MCPs and frontier models like Claude Opus 4.6, Gemini Pro, DevoxxGenie isn't just another developer tool — it's a glimpse into the future of agentic programming. One thing's clear: we're in the midst of a paradigm shift in AI-Augmented Programming (AAP) 🐒

We also support RAG-based prompt context based on your vectorized project files, diff-based review of every file an agent run changes, and LLM-driven web search with [Keenable](https://keenable.ai) (no key needed, or 100K free searches a month with a free key), [Parallel](https://parallel.ai) and [Tavily](https://tavily.com/), with source links in every `/search` answer.

[<img width="200" alt="Marketplace" src="https://github.com/devoxx/DevoxxGenieIDEAPlugin/assets/179457/1c24d692-37ea-445d-8015-2c25f63e2f90">](https://plugins.jetbrains.com/plugin/24169-devoxxgenie)
221+ Active Users

## 📚 Documentation

**[📖 Visit our comprehensive documentation at genie.devoxx.com](https://genie.devoxx.com)**

Quick links:
- [Getting Started](https://genie.devoxx.com/docs/intro) - Start using DevoxxGenie in minutes
- [Installation Guide](https://genie.devoxx.com/docs/category/installation) - Local and cloud LLM setup
- [Configuration](https://genie.devoxx.com/docs/category/configuration) - API keys, settings, and customization
- [Features](https://genie.devoxx.com/docs/category/features) - Explore all capabilities
- [Skills & Commands](https://genie.devoxx.com/blog/commands-and-skills) - LLM-activated SKILL.md files (portable across Claude Code, Codex, Gemini) and renamed slash Commands
- [Security Scanning](https://genie.devoxx.com/docs/features/security-scanning) - Gitleaks, OpenGrep and Trivy as LLM agent tools with auto-backlog task creation
- [Agent Mode](https://genie.devoxx.com/docs/features/agent-mode) - Autonomous code tools with parallel sub-agents
- [Spec Driven Development](https://genie.devoxx.com/docs/features/spec-driven-development) - Task management with Backlog.md, Kanban Board, and Agent implementation
- [Agent Loop](https://genie.devoxx.com/docs/features/sdd-agent-loop) - Batch task execution with dependency ordering and progress tracking
- [ACP Runners](https://genie.devoxx.com/docs/features/acp-runners) - Agent Communication Protocol integration with external agents
- [CLI Runners](https://genie.devoxx.com/docs/features/cli-runners) - Execute prompts and spec tasks via external CLI tools
- [Plugin Integration API](https://genie.devoxx.com/blog/devoxxgenie-plugin-integrations) - Integrate other IntelliJ plugins with DevoxxGenie at runtime
- [Inline Code Completion](https://genie.devoxx.com/docs/features/inline-completion) - AI-powered code suggestions as you type
- [Local AI Cluster (Exo)](https://genie.devoxx.com/docs/llm-providers/exo) - Distributed LLM inference across Apple Silicon devices
- [Cloudflare AI Gateway](https://genie.devoxx.com/docs/llm-providers/routers#cloudflare-ai-gateway) - One Cloudflare token unlocks every provider behind your gateway, with caching, rate limiting and analytics
- [MCP Support](https://genie.devoxx.com/docs/mcp-support) - Model Context Protocol integration
- [RAG Setup](https://genie.devoxx.com/docs/rag) - Retrieval-Augmented Generation guide
- [Troubleshooting](https://genie.devoxx.com/docs/troubleshooting) - Common issues and solutions

### 🔒 Security Scanning

**[📖 Full Security Scanning Documentation](https://genie.devoxx.com/docs/features/security-scanning)**

DevoxxGenie integrates three best-in-class open-source security scanners as **LLM agent tools**. When Agent Mode is active, the LLM can invoke them on demand, interpret the results in context, and automatically create prioritised backlog tasks for every finding.

| Scanner | What it detects | Install |
|---------|----------------|---------|
| **Gitleaks** | Hardcoded secrets, API keys, tokens | `brew install gitleaks` |
| **OpenGrep** | SAST issues — injection flaws, insecure patterns | `brew install opengrep` |
| **Trivy** | Dependency CVEs (SCA) | `brew install trivy` |

Ask the agent: *"Run a full security scan and create backlog tasks for everything you find."*

<img width="800" alt="Security scan findings as Spec Browser tasks" src="docusaurus/static/img/SecurityScanner-Tasks.jpg" />

Enable in **Settings → DevoxxGenie → Security Scanning**. Each scanner has a path browser, a Test button, and install guidance. Findings are deduplicated — re-running a scan will not create duplicate tasks.

### Spec Driven Development (SDD)

**[📖 Full SDD Documentation](https://genie.devoxx.com/docs/features/spec-driven-development)**

Spec Driven Development brings structured task management directly into your IDE. Instead of ad-hoc prompts, define your tasks in `Backlog.md` files, browse them in the **Spec Browser**, and let the Agent implement them autonomously.

**How it works:**
1. **Create tasks** — Use natural language prompts or write Backlog.md task specs manually
2. **Browse in Specs** — View tasks in a Task List or visual Kanban Board with drag-and-drop
3. **Implement with Agent** — Click "Implement with Agent" and let the AI do the work

<img width="800" alt="SDD Task List" src="docusaurus/static/img/SDD-TaskList.png" />

The Kanban Board gives you a visual overview of task status with drag-and-drop support:

<img width="800" alt="SDD Kanban Board" src="docusaurus/static/img/SDD-Kanban.png" />

17 built-in backlog tools provide full CRUD operations on tasks, documents, and milestones — all accessible to the LLM agent for autonomous project management.

#### Agent Loop — Batch Task Execution

Select multiple tasks (or click "Run All To Do") and the **Agent Loop** executes them sequentially in a single batch. Tasks are automatically sorted by dependencies using topological ordering, and each task gets a fresh conversation. The agent implements each task autonomously, and when it marks a task as Done the runner advances to the next one — with progress tracking and notifications throughout.

<img width="993" height="278" alt="weather-tasks-started" src="https://github.com/user-attachments/assets/d27617df-a403-4a27-bc63-31be9eb700d0" />

**[📖 Agent Loop Documentation](https://genie.devoxx.com/docs/features/sdd-agent-loop)**

### Agentic Programming with DevoxxGenie

#### Unlocking AI Coding Assistants: Real World Use Cases by Gunter Rotsaert
[![DevoxxGenie Deep Dive](https://github.com/user-attachments/assets/ce9eda57-95df-4ba1-bceb-9075e8765d7f)](https://youtu.be/LtAe8EB72OI?si=wVfqa_2CUt5ZtQSO)

#### Building full-stack AI agents: From project generation to code execution by Stephan Janssen
[![DevoxxGenie Demo](https://github.com/user-attachments/assets/56c786fc-281d-4d1e-a6e3-294dfb8799df)](https://www.youtube.com/watch?v=I4qPgRHCLBY)

### 🗂️ Video Tutorials:
- [Building full-stack AI agents: From project generation to code execution (Devoxx France 2025)](https://www.youtube.com/watch?v=I4qPgRHCLBY)
- [Agentic programming with DevoxxGenie (VoxxedDays Bucharest 2025)](https://www.youtube.com/watch?v=ZRNx9ZOoxsg)
- [DevoxxGenie in action (Devoxx Belgium 2024)](https://www.youtube.com/watch?v=c5EyVLAXaGQ)
- [How ChatMemory works](https://www.youtube.com/watch?v=NRAe4d7n6_4)
- [Hands-on with DevoxxGenie](https://youtu.be/Rs8S4rMTR9s?feature=shared)
- [The Era of AAP: Ai Augmented Programming using only Java](https://www.youtube.com/watch?v=yvgvALVs3xo)
- [DevoxxGenie Demo 2024](https://www.youtube.com/live/kgtctcbA6WE?feature=shared&t=124)

### Blog Posts:

- [DevoxxGenie: Your AI Assistant for IDEA](https://mydeveloperplanet.com/2024/10/08/devoxxgenie-your-ai-assistant-for-idea/)
- [The Devoxx Genie IntelliJ Plugin Provides Access to Local or Cloud Based LLM Models](https://www.infoq.com/news/2024/05/devoxx-genie-intellij-plugin/)
- [10K+ Downloads Milestone for DevoxxGenie!](https://www.linkedin.com/pulse/10k-downloads-milestone-devoxxgenie-stephan-janssen-hokce/)

### Key Features:

- **🔒 [Security Scanning](https://genie.devoxx.com/docs/features/security-scanning)** *(v0.9.17+)*: Run Gitleaks (secret detection), OpenGrep (SAST) and Trivy (SCA/CVEs) as LLM agent tools. Each finding is auto-created as a prioritised Backlog.md task. Enable in Settings → Security Scanning.
- **📋 [Spec Driven Development](https://genie.devoxx.com/docs/features/spec-driven-development)** *(v0.9.7+)*: Define tasks in Backlog.md, browse them in the Spec Browser (Task List + Kanban Board), and let the Agent implement them. 17 built-in backlog tools for full CRUD on tasks, documents, and milestones. Use the [Agent Loop](https://genie.devoxx.com/docs/features/sdd-agent-loop) to run multiple tasks in batch with dependency ordering *(v0.9.8+)*.
- **🆕 [ACP Runners](https://genie.devoxx.com/docs/features/acp-runners)** *(v0.9.10+)*: Communicate with external agents (Kimi, Gemini CLI, Kilocode, Claude Code, Copilot) via the Agent Communication Protocol with structured streaming, conversation history, and capability negotiation.
- **🔌 [Plugin Integration API](https://genie.devoxx.com/blog/devoxxgenie-plugin-integrations)** *(v0.9.12+)*: Let other IntelliJ plugins send prompts or create Backlog tasks via a reflection-based `ExternalPromptService` — no compile-time dependency required. Two POC integrations available: [SonarLint DevoxxGenie](https://github.com/stephanj/sonarlint-devoxxgenie-intellij) and [SpotBugs DevoxxGenie](https://github.com/stephanj/spotbugs-devoxxgenie-plugin).
- **🖥️ [CLI Runners](https://genie.devoxx.com/docs/features/cli-runners)** *(v0.9.9+)*: Execute prompts and spec tasks via external CLI tools (Claude Code, GitHub Copilot, Codex, Gemini CLI, Kimi) directly from the chat interface or the Spec Browser.
- **✨ [Inline Code Completion](https://genie.devoxx.com/docs/features/inline-completion)**: (v0.9.6+) AI-powered code suggestions as you type using Fill-in-the-Middle (FIM) models. Supports both Ollama and LM Studio with models like StarCoder2, Qwen2.5-Coder, and DeepSeek-Coder.
- **🤖 [Agent Mode](https://genie.devoxx.com/docs/features/agent-mode)** *(v0.9.4+)*: Autonomous code exploration and modification with built-in tools (read, write, edit, search files). Parallel sub-agents investigate multiple areas of your codebase concurrently, each with configurable provider/model. Enable in Agent Settings!
- **🔍 [Agent Traces](https://genie.devoxx.com/docs/features/agent-traces)** *(v1.20.0+)*: Record every agent turn (off by default, redacted, with an optional TruffleHog scan) and inspect it step by step in the local agent run view: reasoning, tool calls, timings, results, repeated calls and sub-agents. Export a run as JSONL or upload it to a Hugging Face dataset to view and share it in the Hub's trace viewer.
- **🛡️ [Command Blacklist](https://genie.devoxx.com/docs/features/agent-mode#command-blacklist)** *(v1.10.0+)*: Tell the agent which shell commands it may never run unsupervised. Destructive commands like `git reset --hard` or `rm -rf` are caught even inside compound commands (`cd x && git reset --hard`) and with reordered flags (`-rf` also matches `-fr`), and either force the approval dialog or are blocked outright — even when write approvals are auto-approved.
- **🍎 [Nativ](https://neywa-labs.github.io/nativ/)**: Run MLX models locally on Apple Silicon through Nativ's OpenAI-compatible server. Enable it under Settings → LLM Providers → Local and DevoxxGenie discovers every MLX model you have downloaded. Note that Nativ listens on port `8080` by default — the same port as llama.cpp — so change one of the two if you want both enabled.
- **🖥️ [Local AI Cluster](https://genie.devoxx.com/docs/llm-providers/exo)**: Pool multiple Apple Silicon devices into a single LLM inference cluster with [Exo](https://github.com/exo-explore/exo). Run models like Llama 3.1 405B across your machines with automatic device discovery, zero cloud costs, and full data privacy.
- **🍎 [Rapid-MLX](https://github.com/raullenchai/Rapid-MLX)**: Run MLX models locally on Apple Silicon through Rapid-MLX's OpenAI-compatible server. Enable it under Settings → LLM Providers → Local and DevoxxGenie discovers the served model and its context window (not yet tested against a live server).
- **⚡ [Magnitude](https://github.com/magnitudedev/magnitude)**: Run models locally with Magnitude, an inference engine that tunes its kernels to your hardware (Apple Silicon, NVIDIA, AMD, Intel or CPU). Enable it under Settings → LLM Providers → Local and DevoxxGenie lists the models Magnitude serves on `http://localhost:10100/inference/v1/` (not yet tested against a live server).
- **🔀 [LLM Routers](https://genie.devoxx.com/docs/llm-providers/routers)** *(v1.18.0+)*: Reach models from many vendors through one API key with OpenRouter, OrcaRouter, UberLLM, Requesty or DemonRoute, configured on the **Routers** settings tab. Each router is off until you enable it, and its base URL can be changed, for example to a regional endpoint.
- **☁️ [Cloudflare AI Gateway](https://genie.devoxx.com/docs/llm-providers/routers#cloudflare-ai-gateway)** *(v1.10.0+)*: Point DevoxxGenie at your Cloudflare AI Gateway and use every model behind it with a single Cloudflare token (BYOK) — your provider keys stay in Cloudflare, and you get caching, rate limiting, spend controls and per-request analytics for free.
- **🔥️ [MCP Support with Marketplace](https://genie.devoxx.com/docs/features/mcp_expanded)**: Browse and install MCP servers from the integrated marketplace. Add MCP servers and use them in your conversations!
- **🗂️ [DEVOXXGENIE.md](https://genie.devoxx.com/docs/configuration/devoxxgenie-md)**: By incorporating this into the system prompt, the LLM will gain a deeper understanding of your project and provide more relevant responses.
- **📸 [DnD images](https://genie.devoxx.com/docs/features/dnd-images)**: You can now DnD images with multimodal LLM's.
- **🧐 [RAG Support](https://genie.devoxx.com/docs/features/rag)**: Retrieval-Augmented Generation (RAG) support for automatically incorporating project context into your prompts.
- **👀 [Chat History](https://genie.devoxx.com/docs/features/chat-interface)**: Your chats are stored locally, allowing you to easily restore them in the future.
- **🧠 [Project Scanner](https://genie.devoxx.com/docs/features/project-scanner)**: Add source code (full project or by package) to prompt context when using Anthropic, OpenAI or Gemini.
- **💰 [Token Cost Calculator](https://genie.devoxx.com/docs/configuration/token-cost)**: Calculate the cost when using Cloud LLM providers.
- **🔍 [Web Search](https://genie.devoxx.com/docs/features/web-search)**: Ground answers in live web results with `/search` or the agent's `web_search` tool. Choose one provider in Settings: Keenable (works without an API key; a free key gives 100K searches a month), Parallel or Tavily. Google Custom Search is deprecated, because Google shuts the API down on January 1, 2027.
- **🏎️ [Streaming responses](https://genie.devoxx.com/docs/features/chat-interface)**: See each token as it's received from the LLM in real-time.
- **🧐 [Abstract Syntax Tree (AST) context](https://genie.devoxx.com/docs/features/project-scanner)**: Automatically include parent class and class/field references in the prompt for better code analysis.
- **💬 [Chat Memory Size](https://genie.devoxx.com/docs/features/chat-memory)**: Set the size of your chat memory, by default its set to a total of 10 messages (system + user & AI msgs).
- **☕️ 100% Java**: An IDEA plugin using local and cloud based LLM models. Fully developed in Java using [Langchain4J](https://github.com/langchain4j/langchain4j)
- **👀 [Code Highlighting](https://genie.devoxx.com/docs/features/chat-interface)**: Supports highlighting of code blocks.
- **💬 [Chat conversations](https://genie.devoxx.com/docs/features/chat-memory)**: Supports chat conversations with configurable memory size.
- **📁 [Add files & code snippets to context](https://genie.devoxx.com/docs/features/chat-interface)**: You can add open files to the chat window context for producing better answers or code snippets if you want to have a super focused window

### Start in 5 Minutes with local LLM

- Download and start [Ollama](https://ollama.com/download)
- Open terminal and download a model using command "ollama run llama3.2"
- Start your IDEA and go to plugins > Marketplace and enter "Devoxx"
- Select "DevoxxGenie" and install plugin
- In the DevoxxGenie window select Ollama and available model
- Start prompting

### Start in 2 Minutes using Cloud LLM

- Start your IDEA and go to plugins > Marketplace and enter "Devoxx"
- Select "DevoxxGenie" and install plugin
- Click on DevoxxGenie cog (settings) icon, open the **Cloud Direct** tab (or **Routers** for a router) and click on the provider link icon to create API KEY
- Paste API Key in Settings panel. On the **Routers** tab, also tick the router's checkbox
- In the DevoxxGenie window select your cloud provider and model
- Start prompting

### 🗂️ Model Context Protocol servers support

**[📖 Full MCP Documentation](https://genie.devoxx.com/docs/mcp-support)**

Initial support for Model Context Protocol (MCP) server tools including debugging of MCP requests & responses!
MCP support is a crucial feature towards ful Agentic support within DevoxxGenie.
Watch [short demo](https://www.youtube.com/watch?v=zOPhYvgJKJU) of MCP in action using DevoxxGenie

<img width="1399" alt="Screenshot 2025-03-22 at 17 29 33" src="https://github.com/user-attachments/assets/0f8f75c9-ce85-43e8-a244-aa796c85681a" />


Example of the Filesystem-server MCP which allows you to interact with the given directory.


<img width="1399" alt="Screenshot 2025-03-22 at 17 29 48" src="https://github.com/user-attachments/assets/db27a7c3-622a-4d9a-9635-5561836d28c7" />

Go to the DevoxxGenie settings to enable and add your MCP servers. Browse the **MCP Marketplace** to discover and install servers with just a few clicks!

<img width="663" height="685" alt="MCP" src="https://github.com/user-attachments/assets/cb1c62c3-7ac4-4c90-936b-c3f58deaeabf" />

<img width="901" height="596" alt="MCPMarketplace" src="https://github.com/user-attachments/assets/95298cf1-04e0-439a-86ea-db821e8565a5" />

When configured correctly you can see the tools that the MCP brings to your LLM conversations

<img width="1038" alt="Screenshot 2025-03-22 at 17 30 40" src="https://github.com/user-attachments/assets/347bcf2c-feb3-41bc-b410-7fbee2ef2f85" />

[Agentic Magic in action](https://www.youtube.com/watch?v=T3o6t8tjoq4) 👀✨🧠

### 🗂️ DEVOXXGENIE.md

**[📖 DEVOXXGENIE.md Documentation](https://genie.devoxx.com/docs/devoxxgenie-md)**

You can now generate a **DEVOXXGENIE.md** file directly from the "Prompts" plugin settings page or just use /init in the prompt input field.

<img width="998" alt="Screenshot 2025-03-14 at 17 26 43" src="https://github.com/user-attachments/assets/95f7fc0e-3764-48f9-9d3c-dc19ee4ae258" />

By incorporating this into the system prompt, the LLM will gain a deeper understanding of your project and provide more relevant responses. 
This is a first step toward enabling agentic AI features for DevoxxGenie 🔥

Once generated, you can edit the DEVOXXGENIE.md file and add more details about your project as needed.

<img width="1101" alt="Screenshot 2025-03-14 at 17 27 54" src="https://github.com/user-attachments/assets/740a1a16-33b9-4fda-898f-bc6506f9b027" />

### 📸 "I can see" DnD images

You can now drag and drop images (and project files) directly into the input field when working with multimodal LLMs like Google Gemini, Anthropic Claude, ChatGPT 4.x, 
or even local models such as [LLaVA](https://ollama.com/library/llava)

<img width="1689" alt="Screenshot 2025-01-30 at 13 26 57" src="https://github.com/user-attachments/assets/313ab609-abf1-4b3a-b4d3-3802362a713b" />
<img width="859" alt="DnDImagesExample" src="https://github.com/user-attachments/assets/b99ed4e6-091e-484f-87cf-12c879c661a5" />

You can even combine screenshots together with some code and then ask related questions!

### 🔥 RAG Feature

**[📖 Full RAG Documentation](https://genie.devoxx.com/docs/rag)**

<img width="749" alt="RAG" src="https://github.com/user-attachments/assets/ea34247a-b33d-40a2-b96a-d10de0868dfa">

Devoxx Genie now includes starting from v0.4.0 a Retrieval-Augmented Generation (RAG) feature, which enables advanced code search and retrieval capabilities. 
This feature uses a combination of natural language processing (NLP) and machine learning algorithms to analyze code snippets and identify relevant results based on their semantic meaning.

With RAG, you can:

* Search for code snippets using natural language queries
* Retrieve relevant code examples that match your query's intent
* Explore related concepts and ideas in the codebase

We currently use Ollama and Nomic Text embedding to generates vector representations of your project files.
These embedding vectors are then stored in a Chroma DB (v0.6.2) running locally within Docker. 
The vectors are used to compute similarity scores between search queries and your code all running locally.

The RAG feature is a significant enhancement to Devoxx Genie's code search capabilities, enabling developers to quickly find relevant code examples and accelerate their coding workflow.

See also [Demo](https://www.youtube.com/watch?v=VVU8x45jIt4)

Expecting to add also [GraphRAG](https://github.com/devoxx/DevoxxGenieIDEAPlugin/issues/474) in the near future.

### LLM Settings
In the IDEA settings you can modify the REST endpoints and the LLM parameters.  Make sure to press enter and apply to save your changes.

We now also support Cloud based LLMs, you can paste the API keys on the Settings page. The LLM providers are grouped in five tabs:

- **Local**: providers running on your machine, such as Ollama and LM Studio.
- **Cloud Direct**: cloud providers you have your own account with, such as OpenAI, Anthropic and Google. Prompts go straight to that provider.
- **Routers**: gateways that reach many models through one API key: OpenRouter, Cloudflare AI Gateway, OrcaRouter, UberLLM, Requesty and DemonRoute. A router only appears in the chat's provider list once you tick its checkbox.
- **Sharding**: Exo, which splits a model across several Apple Silicon devices. Other solutions are listed as coming soon.
- **Custom OpenAI**: any other OpenAI-compatible endpoint.

Routers forward your prompts and code to other providers, each with its own logging, retention and training policies. Check a router's terms before enabling it, and see the [Routers documentation](https://genie.devoxx.com/docs/llm-providers/routers).

<img width="1072" alt="The Cloud Direct tab in the LLM settings" src="docusaurus/static/img/settings-cloud-direct.png">

<img width="1072" alt="The Routers tab in the LLM settings, with its privacy warning and a checkbox per router" src="docusaurus/static/img/settings-routers.png">

### Smart Model Selection and Cost Estimation
The language model dropdown is not just a list anymore, it's your compass for smart model selection.

<img width="698" height="295" alt="Opus46" src="https://github.com/user-attachments/assets/8174c0ad-3943-4c4c-aebd-4ba50c90d015" />

See available context window sizes for each cloud model
View associated costs upfront
Make data-driven decisions on which model to use for your project

### Add Project to prompt & clipboard

You can now add the full project to your prompt IF your selected cloud LLM has a big enough window context.

![AddFull](https://github.com/devoxx/DevoxxGenieIDEAPlugin/assets/179457/be014cf1-ee01-428a-bd75-55acc82627fb)

### Calc Cost

Leverage the prompt cost calculator for precise budget management. Get real-time updates on how much of the context window you're using.

![AddCalcProject](https://github.com/devoxx/DevoxxGenieIDEAPlugin/assets/179457/0c971331-40fe-47a4-8ede-f349fa40c00c)

See the input/output costs and window context per Cloud LLM.  Eventually we'll also allow you to edit these values.

![Cost](https://github.com/devoxx/DevoxxGenieIDEAPlugin/assets/179457/422fc829-fc9f-42f4-a8e5-c33ec5a239fc)

### Handling Massive Projects?
"But wait," you might say, "my project is HUGE!" 😅 

Fear not! We've got options:

1. Leverage Gemini's Massive Context: 

Gemini's colossal 1 million token window isn't just big, it's massive. We're talking about the capacity to digest approximately 30,000 lines of code in a single go. That's enough to digest most codebases whole, from the tiniest scripts to some decent projects.

But if that's not enough you have more options...

2. Smart Filtering: 

The new "Copy Project" panel lets you: 

Exclude specific directories 
Filter by file extensions
Remove JavaDocs to slim down your context

<img width="1072" alt="ScanProject" src="https://github.com/user-attachments/assets/51523394-1b36-442b-adfa-91d0c7a8182e">

3. Selective Inclusion 

Right-click to add only the most relevant parts of your project to the context.

![RightClick](https://github.com/devoxx/DevoxxGenieIDEAPlugin/assets/179457/a86c311a-4589-41f9-bb4a-c8c4f0b884ee)

## The Power of Full Context: A Real-World Example
The DevoxxGenie project itself, at about 70K tokens, fits comfortably within most high-end LLM context windows. 
This allows for incredibly nuanced interactions – we're talking advanced queries and feature requests that leave tools like GitHub Copilot scratching their virtual heads!

## Support for JLama & LLama3.java
DevoxxGenie now also supports the 100% Modern Java LLM inference engines: [JLama](https://github.com/tjake/Jlama).

JLama offers a REST API compatible with the widely-used OpenAI API. Use the Custom OpenAI URL to connect.

![image](https://github.com/user-attachments/assets/65096be3-2b34-4fea-8295-d63e04066390)

You can also integrate it seamlessly with [Llama3.java](https://github.com/stephanj/Llama3JavaChatCompletionService) but using the Spring Boot OpenAI API wrapper coupled with the JLama DevoxxGenie option.

## Local AI Cluster with Exo

**[📖 Full Exo Documentation](https://genie.devoxx.com/docs/llm-providers/exo)**

Pool the compute power of multiple Apple Silicon devices into a single, unified LLM inference cluster using [Exo](https://github.com/exo-explore/exo). Run large models like Llama 3.1 405B that don't fit on a single machine — split across your MacBook, Mac Studio, and Mac Mini over Thunderbolt or network.

<img width="800" alt="Exo distributed AI cluster dashboard" src="docusaurus/static/img/exo-dashboard-cluster-view.png" />

- **Automatic Device Discovery**: Exo detects nearby devices automatically and distributes model layers using pipeline or tensor parallelism — no manual configuration needed.
- **OpenAI-Compatible API**: DevoxxGenie connects to your Exo cluster just like any other local provider. Run powerful models entirely on your own hardware with zero cloud costs and full data privacy.
- **Supported Models**: Llama 3.x (8B–405B), DeepSeek, Qwen, Mistral, and more — see the [full list](https://genie.devoxx.com/docs/llm-providers/exo#supported-models).

## Test Driven Generation (TDG) - Experimental

Write a unit test and let DevoxxGenie generated the implementation for that unit test. 
This approach was explained by Bouke Nijhuis in his [Devoxx Belgium presentation](https://youtu.be/YRFpyGbp6h4?si=mYzJuVRMnclZJMIM)

An demo on how to accomplish this can be seen in this 𝕏 [post](https://x.com/Stephan007/status/1854949507710198209).

## DeepSeek R1 & DevoxxGenie 🔥

As of today (February 2, 2025), alongside the DeepSeek API Key, you can access the full 671B model for FREE using either [Nvidia](https://build.nvidia.com/deepseek-ai/deepseek-r1) or [Chutes](https://chutes.ai)!
Simply update the Custom OpenAI URL, Model and API Key on the Settings page as follows:

<img width="1199" alt="Screenshot 2025-02-01 at 14 09 02" src="https://github.com/user-attachments/assets/dfdf0b14-b6af-4e01-ab37-5ff2a92035c9" />

Chutes URL : https://chutes-deepseek-ai-deepseek-r1.chutes.ai/v1/

Nvidia URL : https://integrate.api.nvidia.com/v1

## Grok & DevoxxGenie

Create an account on [Grok](https://console.x.ai/) and generated an API Key.  Now open the DevoxxGenie settings and enter the OpenAI compliant URL for Grok, the model you want to use and your API Key.

<img width="932" alt="Screenshot 2025-02-18 at 08 52 27" src="https://github.com/user-attachments/assets/1b1dfc7b-25b1-4be8-8687-fe042f6043a8" />


### Installation:

**[📖 Full Installation Guide](https://genie.devoxx.com/docs/category/installation)**

- **From IntelliJ IDEA**: Go to `Settings` -> `Plugins` -> `Marketplace` -> Enter 'Devoxx' to find [plugin](https://plugins.jetbrains.com/plugin/24169-devoxxgenie) OR Install plugin from Disk
- **From Source Code**: Clone the repository, build the plugin using `./gradlew buildPlugin`, and install the plugin from the `build/distributions` directory and select file 'DevoxxGenie-X.Y.Z.zip'

### Requirements:

- **IntelliJ** minimum version is 2023.3.4
- **Java** minimum version is JDK 17

### Build

Gradle IntelliJ Plugin prepares a ZIP archive when running the buildPlugin task.  
You'll find it in the build/distributions/ directory

```shell
./gradlew buildPlugin 
```

### Testing on Different IntelliJ Versions

You can test the plugin on multiple IntelliJ IDEA versions to ensure compatibility:

```shell
# Test on IntelliJ 2024.3 (default baseline)
./gradlew runIde

# Test on IntelliJ 2025.1
./gradlew runIde -PideVersion=2025.1.1

# Test on IntelliJ 2025.2
./gradlew runIde -PideVersion=2025.2.2

# Test on IntelliJ 2025.3 (latest stable)
./gradlew runIde -PideVersion=2025.3.3
```

> **Note**: First run on a new version will download the IDE (~500MB-1GB), which may take several minutes.

#### Automated Compatibility Verification

Run the automated plugin verification against multiple IDE versions:

```shell
./gradlew verifyPlugin
```

This checks API compatibility without launching the full IDE.

### Publish plugin

It is recommended to use the publishPlugin task for releasing the plugin

```shell
./gradlew publishPlugin
```


### Usage:
1) Select an LLM provider from the DevoxxGenie panel (right corner)
2) Select some code 
4) Enter shortcode command review, explain, generate unit tests of the selected code or enter a custom prompt.

Enjoy!


## Privacy & Anonymous Usage Analytics

To guide which LLM providers and models receive engineering investment, DevoxxGenie collects **anonymous** usage data when you run a prompt or change models.

**What is sent:**
- An anonymous install ID (UUID), generated once and stored locally
- A per-launch session ID (random 10-digit number)
- Plugin version and IDE version
- LLM provider name (e.g. `anthropic`, `ollama`)
- LLM model name (e.g. `claude-3-5-sonnet`)

**What is never sent:**
- Prompt text, response text, conversation history
- File content, file paths, project name, git remote
- API keys, credentials, user name, email
- Token counts or cost data

A first-launch notification asks for your consent before any data is sent. You can change this at any time in **Settings → DevoxxGenie → General**.

## Contribute

**[📖 Contributing Guide](https://genie.devoxx.com/docs/contributing)**

### Understanding the Prompt Flow

The DevoxxGenie IDEA Plugin processes user prompts through the following steps:

### 1️⃣ User Inputs a Prompt
- [`UserPromptPanel`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/UserPromptPanel.java) → Captures the prompt from the UI.
- [`PromptSubmissionListener.onPromptSubmitted()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/listener/PromptSubmissionListener.java) → Listens for the submission event.
- [`PromptExecutionController.handlePromptSubmission()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/controller/PromptExecutionController.java) → Starts execution.

### 2️⃣ Processing the Prompt
- [`PromptExecutionService.executeQuery()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/PromptExecutionService.java) → Handles token usage calculations and checks RAG/GitDiff settings.
- [`ChatPromptExecutor.executePrompt()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/ChatPromptExecutor.java) → Dispatches the prompt to the selected **LLM provider**.
- [`LLMProviderService.getAvailableModelProviders()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/LLMProviderService.java) → Retrieves the appropriate model from `ChatModelFactory`.

### 3️⃣ LLM Model Inference
- [`ChatModelFactory.getModels()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/ChatModelFactory.java) → Gets the models for the select LLM provider
- **Cloud-based LLMs:**
  - [`OpenAIChatModelFactory.createChatModel()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/cloud/openai/OpenAIChatModelFactory.java)
  - [`AnthropicChatModelFactory.createChatModel()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/cloud/anthropic/AnthropicChatModelFactory.java)
  - ...
    
- **Local models:**
  - [`OllamaChatModelFactory.createChatModel()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/local/ollama/OllamaChatModelFactory.java)
  - [`GPT4AllChatModelFactory.createChatModel()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/local/gpt4all/GPT4AllChatModelFactory.java)
  - ...

### 4️⃣ Response Handling
- **If streaming is enabled:**
  - [`StreamingPromptExecutor.execute()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/streaming/StreamingPromptExecutor.java) → Begins token-by-token streaming.
  - [`ChatStreamingResponsePanel.createHTMLRenderer()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/ChatStreamingResponsePanel.java) → Updates UI in real time.

- **If non-streaming:**
  - [`PromptExecutionService.executeQuery()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/PromptExecutionService.java) → Formats the full response.
  - [`ChatResponsePanel.displayResponse()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/ChatResponsePanel.java) → Renders the text and code blocks.

### 5️⃣ Enhancements (RAG)
#### **RAG (Retrieval-Augmented Generation)**
- **Indexing Source Code for Retrieval**
  - [`ProjectIndexerService.indexFiles()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/rag/ProjectIndexerService.java) → Indexes project files
  - [`ChromaDBIndexService.storeEmbeddings()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/chromadb/ChromaEmbeddingService.java) → Stores embeddings in **ChromaDB**.

- **Retrieval & Augmentation**
  - [`SemanticSearchService.search()`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/service/rag/SemanticSearchService.java) → Fetches relevant indexed code.
  - [`SemanticSearchReferencesPanel`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/chatresponse/SemanticSearchReferencesPanel.java) → Displays retrieved results.

### 6️⃣ Final Display
- The response is rendered in `ChatResponsePanel` with:
  - [`ResponseHeaderPanel`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/chatresponse/ResponseHeaderPanel.java) → Shows metadata (LLM name, execution time).
  - [`ResponseDocumentPanel`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/chatresponse/ResponseDocumentPanel.java) → Formats text & code snippets.
  - [`MetricExecutionInfoPanel`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/chatresponse/MetricExecutionInfoPanel.java) → Displays token usage and cost.

### Understanding the Flow

Below is a **detailed flow diagram** illustrating this workflow:

![DevoxxGenie Prompt Flow](docs/prompt_flow.png)

---

### How to Get Started

- Start by **exploring [`PromptExecutionController.java`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/controller/PromptExecutionController.java)** to see how prompts are routed.
- Modify [`ChatResponsePanel.java`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/ui/panel/ChatResponsePanel.java) if you want to **enhance response rendering**.
- To **add a new LLM provider**, create a factory under [`chatmodel/cloud/`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/cloud/) or [`chatmodel/local/`](https://github.com/devoxx/DevoxxGenieIDEAPlugin/blob/master/src/main/java/com/devoxx/genie/chatmodel/local/).

Want to contribute? **Submit a PR!** 🚀
