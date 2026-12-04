package io.github.haetae8554.mobileeditor.ui;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.window.OnBackInvokedDispatcher;
import io.github.haetae8554.mobileeditor.R;
import io.github.haetae8554.mobileeditor.core.DocumentFile;
import io.github.haetae8554.mobileeditor.storage.DocumentStorage;
import io.github.haetae8554.mobileeditor.storage.DocumentStorage.Opened;
import io.github.haetae8554.mobileeditor.storage.RecentDocuments;
import io.github.haetae8554.mobileeditor.ui.DeskSession.Tab;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class DeskActivity extends Activity {
    private static final int OPEN=10,SAVE=11,LINK_FOLDER=12;
    private DeskSession session;
    private DocumentStorage storage;
    private RecentDocuments history;
    private static final String[] FONT_LABELS={"작게","기본","크게","아주 크게"};
    private DeskStyle style;
    private LinearLayout root;
    private ListView list;
    private EditText edit;
    private TextView status;
    private BlockAdapter adapter;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        session=(DeskSession)getLastNonConfigurationInstance();
        if(session==null) {
            session=new DeskSession(getApplicationContext());
            session.font=getSharedPreferences("reading",MODE_PRIVATE).getInt("font",19);
        }
        history=new RecentDocuments(this);
        storage=new DocumentStorage(this); style=new DeskStyle(this);
        if(Build.VERSION.SDK_INT>=33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::back);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        session.listener=this::render; render();
    }
    @Override public Object onRetainNonConfigurationInstance() { remember(); return session; }
    @Override protected void onDestroy() {
        if(!isChangingConfigurations())session.close(); else session.listener=null;
        super.onDestroy();
    }
    private void remember() {
        if(list!=null)session.position=list.getFirstVisiblePosition();
        if(edit!=null) {
            session.selectionStart=Math.max(0,edit.getSelectionStart());
            session.selectionEnd=Math.max(0,edit.getSelectionEnd());
        }
    }
    private void render() {
        list=null; edit=null; adapter=null;
        LinearLayout shell=style.column(); shell.setBackgroundColor(style.canvas); shell.setSaveFromParentEnabled(false);
        root=style.column(); shell.addView(root,new LinearLayout.LayoutParams(-1,0,1));
        // Opt in to edge-to-edge on every supported release and consume system/keyboard insets once.
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility()
            |View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        shell.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
            } else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(shell); shell.requestApplyInsets();
        if(!session.busy.isEmpty()) {
            root.setGravity(Gravity.CENTER); root.addView(new ProgressBar(this)); style.gap(root,16);
            root.addView(style.heading(session.busy,18));
        } else if(session.tab==Tab.HOME)home();
        else if(session.tab==Tab.SETTINGS)settings();
        else if(session.opened==null)openPage();
        else if(session.editing>=0)editor();
        else reader();
        LinearLayout navigation=style.row();
        style.pad(navigation,12,6); navigation.setBackgroundColor(style.page); shell.addView(navigation);
        addTab(navigation,Tab.HOME,"메인",R.drawable.ic_home);
        addTab(navigation,Tab.DOCUMENT,"문서",R.drawable.ic_document);
        addTab(navigation,Tab.SETTINGS,"설정",R.drawable.ic_settings);
        if(!session.message.isEmpty()) {
            String m=session.message; session.message="";
            new AlertDialog.Builder(this).setMessage(m).setPositiveButton("확인",null).show();
        }
    }
    private void addTab(LinearLayout bar,Tab tab,String label,int icon) {
        Button button=style.tab(label,icon,session.tab==tab,()->selectTab(tab));
        button.setEnabled(session.busy.isEmpty());
        style.weighted(bar,button);
    }
    private void selectTab(Tab target) {
        if(session.tab!=target) {
            remember();
            View focus=getCurrentFocus();
            if(focus instanceof EditText)getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(focus.getWindowToken(),0);
            session.tab=target;
            render();
        }
        if(target==Tab.DOCUMENT && session.opened==null)pickOpen();
    }
    private Button openButton() { return style.button("문서 열기",true,this::pickOpen); }
    private void home() {
        style.header(root,"문서 보관함",openButton());
        LinearLayout modes=style.row(); style.pad(modes,18,4); root.addView(modes);
        addViewMode(modes,"최근 문서",false); style.gap(modes,8); addViewMode(modes,"폴더별 보기",true);
        if(session.byFolder) {
            new FolderPane(style,session.folders,this::pickFolder,uri->openSelected(uri,0,true)).show(root);
            return;
        }
        List<RecentDocuments.Entry> items=history.list();
        if(items.isEmpty()) {
            emptyState("최근에 연 문서가 없습니다","오른쪽 위의 ‘문서 열기’에서 파일을 선택하세요.");
            return;
        }
        LinearLayout content=style.scrollContent(root);
        for(RecentDocuments.Entry entry:items) {
            LinearLayout row=style.row(); style.pad(row,16,14);
            row.setBackground(new android.graphics.drawable.RippleDrawable(getColorStateList(R.color.accent_ripple),
                    style.surface(style.page,14),null));
            TextView type=style.heading(entry.format,13);
            type.setGravity(Gravity.CENTER); type.setTextColor(getColor(R.color.accent));
            type.setBackground(style.surface(getColor(R.color.accent_surface),9));
            row.addView(type,style.dp(54),style.dp(42)); style.gap(row,14);
            LinearLayout details=style.column(); style.weighted(row,details);
            TextView name=style.heading(entry.name,17); name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.END);
            details.addView(name);
            CharSequence when=android.text.format.DateUtils.getRelativeTimeSpanString(entry.openedAt,
                    System.currentTimeMillis(),android.text.format.DateUtils.MINUTE_IN_MILLIS);
            details.addView(style.text(when.toString(),13,style.mutedInk));
            row.setFocusable(true); row.setOnClickListener(v->openSelected(entry.uri,0,true));
            content.addView(row,-1,-2); style.gap(content,8);
        }
    }
    private void addViewMode(LinearLayout row,String name,boolean folders) {
        boolean selected=session.byFolder==folders;
        Button button=style.button(name,selected,()->{session.byFolder=folders; render();});
        button.setSelected(selected);
        style.weighted(row,button);
    }
    private void emptyState(String title,String hint) {
        LinearLayout box=style.column(); box.setGravity(Gravity.CENTER); style.pad(box,24,12);
        ImageView glyph=new ImageView(this); glyph.setImageResource(R.drawable.ic_document);
        glyph.setColorFilter(getColor(R.color.accent)); glyph.setBackground(style.surface(getColor(R.color.accent_surface),16));
        style.pad(glyph,14,14); box.addView(glyph,style.dp(58),style.dp(58));
        style.gap(box,16); TextView heading=style.heading(title,20); heading.setGravity(Gravity.CENTER); box.addView(heading);
        style.gap(box,6); TextView helper=style.text(hint,15,style.mutedInk); helper.setGravity(Gravity.CENTER); box.addView(helper);
        root.addView(box,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void openPage() {
        style.header(root,"문서",openButton());
        emptyState("열린 문서가 없습니다","HWP, HWPX 또는 DOCX 파일을 선택하세요.");
    }
    private void settings() {
        style.header(root,"설정",null);
        LinearLayout content=style.scrollContent(root);
        content.addView(style.heading("읽기",17)); style.gap(content,8);
        content.addView(style.button(getString(R.string.font_setting,FONT_LABELS[(session.font-16)/3]),
                false,this::chooseFont),-1,-2);
        style.gap(content,24); content.addView(style.heading("기록",17)); style.gap(content,8);
        Button clear=style.button("최근 문서 기록 지우기",false,()->new AlertDialog.Builder(this)
                .setMessage("최근 문서 목록과 다시 열기 권한을 지울까요?")
                .setNegativeButton("취소",null).setPositiveButton("지우기",(d,w)->{history.clear(); render();}).show());
        clear.setEnabled(!history.list().isEmpty()); if(!clear.isEnabled())clear.setAlpha(.55f);
        content.addView(clear,-1,-2);
        style.gap(content,24); content.addView(style.heading("정보",17)); style.gap(content,8);
        content.addView(style.button("앱 정보",false,this::about),-1,-2);
        style.gap(content,8); content.addView(style.button("오픈소스 라이선스",false,this::licenses),-1,-2);
    }
    private void chooseFont() {
        new AlertDialog.Builder(this).setTitle("읽기 글자 크기")
            .setSingleChoiceItems(FONT_LABELS,(session.font-16)/3,(d,i)->{
                remember(); session.font=16+3*i;
                getSharedPreferences("reading",MODE_PRIVATE).edit().putInt("font",session.font).apply();
                d.dismiss(); render();
            }).show();
    }
    private void reader() {
        LinearLayout top=style.row(); style.pad(top,16,10); root.addView(top);
        TextView file=style.heading(session.opened.name,19); file.setMaxLines(2); file.setEllipsize(TextUtils.TruncateAt.END);
        style.weighted(top,file); style.gap(top,8);
        Button menu=style.button("도구",false,()->{}); menu.setOnClickListener(v->menu(v)); top.addView(menu);
        LinearLayout details=style.row(); style.pad(details,18,4); root.addView(details);
        status=style.text("",14,style.mutedInk); style.weighted(details,status);
        if(session.searching) {
            LinearLayout search=style.row(); style.pad(search,16,4); root.addView(search);
            EditText q=new EditText(this); q.setSingleLine(); q.setHint("본문에서 찾기"); q.setText(session.query);
            style.weighted(search,q); search.addView(style.button("닫기",false,()->{session.searching=false; session.query=""; render();}));
            watch(q,()->{session.query=q.getText().toString(); if(adapter!=null)adapter.refresh();});
        }
        list=new ListView(this); list.setDivider(null); list.setCacheColorHint(style.canvas); list.setBackgroundColor(style.canvas);
        style.pad(list,16,6); list.setClipToPadding(false); root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        adapter=new BlockAdapter(); list.setAdapter(adapter); adapter.refresh(); list.setSelection(session.position);
        list.setOnItemClickListener((p,v,pos,id)->beginEdit(adapter.index(pos)));
        LinearLayout foot=style.row(); style.pad(foot,16,10); root.addView(foot);
        style.weighted(foot,style.button("찾기",false,()->{remember(); session.searching=true; render();}));
        style.gap(foot,8); style.weighted(foot,style.button("복사본 저장",true,this::pickSave));
    }
    private final class BlockAdapter extends BaseAdapter {
        final ArrayList<Integer> ids=new ArrayList<>();
        void refresh() {
            ids.clear(); DocumentFile doc=session.opened.document;
            String key=session.query.toLowerCase(Locale.ROOT);
            for(int i=0;i<doc.size();i++) if(key.isEmpty()||doc.text(i).toLowerCase(Locale.ROOT).contains(key))ids.add(i);
            status.setText(getString(R.string.reading_status,doc.format,
                getString(key.isEmpty()?R.string.block_count:R.string.match_count,ids.size()),doc.dirty()?"  ·  변경됨":""));
            notifyDataSetChanged();
        }
        int index(int i){return ids.get(i);}
        @Override public int getCount(){return ids.size();}
        @Override public Object getItem(int pos){return session.opened.document.text(index(pos));}
        @Override public long getItemId(int pos){return index(pos);}
        @Override public View getView(int pos,View recycled,ViewGroup parent) {
            TextView t=recycled instanceof TextView?(TextView)recycled:style.text("",session.font,style.ink);
            style.pad(t,16,14); t.setBackgroundColor(style.page); t.setMinHeight(style.dp(48));
            t.setTextSize(session.font); t.setLineSpacing(style.dp(3),1.12f);
            String value=(String)getItem(pos); t.setText(value.isEmpty()?"빈 문단":value);
            t.setTextColor(value.isEmpty()?style.mutedInk:style.ink); return t;
        }
    }
    private void menu(View anchor) {
        PopupMenu menu=new PopupMenu(this,anchor);
        String[] items={"글자 크기","다른 문서 열기","문서 닫기","앱 정보"};
        for(int i=0;i<items.length;i++)menu.getMenu().add(0,i,0,items[i]);
        DocumentFile doc=session.opened.document;
        menu.getMenu().add(0,4,0,"실행 취소").setEnabled(doc.canUndo());
        menu.getMenu().add(0,5,0,"다시 실행").setEnabled(doc.canRedo());
        menu.getMenu().add(0,6,0,"문단으로 이동");
        menu.setOnMenuItemClickListener(item->{
            switch(item.getItemId()) {
                case 0: chooseFont(); break;
                case 1: pickOpen(); break;
                case 2: confirmDiscard(this::closeDoc); break;
                case 4: jumpTo(doc.undo()); break;
                case 5: jumpTo(doc.redo()); break;
                case 6: chooseParagraph(); break;
                default: about();
            }
            return true;
        }); menu.show();
    }
    private void jumpTo(int index) {
        session.searching=false; session.query=""; session.position=index; render();
    }
    private void chooseParagraph() {
        int count=session.opened.document.size();
        EditText input=new EditText(this); input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); input.setHint("1 – "+count);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("문단으로 이동").setView(input)
                .setNegativeButton("취소",null).setPositiveButton("이동",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            int value=0;
            try { value=Integer.parseInt(input.getText().toString().trim()); } catch(NumberFormatException ignored) {}
            if(value<1 || value>count) { input.setError("1부터 "+count+"까지 입력하세요."); return; }
            dialog.dismiss(); jumpTo(value-1);
        }));
        dialog.show();
    }
    private void beginEdit(int i) {
        remember(); session.editing=i; session.draft=session.opened.document.text(i);
        session.selectionStart=session.selectionEnd=session.draft.length(); render();
        edit.requestFocus();
        edit.post(()->{if(edit!=null)getSystemService(android.view.inputmethod.InputMethodManager.class)
            .showSoftInput(edit,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);});
    }
    private void editor() {
        LinearLayout top=style.row(); style.pad(top,16,10); root.addView(top);
        top.addView(style.button("취소",false,this::cancelEdit)); style.gap(top,10);
        style.weighted(top,style.heading("문단 편집",20)); top.addView(style.button("적용",true,this::applyEdit));
        TextView label=style.text(session.opened.name+"  ·  "+(session.editing+1)+" / "+session.opened.document.size(),14,style.mutedInk);
        style.pad(label,20,6); root.addView(label);
        edit=new EditText(this); edit.setGravity(Gravity.TOP|Gravity.START); edit.setTextSize(session.font);
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|
            android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        edit.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        edit.setHint("문단 내용"); edit.setTextColor(style.ink); edit.setBackground(style.surface(style.page,14)); style.pad(edit,16,15);
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(DocumentFile.BLOCK_LIMIT),
            (src,start,end,dest,dstart,dend)->{
                String plain=src.subSequence(start,end).toString(); String clean=plain.replaceAll("[\\r\\n\\t]+"," ");
                return clean.equals(plain)?null:clean;
            }});
        edit.setText(session.draft); edit.setSaveEnabled(false);
        edit.setSelection(Math.min(session.selectionStart,edit.length()),Math.min(session.selectionEnd,edit.length()));
        EditText field=edit; watch(field,()->session.draft=field.getText().toString());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1); lp.setMargins(style.dp(16),style.dp(6),style.dp(16),style.dp(12));
        root.addView(edit,lp);
    }
    private static void watch(EditText e,Runnable update) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int c,int f){}
            public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}
            public void afterTextChanged(Editable s){}
        });
    }
    private void applyEdit() {
        try {session.opened.document.edit(session.editing,session.draft); finishEdit();}
        catch(IOException e){new AlertDialog.Builder(this).setMessage("문단 길이 또는 입력 문자를 확인해 주세요.").setPositiveButton("확인",null).show();}
    }
    private void finishEdit() {
        if(edit!=null)getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(edit.getWindowToken(),0);
        session.editing=-1; session.draft=""; render();
    }
    private void cancelEdit() {
        if(session.draft.equals(session.opened.document.text(session.editing)))finishEdit();
        else new AlertDialog.Builder(this).setMessage("이 문단의 수정을 취소할까요?")
            .setNegativeButton("계속 편집",null).setPositiveButton("수정 취소",(d,w)->finishEdit()).show();
    }
    private void pickOpen() { launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),OPEN); }
    private void pickFolder() {
        launch(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),LINK_FOLDER);
    }
    private void pickSave() {
        remember(); String format=session.opened.document.format.toLowerCase(Locale.ROOT);
        String name=session.opened.name.replaceFirst("(?i)\\.(hwp|hwpx|docx)$","");
        String mime=format.equals("docx")?"application/vnd.openxmlformats-officedocument.wordprocessingml.document":
            format.equals("hwpx")?"application/hwp+zip":"application/x-hwp";
        launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime)
                .putExtra(Intent.EXTRA_TITLE,name+" (편집)."+format),SAVE);
    }
    private void launch(Intent picker,int code) {
        try {startActivityForResult(picker,code);}
        catch(ActivityNotFoundException e){new AlertDialog.Builder(this).setMessage("시스템 파일 선택기를 열 수 없습니다.").setPositiveButton("확인",null).show();}
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData(); DocumentStorage s=storage; RecentDocuments recents=history;
        int flags=data.getFlags();
        if(code==LINK_FOLDER) {
            session.byFolder=true;
            session.folders.link(uri,flags);
        }
        if(code==OPEN)openSelected(uri,flags,false);
        if(code==SAVE && session.opened!=null) {
            Opened source=session.opened;
            session.run("복사본을 저장하는 중",()->{
                Opened copy=s.save(source,uri); recents.remember(copy,flags); return copy;
            },"복사본을 저장하고 내용을 확인했습니다.");
        }
    }
    private void openSelected(Uri uri,int flags,boolean fromHistory) {
        if(session.opened!=null && uri.equals(session.opened.uri)) {
            history.remember(session.opened,flags); selectTab(Tab.DOCUMENT); return;
        }
        DocumentStorage documents=storage; RecentDocuments recents=history;
        confirmDiscard(()->session.run("본문을 여는 중",()->{
            Opened file;
            try { file=documents.open(uri); }
            catch(FileNotFoundException|SecurityException e) {
                if(fromHistory)throw new IOException("파일이 이동했거나 접근 권한이 만료되었습니다. ‘문서 열기’에서 다시 선택하세요.",e);
                throw e;
            }
            recents.remember(file,flags); return file;
        },""));
    }
    private void confirmDiscard(Runnable next) {
        if(session.opened!=null && (session.opened.document.dirty() ||
                (session.editing>=0 && !session.draft.equals(session.opened.document.text(session.editing)))))
            new AlertDialog.Builder(this).setMessage("저장하지 않은 변경사항이 있습니다. 계속할까요?")
                .setNegativeButton("돌아가기",null).setPositiveButton("계속",(d,w)->next.run()).show();
        else next.run();
    }
    private void closeDoc(){
        session.opened=null; session.editing=-1; session.draft=""; session.query="";
        session.searching=false; session.position=0; session.tab=Tab.HOME; render();
    }
    private void back(){
        if(!session.busy.isEmpty())return;
        if(session.tab==Tab.DOCUMENT && session.editing>=0)cancelEdit();
        else if(session.tab==Tab.DOCUMENT && session.searching){session.searching=false; session.query=""; render();}
        else if(session.tab!=Tab.HOME)selectTab(Tab.HOME);
        else if(session.byFolder && !session.folders.path.isEmpty())session.folders.up();
        else confirmDiscard(this::finish);
    }
    // Android 13+ uses the platform dispatcher registered in onCreate. This handles API 26–32.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){back();}
    private void about() {
        String message="기기에서 HWP 5, HWPX, DOCX 본문을 읽고 편집합니다. 문단을 누르면 수정할 수 있습니다. 변경한 내용은 복사본으로 저장하세요.\n\n본 제품은 한컴의 HWP 문서 파일(.hwp) 공개 문서를 참고하여 개발하였습니다.";
        new AlertDialog.Builder(this).setTitle(R.string.app_name).setMessage(message)
            .setPositiveButton("확인",null).setNeutralButton("라이선스",(d,w)->licenses()).show();
    }
    private void licenses() {
        try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("LICENSE.txt"),StandardCharsets.UTF_8))) {
            StringBuilder s=new StringBuilder("앱 소스 · MIT License\n앱에 포함된 외부 런타임 라이브러리 0개\n\n");
            String line; while((line=r.readLine())!=null)s.append(line).append('\n');
            new AlertDialog.Builder(this).setTitle("오픈소스 라이선스").setMessage(s).setPositiveButton("닫기",null).show();
        } catch(IOException e){throw new IllegalStateException(e);}
    }
}
