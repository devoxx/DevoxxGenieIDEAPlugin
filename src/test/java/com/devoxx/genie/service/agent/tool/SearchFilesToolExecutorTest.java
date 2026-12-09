package com.devoxx.genie.service.agent.tool;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SearchFilesToolExecutorTest {

    @Mock
    private Project project;

    private SearchFilesToolExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new SearchFilesToolExecutor(project);
    }

    // --- Argument validation tests (execute method) ---

    @Test
    void execute_missingPattern_returnsError() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("search_files")
                .arguments("{}")
                .build();

        String result = executor.execute(request, null);
        assertThat(result).contains("Error").contains("pattern");
    }

    @Test
    void execute_emptyPattern_returnsError() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("search_files")
                .arguments("{\"pattern\": \"\"}")
                .build();

        String result = executor.execute(request, null);
        assertThat(result).contains("Error").contains("pattern");
    }

    @Test
    void execute_blankPattern_returnsError() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("search_files")
                .arguments("{\"pattern\": \"   \"}")
                .build();

        String result = executor.execute(request, null);
        assertThat(result).contains("Error").contains("pattern");
    }

    @Test
    void execute_invalidRegex_returnsError() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("search_files")
                .arguments("{\"pattern\": \"[invalid\"}")
                .build();

        String result = executor.execute(request, null);
        assertThat(result).contains("Error").contains("Invalid regex");
    }

    // --- compilePattern tests ---

    @Test
    void compilePattern_validPattern_returnsPattern() {
        Pattern result = SearchFilesToolExecutor.compilePattern("hello.*world");
        assertThat(result).isNotNull();
        assertThat(result.flags() & Pattern.CASE_INSENSITIVE).isNotZero();
    }

    @Test
    void compilePattern_invalidPattern_returnsNull() {
        Pattern result = SearchFilesToolExecutor.compilePattern("[unclosed");
        assertThat(result).isNull();
    }

    @Test
    void compilePattern_specialChars_compilesSuccessfully() {
        Pattern result = SearchFilesToolExecutor.compilePattern("import java\\.");
        assertThat(result).isNotNull();
    }

    // --- isBinaryFile tests ---

    @Test
    void isBinaryFile_javaExtension_returnsFalse() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("java");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isFalse();
    }

    @Test
    void isBinaryFile_jarExtension_returnsTrue() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("jar");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isTrue();
    }

    @Test
    void isBinaryFile_classExtension_returnsTrue() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("class");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isTrue();
    }

    @Test
    void isBinaryFile_pngExtension_returnsTrue() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("png");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isTrue();
    }

    @Test
    void isBinaryFile_nullExtension_returnsFalse() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn(null);
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isFalse();
    }

    @Test
    void isBinaryFile_upperCaseExtension_returnsTrue() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("PNG");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isTrue();
    }

    @Test
    void isBinaryFile_txtExtension_returnsFalse() {
        VirtualFile file = mock(VirtualFile.class);
        when(file.getExtension()).thenReturn("txt");
        assertThat(SearchFilesToolExecutor.isBinaryFile(file)).isFalse();
    }

    // --- resolveSearchDir tests ---

    @Test
    void resolveSearchDir_nullPath_returnsProjectBase() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir(null, projectBase);
        assertThat(result).isSameAs(projectBase);
    }

    @Test
    void resolveSearchDir_emptyPath_returnsProjectBase() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir("", projectBase);
        assertThat(result).isSameAs(projectBase);
    }

    @Test
    void resolveSearchDir_blankPath_returnsProjectBase() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir("   ", projectBase);
        assertThat(result).isSameAs(projectBase);
    }

    @Test
    void resolveSearchDir_dotPath_returnsProjectBase() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir(".", projectBase);
        assertThat(result).isSameAs(projectBase);
    }

    @Test
    void resolveSearchDir_validSubPath_returnsSubDir() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile subDir = mock(VirtualFile.class);
        when(projectBase.findFileByRelativePath("src/main")).thenReturn(subDir);

        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir("src/main", projectBase);
        assertThat(result).isSameAs(subDir);
    }

    @Test
    void resolveSearchDir_nonExistentPath_returnsNull() {
        VirtualFile projectBase = mock(VirtualFile.class);
        when(projectBase.findFileByRelativePath("nonexistent")).thenReturn(null);

        VirtualFile result = SearchFilesToolExecutor.resolveSearchDir("nonexistent", projectBase);
        assertThat(result).isNull();
    }

    // --- searchFiles tests ---

    @Test
    void searchFiles_nullProjectBase_returnsError() {
        String result = executor.searchFiles("test", null, null, null);
        assertThat(result).contains("Error").contains("Project base directory not found");
    }

    @Test
    void searchFiles_nonExistentPath_returnsError() {
        VirtualFile projectBase = mock(VirtualFile.class);
        when(projectBase.findFileByRelativePath("nonexistent")).thenReturn(null);

        String result = executor.searchFiles("test", "nonexistent", null, projectBase);
        assertThat(result).contains("Error").contains("Directory not found").contains("nonexistent");
    }

    @Test
    void searchFiles_pathOutsideProject_returnsAccessDenied() {
        VirtualFile projectBase = mock(VirtualFile.class);
        VirtualFile outsideDir = mock(VirtualFile.class);
        when(projectBase.findFileByRelativePath("../outside")).thenReturn(outsideDir);

        // Use a spy to control isAncestor
        SearchFilesToolExecutor spyExecutor = spy(executor);
        doReturn(false).when(spyExecutor).isAncestor(projectBase, outsideDir);

        String result = spyExecutor.searchFiles("test", "../outside", null, projectBase);
        assertThat(result).contains("Error").contains("Access denied").contains("outside the project root");
    }

    @Test
    void isIgnoredByVcs_withoutTheVcsModule_ignoresNothing() {
        when(project.getService(VcsIgnoredFiles.class)).thenReturn(null);

        assertThat(executor.isIgnoredByVcs(mock(VirtualFile.class))).isFalse();
    }

    @Test
    void isIgnoredByVcs_withTheVcsModule_asksTheVcs() {
        VirtualFile ignored = mock(VirtualFile.class);
        VirtualFile tracked = mock(VirtualFile.class);
        when(project.getService(VcsIgnoredFiles.class)).thenReturn(ignored::equals);

        assertThat(executor.isIgnoredByVcs(ignored)).isTrue();
        assertThat(executor.isIgnoredByVcs(tracked)).isFalse();
    }

    @Test
    void displayLine_longLine_isCutAtTheLimit() {
        String line = "x".repeat(SearchFilesToolExecutor.MAX_LINE_LENGTH + 50);

        assertThat(SearchFilesToolExecutor.displayLine(line))
                .hasSize(SearchFilesToolExecutor.MAX_LINE_LENGTH + 3)
                .endsWith("...");
    }

    @Test
    void displayLine_surroundingWhitespace_isTrimmed() {
        assertThat(SearchFilesToolExecutor.displayLine("    // TODO indented   ")).isEqualTo("// TODO indented");
    }
}
