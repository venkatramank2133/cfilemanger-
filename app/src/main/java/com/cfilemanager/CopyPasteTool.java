package com.cfilemanager;

import android.app.AlertDialog;
import android.widget.EditText;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class CopyPasteTool {

    static void create(MainActivity a, String path) {
        String[] opts = {"📁 New Folder",
            "📄 New File"};
        new AlertDialog.Builder(a)
            .setTitle("➕ Create")
            .setItems(opts, (d, w) -> {
                EditText et = new EditText(a);
                et.setHint(w == 0 ? "Folder பேரு"
                    : "File பேரு, எ.கா note.txt");
                new AlertDialog.Builder(a)
                    .setTitle(opts[w])
                    .setView(et)
                    .setPositiveButton("Create",
                        (d2, w2) -> {
                        String name = et.getText()
                            .toString().trim();
                        if (name.isEmpty()) {
                            a.toast(
                                "பேரு போடுங்க மேதாவி 😁");
                            return;
                        }
                        if (w == 1 && !name.contains("."))
                            name += ".txt";
                        File f = new File(path, name);
                        try {
                            boolean ok = w == 0
                                ? f.mkdir()
                                : f.createNewFile();
                            a.toast(ok ? "✅ " + name
                                : "ஏற்கனவே இருக்கு மேதாவி 😁");
                        } catch (Exception e) {
                            a.toast("Create ஆகல மேதாவி 😢");
                        }
                        FolderTool.open(a, path);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }).show();
    }

    static void copy(MainActivity a, File f, boolean cut) {
        a.clipPath = f.getPath();
        a.clipCut = cut;
        a.toast((cut ? "✂️ Cut: " : "📋 Copy: ")
            + f.getName());
        FolderTool.open(a, a.current);
    }

    static void paste(MainActivity a) {
        if (a.clipPath == null) return;
        File src = new File(a.clipPath);
        File dst = new File(a.current, src.getName());
        if (dst.exists())
            dst = new File(a.current,
                "copy_" + src.getName());
        final File dest = dst;
        new Thread(() -> {
            boolean ok = copyFile(src, dest);
            if (ok && a.clipCut) deleteAll(src);
            a.runOnUiThread(() -> {
                a.clipPath = null;
                a.toast(ok ? "✅ Paste ஆயிடுச்சு"
                    : "Paste ஆகல 😢");
                FolderTool.open(a, a.current);
            });
        }).start();
    }

    static boolean copyFile(File src, File dst) {
        try {
            if (src.isDirectory()) {
                dst.mkdirs();
                File[] arr = src.listFiles();
                if (arr != null)
                    for (File f : arr)
                        copyFile(f,
                            new File(dst, f.getName()));
                return true;
            }
            FileInputStream in = new FileInputStream(src);
            FileOutputStream out =
                new FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0)
                out.write(buf, 0, n);
            in.close(); out.close();
            return true;
        } catch (Exception e) { return false; }
    }

    static void deleteAll(File f) {
        if (f.isDirectory()) {
            File[] arr = f.listFiles();
            if (arr != null)
                for (File c : arr) deleteAll(c);
        }
        f.delete();
    }
}
