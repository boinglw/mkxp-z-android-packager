package com.hatkid.mkxpz;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Segundo icono de la app ("Exportar guardados"): junta los Save*.rvdata2 en un .zip
 * y abre el menu "Compartir" de Android (WhatsApp, Telegram, Discord, correo...).
 * No pide ningun permiso extra.
 */
public class ExportarActivity extends Activity
{
    private static final String TAG = "mkxp-z[Exportar]";

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        try {
            exportar();
        } catch (Exception e) {
            Log.e(TAG, "Fallo al exportar", e);
            Toast.makeText(this, "No se pudo exportar: " + e, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void exportar() throws Exception
    {
        // Carpetas donde puede haber guardados: externa (sobrevive a actualizaciones) e interna.
        File externa = new File(getExternalFilesDir(null), "Guardados");
        File interna = new File(getFilesDir(), "game");

        Set<String> vistos = new HashSet<String>();
        java.util.ArrayList<File> lista = new java.util.ArrayList<File>();
        for (File dir : new File[] { externa, interna }) {
            File[] fs = dir.listFiles();
            if (fs == null) continue;
            for (File f : fs) {
                String n = f.getName();
                if (f.isFile() && n.startsWith("Save") && n.endsWith(".rvdata2") && vistos.add(n)) {
                    lista.add(f);
                }
            }
        }
        if (lista.isEmpty()) {
            Toast.makeText(this, "Todavia no hay partidas guardadas.", Toast.LENGTH_LONG).show();
            return;
        }

        // ID del tester (si existe) para identificar de quien es el zip
        String id = "tester";
        try {
            File fid = new File(interna, "tester_id.txt");
            if (fid.isFile()) {
                FileInputStream in = new FileInputStream(fid);
                byte[] b = new byte[(int) Math.min(fid.length(), 32)];
                int n = in.read(b);
                in.close();
                String t = new String(b, 0, Math.max(n, 0), "UTF-8").trim().replaceAll("[^A-Za-z0-9_-]", "");
                if (!t.isEmpty()) id = t;
            }
        } catch (Exception ignored) { }

        File dir = new File(getCacheDir(), "export");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File[] viejos = dir.listFiles();
        if (viejos != null) for (File v : viejos) { //noinspection ResultOfMethodCallIgnored
            v.delete(); }

        String marca = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        File zip = new File(dir, "Guardados_" + id + "_" + marca + ".zip");

        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zip));
        try {
            byte[] buf = new byte[64 * 1024];
            for (File f : lista) {
                zos.putNextEntry(new ZipEntry(f.getName()));
                FileInputStream in = new FileInputStream(f);
                try {
                    int n;
                    while ((n = in.read(buf)) != -1) zos.write(buf, 0, n);
                } finally {
                    in.close();
                }
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }

        Uri uri = ExportProvider.uriPara(this, zip);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/zip");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, zip.getName());
        send.putExtra(Intent.EXTRA_TEXT, "Mis guardados (" + lista.size() + " archivos)");
        send.setClipData(ClipData.newRawUri(zip.getName(), uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent chooser = Intent.createChooser(send, "Enviar mis guardados");
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(chooser);
    }
}
