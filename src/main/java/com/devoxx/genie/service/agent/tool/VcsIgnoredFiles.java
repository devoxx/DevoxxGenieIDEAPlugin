package com.devoxx.genie.service.agent.tool;

import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

public interface VcsIgnoredFiles {

    boolean isIgnored(@NotNull VirtualFile file);
}
