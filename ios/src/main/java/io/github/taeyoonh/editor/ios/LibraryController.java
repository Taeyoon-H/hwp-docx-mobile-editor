package io.github.taeyoonh.editor.ios;

import io.github.haetae8554.mobileeditor.core.DocumentFile;
import org.robovm.apple.foundation.*;
import org.robovm.apple.uikit.*;
import org.robovm.apple.uniformtypeid.UTType;
import java.io.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class LibraryController extends UITableViewController {
    private final IOSFiles files=new IOSFiles();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private DocumentFile doc;
    private String name="";
    private boolean busy;
    private File exporting;
    private final UIDocumentPickerDelegateAdapter selections=new UIDocumentPickerDelegateAdapter() {
        @Override public void didPickDocuments(UIDocumentPickerViewController picker,NSArray<NSURL> urls) {
            if(exporting!=null) { finishExport(); return; }
            if(urls.size()==0)return;
            NSURL url=urls.get(0);
            work("여는 중…",()->files.open(url),opened->{
                doc=opened; name=url.getLastPathComponent(); refresh();
                if(doc.size()>0)getTableView().setContentOffset(new org.robovm.apple.coregraphics.CGPoint(0,0),false);
            });
        }
        @Override public void wasCancelled(UIDocumentPickerViewController picker) { finishExport(); }
    };

    @Override public void viewDidLoad() {
        super.viewDidLoad();
        files.clearExports();
        getTableView().setRowHeight(UITableView.getAutomaticDimension());
        getTableView().setEstimatedRowHeight(64);
        refresh();
    }
    @Override public void viewWillAppear(boolean animated) {
        super.viewWillAppear(animated);
        getNavigationController().setToolbarHidden(false,animated);
        refresh();
    }
    private UIBarButtonItem button(String text,Runnable action) {
        return new UIBarButtonItem(text,UIBarButtonItemStyle.Plain,item->action.run());
    }
    private void refresh() {
        setTitle(doc==null?"문서 보관함":name);
        UIBarButtonItem open=button("문서 열기",this::confirmOpen);
        open.setEnabled(!busy); getNavigationItem().setRightBarButtonItem(open);
        UIBarButtonItem undo=button("실행 취소",()->{doc.undo();refresh();});
        UIBarButtonItem redo=button("다시 실행",()->{doc.redo();refresh();});
        UIBarButtonItem save=button("복사본 저장",this::save);
        undo.setEnabled(!busy && doc!=null && doc.canUndo());
        redo.setEnabled(!busy && doc!=null && doc.canRedo());
        save.setEnabled(!busy && doc!=null);
        setToolbarItems(new NSArray<>(undo,redo,new UIBarButtonItem(UIBarButtonSystemItem.FlexibleSpace),save,button("정보",this::info)));
        getTableView().reloadData();
    }
    @Override public long getNumberOfRowsInSection(UITableView table,long section) { return doc==null?1:doc.size(); }
    @Override public UITableViewCell getCellForRow(UITableView table,NSIndexPath path) {
        UITableViewCell cell=table.dequeueReusableCell("paragraph");
        if(cell==null)cell=new UITableViewCell(UITableViewCellStyle.Default,"paragraph");
        UILabel label=cell.getTextLabel(); label.setNumberOfLines(0);
        label.setFont(UIFont.getPreferredFont(UIFontTextStyle.Body));
        String value=doc==null?"파일 앱에서 HWP · HWPX · DOCX 열기":doc.text(path.getRow());
        label.setText(value.isEmpty()?"빈 문단":value);
        return cell;
    }
    @Override public void didSelectRow(UITableView table,NSIndexPath path) {
        table.deselectRow(path,true);
        if(busy)return;
        if(doc==null)confirmOpen();
        else getNavigationController().pushViewController(new ParagraphController(doc,path.getRow()),true);
    }
    private void confirmOpen() {
        if(doc==null || !doc.dirty()) { pick(); return; }
        UIAlertController ask=new UIAlertController("다른 문서를 열까요?","현재 수정한 내용은 복사본으로 저장할 수 있습니다.",UIAlertControllerStyle.Alert);
        ask.addAction(new UIAlertAction("돌아가기",UIAlertActionStyle.Cancel,null));
        ask.addAction(new UIAlertAction("계속",UIAlertActionStyle.Default,a->pick()));
        presentViewController(ask,true,null);
    }
    private void pick() {
        UIDocumentPickerViewController picker=UIDocumentPickerViewController.createForOpeningContentTypes(
                new NSArray<>(UTType.CoreTypes.Data()),false);
        picker.setDelegate(selections); presentViewController(picker,true,null);
    }
    private void save() {
        work("복사본 준비 중…",()->files.copy(doc,name),file->{
            exporting=file;
            UIDocumentPickerViewController picker=UIDocumentPickerViewController.createForExportingURLs(
                    new NSArray<>(new NSURL(file)),true);
            picker.setDelegate(selections); presentViewController(picker,true,null);
        });
    }
    private void finishExport() {
        if(exporting!=null) { exporting.delete(); exporting=null; }
    }
    private <T> void work(String state,Callable<T> job,Consumer<T> done) {
        if(busy)return;
        busy=true; refresh(); setTitle(state);
        worker.execute(()->{
            try(NSAutoreleasePool pool=new NSAutoreleasePool()) {
                T result=job.call();
                NSOperationQueue.getMainQueue().addOperation(()->{busy=false; refresh(); done.accept(result);});
            } catch(Exception error) {
                NSOperationQueue.getMainQueue().addOperation(()->{
                    busy=false; refresh();
                    alert(this,error instanceof IOException && error.getMessage()!=null?error.getMessage():"파일 작업에 실패했습니다.");
                });
            }
        });
    }
    static void alert(UIViewController owner,String text) {
        UIAlertController alert=new UIAlertController(null,text,UIAlertControllerStyle.Alert);
        alert.addAction(new UIAlertAction("확인",UIAlertActionStyle.Default,null));
        owner.presentViewController(alert,true,null);
    }
    private void info() {
        StringBuilder notes=new StringBuilder("HWP & DOCX Mobile Editor · MIT\n본 제품은 한컴의 HWP 문서 파일(.hwp) 공개 문서를 참고하여 개발하였습니다.\n");
        for(String file:new String[]{"LICENSE","rt-LICENSE.txt","rt-NOTICE.txt","vm-NOTICE.txt","objc-NOTICE.txt","cocoatouch-NOTICE.txt",
                "OpenJDK-GPL-2.0-with-classpath.txt","rt-source-notices.txt"}) {
            try(InputStream input=getClass().getResourceAsStream("/legal/"+file)) {
                if(input==null)continue;
                BufferedReader reader=new BufferedReader(new InputStreamReader(input,"UTF-8"));
                String line; while((line=reader.readLine())!=null)notes.append(line).append('\n');
            } catch(IOException e) { notes.append(file).append('\n'); }
        }
        UIViewController page=new UIViewController(); page.setTitle("오픈소스 라이선스");
        UITextView text=new UITextView(); text.setEditable(false); text.setText(notes.toString());
        text.setFont(UIFont.getPreferredFont(UIFontTextStyle.Footnote)); page.setView(text);
        getNavigationController().pushViewController(page,true);
    }
}
