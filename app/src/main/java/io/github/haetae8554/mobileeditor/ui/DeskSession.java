package io.github.haetae8554.mobileeditor.ui;

import android.os.Handler;
import android.os.Looper;
import android.content.Context;
import io.github.haetae8554.mobileeditor.storage.FolderLibrary;
import io.github.haetae8554.mobileeditor.storage.DocumentStorage.Opened;
import java.io.IOException;
import java.util.concurrent.*;

/** Retained across configuration changes. Workers never retain an Activity. */
final class DeskSession {
    enum Tab { HOME, DOCUMENT, SETTINGS }
    Tab tab=Tab.HOME;
    Opened opened;
    String busy="",message="",query="",draft="";
    int editing=-1, position, font=19, selectionStart, selectionEnd;
    boolean searching;
    boolean byFolder;
    final FolderBrowser folders;
    DeskSession(Context context) {
        folders=new FolderBrowser(new FolderLibrary(context),()->{if(tab==Tab.HOME && byFolder)signal();});
    }
    Runnable listener;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    void run(String status,Callable<Opened> work,String success) {
        if(!busy.isEmpty())return;
        busy=status; signal();
        io.execute(()->{
            try {
                Opened result=work.call();
                main.post(()->{opened=result; tab=Tab.DOCUMENT; editing=-1; draft=""; query=""; searching=false; position=0; complete(success);});
            } catch(Exception e) {
                String reason=e instanceof IOException?e.getMessage():null;
                main.post(()->complete(reason==null?"파일 작업에 실패했습니다. 위치와 접근 권한을 확인해 주세요.":reason));
            }
        });
    }
    private void complete(String value) { busy=""; message=value; signal(); }
    private void signal() { if(listener!=null)listener.run(); }
    void close() { listener=null; folders.close(); io.shutdown(); }
}
