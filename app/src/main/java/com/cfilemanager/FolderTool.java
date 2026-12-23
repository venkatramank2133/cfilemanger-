package com.cfilemanager;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FolderTool {
    static List<File> items = new ArrayList<>();

    public static void open(MainActivity a, String path) {
        a.current = path;
        File dir = new File(path);
        File[] arr = dir.listFiles();
        items.clear();
        if (arr != null) {
            Arrays.sort(arr, (x, y) -> {
                if (x.isDirectory() != y.isDirectory())
                    return x.isDirectory() ? -1 : 1;
                return x.getName().compareToIgnoreCase(y.getName());
            });
            items.addAll(Arrays.asList(arr));
        }

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> goBack(a));
        TextView title = new TextView(a);
        title.setText(path);
        title.setTextSize(15);
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        List<String> names = new ArrayList<>();
        int n = 1;
        for (File f : items)
            names.add((n++) + ". " + icon(f) + " " + f.getName());

        ListView list = new ListView(a);
        list.setAdapter(new ArrayAdapter<>(a,
            android.R.layout.simple_list_item_1, names));
        list.setOnItemClickListener((p, v, pos, id) ->
            tap(a, items.get(pos)));
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            menu(a, items.get(pos));
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        if (a.pasteBtn.getParent() != null)
            ((ViewGroup) a.pasteBtn.getParent())
                .removeView(a.pasteBtn);
        a.pasteBtn.setVisibility(
            a.clipPath == null ? View.GONE : View.VISIBLE);
        root.addView(a.pasteBtn);
        a.setContentView(root);
    }

    static void goBack(MainActivity a) {
        String parent = new File(a.current).getParent();
        if (parent == null || a.current.equals("/storage/emulated/0"))
            a.recreate();
        else open(a, parent);
    }

    static String icon(File f) {
        if (f.isDirectory()) return "📁";
        String s = f.getName().toLowerCase();
        if (s.endsWith(".mp4") || s.endsWith(".mkv")) return "🎬";
        if (s.endsWith(".mp3") || s.endsWith(".m4a")) return "🎵";
        if (s.endsWith(".jpg") || s.endsWith(".png")) return "🖼️";
        if (s.endsWith(".pdf")) return "📄";
        if (s.endsWith(".apk")) return "📦";
        if (s.endsWith(".txt")) return "✏️";
        return "📃";
    }

    static void tap(MainActivity a, File f) {
        if (f.isDirectory()) { open(a, f.getPath()); return; }
        String s = f.getName().toLowerCase();
        if (s.endsWith(".mp4") || s.endsWith(".mkv"))
            a.playVideo(f.getPath());
        else if (s.endsWith(".mp3") || s.endsWith(".m4a"))
            a.playAudio(f.getPath(), f.getName());
        else if (s.endsWith(".jpg") || s.endsWith(".png"))
            ImageTool.open(a, f.getPath());
        else if (s.endsWith(".pdf"))
            PdfTool.open(a, f.getPath());
        else if (s.endsWith(".txt"))
            TextTool.open(a, f.getPath());
        else if (s.endsWith(".apk"))
            ApkTool.install(a, f.getPath());
        else a.toast(f.getName());
    }

    static void menu(MainActivity a, File f) {
        String[] opts = {"📋 Copy", "✂️ Cut", "✏️ Rename",
            "🗑️ Delete", "↗️ Share", "ℹ️ Details"};
        new AlertDialog.Builder(a)
            .setTitle(f.getName())
            .setItems(opts, (d, w) -> {
                if (w == 0) CopyPasteTool.copy(a, f, false);
                else if (w == 1) CopyPasteTool.copy(a, f, true);
                else if (w == 2) FileOpsTool.rename(a, f);
                else if (w == 3) FileOpsTool.delete(a, f);
                else if (w == 4) ShareTool.share(a, f);
                else FileOpsTool.details(a, f);
            }).show();
    }
}
