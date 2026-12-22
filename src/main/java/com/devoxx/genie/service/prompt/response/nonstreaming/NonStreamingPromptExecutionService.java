package com.devoxx.genie.service.prompt.response.nonstreaming;

import com.devoxx.genie.model.enumarations.ModelProvider;
import com.devoxx.genie.model.request.ChatMessageContext;
import com.devoxx.genie.service.FileListManager;
import com.devoxx.genie.service.agent.AgentLoopTracker;
import com.devoxx.genie.service.trace.AgentTraceRecorder;
import com.devoxx.genie.service.agent.AgentToolProviderFactory;
import com.devoxx.genie.service.agent.ToolErrorRecovery;
import com.devoxx.genie.service.analytics.FeatureUsageTracker;
import com.devoxx.genie.service.mcp.MCPExecutionService;
import com.devoxx.genie.service.prompt.steering.SteeringMessageInjector;
import com.devoxx.genie.service.prompt.steering.SteeringMessageQueue;
import com.devoxx.genie.service.mcp.MCPService;
import com.devoxx.genie.service.prompt.error.ExecutionException;
import com.devoxx.genie.service.prompt.error.ModelException;
import com.devoxx.genie.service.prompt.error.PromptErrorHandler;
import com.devoxx.genie.service.prompt.memory.ChatMemoryManager;
import com.devoxx.genie.service.prompt.threading.ThreadPoolManager;
import com.devoxx.genie.ui.settings.DevoxxGenieStateService;
import com.devoxx.genie.util.ChatMessageContextUtil;
import com.devoxx.genie.util.TemplateVariableEscaper;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.AiServices;

import dev.langchain4j.service.tool.ToolProvider;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
public class NonStreamingPromptExecutionService {

    @Getter
    private volatile boolean running = false;

    private final ChatMemoryManager chatMemoryManager;
    private final ThreadPoolManager threadPoolManager;
    // Per-tab state for parallel execution support
    private final Map<String, CompletableFuture<ChatResponse>> queryFutures = new ConcurrentHashMap<>();
    private final Map<String, AgentLoopTracker> trackers = new ConcurrentHashMap<>();

    public NonStreamingPromptExecutionService() {
        this.chatMemoryManager = ChatMemoryManager.getInstance();
        this.threadPoolManager = ThreadPoolManager.getInstance();
    }

    @NotNull
    public static NonStreamingPromptExecutionService getInstance() {
        return ApplicationManager.getApplication().getService(NonStreamingPromptExecutionService.class);
    }

    /**
     * Execute the query with the given language text pair and chat language model.
     *
     * @param chatMessageContext the chat message context
     * @return the response future
     */
    public @NotNull CompletableFuture<ChatResponse> executeQuery(@NotNull ChatMessageContext chatMessageContext) {
        log.debug("Execute query : {}", chatMessageContext);

        // Cancel any existing query for this tab only (not all tabs)
        String tabKey = chatMessageContext.getTabId() != null ? chatMessageContext.getTabId() : "default";
        cancelExecutingQueryForTab(tabKey);

        Project project = chatMessageContext.getProject();

        long startTime = System.currentTimeMillis();
        running = true;

        // Create new future for the current query
        CompletableFuture<ChatResponse> queryFuture = CompletableFuture
            .supplyAsync(
                () -> processChatMessage(chatMessageContext),
                threadPoolManager.getPromptExecutionPool()
            );

        // Apply a wall-clock cap to every prompt — simple prompts use the per-request timeout,
        // agent/MCP conversations use the agent cap, but never shorter than the per-request
        // timeout so one configured round trip can always finish (issue #1486). The agent cap
        // is a safety net against silent hangs (e.g. an MCP tool that never returns);
        // individual HTTP round trips still have their own per-request timeouts via the
        // Langchain4j SDK.
        DevoxxGenieStateService settings = DevoxxGenieStateService.getInstance();
        boolean isAgentOrMcp = Boolean.TRUE.equals(settings.getAgentModeEnabled())
                || MCPService.isMCPEnabled();
        long timeoutSeconds = resolveTimeoutSeconds(
                chatMessageContext.getTimeout(),
                isAgentOrMcp,
                settings.getAgentMaxExecutionTimeSeconds());
        queryFuture = queryFuture.orTimeout(timeoutSeconds, TimeUnit.SECONDS);

        queryFuture = queryFuture
            .thenApply(result -> {
                chatMessageContext.setExecutionTimeMs(System.currentTimeMillis() - startTime);
                return result;
            })
            .exceptionally(throwable -> {
                // Ignore cancellation exceptions
                if (!(throwable instanceof CancellationException) &&
                    !(throwable.getCause() instanceof CancellationException)) {
                    // Create a specific execution exception and handle it with our standardized handler
                    ExecutionException executionError = new ExecutionException(
                        "Error occurred while processing chat message", throwable);
                    PromptErrorHandler.handleException(project, executionError, chatMessageContext);
                }
                // The PromptErrorHandler will handle appropriate recovery like removing failed exchanges
                return null;
            })
            .whenComplete((response, throwable) -> {
                // Clear the per-tab future reference when done
                queryFutures.remove(tabKey);
                AgentLoopTracker finishedTracker = trackers.remove(tabKey);
                running = !queryFutures.isEmpty(); // Still running if other tabs have active queries

                // Emit `agent` feature_used with the tracker's final call count — fires on
                // success, error, and cancellation (task-209 AC #23).
                if (finishedTracker != null) {
                    FeatureUsageTracker.agentCompleted(chatMessageContext, finishedTracker.getCallCount());
                }

                // Add file references if any, similar to StreamingResponseHandler
                String tabIdForFiles = chatMessageContext.getTabId();
                if (response != null && !FileListManager.getInstance().isEmpty(project, tabIdForFiles)) {
                    log.debug("Adding file references for non-streaming response");
                    chatMessageContext.setFileReferences(FileListManager.getInstance().getFiles(project, tabIdForFiles));
                }
            });

        // Store the future for potential cancellation (per tab)
        queryFutures.put(tabKey, queryFuture);

        return queryFuture;
    }

    /**
     * Resolve the wall-clock cap (seconds) for a prompt's overall future.
     *
     * <p>Agent/MCP conversations use {@code agentCapSeconds} (default
     * {@link com.devoxx.genie.model.Constant#AGENT_MAX_EXECUTION_SECONDS}) because they make
     * multiple tool round-trips and the per-request HTTP timeout is not a sufficient safety
     * net. The cap never goes below the caller's per-request {@code requestedSeconds}: a
     * configured round trip longer than the agent cap would otherwise be killed mid-flight
     * while its HTTP request keeps running (issue #1486). Simple prompts use the per-request
     * {@code requestedSeconds} directly (fallback 60s when unset).
     *
     * <p>Package-private for unit testing.
     */
    static long resolveTimeoutSeconds(Integer requestedSeconds, boolean isAgentOrMcp, Integer agentCapSeconds) {
        long requested = requestedSeconds == null || requestedSeconds <= 0 ? 60L : requestedSeconds;
        if (isAgentOrMcp) {
            long agentCap = agentCapSeconds == null || agentCapSeconds <= 0
                    ? com.devoxx.genie.model.Constant.AGENT_MAX_EXECUTION_SECONDS
                    : agentCapSeconds;
            return Math.max(agentCap, requested);
        }
        return requested;
    }

    /**
     * Cancel the executing query for a specific tab.
     */
    public void cancelExecutingQueryForTab(@NotNull String tabKey) {
        AgentLoopTracker tracker = trackers.remove(tabKey);
        if (tracker != null) {
            tracker.cancel();
        }

        CompletableFuture<ChatResponse> future = queryFutures.remove(tabKey);
        if (future != null && !future.isDone()) {
            future.cancel(true);
            if (MCPService.isMCPEnabled()) {
                MCPExecutionService.getInstance().clearClientCache();
            }
        }
        running = !queryFutures.isEmpty();
    }

    /**
     * Cancel all executing queries (legacy project-wide cancel).
     */
    public void cancelExecutingQuery() {
        for (String key : new java.util.ArrayList<>(queryFutures.keySet())) {
            cancelExecutingQueryForTab(key);
        }
    }

    /**
     * Process the chat message and generate a response.
     */
    private @NotNull ChatResponse processChatMessage(ChatMessageContext chatMessageContext) {
        try {
            Project project = chatMessageContext.getProject();
            ChatModel chatModel = chatMessageContext.getChatModel();

            ChatMemory chatMemory = chatMemoryManager.getChatMemory(chatMessageContext.getMemoryKey());

            // When images are present, bypass AiServices (which only supports text)
            // and call chatModel directly with the multimodal UserMessage
            if (ChatMessageContextUtil.hasMultimodalContent(chatMessageContext)) {
                log.info("Multimodal content detected — using direct chat model call (bypassing AiServices)");
                return executeDirectChat(chatModel, chatMemory, chatMessageContext.getUserMessage());
            }

            Assistant assistant = buildAssistant(chatModel, chatMemory, project, chatMessageContext.getMemoryKey());

            // Try agent mode first, then fall back to MCP-only. Thread the per-prompt MCP
            // counter so MCP-inside-agent invocations are counted (task-209 AC #24).
            ToolProvider toolProvider = AgentToolProviderFactory.createToolProvider(project, chatMessageContext.getMcpCallCount());
            if (toolProvider instanceof AgentLoopTracker tracker) {
                String tKey = chatMessageContext.getTabId() != null ? chatMessageContext.getTabId() : "default";
                trackers.put(tKey, tracker);
            }
            if (toolProvider == null && MCPService.isMCPEnabled()) {
                toolProvider = MCPExecutionService.getInstance()
                        .createMCPToolProvider(project, chatMessageContext.getMcpCallCount());
            }

            String userMessage = chatMessageContext.getUserMessage().singleText();
            String cleanText = TemplateVariableEscaper.escape(userMessage);

            if (toolProvider == null) {
                return executeDirectChat(chatModel, chatMemory, UserMessage.from(cleanText));
            }

            log.debug("Tool provider created for non-streaming prompt");
            var assistantBuilder = AiServices.builder(Assistant.class)
                    .chatModel(chatModel)
                    .chatMemoryProvider(memoryId -> chatMemory)
                    .systemMessageProvider(memoryId -> buildToolSystemPrompt(project,
                            chatMessageContext.getMemoryKey(), chatMessageContext.getProjectContext()))
                    .toolProvider(toolProvider);
            // Issue #1193: turn hallucinated-tool-name / bad-arguments throws into
            // error tool-results so chat memory never ends up with a dangling tool_use.
            ToolErrorRecovery.configure(assistantBuilder);
            if (toolProvider instanceof AgentLoopTracker tracker) {
                // Issue #1188: Langchain4j defaults maxToolCallingRoundTrips to 100,
                // which silently overrides user-configured tool-call limits above 100.
                assistantBuilder.maxToolCallingRoundTrips(tracker.getMaxToolCallingRoundTrips());
            }
            // Issue #1241: allow mid-task steering — user messages typed while the
            // agent loop runs are injected into the next round-trip request.
            String memoryKey = chatMessageContext.getMemoryKey();
            SteeringMessageQueue steeringQueue = SteeringMessageQueue.getInstance();
            assistantBuilder.chatRequestTransformer(new SteeringMessageInjector(steeringQueue, memoryKey, chatMemory));
            steeringQueue.activate(memoryKey);
            // task-279: opt-in agent trace recording (no-op unless enabled in Settings).
            AgentTraceRecorder.registerForTurn(assistantBuilder, memoryKey);
            assistant = assistantBuilder.build();

            AiMessage queryResponse = assistant.chat(cleanText);

            return ChatResponse.builder()
                    .aiMessage(queryResponse)
                    .build();

        } catch (Exception e) {
            // Thread interruption is likely from cancellation, so we handle it specially
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException("Query was cancelled");
            }
            
            log.error(e.getMessage());
            if (chatMessageContext.getLanguageModel().getProvider().equals(ModelProvider.Jan)) {
                // Use our own ModelException instead of the generic ModelNotActiveException
                throw new ModelException(
                    "Selected Jan model is not active. Download and make it active or add API Key in Jan settings.", e);
            }

            // Let the ChatMemoryManager handle removing the last message on error (tab-aware)
            chatMemoryManager.removeLastMessageByKey(chatMessageContext.getMemoryKey());

            // Use our own ModelException instead of the generic ProviderUnavailableException
            throw new ModelException("Provider unavailable: " + e.getMessage(), e);
        }
    }


    private static @NotNull ChatResponse executeDirectChat(@NotNull ChatModel chatModel,
                                                           @NotNull ChatMemory chatMemory,
                                                           @NotNull UserMessage userMessage) {
        chatMemory.add(userMessage);
        List<ChatMessage> messages = chatMemory.messages();
        ChatResponse response = chatModel.chat(messages);
        chatMemory.add(response.aiMessage());
        return response;
    }

    private static @NotNull String buildToolSystemPrompt(@NotNull Project project,
                                                         String memoryKey,
                                                         @Nullable String projectContext) {
        return ChatMemoryManager.buildAugmentedSystemPrompt(project, memoryKey, projectContext);
    }

    private static Assistant buildAssistant(ChatModel chatModel,
                                           ChatMemory chatMemory,
                                           @NotNull Project project,
                                           String memoryKey) {
        return AiServices.builder(Assistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> chatMemory)
                .systemMessageProvider(memoryId -> ChatMemoryManager.buildAugmentedSystemPrompt(project, memoryKey))
                .build();
    }

    /**
     * The Code Assistant chat method. Returns the full {@link AiMessage} (not a plain
     * String) so provider thinking/reasoning survives the AiServices round-trip.
     */
    interface Assistant {
        AiMessage chat(String userMessage);
    }
}
