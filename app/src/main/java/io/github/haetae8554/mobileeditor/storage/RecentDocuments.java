package io.github.haetae8554.mobileeditor.storage;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.DocumentsContract;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

public final class RecentDocuments {
    private static final int LIMIT = 20;
    private static final String KEY = "documents_v1";
    private static final Object LOCK = new Object();
    private final SharedPreferences preferences;
    private final ContentResolver resolver;

    public RecentDocuments(Context context) {
        Context app = context.getApplicationContext();
        preferences = app.getSharedPreferences("recent_documents", Context.MODE_PRIVATE);
        resolver = app.getContentResolver();
    }

    public static final class Entry {
        public final Uri uri;
        public final String name, format;
        public final long openedAt;

        private Entry(Uri uri, String name, String format, long openedAt) {
            this.uri = uri;
            this.name = name;
            this.format = format;
            this.openedAt = openedAt;
        }
    }

    public List<Entry> list() {
        synchronized (LOCK) {
            List<Entry> entries = new ArrayList<>();
            try {
                JSONArray data = new JSONArray(preferences.getString(KEY, "[]"));
                for (int i = 0; i < data.length() && entries.size() < LIMIT; i++) {
                    JSONArray row = data.optJSONArray(i);
                    if (row == null || row.length() != 4) continue;
                    Uri uri = Uri.parse(row.optString(0));
                    if (!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) continue;
                    entries.add(new Entry(uri, row.optString(1), row.optString(2), row.optLong(3)));
                }
            } catch (JSONException ignored) {
                // An unreadable local index must not prevent opening a document.
            }
            return entries;
        }
    }

    public void remember(DocumentStorage.Opened file, int flags) {
        synchronized (LOCK) {
            int read = Intent.FLAG_GRANT_READ_URI_PERMISSION;
            if ((flags & read) != 0 && (flags & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0) {
                try { resolver.takePersistableUriPermission(file.uri, read); }
                catch (SecurityException ignored) { /* Some providers grant this selection temporarily. */ }
            }
            List<Entry> entries = list();
            entries.removeIf(e -> e.uri.equals(file.uri));
            entries.add(0, new Entry(file.uri, file.name, file.document.format, System.currentTimeMillis()));
            if (entries.size() > LIMIT) release(entries.remove(entries.size() - 1).uri);
            write(entries);
        }
    }

    void removeTree(Uri tree) {
        synchronized (LOCK) {
            List<Entry> entries = list();
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            if (entries.removeIf(entry -> DocumentsContract.isTreeUri(entry.uri)
                    && tree.getAuthority().equals(entry.uri.getAuthority())
                    && rootId.equals(DocumentsContract.getTreeDocumentId(entry.uri)))) write(entries);
        }
    }

    private void write(List<Entry> entries) {
        JSONArray data = new JSONArray();
        for (Entry e : entries)
            data.put(new JSONArray().put(e.uri.toString()).put(e.name).put(e.format).put(e.openedAt));
        preferences.edit().putString(KEY, data.toString()).apply();
    }

    public void clear() {
        synchronized (LOCK) {
            for (Entry entry : list()) release(entry.uri);
            preferences.edit().remove(KEY).apply();
        }
    }

    private void release(Uri uri) {
        if (DocumentsContract.isTreeUri(uri)) return;
        try { resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
        catch (SecurityException ignored) { /* No durable grant, or the provider already revoked it. */ }
    }
}
