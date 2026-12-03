package io.github.haetae8554.mobileeditor.storage;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Linked SAF trees. Only directory metadata is read while browsing. */
public final class FolderLibrary {
    private static final int READ = Intent.FLAG_GRANT_READ_URI_PERMISSION;
    private static final int PAGE_SIZE = 150, SCAN_SIZE = 1024;
    private final ContentResolver resolver;
    private final SharedPreferences folders;
    private final RecentDocuments history;

    public static final class Item {
        public final Uri uri;
        public final String name, format;
        Item(Uri uri, String name, String format) { this.uri=uri; this.name=name; this.format=format; }
        public boolean isFolder() { return format.isEmpty(); }
    }

    public static final class Page {
        public final List<Item> items;
        public final int nextOffset;
        public final boolean syncing;
        Page(List<Item> items, int nextOffset, boolean syncing) {
            this.items=items; this.nextOffset=nextOffset; this.syncing=syncing;
        }
    }

    public FolderLibrary(Context context) {
        Context app=context.getApplicationContext();
        resolver=app.getContentResolver();
        folders=app.getSharedPreferences("document_folders",Context.MODE_PRIVATE);
        history=new RecentDocuments(app);
    }

    public List<Item> roots() {
        List<Item> list=new ArrayList<>();
        for(Map.Entry<String,?> entry:folders.getAll().entrySet()) {
            if(entry.getValue() instanceof String)
                list.add(new Item(Uri.parse(entry.getKey()),(String)entry.getValue(),""));
        }
        sort(list);
        return list;
    }

    public Item link(Uri tree, int flags, CancellationSignal cancel) throws IOException {
        if(tree==null || !"content".equals(tree.getScheme()) || !DocumentsContract.isTreeUri(tree)
                || tree.getPathSegments().size()!=2 || (flags & READ)==0)
            throw new IOException("시스템 파일 선택기에서 폴더를 선택하세요.");
        String id=DocumentsContract.getTreeDocumentId(tree);
        if(!folders.contains(tree.toString()) && folders.getAll().size()>=64)
            throw new IOException("연결한 폴더가 64개입니다. 사용하지 않는 폴더 연결을 해제하세요.");
        Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,id);
        String label;
        try(Cursor c=resolver.query(root,new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE},
                null,null,null,cancel)) {
            if(c==null || !c.moveToFirst() || !Document.MIME_TYPE_DIR.equals(c.getString(1)))
                throw new IOException("선택한 폴더의 정보를 읽을 수 없습니다.");
            label=safeLabel(c.getString(0),"폴더");
        }
        cancel.throwIfCanceled();
        try { resolver.takePersistableUriPermission(tree,READ); }
        catch(SecurityException e) { throw new IOException("이 저장소는 폴더를 다시 열 수 있는 권한을 제공하지 않습니다.",e); }
        folders.edit().putString(tree.toString(),label).apply();
        return new Item(tree,label,"");
    }

    public void unlink(Uri tree) {
        if(!folders.contains(tree.toString()))return;
        try { resolver.releasePersistableUriPermission(tree,READ); }
        catch(SecurityException ignored) { /* The provider may already have revoked this grant. */ }
        history.removeTree(tree);
        folders.edit().remove(tree.toString()).apply();
    }

    public Page children(Uri tree, Uri directory, int offset, CancellationSignal cancel) throws IOException {
        if(!folders.contains(tree.toString()))throw new IOException("폴더 연결이 해제되었습니다.");
        String id=directory.equals(tree)?DocumentsContract.getTreeDocumentId(tree):DocumentsContract.getDocumentId(directory);
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id);
        String[] columns={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE};
        List<Item> page=new ArrayList<>();
        int next=-1;
        boolean syncing;
        try(Cursor c=resolver.query(children,columns,null,null,null,cancel)) {
            if(c==null)throw new IOException("저장소에서 폴더 목록을 가져올 수 없습니다.");
            syncing=c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING,false);
            if(c.moveToPosition(offset)) {
                do {
                    cancel.throwIfCanceled();
                    if(c.getPosition()-offset>=SCAN_SIZE) { next=c.getPosition(); break; }
                    String childId=c.getString(0), mime=c.getString(2);
                    if(childId==null || childId.equals(id))continue;
                    String rawName=c.getString(1);
                    String name=safeLabel(rawName,"이름 없음");
                    boolean folder=Document.MIME_TYPE_DIR.equals(mime);
                    String format=folder?"":FolderFormats.identify(rawName==null?"":rawName,mime);
                    if(format==null)continue;
                    if(page.size()==PAGE_SIZE) { next=c.getPosition(); break; }
                    Uri uri=DocumentsContract.buildDocumentUriUsingTree(tree,childId);
                    page.add(new Item(uri,name,format));
                } while(c.moveToNext());
            }
        }
        sort(page);
        return new Page(page,next,syncing);
    }

    private static String safeLabel(String name,String fallback) {
        if(name==null || name.isEmpty())return fallback;
        return name.substring(0,Math.min(180,name.length())).replaceAll("[\\p{Cc}\\p{Cf}]"," ");
    }

    public static void sort(List<Item> items) {
        Collator collator=Collator.getInstance(Locale.getDefault());
        items.sort((a,b)->{
            int type=Boolean.compare(b.isFolder(),a.isFolder());
            return type!=0?type:collator.compare(a.name,b.name);
        });
    }
}
