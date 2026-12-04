package io.github.taeyoonh.editor.ios;

import io.github.haetae8554.mobileeditor.core.DocumentFile;
import org.robovm.apple.foundation.*;
import java.io.*;
import java.util.Locale;

/** Bounded reads from Files and verified, temporary copies for the iOS export sheet. */
final class IOSFiles {
    private final File exports=new File(System.getProperty("java.io.tmpdir"),"mobile-editor-exports");

    DocumentFile open(NSURL url) throws Exception {
        if(!url.isFileURL())throw new IOException("파일 앱에서 문서를 선택하세요.");
        boolean scoped=url.startAccessingSecurityScopedResource();
        try {
            DocumentFile[] result=new DocumentFile[1];
            IOException[] error=new IOException[1];
            new NSFileCoordinator().coordinateReadingItem(url,NSFileCoordinatorReadingOptions.None,file->{
                try(InputStream in=new FileInputStream(file.getPath())) { result[0]=DocumentFile.open(in); }
                catch(IOException e) { error[0]=e; }
            });
            if(error[0]!=null)throw error[0];
            if(result[0]==null)throw new IOException("파일을 읽을 수 없습니다.");
            return result[0];
        } finally { if(scoped)url.stopAccessingSecurityScopedResource(); }
    }

    void clearExports() {
        File[] list=exports.listFiles();
        if(list!=null)for(File entry:list)if(entry.isFile())entry.delete();
    }

    File copy(DocumentFile doc,String name) throws IOException {
        if(!exports.isDirectory() && !exports.mkdirs())throw new IOException("복사본을 만들 수 없습니다.");
        String stem=name.replaceFirst("(?i)\\.(docx|hwpx|hwp)$","").replaceAll("[\\p{Cc}\\p{Cf}/\\\\:]","_");
        if(stem.length()>45)stem=stem.substring(0,45);
        File file=new File(exports,stem+" (편집)."+doc.format.toLowerCase(Locale.ROOT));
        try {
            try(OutputStream out=new FileOutputStream(file)) { doc.write(out); }
            try(InputStream in=new FileInputStream(file)) {
                DocumentFile actual=DocumentFile.open(in);
                int a=0,b=0;
                while(a<doc.size() || b<actual.size()) {
                    while(a<doc.size() && doc.text(a).isEmpty())a++;
                    while(b<actual.size() && actual.text(b).isEmpty())b++;
                    if(a==doc.size() && b==actual.size())break;
                    if(a==doc.size() || b==actual.size() || !doc.text(a++).equals(actual.text(b++)))
                        throw new IOException("복사본의 본문을 검증할 수 없습니다.");
                }
            }
            return file;
        } catch(IOException|RuntimeException e) { file.delete(); throw e; }
    }
}
