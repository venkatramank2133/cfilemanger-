package com.cfilemanager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class CopyPasteTool {

    static void copy(MainActivity a, File f, boolean cut) {
        a.clipPath = f.getPath();
        a.clipCut = cut;
        a.toast((cut ? "✂️ Cut: " : "📋 Copy: ") + f.getName());
        FolderTool.open(a, a.current);
    }

    static void paste(MainActivity a) {
        if (a.clipPath == null) return;
        File src = new File(a.clipPath);
        File dst = new File(a.current, src.getName());
        if (dst.exists())
            dst = new File(a.current, "copy_" + src.getName());
        final File dest = dest;
        new Thread(() -> {
            boolean ok = copyFile(src, dst);
            if (ok && a.clipCut) deleteAll(src);
            a.runOnUiThread(() -> {
                a.clipPath = null;
                a.toast(ok ? "✅ Paste ஆயிடுச்சு" : "Paste ஆகல 😢");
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
                        copyFile(f, new File(dst, f.getName()));
                return true;
            }
            FileInputStream in = new FileInputStream(src);
            FileOutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close(); out.close();
            return true;
        } catch (Exception e) { return false; }
    }

    static void deleteAll(File f) {
        if (f.isDirectory()) {
            File[] arr = f.listFiles();
            if (arr != null) for (File c : arr) deleteAll(c);
        }
        f.delete();
    }
}
