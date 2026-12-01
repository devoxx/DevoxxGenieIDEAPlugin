package com.devoxx.genie.ui.util;

import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileNavigator;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.concurrency.annotations.RequiresEdt;
import org.jetbrains.annotations.NotNull;

/**
 * Opens files in editor tabs without {@code FileEditorManager.openFile}/{@code openTextEditor}, which
 * IntelliJ 2026.3 deprecates (TASK-308). Their replacement, {@code requestOpenFile(file,
 * FileEditorOpenRequest)}, only exists from 2026.3, and the plugin still supports 2025.3, so this goes
 * through {@link FileNavigator#navigateInEditor}, which is public and stable on every supported IDE.
 * Unlike {@code OpenFileDescriptor.navigate()} it never asks the user to associate a file type, which
 * matters for in-memory files whose names come from conversation titles.
 * <p>
 * Switch to {@code requestOpenFile} here once the minimum supported IDE is 2026.3.
 */
public final class EditorOpener {

    private EditorOpener() {
    }

    /**
     * Opens {@code file} in an editor tab, or selects its existing tab.
     *
     * @return whether an editor shows the file
     */
    @RequiresEdt
    public static boolean open(@NotNull Project project, @NotNull VirtualFile file, boolean focus) {
        return FileNavigator.getInstance().navigateInEditor(new OpenFileDescriptor(project, file), focus);
    }

    /**
     * Opens {@code file} with focus and selects {@code [start, end)} in its text editor. The range is
     * clamped to the document, which may have changed since the offsets were recorded.
     */
    @RequiresEdt
    public static void openAndSelect(@NotNull Project project, @NotNull VirtualFile file, int start, int end) {
        if (!open(project, file, true)) {
            return;
        }
        for (FileEditor fileEditor : FileEditorManager.getInstance(project).getEditors(file)) {
            if (fileEditor instanceof TextEditor textEditor) {
                Editor editor = textEditor.getEditor();
                int length = editor.getDocument().getTextLength();
                int from = Math.max(0, Math.min(start, length));
                int to = Math.max(from, Math.min(end, length));
                editor.getSelectionModel().setSelection(from, to);
                return;
            }
        }
    }
}
