package io.github.haetae8554.mobileeditor.storage;

import org.junit.Test;
import static org.junit.Assert.*;

public class FolderFormatsTest {
    @Test public void extensionsAllowMixedCaseAndGenericTypes() {
        assertEquals("HWP", FolderFormats.identify("계약서.HwP", null));
        assertEquals("HWPX", FolderFormats.identify("report.2.HWPX", "application/octet-stream"));
        assertEquals("DOCX", FolderFormats.identify("notes.DoCx", null));
    }
    @Test public void extensionlessProviderFilesUseDocumentMime() {
        assertEquals("DOCX", FolderFormats.identify("notes", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
        assertEquals("HWPX", FolderFormats.identify("문서", "application/hwp+zip"));
        assertNull(FolderFormats.identify("image.png", "application/x-hwp"));
        assertNull(FolderFormats.identify("archive", "application/zip"));
        assertNull(FolderFormats.identify("file.docx.exe", null));
    }
}
