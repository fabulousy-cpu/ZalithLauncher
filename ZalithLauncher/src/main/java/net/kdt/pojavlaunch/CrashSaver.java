package net.kdt.pojavlaunch;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Temporary debugging aid: saves a crash report to the Downloads folder (Android 10 and up). */
final class CrashSaver {
    static void save(Context context, Throwable th) {
        if (Build.VERSION.SDK_INT < 29) return;
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, "zalith_crash_" + System.currentTimeMillis() + ".txt");
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return;
            try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                String report = Build.MODEL + ", Android " + Build.VERSION.RELEASE + "\n" + Log.getStackTraceString(th);
                out.write(report.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable e) {
            Log.e("CrashSaver", "Could not save the crash report", e);
        }
    }
}
