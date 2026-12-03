package io.github.haetae8554.mobileeditor.ui;

import android.app.AlertDialog;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import io.github.haetae8554.mobileeditor.storage.FolderLibrary.Item;
import java.util.List;
import java.util.function.Consumer;

final class FolderPane {
    private final DeskStyle style;
    private final FolderBrowser browser;
    private final Runnable pickTree;
    private final Consumer<Uri> open;

    FolderPane(DeskStyle style, FolderBrowser browser, Runnable pickTree, Consumer<Uri> open) {
        this.style = style;
        this.browser = browser;
        this.pickTree = pickTree;
        this.open = open;
    }

    void show(LinearLayout host) {
        boolean atRoots = browser.path.isEmpty();
        LinearLayout bar = style.row();
        style.pad(bar, 18, 5);
        host.addView(bar);
        if (!atRoots) {
            bar.addView(style.button("상위", false, browser::up));
            style.gap(bar, 8);
        }
        TextView title = style.heading(atRoots ? "연결한 폴더" : browser.current().name, 18);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        style.weighted(bar, title);
        style.gap(bar, 6);
        Button action = atRoots ? style.button("폴더 추가", false, pickTree)
            : style.button("새로고침", false, () -> browser.load(false));
        action.setEnabled(!browser.loading());
        bar.addView(action);

        if (!browser.error.isEmpty()) hint(host, browser.error);
        if (browser.loading()) hint(host, "폴더를 읽는 중…");
        else if (browser.syncing) hint(host, "저장소가 목록을 갱신하고 있습니다. 잠시 후 새로고침하세요.");

        if (atRoots) {
            List<Item> roots = browser.library.roots();
            if (roots.isEmpty()) {
                if (!browser.loading()) hint(host, "‘폴더 추가’에서 문서가 있는 폴더를 선택하세요.");
                return;
            }
            LinearLayout content = style.scrollContent(host);
            for (Item item : roots) {
                LinearLayout row = style.row();
                row.setBackground(style.surface(style.page, 12));
                TextView name = label(item);
                name.setFocusable(true);
                name.setOnClickListener(v -> browser.enter(item));
                style.weighted(row, name);
                Button remove = style.button("연결 해제", false, () -> confirmUnlink(item));
                remove.setContentDescription(item.name + " 연결 해제");
                remove.setEnabled(!browser.loading());
                row.addView(remove);
                content.addView(row);
                style.gap(content, 8);
            }
            return;
        }
        if (browser.items.isEmpty() && !browser.loading() && browser.error.isEmpty() && !browser.syncing && browser.nextOffset < 0)
            hint(host, "표시할 문서나 하위 폴더가 없습니다.");

        ListView list = new ListView(style.context);
        style.pad(list, 18, 4);
        list.setClipToPadding(false);
        list.setDivider(null);
        host.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return browser.items.size(); }
            @Override public Item getItem(int pos) { return browser.items.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override public View getView(int pos, View recycled, ViewGroup parent) {
                Item item = getItem(pos);
                LinearLayout row = recycled == null ? style.row() : (LinearLayout) recycled;
                if (recycled == null) {
                    row.setBackgroundColor(style.page);
                    TextView type = style.heading("", 13);
                    type.setTextColor(style.context.getColor(io.github.haetae8554.mobileeditor.R.color.accent));
                    type.setGravity(Gravity.CENTER);
                    row.addView(type, style.dp(58), -2);
                    style.weighted(row, label(item));
                }
                ((TextView) row.getChildAt(0)).setText(item.isFolder() ? "폴더" : item.format);
                ((TextView) row.getChildAt(1)).setText(item.name);
                return row;
            }
        });
        if (browser.anchor != null) {
            for (int i = 0; i < browser.items.size(); i++)
                if (browser.anchor.equals(browser.items.get(i).uri)) { list.setSelection(i); break; }
        }
        list.setOnItemClickListener((p, v, pos, id) -> {
            Item item = browser.items.get(pos);
            if (item.isFolder()) browser.enter(item); else open.accept(item.uri);
        });
        if (browser.nextOffset >= 0 && !browser.loading())
            host.addView(style.button("더 보기", false, () -> {
                int first = list.getFirstVisiblePosition();
                browser.anchor = first < 0 ? null : browser.items.get(first).uri;
                browser.load(true);
            }));
    }

    private TextView label(Item item) {
        TextView name = style.heading(item.name, 16);
        name.setMinHeight(style.dp(54));
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        style.pad(name, 10, 6);
        return name;
    }

    private void hint(LinearLayout host, String message) {
        TextView text = style.text(message, 15, style.mutedInk);
        style.pad(text, 20, 12);
        host.addView(text);
    }

    private void confirmUnlink(Item item) {
        new AlertDialog.Builder(style.context).setTitle(item.name)
            .setMessage("이 폴더의 읽기 권한과 이 연결로 연 문서의 최근 기록을 지울까요? 기기의 파일은 유지됩니다.")
            .setNegativeButton("취소", null).setPositiveButton("해제", (d, w) -> browser.unlink(item)).show();
    }
}
