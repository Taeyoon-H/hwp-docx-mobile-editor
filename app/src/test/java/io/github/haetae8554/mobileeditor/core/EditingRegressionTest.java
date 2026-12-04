package io.github.haetae8554.mobileeditor.core;

import org.junit.Test;
import static org.junit.Assert.*;
import static io.github.haetae8554.mobileeditor.core.DocumentTest.*;
import static io.github.haetae8554.mobileeditor.core.Fixtures.*;
import java.util.*;
import java.io.*;

public class EditingRegressionTest {
    @Test public void longBinaryHwpKeepsAllParagraphs() throws Exception {
        verifyLongRoundTrip(open(longHwp(6000)));
    }
    @Test public void longDocxKeepsUneditedParagraphs() throws Exception {
        StringBuilder body = new StringBuilder();
        for (int i=0; i<6000; i++) body.append(p("회의록 "+i));
        verifyLongRoundTrip(open(zip(doc(body.toString()))));
    }

    @Test public void longHwpxKeepsOrderAcrossSections() throws Exception {
        Map<String,byte[]> parts = new LinkedHashMap<>();
        parts.put("mimetype",utf("application/hwp+zip"));
        for (int section=2; section>=0; section--) {
            StringBuilder body = new StringBuilder("<section xmlns:h='"+HP+"'>");
            for (int i=section*2000; i<(section+1)*2000; i++)
                body.append("<h:p><h:run><h:t>회의록 ").append(i).append("</h:t></h:run></h:p>");
            parts.put("Contents/section"+section+".xml",utf(body.append("</section>").toString()));
        }
        verifyLongRoundTrip(open(zip(parts)));
    }

    private void verifyLongRoundTrip(DocumentFile d) throws Exception {
        assertEquals(6000,d.size());
        for (int i=0; i<d.size(); i++) assertEquals("회의록 "+i,d.text(i));
        for (int i : new int[]{0,3000,5999}) d.edit(i,"편집 "+i+" 😀<&");
        DocumentFile copy = open(save(d));
        assertEquals(d.size(),copy.size());
        for (int i=0; i<copy.size(); i++) assertEquals(d.text(i),copy.text(i));
    }

    @Test public void undoRedoAcrossParagraphsAndNewBranch() throws Exception {
        DocumentFile d=open(zip(doc(p("원문")+p("둘"))));
        d.edit(0,"수정"); d.edit(1,"둘째");
        assertEquals(1,d.undo()); assertEquals("둘",d.text(1));
        assertEquals(0,d.undo()); assertFalse(d.dirty()); assertFalse(d.canUndo());
        assertEquals(0,d.redo()); assertEquals("수정",d.text(0));
        d.edit(1,"다른 수정"); assertFalse(d.canRedo());
        for(int i=0;i<25;i++)d.edit(1,"수정"+i);
        int count=0; while(d.canUndo()) { d.undo(); count++; }
        assertEquals(20,count);
    }

    @Test public void legacyHwpExplainsConversion() {
        IOException error=assertThrows(IOException.class,()->open(utf("HWP Document File V3.00 ")));
        assertTrue(error.getMessage().contains("HWP 3.x"));
    }
}
