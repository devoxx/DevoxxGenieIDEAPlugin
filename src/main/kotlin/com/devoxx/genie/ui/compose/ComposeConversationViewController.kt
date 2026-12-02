package com.devoxx.genie.ui.compose

import androidx.compose.ui.awt.ComposePanel
import com.devoxx.genie.model.activity.ActivityMessage
import com.devoxx.genie.model.request.ChatMessageContext
import com.devoxx.genie.service.agent.AgentFileChangeTracker
import com.devoxx.genie.ui.compose.model.ChangedFileUiModel
import com.devoxx.genie.ui.compose.model.TerminalState
import com.devoxx.genie.ui.compose.model.AgentRunUiState
import com.devoxx.genie.ui.compose.screen.ConversationScreen
import com.devoxx.genie.ui.compose.viewmodel.ConversationViewModel
import com.devoxx.genie.ui.util.EditorOpener
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import java.awt.BorderLayout
import java.util.ResourceBundle
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Compose for Desktop implementation of [ConversationViewController].
 * Replaces the JCEF-based ConversationWebViewController.
 */
class ComposeConversationViewController(
    private val project: Project? = null,
    private val onCustomPromptClick: (String) -> Unit = {},
    /** Routes a Retry click back through the normal prompt-submission flow. */
    private val onRetryPrompt: (String) -> Unit = {},
) : ConversationViewController {

    private val viewModel = ConversationViewModel(project, onRetryPrompt = onRetryPrompt)
    private var composeInitFailed = false

    private val composePanel: JComponent = createComposePanel()

    /**
     * Creates the ComposePanel wrapped in a safe container that catches Skiko/Direct3D
     * native library errors (UnsatisfiedLinkError) on certain Windows GPU configurations.
     * Automatically retries with software rendering on failure, and only falls back to
     * a Swing error panel if software rendering also fails.
     */
    private fun createComposePanel(): JComponent {
        return SafeComposeContainer(
            createCompose = {
                ComposePanel().apply {
                    setContent {
                        ConversationScreen(
                            viewModel = viewModel,
                            onFileClick = ::openFileInEditor,
                            onChangedFileClick = ::openAgentChangeDiff,
                            onCustomPromptClick = onCustomPromptClick,
                            onRetryClick = viewModel::onRetryClicked,
                            onOpenAgentSettings = ::openAgentSettings,
                            onOpenLogs = ::openLogsToolWindow,
                            onAddMcpClick = ::openMcpSettings,
                            onAddSkillClick = ::openSkillSettings,
                        )
                    }
                }
            },
            onInitFailure = { error ->
                LOG.error("Compose/Skiko initialization failed. " +
                    "Hardware rendering and software rendering fallback both failed. " +
                    "Try updating your GPU drivers or adding -Dskiko.renderApi=SOFTWARE " +
                    "to the IDE VM options.", error)
                composeInitFailed = true
            },
            onSoftwareFallback = {
                LOG.info("Compose/Skiko initialized with software rendering fallback " +
                    "due to GPU driver incompatibility")
            }
        )
    }

    private fun openFileInEditor(path: String) {
        val proj = project ?: return
        // Also passed straight to Compose as onFileClick; Compose click handlers do not run on
        // the EDT, and both the VFS lookup and opening an editor require it.
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
            if (proj.isDisposed) return@invokeLater
            val virtualFile = LocalFileSystem.getInstance().findFileByPath(path) ?: return@invokeLater
            EditorOpener.open(proj, virtualFile, true)
        }
    }

    /**
     * Opens the IDE diff for a file an agent run changed. The before-snapshot lives in the
     * tracker; if its run has aged out of the retention window there is nothing to show, so
     * the file is opened in the editor instead of failing silently.
     */
    private fun openAgentChangeDiff(file: ChangedFileUiModel) {
        val proj = project ?: return
        // Compose click handlers do not run on the EDT, and both the VFS lookup and
        // DiffManager require it.
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
            val change = AgentFileChangeTracker.getInstance(proj)
                .findChange(file.messageId, file.absolutePath)
                .orElse(null)
            if (change == null || !change.diffable()) {
                // The run aged out of the retention window: no snapshot left to diff against,
                // so show the file itself rather than doing nothing.
                openFileInEditor(file.absolutePath)
            } else {
                AgentFileChangeTracker.getInstance(proj).showDiff(change)
            }
        }
    }

    /** Focuses the DevoxxGenie Logs tool window — the full, untruncated activity trace. */
    private fun openLogsToolWindow() {
        val proj = project ?: return
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
            try {
                com.intellij.openapi.wm.ToolWindowManager.getInstance(proj)
                    .getToolWindow("DevoxxGenieActivityLogs")
                    ?.show()
            } catch (e: Exception) {
                LOG.warn("Could not open the DevoxxGenie Logs tool window", e)
            }
        }
    }

    /** Opens Settings → DevoxxGenie → Agent Mode (loop-limit notice affordance). */
    private fun openAgentSettings() {
        try {
            com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                .showSettingsDialog(project, "Agent Mode")
        } catch (e: Exception) {
            LOG.warn("Could not open Agent settings", e)
        }
    }

    /** Opens Settings → DevoxxGenie → MCP Settings (welcome-page "Add MCP" affordance). */
    private fun openMcpSettings() {
        try {
            com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                .showSettingsDialog(project, "MCP Settings")
        } catch (e: Exception) {
            LOG.warn("Could not open MCP settings", e)
        }
    }

    /** Opens Settings → DevoxxGenie → Skills (welcome-page "Add Skill" affordance). */
    private fun openSkillSettings() {
        try {
            com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                .showSettingsDialog(project, "Skills")
        } catch (e: Exception) {
            LOG.warn("Could not open Skills settings", e)
        }
    }

    // ---- ConversationViewController ----

    override fun isInitialized(): Boolean = true

    override fun ensureBrowserInitialized(callback: Runnable) = callback.run()

    override fun dispose() { /* ComposePanel lifecycle is managed by Swing */ }

    override fun getComponent(): JComponent = composePanel

    override fun loadWelcomeContent(resourceBundle: ResourceBundle) {
        viewModel.loadWelcomeContent(resourceBundle)
    }

    override fun updateCustomPrompts(resourceBundle: ResourceBundle) {
        viewModel.updateCustomPrompts(resourceBundle)
    }

    override fun cancelPendingWelcomeLoad() {
        viewModel.cancelPendingWelcomeLoad()
    }

    override fun addChatMessage(chatMessageContext: ChatMessageContext) {
        viewModel.addChatMessage(chatMessageContext)
    }

    override fun addUserPromptMessage(chatMessageContext: ChatMessageContext) {
        viewModel.addUserPromptMessage(chatMessageContext)
    }

    override fun addSteeringMessage(text: String) {
        viewModel.addSteeringMessage(text)
    }

    override fun addQueuedPromptMessage(text: String) {
        viewModel.addQueuedPromptMessage(text)
    }

    override fun removeSteeringMessage(text: String) {
        viewModel.removeSteeringMessage(text)
    }

    override fun updateAiMessageContent(chatMessageContext: ChatMessageContext) {
        viewModel.updateAiMessageContent(chatMessageContext)
    }

    override fun addFileReferences(chatMessageContext: ChatMessageContext, files: List<VirtualFile>) {
        viewModel.addFileReferences(chatMessageContext, files)
    }

    override fun addChangedFiles(
        chatMessageContext: ChatMessageContext,
        changes: List<AgentFileChangeTracker.FileChange>,
    ) {
        viewModel.addChangedFiles(chatMessageContext, changes)
    }

    override fun addSystemMessage(markdownContent: String) {
        viewModel.addSystemMessage(markdownContent)
    }

    override fun onActivityMessage(message: ActivityMessage) {
        viewModel.onActivityMessage(message)
    }

    override fun onActivityMessage(message: ActivityMessage, expectedGeneration: Int) {
        viewModel.onActivityMessage(message, expectedGeneration)
    }

    override fun currentActivityGeneration(): Int = viewModel.activityGeneration()

    override fun deactivateActivityHandlers() {
        viewModel.deactivateActivityHandlers()
    }

    override fun hideLoadingIndicator(messageId: String) {
        viewModel.hideLoadingIndicator(messageId)
    }

    override fun markMCPLogsAsCompleted(messageId: String) {
        viewModel.markMCPLogsAsCompleted(messageId)
    }

    override fun setTerminalState(messageId: String, state: TerminalState, errorText: String?) {
        viewModel.setTerminalState(messageId, state, errorText)
    }

    override fun clearConversation() {
        viewModel.clearConversation()
    }

    override fun refreshForNewConversation() {
        viewModel.refreshForNewConversation()
    }

    /** Updates the "View agent run" toolbar button (TASK-284). Call on the EDT. */
    fun setAgentRunState(state: AgentRunUiState) {
        viewModel.agentRun = state
    }

    /** Sets what the "View agent run" toolbar button does (TASK-284). */
    fun setOnViewAgentRunClick(action: Runnable) {
        viewModel.onViewAgentRunClick = { action.run() }
    }

    override fun setRestoringConversation(restoring: Boolean) {
        viewModel.setRestoringConversation(restoring)
    }

    override fun themeChanged(isDarkTheme: Boolean) {
        if (composeInitFailed) return
        viewModel.onThemeChanged(isDarkTheme)
        composePanel.revalidate()
        composePanel.repaint()
    }

    override fun appearanceSettingsChanged() {
        if (composeInitFailed) return
        viewModel.onAppearanceSettingsChanged()
        composePanel.revalidate()
        composePanel.repaint()
    }

    companion object {
        private val LOG = Logger.getInstance(ComposeConversationViewController::class.java)
    }
}
