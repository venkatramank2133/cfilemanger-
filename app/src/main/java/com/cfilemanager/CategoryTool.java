package com.cfilemanager;

import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class CategoryTool {
    static List<File> videoList = new ArrayList<>();
    static List<File> audioList = new ArrayList<>();
    static List<File> imageList = new ArrayList<>();
    static List<File> docList = new ArrayList<>();
    static List<File> shown = new ArrayList<>();

    public static void open(MainActivity a, String type) {
             if (type.equals("Images")) type = "image";
        else if (type.equals("Videos")) type = "video";
        else if (type.equals("Audio")) type = "audio";
        else if (type.equals("Docs")) type = "document";
        if (type.equals("image")) {
            new Thread(() -> imageList = find("image")).start();
            GalleryTool.open(a);
            return;
        }

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> a.recreate());
        TextView title = new TextView(a);
        title.setText("🔍 Searching " + type + "...");
        title.setTextSize(17);
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        ListView list = new ListView(a);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);

        new Thread(() -> {
            List<File> found = new ArrayList<>();
            scan(new File("/storage/emulated/0"), type, found, 0);
            found.sort((x, y) -> Long.compare(
                y.lastModified(), x.lastModified()));
            shown = found;
            if (type.equals("video")) videoList = found;
            if (type.equals("audio")) audioList = found;
            if (type.equals("image")) imageList = found;
            if (type.equals("document")) docList = found;

            List<String> names = new ArrayList<>();
            int n = 1;
            for (File f : found)
                names.add((n++) + ". " + FolderTool.icon(f)
                    + " " + f.getName());

            a.runOnUiThread(() -> {
                title.setText(type + " (" + found.size() + ")");
                list.setAdapter(new ArrayAdapter<>(a,
                    android.R.layout.simple_list_item_1, names));
                list.setOnItemClickListener((p, v, pos, id) ->
                    FolderTool.tap(a, shown.get(pos)));
                list.setOnItemLongClickListener((p, v, pos, id) -> {
                    FolderTool.menu(a, shown.get(pos));
                    return true;
                });
            });
        }).start();
    }

    static void scan(File dir, String type,
                     List<File> out, int depth) {
        if (depth > 6 || out.size() > 2000) return;
        File[] arr = dir.listFiles();
        if (arr == null) return;
        for (File f : arr) {
            if (f.isDirectory()) {
                if (!f.getName().equals("Android"))
                    scan(f, type, out, depth + 1);
            } else if (match(f.getName().toLowerCase(), type)) {
                out.add(f);
            }
        }
    }

    static boolean match(String s, String type) {
        if (type.equals("video"))
            return s.endsWith(".mp4") || s.endsWith(".mkv")
                || s.endsWith(".webm") || s.endsWith(".3gp");
        if (type.equals("audio"))
            return s.endsWith(".mp3") || s.endsWith(".m4a")
                || s.endsWith(".wav") || s.endsWith(".ogg");
        if (type.equals("image"))
            return s.endsWith(".jpg") || s.endsWith(".jpeg")
                || s.endsWith(".png") || s.endsWith(".webp");
        return s.endsWith(".pdf") || s.endsWith(".txt")
            || s.endsWith(".doc") || s.endsWith(".docx")
            || s.endsWith(".xls") || s.endsWith(".xlsx");
    }

    static File last(String type) {
        List<File> l = type.equals("video") ? videoList
            : type.equals("audio") ? audioList
            : type.equals("image") ? imageList : docList;
        return l.isEmpty() ? null : l.get(0);
    }

    static void loadAll(MainActivity a, Runnable done) {
        new Thread(() -> {
            videoList = find("video");
            audioList = find("audio");
            imageList = find("image");
            docList = find("document");
            a.runOnUiThread(done);
        }).start();
    }

    static List<File> find(String type) {
        List<File> out = new ArrayList<>();
        scan(new File("/storage/emulated/0"), type, out, 0);
        out.sort((x, y) -> Long.compare(
            y.lastModified(), x.lastModified()));
        return out;
    }
}
