package com.devoxx.genie.ui.util;

import com.devoxx.genie.chatmodel.AbstractLightPlatformTestCase;
import com.intellij.ide.DataManager;
import com.intellij.ide.impl.HeadlessDataManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.testFramework.EdtTestUtil;
import com.intellij.testFramework.LightVirtualFile;
import com.intellij.openapi.vfs.VirtualFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TASK-308: files open through {@link EditorOpener} instead of {@code FileEditorManager.openFile},
 * which IntelliJ 2026.3 deprecates. These tests run against the real platform editor manager.
 */
class EditorOpenerTest extends AbstractLightPlatformTestCase {

    @BeforeEach
    @Override
    public void setUp() throws Exception {
        super.setUp();
        // The headless data context can hand FileNavigator a disposed editor left over from an earlier
        // platform test. In the IDE it is the focused component's context, so give the test an empty one.
        ((HeadlessDataManager) DataManager.getInstance()).setTestDataProvider(dataId -> null, getTestRootDisposable());
    }

    @AfterEach
    @Override
    protected void tearDown() throws Exception {
        EdtTestUtil.runInEdtAndWait(() -> {
            FileEditorManager editors = FileEditorManager.getInstance(getProject());
            for (VirtualFile open : editors.getOpenFiles()) {
                editors.closeFile(open);
            }
        });
        super.tearDown();
    }

    @Test
    void open_opensATextEditorForTheFile() {
        LightVirtualFile file = new LightVirtualFile("AgentLog_1.txt", "tool call result");

        boolean opened = EdtTestUtil.runInEdtAndGet(() -> EditorOpener.open(getProject(), file, true));

        assertThat(opened).isTrue();
        assertThat(FileEditorManager.getInstance(getProject()).isFileOpen(file)).isTrue();
        assertThat(textEditorOf(file)).isNotNull();
    }

    @Test
    void open_fileWithAnUnknownExtension_opens() {
        // A conversation title such as "v1.2 notes" gives an in-memory file the extension "2 notes".
        // In the IDE, OpenFileDescriptor.navigate() would ask to associate that file type first;
        // headless tests never show that dialog, so this only guards that such a file opens.
        LightVirtualFile file = new LightVirtualFile("Agent run: v1.2 notes", "run");

        boolean opened = EdtTestUtil.runInEdtAndGet(() -> EditorOpener.open(getProject(), file, false));

        assertThat(opened).isTrue();
        assertThat(FileEditorManager.getInstance(getProject()).isFileOpen(file)).isTrue();
    }

    @Test
    void openAndSelect_selectsTheRangeInTheOpenedFilesEditor() {
        LightVirtualFile other = new LightVirtualFile("Other.java", "class Other {}");
        LightVirtualFile file = new LightVirtualFile("Main.java", "class Main { void run() {} }");

        EdtTestUtil.runInEdtAndWait(() -> {
            EditorOpener.open(getProject(), other, true);
            EditorOpener.openAndSelect(getProject(), file, 13, 26);
        });

        Editor editor = textEditorOf(file);
        assertThat(editor).isNotNull();
        assertThat(selectedText(editor)).isEqualTo("void run() {}");
        assertThat(selectedText(textEditorOf(other))).isNull();
    }

    @Test
    void openAndSelect_clampsARangeBeyondTheEndOfTheFile() {
        LightVirtualFile file = new LightVirtualFile("Short.java", "class S {}");

        EdtTestUtil.runInEdtAndWait(() -> EditorOpener.openAndSelect(getProject(), file, 6, 500));

        assertThat(selectedText(textEditorOf(file))).isEqualTo("S {}");
    }

    private static String selectedText(Editor editor) {
        return EdtTestUtil.runInEdtAndGet(() -> editor.getSelectionModel().getSelectedText());
    }

    private Editor textEditorOf(LightVirtualFile file) {
        for (FileEditor fileEditor : FileEditorManager.getInstance(getProject()).getEditors(file)) {
            if (fileEditor instanceof TextEditor textEditor) {
                return textEditor.getEditor();
            }
        }
        return null;
    }
}
