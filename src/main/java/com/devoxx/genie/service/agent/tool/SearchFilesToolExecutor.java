package com.devoxx.genie.service.agent.tool;

import com.devoxx.genie.util.ReadAccess;
import com.intellij.find.FindModel;
import com.intellij.find.impl.FindInProjectUtil;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectFileIndex;
import com.intellij.openapi.util.TextRange;
import com.intellij.openapi.vfs.VfsUtil;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.usageView.UsageInfo;
import com.intellij.usages.FindUsagesProcessPresentation;
import com.intellij.usages.UsageViewPresentation;
import com.intellij.util.concurrency.AppExecutorUtil;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.service.tool.ToolExecutor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.FileSystems;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

@Slf4j
public class SearchFilesToolExecutor implements ToolExecutor {

    static final int MAX_RESULTS = 50;
    static final int MAX_LINE_LENGTH = 200;
    static final long SEARCH_TIMEOUT_SECONDS = 30;

    private final Project project;

    public SearchFilesToolExecutor(@NotNull Project project) {
        this.project = project;
    }

    @Override
    public String execute(ToolExecutionRequest request, Object memoryId) {
        try {
            String patternStr = ToolArgumentParser.getString(request.arguments(), "pattern");
            String path = ToolArgumentParser.getString(request.arguments(), "path");
            String filePattern = ToolArgumentParser.getString(request.arguments(), "file_pattern");

            if (patternStr == null || patternStr.isBlank()) {
                return "Error: 'pattern' parameter is required.";
            }

            if (compilePattern(patternStr) == null) {
                return "Error: Invalid regex pattern: " + patternStr;
            }

            PathMatcher fileMatcher = filePattern != null
                    ? FileSystems.getDefault().getPathMatcher("glob:" + filePattern)
                    : null;

            VirtualFile projectBase = ReadAccess.compute(this::getProjectBaseDir);
            return searchFiles(patternStr, path, fileMatcher, projectBase);
        } catch (ProcessCanceledException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error searching files", e);
            return "Error: Failed to search files - " + e.getMessage();
        }
    }

    VirtualFile getProjectBaseDir() {
        return AgentProjectFiles.root(project);
    }

    static Pattern compilePattern(String patternStr) {
        try {
            return Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE);
        } catch (Exception e) {
            return null;
        }
    }

    @NotNull String searchFiles(String patternStr, String path,
                                PathMatcher fileMatcher, VirtualFile projectBase) {
        if (projectBase == null) {
            return "Error: Project base directory not found.";
        }

        VirtualFile searchDir = resolveSearchDir(path, projectBase);
        if (searchDir == null) {
            return "Error: Directory not found: " + (path != null ? path : ".");
        }
        if (!isAncestor(projectBase, searchDir)) {
            return "Error: Access denied - path is outside the project root.";
        }

        SearchOutcome outcome = findMatches(findModelFor(patternStr, searchDir, projectBase), fileMatcher, searchDir, projectBase);

        if (outcome.matches().isEmpty()) {
            return outcome.timedOut()
                    ? "Error: Search timed out after " + SEARCH_TIMEOUT_SECONDS + " seconds. Narrow it with 'path' or 'file_pattern'."
                    : "No matches found for pattern: " + patternStr;
        }

        StringBuilder result = new StringBuilder();
        for (SearchMatch match : outcome.matches()) {
            result.append(match.relativePath()).append(":").append(match.lineNumber())
                    .append(": ").append(match.lineText()).append("\n");
        }
        if (outcome.matches().size() >= MAX_RESULTS) {
            result.append("\n... (truncated, showing first ").append(MAX_RESULTS).append(" results)");
        }
        if (outcome.timedOut()) {
            result.append("\n... (search stopped after ").append(SEARCH_TIMEOUT_SECONDS)
                    .append(" seconds; results may be incomplete)");
        }
        return result.toString();
    }

    static VirtualFile resolveSearchDir(String path, @NotNull VirtualFile projectBase) {
        if (path == null || path.isBlank() || path.equals(".")) {
            return projectBase;
        }
        return projectBase.findFileByRelativePath(AgentProjectFiles.relativeToRoot(projectBase, path));
    }

    @NotNull FindModel findModelFor(@NotNull String patternStr,
                                    @NotNull VirtualFile searchDir,
                                    @NotNull VirtualFile projectBase) {
        FindModel model = new FindModel();
        model.setStringToFind(patternStr);
        model.setRegularExpressions(true);
        model.setCaseSensitive(false);
        model.setWholeWordsOnly(false);
        model.setMultipleFiles(true);
        model.setFindAll(true);
        model.setSearchContext(FindModel.SearchContext.ANY);
        model.setSearchInProjectFiles(false);
        model.setCustomScope(false);
        model.setModuleName(null);
        model.setFileFilter(null);
        if (searchDir.equals(projectBase) && isProjectContent(projectBase)) {
            model.setProjectScope(true);
            model.setDirectoryName(null);
        } else {
            model.setProjectScope(false);
            model.setDirectoryName(searchDir.getPath());
            model.setWithSubdirectories(true);
        }
        return model;
    }

    @NotNull SearchOutcome findMatches(@NotNull FindModel model,
                                       @Nullable PathMatcher fileMatcher,
                                       @NotNull VirtualFile searchDir,
                                       @NotNull VirtualFile projectBase) {
        List<SearchMatch> matches = new ArrayList<>();
        Set<String> seenLines = new HashSet<>();
        AtomicBoolean timedOut = new AtomicBoolean(false);
        ProgressIndicator indicator = new EmptyProgressIndicator();
        ScheduledFuture<?> timeout = AppExecutorUtil.getAppScheduledExecutorService().schedule(() -> {
            timedOut.set(true);
            indicator.cancel();
        }, SEARCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        try {
            FindInProjectUtil.findUsages(model, project, indicator,
                    new FindUsagesProcessPresentation(new UsageViewPresentation()), Set.of(),
                    usage -> collect(usage, fileMatcher, searchDir, projectBase, matches, seenLines));
        } catch (ProcessCanceledException e) {
            if (!timedOut.get()) {
                throw e;
            }
        } finally {
            timeout.cancel(false);
        }

        List<SearchMatch> sorted;
        synchronized (matches) {
            sorted = new ArrayList<>(matches);
        }
        sorted.sort(Comparator.comparing(SearchMatch::relativePath).thenComparingInt(SearchMatch::lineNumber));
        return new SearchOutcome(sorted, timedOut.get());
    }

    private boolean collect(@NotNull UsageInfo usage,
                            @Nullable PathMatcher fileMatcher,
                            @NotNull VirtualFile searchDir,
                            @NotNull VirtualFile projectBase,
                            @NotNull List<SearchMatch> matches,
                            @NotNull Set<String> seenLines) {
        VirtualFile file = usage.getVirtualFile();
        if (file == null || !isSearchable(file, fileMatcher, searchDir)) {
            return true;
        }
        SearchMatch match = ReadAccess.compute(() -> matchAt(usage, file, projectBase));
        if (match == null) {
            return true;
        }
        synchronized (matches) {
            if (matches.size() >= MAX_RESULTS) {
                return false;
            }
            if (seenLines.add(match.relativePath() + ":" + match.lineNumber())) {
                matches.add(match);
            }
            return matches.size() < MAX_RESULTS;
        }
    }

    private boolean isSearchable(@NotNull VirtualFile file,
                                 @Nullable PathMatcher fileMatcher,
                                 @NotNull VirtualFile searchDir) {
        if (!isAncestor(searchDir, file) || isBinaryFile(file)) {
            return false;
        }
        if (fileMatcher != null && !fileMatcher.matches(java.nio.file.Path.of(file.getName()))) {
            return false;
        }
        return !isIgnoredByVcs(file);
    }

    boolean isProjectContent(@NotNull VirtualFile directory) {
        return ReadAccess.compute(() -> ProjectFileIndex.getInstance(project).isInContent(directory));
    }

    boolean isIgnoredByVcs(@NotNull VirtualFile file) {
        VcsIgnoredFiles vcsIgnoredFiles = project.getService(VcsIgnoredFiles.class);
        return vcsIgnoredFiles != null && vcsIgnoredFiles.isIgnored(file);
    }

    private @Nullable SearchMatch matchAt(@NotNull UsageInfo usage,
                                          @NotNull VirtualFile file,
                                          @NotNull VirtualFile projectBase) {
        String relativePath = getRelativePath(file, projectBase);
        if (relativePath == null) {
            return null;
        }
        Document document = FileDocumentManager.getInstance().getDocument(file);
        if (document == null) {
            return null;
        }
        int offset = usage.getNavigationOffset();
        if (offset < 0 || offset > document.getTextLength()) {
            return null;
        }
        int line = document.getLineNumber(offset);
        String lineText = document.getText(new TextRange(document.getLineStartOffset(line), document.getLineEndOffset(line)));
        return new SearchMatch(relativePath, line + 1, displayLine(lineText));
    }

    static @NotNull String displayLine(@NotNull String line) {
        String shortened = line.length() > MAX_LINE_LENGTH
                ? line.substring(0, MAX_LINE_LENGTH) + "..."
                : line;
        return shortened.trim();
    }

    boolean isAncestor(VirtualFile ancestor, VirtualFile descendant) {
        return VfsUtil.isAncestor(ancestor, descendant, false);
    }

    String getRelativePath(VirtualFile file, VirtualFile ancestor) {
        return VfsUtil.getRelativePath(file, ancestor);
    }

    static boolean isBinaryFile(@NotNull VirtualFile file) {
        String extension = file.getExtension();
        if (extension == null) return false;
        return Set.of("jar", "class", "png", "jpg", "jpeg", "gif", "ico", "svg",
                "zip", "gz", "tar", "bin", "exe", "dll", "so", "dylib",
                "pdf", "woff", "woff2", "ttf", "eot").contains(extension.toLowerCase());
    }

    record SearchMatch(String relativePath, int lineNumber, String lineText) {
    }

    record SearchOutcome(List<SearchMatch> matches, boolean timedOut) {
    }
}
