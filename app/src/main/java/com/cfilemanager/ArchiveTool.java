package com.cfilemanager;

import android.app.AlertDialog;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class ArchiveTool {

    static void open(MainActivity a, String path) {
        try {
            ZipFile z = new ZipFile(path);
            List<String> names = new ArrayList<>();
            Enumeration<? extends ZipEntry> e = z.entries();
            while (e.hasMoreElements())
                names.add(e.nextElement().getName());
            z.close();
            new AlertDialog.Builder(a)
                .setTitle("🗜️ " + new File(path).getName()
                    + " (" + names.size() + ")")
                .setItems(names.toArray(new String[0]), null)
                .setPositiveButton("📂 Unzip",
                    (d, w) -> unzip(a, path))
                .setNegativeButton("Close", null)
                .show();
        } catch (Exception e) {
            a.toast("ZIP திறக்க முடியல மேதாவி 😢");
        }
    }

    static void unzip(MainActivity a, String path) {
        new Thread(() -> {
            try {
                File src = new File(path);
                String base = src.getName()
                    .replaceAll("\\.[^.]+$", "");
                File out = new File(src.getParent(), base);
                out.mkdirs();
                ZipInputStream zis = new ZipInputStream(
                    new FileInputStream(src));
                ZipEntry en;
                byte[] buf = new byte[8192];
                while ((en = zis.getNextEntry()) != null) {
                    File f = new File(out, en.getName());
                    if (en.isDirectory()) { f.mkdirs(); continue; }
                    f.getParentFile().mkdirs();
                    FileOutputStream fos = new FileOutputStream(f);
                    int n;
                    while ((n = zis.read(buf)) > 0)
                        fos.write(buf, 0, n);
                    fos.close();
                }
                zis.close();
                a.runOnUiThread(() -> {
                    a.toast("✅ Unzip ஆச்சு மேதாவி");
                    FolderTool.open(a, out.getPath());
                });
            } catch (Exception e) {
                a.runOnUiThread(() ->
                    a.toast("Unzip fail மேதாவி 😢"));
            }
        }).start();
    }
}
