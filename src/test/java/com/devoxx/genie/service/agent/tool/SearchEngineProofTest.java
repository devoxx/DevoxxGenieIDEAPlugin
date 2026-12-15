package com.devoxx.genie.service.agent.tool;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.roots.ContentEntry;
import com.intellij.openapi.roots.ModuleRootModificationUtil;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess;
import com.intellij.testFramework.EdtTestUtil;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.service.tool.ToolExecutor;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "SEARCH_PROOF_ENGINE", matches = "legacy|indexed")
class SearchEngineProofTest extends BasePlatformTestCase {

    private static final List<String> AGENT_QUERIES = List.of(
            "SearchFilesToolExecutor",
            "class \\w+ToolExecutor",
            "TODO",
            "runReadAction",
            "ProcessCanceledException",
            "no-such-symbol-anywhere-4711");

    private static final Set<String> FOLDERS_THE_IDE_EXCLUDES = Set.of("build", ".gradle", ".intellijPlatform");

    private static final Set<String> FOLDERS_NEVER_WALKED = Set.of(".git", "node_modules");

    private static final long KEYSTROKE_INTERVAL_MILLIS = 50;

    private final String engine = System.getenv("SEARCH_PROOF_ENGINE");

    private final Path corpus = Path.of(System.getenv("SEARCH_PROOF_CORPUS"));

    private final Path output = Path.of(System.getenv("SEARCH_PROOF_OUT"));

    private final Duration workload = Duration.ofSeconds(
            Long.parseLong(System.getenv().getOrDefault("SEARCH_PROOF_SECONDS", "90")));

    private VirtualFile root;

    private List<String> ignoredByGit;

    private long indexingMillis;

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        Files.createDirectories(this.output);
        VfsRootAccess.allowRootAccess(getTestRootDisposable(), this.corpus.toString());
        this.root = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(this.corpus);
        assertThat(this.root).as("corpus folder %s", this.corpus).isNotNull();
        var excludedUrls = foldersTheIdeExcludes().stream().map(path -> VfsUtilCore.pathToUrl(path.toString())).toList();
        var started = System.nanoTime();
        EdtTestUtil.runInEdtAndWait(() -> ModuleRootModificationUtil.updateModel(getModule(), model -> {
            ContentEntry entry = model.addContentEntry(this.root);
            excludedUrls.forEach(entry::addExcludeFolder);
        }));
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
        VfsUtil.markDirtyAndRefresh(false, true, true, this.root);
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
        this.indexingMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        this.ignoredByGit = pathsIgnoredByGit();
    }

    @AfterEach
    public void tearDown() throws Exception {
        try {
            if (this.root != null) {
                EdtTestUtil.runInEdtAndWait(() -> ModuleRootModificationUtil.updateModel(getModule(), model ->
                        Arrays.stream(model.getContentEntries())
                                .filter(entry -> this.root.getUrl().equals(entry.getUrl()))
                                .forEach(model::removeContentEntry)));
            }
        } finally {
            super.tearDown();
        }
    }

    @Test
    void theAgentKeepsSearchingWhileTheUserKeepsTyping() throws Exception {
        assertThat(ApplicationManager.getApplication().isDispatchThread()).isFalse();
        var executor = engineUnderTest();

        var firstAnswers = new LinkedHashMap<String, Map<String, Object>>();
        var answersText = new StringBuilder();
        for (var query : AGENT_QUERIES) {
            var sample = timedSearch(executor, query);
            firstAnswers.put(query, sample.asMap());
            answersText.append("=== ").append(query).append('\n').append(sample.answer()).append("\n\n");
        }
        Files.writeString(this.output.resolve(this.engine + "-answers.txt"), answersText.toString());

        var typingTarget = documentToTypeIn();
        var searches = new CopyOnWriteArrayList<SearchSample>();
        var keystrokes = new CopyOnWriteArrayList<Long>();
        var deadline = System.nanoTime() + this.workload.toNanos();
        var searcher = new Thread(() -> keepSearching(executor, deadline, searches), "agent-search-" + this.engine);
        var typist = new Thread(() -> keepTyping(typingTarget, deadline, keystrokes), "user-typing-probe");

        searcher.start();
        typist.start();
        Files.writeString(this.output.resolve(this.engine + ".pid"), String.valueOf(ProcessHandle.current().pid()));
        searcher.join();
        typist.join();

        var report = new LinkedHashMap<String, Object>();
        report.put("engine", this.engine);
        report.put("indexingMillis", this.indexingMillis);
        report.put("firstAnswers", firstAnswers);
        report.put("searches", searches.stream().map(SearchSample::asMap).toList());
        report.put("keystrokeMillis", keystrokes);
        Files.writeString(this.output.resolve(this.engine + "-metrics.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(report));
        assertThat(searches).isNotEmpty();
    }

    private ToolExecutor engineUnderTest() {
        var base = this.root;
        if ("legacy".equals(this.engine)) {
            return new LegacySearchFilesToolExecutor(getProject()) {
                @Override
                VirtualFile getProjectBaseDir() {
                    return base;
                }
            };
        }
        return new SearchFilesToolExecutor(getProject()) {
            @Override
            VirtualFile getProjectBaseDir() {
                return base;
            }

            @Override
            boolean isIgnoredByVcs(@NotNull VirtualFile file) {
                return isIgnoredByGit(file);
            }
        };
    }

    private void keepSearching(ToolExecutor executor, long deadline, List<SearchSample> searches) {
        var next = 0;
        while (System.nanoTime() < deadline) {
            searches.add(timedSearch(executor, AGENT_QUERIES.get(next++ % AGENT_QUERIES.size())));
        }
    }

    private void keepTyping(Document document, long deadline, List<Long> keystrokes) {
        while (System.nanoTime() < deadline) {
            var started = System.nanoTime();
            EdtTestUtil.runInEdtAndWait(() -> WriteCommandAction.runWriteCommandAction(getProject(),
                    () -> document.insertString(document.getTextLength(), "x")));
            keystrokes.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            pauseBetweenKeystrokes();
        }
    }

    private static void pauseBetweenKeystrokes() {
        try {
            Thread.sleep(KEYSTROKE_INTERVAL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static SearchSample timedSearch(ToolExecutor executor, String query) {
        var cpuBefore = processCpuNanos();
        var started = System.nanoTime();
        var answer = executor.execute(requestFor(query), null);
        var wallMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        var cpuMillis = TimeUnit.NANOSECONDS.toMillis(processCpuNanos() - cpuBefore);
        return new SearchSample(query, wallMillis, cpuMillis, answer);
    }

    private static long processCpuNanos() {
        return ((com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean())
                .getProcessCpuTime();
    }

    private static ToolExecutionRequest requestFor(String query) {
        var arguments = new JsonObject();
        arguments.addProperty("pattern", query);
        return ToolExecutionRequest.builder().name("search_files").arguments(arguments.toString()).build();
    }

    private Document documentToTypeIn() {
        var document = new AtomicReference<Document>();
        EdtTestUtil.runInEdtAndWait(() -> document.set(FileDocumentManager.getInstance()
                .getDocument(myFixture.addFileToProject("Typing.txt", "").getVirtualFile())));
        return document.get();
    }

    private List<Path> foldersTheIdeExcludes() throws IOException {
        var excluded = new ArrayList<Path>();
        Files.walkFileTree(this.corpus, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                var name = dir.getFileName().toString();
                if (FOLDERS_NEVER_WALKED.contains(name)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if (FOLDERS_THE_IDE_EXCLUDES.contains(name)) {
                    excluded.add(dir);
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.SKIP_SUBTREE;
            }
        });
        return excluded;
    }

    private List<String> pathsIgnoredByGit() throws IOException, InterruptedException {
        var git = new ProcessBuilder("git", "-C", this.corpus.toString(), "status", "--porcelain", "--ignored")
                .redirectErrorStream(true)
                .start();
        var lines = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        assertThat(git.waitFor()).isZero();
        return lines.stream().filter(line -> line.startsWith("!! ")).map(line -> line.substring(3)).toList();
    }

    private boolean isIgnoredByGit(VirtualFile file) {
        var relativePath = VfsUtil.getRelativePath(file, this.root);
        if (relativePath == null) {
            return false;
        }
        return this.ignoredByGit.stream().anyMatch(ignored -> ignored.endsWith("/")
                ? relativePath.startsWith(ignored)
                : relativePath.equals(ignored));
    }

    private record SearchSample(String query, long wallMillis, long cpuMillis, String answer) {

        Map<String, Object> asMap() {
            var map = new LinkedHashMap<String, Object>();
            map.put("query", this.query);
            map.put("wallMillis", this.wallMillis);
            map.put("cpuMillis", this.cpuMillis);
            map.put("hits", this.answer.lines().filter(line -> line.matches("^[^:]+:\\d+: .*")).count());
            return map;
        }
    }
}
