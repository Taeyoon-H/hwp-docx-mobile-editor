package io.github.haetae8554.mobileeditor.core;

import io.github.taeyoonh.editor.ios.MobileEditor;
import java.io.*;
import java.util.*;

public final class SimulatorChecks {
    public static void main(String[] args) throws Exception {
        if(Arrays.asList(args).contains("--verify-documents")) {
            File marker=new File(System.getenv("HOME"),"Documents/checks.txt");
            File pending=new File(marker.getParentFile(),"checks.pending");
            try(PrintWriter result=new PrintWriter(pending,"UTF-8")) {
                try {
                    Map<String,byte[]> hwpx=new LinkedHashMap<>();
                    hwpx.put("mimetype",Fixtures.utf("application/hwp+zip"));
                    hwpx.put("Contents/section0.xml",Fixtures.utf("<section xmlns:h='"+Fixtures.HP+"'><h:p><h:run><h:t>원문</h:t></h:run></h:p></section>"));
                    for(byte[] src:new byte[][]{Fixtures.hwp(true,0),Fixtures.zip(hwpx),Fixtures.zip(Fixtures.doc(Fixtures.p("원문")))}) {
                        DocumentFile doc=DocumentFile.open(new ByteArrayInputStream(src));
                        doc.edit(0,"iPhone 문단"); doc.undo(); doc.redo();
                        ByteArrayOutputStream output=new ByteArrayOutputStream(); doc.write(output);
                        DocumentFile copy=DocumentFile.open(new ByteArrayInputStream(output.toByteArray()));
                        if(!copy.text(0).equals("iPhone 문단"))throw new IOException(doc.format);
                    }
                    result.println("HWP HWPX DOCX OK");
                } catch(Throwable error) { error.printStackTrace(result); }
            }
            if(!pending.renameTo(marker))throw new IOException("시뮬레이터 검사 결과를 기록할 수 없습니다.");
        }
        MobileEditor.main(args);
    }
}
