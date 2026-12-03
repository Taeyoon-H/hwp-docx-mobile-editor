package io.github.haetae8554.mobileeditor.storage;

import java.util.Locale;

final class FolderFormats {
    static String identify(String name,String mime) {
        String lower=name.toLowerCase(Locale.ROOT);
        if(lower.endsWith(".docx"))return "DOCX";
        if(lower.endsWith(".hwpx"))return "HWPX";
        if(lower.endsWith(".hwp"))return "HWP";
        if(lower.contains(".") || mime==null)return null;
        switch(mime.toLowerCase(Locale.ROOT)) {
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document": return "DOCX";
            case "application/hwp+zip": case "application/vnd.hancom.hwpx": return "HWPX";
            case "application/x-hwp": case "application/hwp": case "application/vnd.hancom.hwp": return "HWP";
            default: return null;
        }
    }
    private FolderFormats() {}
}
