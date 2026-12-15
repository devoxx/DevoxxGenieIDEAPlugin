package com.devoxx.genie.service.agent.tool;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.changes.ChangeListManager;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public final class ChangeListVcsIgnoredFiles implements VcsIgnoredFiles {

    private final Project project;

    public ChangeListVcsIgnoredFiles(@NotNull Project project) {
        this.project = project;
    }

    @Override
    public boolean isIgnored(@NotNull VirtualFile file) {
        return ChangeListManager.getInstance(project).isIgnoredFile(file);
    }
}
