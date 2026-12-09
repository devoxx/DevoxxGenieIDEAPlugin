package com.devoxx.genie.service.agent.tool;

import com.google.gson.JsonObject;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.testFramework.EdtTestUtil;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.PsiTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SearchFilesToolExecutorPlatformTest extends BasePlatformTestCase {

    private VirtualFile projectBase;

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        this.projectBase = addFile("Readme.md", "Nothing to find here").getParent();
    }

    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    @Test
    void matchingLinesAreReturnedAsPathLineAndText() {
        addFile("A.java", "class A {}\n// TODO rename A");

        assertThat(search("TODO", null, null)).isEqualTo("A.java:2: // TODO rename A\n");
    }

    @Test
    void theSearchIsCaseInsensitive() {
        addFile("Greeter.java", "String greeting = \"Hello\";");

        assertThat(search("hello", null, null)).startsWith("Greeter.java:1:");
    }

    @Test
    void aPackageNamedBuildIsSearchedWhenItIsNotExcluded() {
        addFile("com/acme/build/Pipeline.java", "// TODO wire the pipeline");

        assertThat(search("TODO", null, null)).contains("com/acme/build/Pipeline.java:1:");
    }

    @Test
    void foldersExcludedInTheIdeAreSkipped() {
        VirtualFile generated = addFile("generated/Generated.java", "// TODO generated").getParent();
        addFile("Kept.java", "// TODO kept");
        EdtTestUtil.runInEdtAndWait(() -> PsiTestUtil.addExcludedRoot(getModule(), generated));
        try {
            IndexingTestUtil.waitUntilIndexesAreReady(getProject());

            assertThat(search("TODO", null, null))
                    .contains("Kept.java:1:")
                    .doesNotContain("Generated.java");
        } finally {
            EdtTestUtil.runInEdtAndWait(() -> PsiTestUtil.removeExcludedRoot(getModule(), generated));
        }
    }

    @Test
    void filesIgnoredByVersionControlAreSkipped() {
        addFile("ignored.log", "TODO from a log file");
        addFile("Kept.java", "// TODO kept");

        var executor = executorIgnoring(Set.of("ignored.log"));

        assertThat(executor.execute(request("TODO", null, null), null))
                .contains("Kept.java:1:")
                .doesNotContain("ignored.log");
    }

    @Test
    void aProjectFolderOutsideTheProjectModelIsStillSearched() throws IOException {
        Path folder = Files.createTempDirectory("search-files-outside-content");
        Files.writeString(folder.resolve("Outside.cs"), "// TODO outside the project model");
        Files.createDirectories(folder.resolve("nested"));
        Files.writeString(folder.resolve("nested/Deep.cs"), "// TODO nested outside the project model");
        VfsRootAccess.allowRootAccess(getTestRootDisposable(), folder.toString());
        VirtualFile outsideContent = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(folder);
        VfsUtil.markDirtyAndRefresh(false, true, true, outsideContent);

        var executor = new SearchFilesToolExecutor(getProject()) {
            @Override
            VirtualFile getProjectBaseDir() {
                return outsideContent;
            }

            @Override
            boolean isIgnoredByVcs(@NotNull VirtualFile file) {
                return false;
            }
        };

        assertThat(executor.isProjectContent(outsideContent)).isFalse();
        assertThat(executor.execute(request("TODO", null, null), null))
                .isEqualTo("Outside.cs:1: // TODO outside the project model\n"
                        + "nested/Deep.cs:1: // TODO nested outside the project model\n");
    }

    @Test
    void thePathArgumentLimitsTheSearchToThatFolder() {
        addFile("sub/B.java", "// TODO in sub");
        addFile("C.java", "// TODO at root");

        assertThat(search("TODO", "sub", null))
                .contains("sub/B.java:1:")
                .doesNotContain("C.java");
    }

    @Test
    void theFilePatternFiltersByFileName() {
        addFile("D.kt", "// TODO kotlin");
        addFile("E.java", "// TODO java");

        assertThat(search("TODO", null, "*.kt"))
                .contains("D.kt:1:")
                .doesNotContain("E.java");
    }

    @Test
    void unsavedEditorChangesAreSearched() {
        VirtualFile file = addFile("F.java", "class F {}");
        EdtTestUtil.runInEdtAndWait(() -> WriteCommandAction.runWriteCommandAction(getProject(), () -> {
            Document document = FileDocumentManager.getInstance().getDocument(file);
            document.setText("class F {}\n// TODO unsaved");
            PsiDocumentManager.getInstance(getProject()).commitDocument(document);
        }));

        assertThat(search("TODO", null, null)).contains("F.java:2: // TODO unsaved");
    }

    @Test
    void resultsStopAtTheLimitWithATruncationNote() {
        String manyTodos = IntStream.rangeClosed(1, 60)
                .mapToObj(line -> "// TODO " + line)
                .collect(Collectors.joining("\n"));
        addFile("Many.java", manyTodos);

        String output = search("TODO", null, null);

        assertThat(output.lines().filter(line -> line.startsWith("Many.java:"))).hasSize(SearchFilesToolExecutor.MAX_RESULTS);
        assertThat(output).endsWith("(truncated, showing first 50 results)");
    }

    @Test
    void noMatchesIsReported() {
        assertThat(search("does-not-exist-anywhere", null, null))
                .isEqualTo("No matches found for pattern: does-not-exist-anywhere");
    }

    private String search(String pattern, String path, String filePattern) {
        return executorIgnoring(Set.of()).execute(request(pattern, path, filePattern), null);
    }

    private SearchFilesToolExecutor executorIgnoring(Set<String> ignoredFileNames) {
        VirtualFile base = this.projectBase;
        return new SearchFilesToolExecutor(getProject()) {
            @Override
            VirtualFile getProjectBaseDir() {
                return base;
            }

            @Override
            boolean isIgnoredByVcs(@NotNull VirtualFile file) {
                return ignoredFileNames.contains(file.getName());
            }
        };
    }

    private static ToolExecutionRequest request(String pattern, String path, String filePattern) {
        var arguments = new JsonObject();
        arguments.addProperty("pattern", pattern);
        if (path != null) {
            arguments.addProperty("path", path);
        }
        if (filePattern != null) {
            arguments.addProperty("file_pattern", filePattern);
        }
        return ToolExecutionRequest.builder().name("search_files").arguments(arguments.toString()).build();
    }

    private VirtualFile addFile(String relativePath, String content) {
        AtomicReference<VirtualFile> file = new AtomicReference<>();
        EdtTestUtil.runInEdtAndWait(() -> file.set(myFixture.addFileToProject(relativePath, content).getVirtualFile()));
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
        return file.get();
    }
}
