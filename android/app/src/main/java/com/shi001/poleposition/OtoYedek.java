package com.shi001.poleposition;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.OutputStream;

// İndirilenler/PolePosition klasörüne yedek yazar; uygulamanın kendi yazdığı son 4 dosya tutulur
final class OtoYedek {
    static boolean yaz(Context c, String ad, String icerik) {
        ContentResolver r = c.getContentResolver();
        Uri yeni = null;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, ad);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PolePosition");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            yeni = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (yeni == null) return false;
            try (OutputStream o = r.openOutputStream(yeni, "w")) {
                o.write(icerik.getBytes("UTF-8"));
            }
            v.clear();
            v.put(MediaStore.MediaColumns.IS_PENDING, 0);
            r.update(yeni, v, null, null);
        } catch (Exception e) {
            if (yeni != null) try { r.delete(yeni, null, null); } catch (Exception x) { }
            return false;
        }
        eskileriSil(r);
        return true;
    }

    private static void eskileriSil(ContentResolver r) {
        try (Cursor k = r.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.MediaColumns._ID},
                MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?", new String[]{"PolePosition-otomatik-%"},
                MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            if (k == null) return;
            for (int n = 0; k.moveToNext(); n++)
                if (n >= 4) r.delete(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, k.getLong(0)), null, null);
        } catch (Exception e) { }
    }
}
