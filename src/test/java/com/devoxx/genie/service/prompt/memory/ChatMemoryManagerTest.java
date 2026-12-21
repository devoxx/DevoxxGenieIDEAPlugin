package com.devoxx.genie.service.prompt.memory;

import com.devoxx.genie.model.request.ChatMessageContext;
import com.devoxx.genie.service.mcp.MCPService;
import com.devoxx.genie.service.skill.SkillRegistry;
import com.devoxx.genie.ui.settings.DevoxxGenieStateService;
import com.intellij.openapi.project.Project;
import dev.langchain4j.data.message.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatMemoryManagerTest {

    @Mock
    private ChatMemoryService mockChatMemoryService;

    @Mock
    private Project mockProject;

    @Mock
    private ChatMessageContext mockContext;

    private ChatMemoryManager chatMemoryManager;

    private static final String TEST_MEMORY_KEY = "test-project-hash";

    @BeforeEach
    void setUp() {
        lenient().when(mockContext.getProject()).thenReturn(mockProject);
        lenient().when(mockContext.getId()).thenReturn("test-id");
        lenient().when(mockContext.getMemoryKey()).thenReturn(TEST_MEMORY_KEY);

        try (MockedStatic<ChatMemoryService> chatMemoryServiceMockedStatic = Mockito.mockStatic(ChatMemoryService.class)) {
            chatMemoryServiceMockedStatic.when(ChatMemoryService::getInstance).thenReturn(mockChatMemoryService);
            chatMemoryManager = new ChatMemoryManager();
        }
    }

    @Test
    void testAddUserMessagePreservesImageContent() {
        // Create a multimodal UserMessage with text + image
        UserMessage multimodalMessage = UserMessage.from(
                TextContent.from("Describe this image"),
                ImageContent.from("base64data", "image/png")
        );

        when(mockContext.getUserMessage()).thenReturn(multimodalMessage);

        // Capture the message added to memory
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        chatMemoryManager.addUserMessage(mockContext);

        verify(mockChatMemoryService).addMessageByKey(eq(TEST_MEMORY_KEY), messageCaptor.capture());

        ChatMessage captured = messageCaptor.getValue();
        assertInstanceOf(UserMessage.class, captured);
        UserMessage capturedUserMessage = (UserMessage) captured;

        // Should still be multimodal
        assertFalse(capturedUserMessage.hasSingleText());

        List<Content> contents = capturedUserMessage.contents();
        assertEquals(2, contents.size());
        assertInstanceOf(TextContent.class, contents.get(0));
        assertInstanceOf(ImageContent.class, contents.get(1));

        // Verify the image data is preserved
        ImageContent imageContent = (ImageContent) contents.get(1);
        assertEquals("image/png", imageContent.image().mimeType());
        assertEquals("base64data", imageContent.image().base64Data());
    }

    @Test
    void testAddUserMessagePreservesKotlinInPrompt() {
        when(mockProject.getLocationHash()).thenReturn(TEST_MEMORY_KEY);
        String kotlin = "${result.ifEmpty { \"EMPTY\" }}";
        ChatMessageContext context = ChatMessageContext.builder()
                .project(mockProject)
                .userPrompt(kotlin + "\n{{title}}")
                .build();

        chatMemoryManager.addUserMessage(context);

        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(mockChatMemoryService).addMessageByKey(eq(TEST_MEMORY_KEY), messageCaptor.capture());
        UserMessage message = assertInstanceOf(UserMessage.class, messageCaptor.getValue());
        assertEquals(kotlin + "\n\\{\\{title\\}\\}", message.singleText());
    }

    @Test
    void testAddUserMessageTextOnlyPath() {
        String file = "<FileContents>${result.ifEmpty { \"EMPTY\" }}</FileContents>";
        UserMessage textMessage = UserMessage.from(file);
        when(mockContext.getUserMessage()).thenReturn(textMessage);

        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        chatMemoryManager.addUserMessage(mockContext);

        verify(mockChatMemoryService).addMessageByKey(eq(TEST_MEMORY_KEY), messageCaptor.capture());

        ChatMessage captured = messageCaptor.getValue();
        assertInstanceOf(UserMessage.class, captured);
        UserMessage capturedUserMessage = (UserMessage) captured;

        // Should be single text
        assertTrue(capturedUserMessage.hasSingleText());
        assertEquals(file, capturedUserMessage.singleText());
    }

    @Test
    void testAddUserMessageWithTemplateVariablesInMultimodal() {
        // Template variables like {{var}} should be escaped in text but images preserved
        UserMessage multimodalMessage = UserMessage.from(
                TextContent.from("Describe {{this}} image\n${result.ifEmpty { \"EMPTY\" }}"),
                ImageContent.from("imagedata", "image/jpeg")
        );

        when(mockContext.getUserMessage()).thenReturn(multimodalMessage);

        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        chatMemoryManager.addUserMessage(mockContext);

        verify(mockChatMemoryService).addMessageByKey(eq(TEST_MEMORY_KEY), messageCaptor.capture());

        ChatMessage captured = messageCaptor.getValue();
        UserMessage capturedUserMessage = (UserMessage) captured;

        // Should still be multimodal
        assertFalse(capturedUserMessage.hasSingleText());

        List<Content> contents = capturedUserMessage.contents();
        assertEquals(2, contents.size());

        // Text should have template variables escaped
        TextContent textContent = (TextContent) contents.get(0);
        assertEquals("Describe \\{\\{this\\}\\} image\n${result.ifEmpty { \"EMPTY\" }}", textContent.text());

        // Image should be preserved as-is
        ImageContent imageContent = (ImageContent) contents.get(1);
        assertEquals("imagedata", imageContent.image().base64Data());
    }

    @Test
    void buildAugmentedSystemPrompt_includesAgentsMdContent() throws Exception {
        Path tempDir = Files.createTempDirectory("chat-memory-manager-test");
        Files.writeString(tempDir.resolve("AGENTS.md"), "Search existing backlog tasks before creating new ones.");

        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class)) {
            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            when(stateService.getAgentModeEnabled()).thenReturn(false);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(true);
            when(mockProject.getBasePath()).thenReturn(tempDir.toString());

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject);

            assertTrue(prompt.contains("Base system prompt"));
            assertTrue(prompt.contains("Search existing backlog tasks before creating new ones."));
        }
    }

    // --- Personas ------------------------------------------------------

    @Test
    void buildAugmentedSystemPrompt_usesActivePersonaPromptAsBase() {
        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class)) {
            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            when(stateService.getActivePersona("tab-key"))
                    .thenReturn(new com.devoxx.genie.model.Persona("Reviewer", "You are a meticulous code reviewer."));
            when(stateService.getAgentModeEnabled()).thenReturn(false);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(false);
            when(mockProject.getBasePath()).thenReturn("/tmp/no-such-project");

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject, "tab-key");

            assertTrue(prompt.contains("You are a meticulous code reviewer."),
                    "expected persona prompt as base: " + prompt);
            assertFalse(prompt.contains("Base system prompt"),
                    "persona prompt must replace the default system prompt: " + prompt);
        }
    }

    @Test
    void buildAugmentedSystemPrompt_fallsBackToSystemPromptWhenNoActivePersona() {
        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class)) {
            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            // Personas disabled or none matching: getActivePersona returns null
            when(stateService.getActivePersona("tab-key")).thenReturn(null);
            when(stateService.getAgentModeEnabled()).thenReturn(false);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(false);
            when(mockProject.getBasePath()).thenReturn("/tmp/no-such-project");

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject, "tab-key");

            assertTrue(prompt.contains("Base system prompt"),
                    "expected fallback to configured system prompt: " + prompt);
        }
    }

    // --- Skills fragment (issue #1040) --------------------------------

    @Test
    void buildAugmentedSystemPrompt_appendsSkillsFragmentWhenAgentModeOnAndSkillsPresent() {
        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class);
             MockedStatic<SkillRegistry> skillRegistryMock = Mockito.mockStatic(SkillRegistry.class)) {

            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            when(stateService.getAgentModeEnabled()).thenReturn(true);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(false);
            when(mockProject.getBasePath()).thenReturn("/tmp/no-such-project");
            when(mockProject.isDefault()).thenReturn(false);

            SkillRegistry registry = mock(SkillRegistry.class);
            when(registry.getSystemPromptFragment()).thenReturn("<skill name=\"alpha\">desc</skill>");
            skillRegistryMock.when(() -> SkillRegistry.getInstance(eq(mockProject))).thenReturn(registry);

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject);

            assertTrue(prompt.contains("You have access to the following skills:"),
                    "expected skills header in prompt: " + prompt);
            assertTrue(prompt.contains("<skill name=\"alpha\">desc</skill>"),
                    "expected fragment in prompt: " + prompt);
            assertTrue(prompt.contains("activate_skill"),
                    "expected activation hint in prompt: " + prompt);
        }
    }

    @Test
    void buildAugmentedSystemPrompt_noSkillsFragmentWhenAgentModeOnButRegistryEmpty() {
        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class);
             MockedStatic<SkillRegistry> skillRegistryMock = Mockito.mockStatic(SkillRegistry.class)) {

            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            when(stateService.getAgentModeEnabled()).thenReturn(true);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(false);
            when(mockProject.getBasePath()).thenReturn("/tmp/no-such-project");
            when(mockProject.isDefault()).thenReturn(false);

            SkillRegistry registry = mock(SkillRegistry.class);
            when(registry.getSystemPromptFragment()).thenReturn("");
            skillRegistryMock.when(() -> SkillRegistry.getInstance(eq(mockProject))).thenReturn(registry);

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject);

            assertFalse(prompt.contains("You have access to the following skills:"),
                    "did not expect skills header in prompt: " + prompt);
        }
    }

    @Test
    void buildAugmentedSystemPrompt_noSkillsFragmentWhenAgentModeOff() {
        try (MockedStatic<DevoxxGenieStateService> stateServiceMock = Mockito.mockStatic(DevoxxGenieStateService.class);
             MockedStatic<MCPService> mcpServiceMock = Mockito.mockStatic(MCPService.class);
             MockedStatic<SkillRegistry> skillRegistryMock = Mockito.mockStatic(SkillRegistry.class)) {

            DevoxxGenieStateService stateService = mock(DevoxxGenieStateService.class);
            stateServiceMock.when(DevoxxGenieStateService::getInstance).thenReturn(stateService);
            mcpServiceMock.when(MCPService::isMCPEnabled).thenReturn(false);

            when(stateService.getSystemPrompt()).thenReturn("Base system prompt");
            when(stateService.getAgentModeEnabled()).thenReturn(false);
            when(stateService.getTestExecutionEnabled()).thenReturn(false);
            when(stateService.getUseDevoxxGenieMdInPrompt()).thenReturn(false);
            when(stateService.getUseClaudeOrAgentsMdInPrompt()).thenReturn(false);
            when(mockProject.getBasePath()).thenReturn("/tmp/no-such-project");
            when(mockProject.isDefault()).thenReturn(false);

            SkillRegistry registry = mock(SkillRegistry.class);
            // Even if the registry would supply a fragment, agent-mode-off must short-circuit
            // before consulting it.
            when(registry.getSystemPromptFragment()).thenReturn("<skill name=\"alpha\">desc</skill>");
            skillRegistryMock.when(() -> SkillRegistry.getInstance(eq(mockProject))).thenReturn(registry);

            String prompt = ChatMemoryManager.buildAugmentedSystemPrompt(mockProject);

            assertFalse(prompt.contains("You have access to the following skills:"),
                    "did not expect skills header when agent mode off: " + prompt);
            assertFalse(prompt.contains("alpha"),
                    "did not expect skill fragment when agent mode off: " + prompt);
        }
    }
}
