package com.cfilemanager;
import android.app.AlertDialog;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;

public class SelectTool {
    static LinkedHashSet<File> sel = new LinkedHashSet<>();
    static List<File> clipFiles = new ArrayList<>();
    static boolean clipCut = false;
    static boolean active = false;
    static LinearLayout bar;
    static TextView count;

    static boolean has(File f) { return sel.contains(f); }

    static void toggle(File f) {
        if (sel.contains(f)) sel.remove(f);
        else sel.add(f);
        update();
    }

    static void start(File f) {
        active = true;
        sel.clear();
        sel.add(f);
        update();
    }

    static void stop() {
        active = false;
        sel.clear();
        update();
    }

    static void update() {
        if (bar == null) return;
        bar.setVisibility(active ? View.VISIBLE : View.GONE);
        if (count != null)
            count.setText(sel.size() + " selected");
    }

    static LinearLayout makeBar(MainActivity a,
            Runnable refresh) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        count = new TextView(a);
        count.setPadding(25, 10, 25, 10);
        count.setTextSize(16);
        root.addView(count);
        LinearLayout row = new LinearLayout(a);
        String[] names = {"☑️ All", "📋 Copy", "✂️ Move",
            "✏️ Rename", "🗑️ Delete", "⋮ More"};
        for (int i = 0; i < names.length; i++) {
            Button b = new Button(a);
            b.setText(names[i]);
            b.setAllCaps(false);
            b.setTextSize(12);
            final int w = i;
            b.setOnClickListener(v ->
                act(a, w, refresh));
            row.addView(b,
                new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(row);
        bar = root;
        update();
        return root;
    }

    static void act(MainActivity a, int w,
            Runnable refresh) {
        if (w == 0) {
            sel.addAll(FolderTool.files);
            update();
            refresh.run();
            return;
        }
        if (sel.isEmpty()) { a.toast("Select பண்ணுங்க 😁"); return; }
        if (w == 1 || w == 2) {
            clipFiles = new ArrayList<>(sel);
            clipCut = w == 2;
            a.clipPath = clipFiles.get(0).getPath();
            a.clipCut = clipCut;
            stop();
            refresh.run();
            a.toast((clipCut ? "✂️ Move " : "📋 Copy ")
                + clipFiles.size()
                + " - folder போய் Paste அழுத்துங்க மேதாவி");
        } else if (w == 4) {
            new AlertDialog.Builder(a)
                .setTitle("🗑️ Delete " + sel.size() + "?")
                .setPositiveButton("Delete", (d, x) -> {
                    for (File f : sel) FolderTool.delete(f);
                    stop();
                    refresh.run();
                })
                .setNegativeButton("Cancel", null).show();
        } else if (w == 3) {
            batchRename(a, refresh);
        } else if (w == 5) {
            String[] opts = {"📤 Share", "❌ Cancel select"};
            new AlertDialog.Builder(a)
                .setItems(opts, (d, x) -> {
                    if (x == 0 && sel.size() == 1)
                        ShareTool.share(a,
                            sel.iterator().next());
                    else if (x == 0)
                        a.toast("Multi share வரும் 😁");
                    else { stop(); refresh.run(); }
                }).show();
        }
    }

    static void paste(MainActivity a) {
        if (clipFiles.isEmpty()) {
            CopyPasteTool.paste(a);
            return;
        }
        List<File> list = new ArrayList<>(clipFiles);
        boolean cut = clipCut;
        String dest = a.current;
        clipFiles.clear();
        a.clipPath = null;
        new Thread(() -> {
            int ok = 0;
            for (File f : list) {
                File to = new File(dest, f.getName());
                if (to.getPath().equals(f.getPath()))
                    to = new File(dest, "copy_" + f.getName());
                try {
                    copyRec(f, to);
                    if (cut) FolderTool.delete(f);
                    ok++;
                } catch (Exception e) {}
            }
            int done = ok;
            a.runOnUiThread(() -> {
                a.toast("✅ Paste ஆச்சு " + done + " மேதாவி");
                FolderTool.open(a, dest);
            });
        }).start();
    }

    static void copyRec(File from, File to)
            throws Exception {
        if (from.isDirectory()) {
            to.mkdirs();
            File[] fs = from.listFiles();
            if (fs != null) for (File c : fs)
                copyRec(c, new File(to, c.getName()));
        } else {
            InputStream in = new FileInputStream(from);
            OutputStream out = new FileOutputStream(to);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0)
                out.write(buf, 0, n);
            in.close();
            out.close();
        }
    }

    static void batchRename(MainActivity a,
            Runnable refresh) {
        EditText et = new EditText(a);
        et.setHint("பேரு, எ.கா photo");
        new AlertDialog.Builder(a)
            .setTitle("✏️ Batch Rename")
            .setView(et)
            .setPositiveButton("OK", (d, x) -> {
                int n = 1;
                for (File f : new ArrayList<>(sel)) {
                    String ext = FolderTool.ext(f);
                    String name = et.getText().toString()
                        + "_" + n++
                        + (ext.isEmpty() ? "" : "." + ext);
                    f.renameTo(new File(f.getParent(), name));
                }
                stop();
                refresh.run();
            })
            .setNegativeButton("Cancel", null).show();
    }
}
