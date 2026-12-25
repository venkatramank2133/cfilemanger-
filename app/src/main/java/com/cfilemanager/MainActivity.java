package com.cfilemanager;
import android.app.*;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
    String current = "/storage/emulated/0";
    String clipPath = null;
    boolean clipCut = false;
    Button pasteBtn;
    Button playBtn;
    android.media.MediaPlayer player;
    String playingPath = "";
    int sortMode = 0;
    boolean showHidden = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 30
                && !Environment.isExternalStorageManager()) {
            startActivity(new Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        }
        home();
    }

    void home() {
        current = "/storage/emulated/0";
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(30, 30, 30, 30);
        TextView title = new TextView(this);
        title.setText("📁 CFileManager\n" + FolderTool.used());
        title.setTextSize(22);
        root.addView(title);
        pasteBtn = new Button(this);
        pasteBtn.setText("📋 Paste");
        pasteBtn.setVisibility(clipPath == null
            ? View.GONE : View.VISIBLE);
        pasteBtn.setOnClickListener(v -> CopyPasteTool.paste(this));
        root.addView(pasteBtn);
        String[][] tiles = {
            {"🖼️", "Images"}, {"🎬", "Videos"},
            {"🎵", "Audio"}, {"📕", "Docs"},
            {"📦", "Apps"}, {"📱", "Main storage"},
            {"💾", "Memory card"}, {"🌐", "Network"},
            {"🎙️", "Recorder"}, {"📷", "Camera"},
            {"🆕", "New files"}, {"🗑️", "Recycle Bin"},
            {"💿", "Shared storage"}, {"🪞", "Mirror"}
        };
        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.addView(tile(tiles[i]),
                new LinearLayout.LayoutParams(0, -1, 1));
            if (i + 1 < tiles.length)
                row.addView(tile(tiles[i + 1]),
                    new LinearLayout.LayoutParams(0, -1, 1));
            root.addView(row,
                new LinearLayout.LayoutParams(-1, 0, 1));
        }
        Button mic = new Button(this);
        mic.setText("🎤");
        mic.setTextSize(24);
        mic.setOnClickListener(v -> VoiceTool.listen(this));
        root.addView(mic);
        setContentView(root);
    }

    Button tile(String[] t) {
        Button btn = new Button(this);
        btn.setText(t[0] + "\n" + t[1]);
        btn.setAllCaps(false);
        btn.setTextSize(18);
        btn.setOnClickListener(v -> openTile(t[1]));
        return btn;
    }

    void openTile(String name) {
        if (name.equals("Main storage"))
            FolderTool.open(this, "/storage/emulated/0");
        else if (name.equals("Memory card")) UsbTool.open(this);
        else if (name.equals("Apps")) AppsTool.open(this);
        else if (name.equals("Network")) FtpTool.open(this);
        else if (name.equals("Recorder")) RecorderTool.open(this);
        else if (name.equals("Camera")) CameraTool.open(this);
        else if (name.equals("Shared storage"))
            FolderTool.open(this, "/storage");
        else if (name.equals("Mirror")) MirrorTool.open(this);
        else if (name.equals("New files")
                || name.equals("Recycle Bin"))
            toast(name + " வரும் 😁");
        else CategoryTool.open(this, name);
    }

    boolean isAudio(String n) {
        return n.endsWith(".mp3") || n.endsWith(".m4a")
            || n.endsWith(".wav") || n.endsWith(".ogg")
            || n.endsWith(".flac") || n.endsWith(".aac");
    }

    boolean isVideo(String n) {
        return n.endsWith(".mp4") || n.endsWith(".mkv")
            || n.endsWith(".3gp") || n.endsWith(".webm")
            || n.endsWith(".avi") || n.endsWith(".mov");
    }

    boolean isImage(String n) {
        return n.endsWith(".jpg") || n.endsWith(".jpeg")
            || n.endsWith(".png") || n.endsWith(".gif")
            || n.endsWith(".webp") || n.endsWith(".bmp");
    }

    boolean isText(String n) {
        return n.endsWith(".txt") || n.endsWith(".java")
            || n.endsWith(".py") || n.endsWith(".xml")
            || n.endsWith(".json") || n.endsWith(".vcf")
            || n.endsWith(".md") || n.endsWith(".html")
            || n.endsWith(".css") || n.endsWith(".js")
            || n.endsWith(".c") || n.endsWith(".cpp")
            || n.endsWith(".gradle") || n.endsWith(".properties")
            || n.endsWith(".log") || n.endsWith(".csv");
    }

    String iconFor(File f) {
        if (f.isDirectory()) return "📁";
        String n = f.getName().toLowerCase();
        if (isAudio(n)) return "🎵";
        if (isVideo(n)) return "🎬";
        if (isImage(n)) return "🖼️";
        if (n.endsWith(".pdf")) return "📕";
        if (n.endsWith(".apk")) return "📦";
        if (n.endsWith(".zip")) return "🗜️";
        if (isText(n)) return "📝";
        return "📄";
    }

    void openFile(File f) {
        String path = f.getPath();
        String name = f.getName();
        String low = name.toLowerCase();
        if (f.isDirectory()) FolderTool.open(this, path);
        else if (isAudio(low)) playAudio(path, name);
        else if (isVideo(low)) playVideo(path);
        else if (isImage(low)) FolderTool.tap(this, f);
        else if (low.endsWith(".pdf")) PdfTool.open(this, path);
        else if (isText(low)) TextTool.open(this, path);
        else if (low.endsWith(".apk")) ApkTool.install(this, path);
        else if (low.endsWith(".zip")
                || low.endsWith(".jar"))
            ArchiveTool.open(this, path);
        else toast(name);
    }

    void playAudio(String path, String name) {
        AudioTool.play(this, path, name);
    }

    void playVideo(String path) {
        VideoTool.play(this, path);
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void sortFiles(List<File> files) {
        Collections.sort(files, (x, y) -> {
            if (x.isDirectory() != y.isDirectory())
                return x.isDirectory() ? -1 : 1;
            if (sortMode == 1)
                return Long.compare(y.length(), x.length());
            if (sortMode == 2)
                return Long.compare(y.lastModified(),
                    x.lastModified());
            return x.getName().compareToIgnoreCase(y.getName());
        });
    }

    String sortName() {
        return sortMode == 0 ? "↕ Name"
            : sortMode == 1 ? "↕ Size" : "↕ Date";
    }

    void showMenu(File f) {
        String[] opts = {"✏️ Rename", "✂️ Cut", "📄 Copy",
            "🗑️ Delete", "📤 Share", "🗜️ Zip",
            "↗️ Open with", "🎭 Open as", "ℹ️ Properties"};
        new AlertDialog.Builder(this)
            .setTitle(f.getName())
            .setItems(opts, (d, w) -> {
                if (w == 0) FileOpsTool.rename(this, f);
                else if (w == 1) setClip(f, true);
                else if (w == 2) setClip(f, false);
                else if (w == 3) FileOpsTool.delete(this, f);
                else if (w == 4) ShareTool.share(this, f);
                else if (w == 5) toast("🗜️ Zip வரும் 😁");
                else if (w == 6) toast("↗️ Open with வரும் 😁");
                else if (w == 7) toast("🎭 Open as வரும் 😁");
                else if (w == 8) toast("ℹ️ " + f.getName());
            }).show();
    }

    void setClip(File f, boolean cut) {
        clipPath = f.getPath();
        clipCut = cut;
        if (pasteBtn != null)
            pasteBtn.setVisibility(View.VISIBLE);
        toast((cut ? "✂️ Cut: " : "📄 Copied: ") + f.getName());
    }

    @Override
    public void onBackPressed() {
        if (current == null
                || current.equals("/storage/emulated/0")) {
            home();
            return;
        }
        File parent = new File(current).getParentFile();
        if (parent != null
                && parent.getPath().startsWith("/storage"))
            FolderTool.open(this, parent.getPath());
        else home();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pasteBtn != null)
            pasteBtn.setVisibility(clipPath == null
                ? View.GONE : View.VISIBLE);
    }
}
