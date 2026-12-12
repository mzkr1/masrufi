package app.masrufi.personal;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Keeps a backup file in a place the user picks with the system file picker
 * (Storage Access Framework). Picking Google Drive there stores the file in the
 * user's own Drive, with no Google Cloud project or sign-in code in the app.
 */
@CapacitorPlugin(name = "DriveBackup")
public class DriveBackupPlugin extends Plugin {

    private static final int RW = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;

    @PluginMethod
    public void create(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, call.getString("name", "masrufi-backup.json"));
        i.addFlags(RW | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(call, i, "picked");
    }

    @PluginMethod
    public void open(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(RW | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(call, i, "picked");
    }

    @ActivityCallback
    private void picked(PluginCall call, ActivityResult result) {
        if (call == null) return;
        Intent data = result.getData();
        if (result.getResultCode() != Activity.RESULT_OK || data == null || data.getData() == null) {
            call.reject("cancelled", "cancelled");
            return;
        }
        Uri uri = data.getData();
        ContentResolver cr = getContext().getContentResolver();
        boolean writable = true;
        try {
            cr.takePersistableUriPermission(uri, RW);
        } catch (Exception e) {
            writable = false;
            try { cr.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
        }
        JSObject r = new JSObject();
        r.put("uri", uri.toString());
        r.put("name", nameOf(uri));
        r.put("writable", writable);
        call.resolve(r);
    }

    @PluginMethod
    public void write(PluginCall call) {
        String u = call.getString("uri");
        String d = call.getString("data");
        if (u == null || d == null) { call.reject("missing uri or data", "args"); return; }
        getBridge().execute(() -> {
            Uri uri = Uri.parse(u);
            byte[] bytes = d.getBytes(StandardCharsets.UTF_8);
            Exception last = null;
            for (String mode : new String[] { "wt", "rwt", "w" }) {
                try (OutputStream os = getContext().getContentResolver().openOutputStream(uri, mode)) {
                    if (os == null) throw new java.io.IOException("no stream");
                    os.write(bytes);
                    os.flush();
                    JSObject r = new JSObject();
                    r.put("bytes", bytes.length);
                    call.resolve(r);
                    return;
                } catch (SecurityException e) {
                    call.reject(String.valueOf(e.getMessage()), "permission", e);
                    return;
                } catch (java.io.FileNotFoundException e) {
                    last = e;
                    if (!exists(uri)) { call.reject("file is gone", "gone", e); return; }
                } catch (Exception e) {
                    last = e;
                }
            }
            call.reject(String.valueOf(last != null ? last.getMessage() : "write failed"), "io", last);
        });
    }

    @PluginMethod
    public void read(PluginCall call) {
        String u = call.getString("uri");
        if (u == null) { call.reject("missing uri", "args"); return; }
        getBridge().execute(() -> {
            try (InputStream is = getContext().getContentResolver().openInputStream(Uri.parse(u))) {
                if (is == null) throw new java.io.IOException("no stream");
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = is.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > 50 * 1024 * 1024) throw new java.io.IOException("file too large");
                }
                JSObject r = new JSObject();
                r.put("data", new String(bo.toByteArray(), StandardCharsets.UTF_8));
                call.resolve(r);
            } catch (SecurityException e) {
                call.reject(String.valueOf(e.getMessage()), "permission", e);
            } catch (Exception e) {
                call.reject(String.valueOf(e.getMessage()), "io", e);
            }
        });
    }

    /** Whether the app still holds write access to the file. */
    @PluginMethod
    public void check(PluginCall call) {
        String u = call.getString("uri");
        boolean ok = false;
        if (u != null) {
            for (android.content.UriPermission p : getContext().getContentResolver().getPersistedUriPermissions()) {
                if (p.getUri().toString().equals(u) && p.isWritePermission()) { ok = true; break; }
            }
        }
        JSObject r = new JSObject();
        r.put("writable", ok);
        call.resolve(r);
    }

    /** Gives up the stored access to a file the user no longer syncs to. */
    @PluginMethod
    public void release(PluginCall call) {
        String u = call.getString("uri");
        try {
            if (u != null) getContext().getContentResolver().releasePersistableUriPermission(Uri.parse(u), RW);
        } catch (Exception ignored) {}
        call.resolve();
    }

    private String nameOf(Uri uri) {
        try (Cursor c = getContext().getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return "masrufi-backup.json";
    }

    private boolean exists(Uri uri) {
        try (Cursor c = getContext().getContentResolver().query(uri, null, null, null, null)) {
            return c != null && c.moveToFirst();
        } catch (Exception e) {
            return false;
        }
    }
}
