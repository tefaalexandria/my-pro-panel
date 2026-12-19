package com.ahmed.deviceboard;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;

/**
 * Hands the downloaded update to Android's own installer. A plain file:// path is refused on modern Android, so the
 * file goes over this provider with a read grant on that one intent. Only files in this app's cache are served, and
 * the provider is not exported.
 */
public class ApkProvider extends ContentProvider {

    @Override public boolean onCreate() { return true; }

    private File fileFor(Uri u) {
        String name = u.getLastPathSegment();
        if (name == null) return null;
        if (name.contains("/") || name.contains("..") || !name.endsWith(".apk")) return null;
        File f = new File(getContext().getCacheDir(), name);
        return f.isFile() ? f : null;
    }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws java.io.FileNotFoundException {
        File f = fileFor(u);
        if (f == null) throw new java.io.FileNotFoundException(String.valueOf(u));
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] p, String sel, String[] args, String sort) {
        File f = fileFor(u);
        if (f == null) return null;
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }

    @Override public String getType(Uri u) { return "application/vnd.android.package-archive"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
