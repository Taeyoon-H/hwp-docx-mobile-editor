package io.github.haetae8554.mobileeditor.ui;

import android.net.Uri;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import io.github.haetae8554.mobileeditor.storage.FolderLibrary;
import io.github.haetae8554.mobileeditor.storage.FolderLibrary.Item;
import io.github.haetae8554.mobileeditor.storage.FolderLibrary.Page;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Retains navigation on rotation. Each new navigation invalidates older provider responses. */
final class FolderBrowser {
    final FolderLibrary library;
    final List<Item> path = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    int nextOffset = -1;
    Uri anchor;
    boolean syncing;
    String error = "";
    private final Runnable changed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private CancellationSignal pending;

    FolderBrowser(FolderLibrary library, Runnable changed) {
        this.library = library;
        this.changed = changed;
    }

    boolean loading() { return pending != null; }
    Item current() { return path.get(path.size() - 1); }

    void enter(Item folder) {
        path.add(folder);
        load(false);
    }

    void up() {
        if (path.isEmpty()) return;
        path.remove(path.size() - 1);
        if (path.isEmpty()) {
            reset();
            changed.run();
        } else load(false);
    }

    void link(Uri tree, int flags) {
        request(signal -> library.link(tree, flags, signal), root -> {
            path.clear();
            enter(root);
        });
    }

    void unlink(Item root) {
        request(signal -> { library.unlink(root.uri); return root; }, unused -> changed.run());
    }

    void load(boolean append) {
        if (path.isEmpty()) return;
        int offset = append ? nextOffset : 0;
        if (offset < 0) return;
        if (!append) reset();
        Uri tree = path.get(0).uri, dir = current().uri;
        request(signal -> library.children(tree, dir, offset, signal), (Page page) -> {
            LinkedHashMap<Uri, Item> unique = new LinkedHashMap<>();
            for (Item item : items) unique.put(item.uri, item);
            for (Item item : page.items) unique.put(item.uri, item);
            items.clear();
            items.addAll(unique.values());
            FolderLibrary.sort(items);
            nextOffset = page.nextOffset;
            syncing = page.syncing;
            changed.run();
        });
    }

    private interface Read<T> { T run(CancellationSignal signal) throws IOException; }
    private <T> void request(Read<T> read, Consumer<T> done) {
        cancel();
        CancellationSignal signal = new CancellationSignal();
        pending = signal;
        error = "";
        changed.run();
        worker.execute(() -> {
            try {
                T value = read.run(signal);
                main.post(() -> {
                    if (pending != signal) return;
                    pending = null;
                    done.accept(value);
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (pending != signal) return;
                    pending = null;
                    error = e instanceof IOException && e.getMessage() != null ? e.getMessage() :
                        "폴더를 읽을 수 없습니다. 폴더의 위치와 연결 권한을 확인하세요.";
                    changed.run();
                });
            }
        });
    }

    private void cancel() {
        if (pending != null) pending.cancel();
        pending = null;
    }

    private void reset() {
        cancel();
        items.clear();
        anchor = null;
        nextOffset = -1;
        syncing = false;
        error = "";
    }

    void close() { cancel(); worker.shutdown(); }
}
