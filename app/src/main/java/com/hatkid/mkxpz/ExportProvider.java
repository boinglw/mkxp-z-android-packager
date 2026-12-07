package com.hatkid.mkxpz;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Provider minimo (sin dependencias) que solo sirve archivos de cache/export/ en modo lectura. */
public class ExportProvider extends ContentProvider
{
    public static String autoridad(Context c)
    {
        return c.getPackageName() + ".exportprovider";
    }

    public static Uri uriPara(Context c, File f)
    {
        return new Uri.Builder().scheme("content").authority(autoridad(c)).appendPath(f.getName()).build();
    }

    private File resolver(Uri uri) throws FileNotFoundException
    {
        try {
            File base = new File(getContext().getCacheDir(), "export").getCanonicalFile();
            String nombre = uri.getLastPathSegment();
            if (nombre == null) throw new FileNotFoundException();
            File f = new File(base, nombre).getCanonicalFile();
            if (!f.getParentFile().equals(base) || !f.isFile()) throw new FileNotFoundException(uri.toString());
            return f;
        } catch (java.io.IOException e) {
            throw new FileNotFoundException(e.toString());
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException
    {
        if (!"r".equals(mode)) throw new SecurityException("solo lectura");
        return ParcelFileDescriptor.open(resolver(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder)
    {
        try {
            File f = resolver(uri);
            String[] cols = projection != null ? projection : new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE };
            MatrixCursor mc = new MatrixCursor(cols, 1);
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
                else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
            }
            mc.addRow(row);
            return mc;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override public String getType(Uri uri) { return "application/zip"; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
}
