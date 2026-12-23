package com.cfilemanager;

import android.app.Activity;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    static { System.loadLibrary("cfilemanager"); }
    public native String listFiles(String path);

    String current = "/storage/emulated/0";
    String clipPath = null;
    boolean clipCut = false;
    MediaPlayer player;
    String playingPath = "";
    Button playBtn, pasteBtn;

    String[] tiles = {
        "📱\nMain storage", "💾\nMemory card",
        "⬇️\nDownloads", "🖼️\nImages",
        "🎵\nAudio", "🎬\nVideos",
        "📄\nDocuments", "📦\nApps",
        "🆕\nNew files", "🗑️\nRecycle Bin",
        "🌐\nNetwork", "🎙️\nRecorder",
        "📷\nCamera"
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        TextView title = new TextView(this);
        title.setText("📁 CFileManager");
        title.setTextSize(22);
        title.setPadding(30, 30, 30, 30);
        Button mic = new Button(this);
        mic.setText("🎤");
        mic.setTextSize(20);
        mic.setOnClickListener(v -> VoiceTool.listen(this));
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_list_item_1, tiles));
        grid.setOnItemClickListener((p, v, pos, id) ->
            onTile(tiles[pos]));
        root.addView(grid, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        playBtn = new Button(this);
        playBtn.setText("🎵 No song");
        playBtn.setOnClickListener(v -> toggleAudio());
        pasteBtn = new Button(this);
        pasteBtn.setText("📋 Paste");
        pasteBtn.setVisibility(View.GONE);
        pasteBtn.setOnClickListener(v -> doPaste());
        bar.addView(playBtn, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(pasteBtn);
        root.addView(bar);
        setContentView(root);
    }

    void onTile(String tile) {
        if (tile.contains("Main storage"))
            openFolder("/storage/emulated/0");
        else if (tile.contains("Memory card"))
            UsbTool.open(this);
        else if (tile.contains("Downloads"))
            openFolder("/storage/emulated/0/Download");
        else if (tile.contains("Apps"))
            AppsTool.open(this);
        else if (tile.contains("Images"))
            CategoryTool.open(this, "image");
        else if (tile.contains("Audio"))
            CategoryTool.open(this, "audio");
        else if (tile.contains("Videos"))
            CategoryTool.open(this, "video");
        else if (tile.contains("Documents"))
            CategoryTool.open(this, "document");
        else if (tile.contains("Network"))
            FtpTool.open(this);
        else if (tile.contains("Recorder"))
            RecorderTool.open(this);
        else if (tile.contains("Camera"))
            CameraTool.open(this);
        else toast(tile + " வரும் 😁");
    }

    void openFolder(String path) {
        current = path;
        FolderTool.open(this, path);
    }

    void doPaste() { CopyPasteTool.paste(this); }
    void toggleAudio() { AudioTool.toggle(this); }
    void playAudio(String p, String n) {
        AudioTool.play(this, p, n);
    }
    void playVideo(String p) { VideoTool.play(this, p); }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        UsbTool.result(this, req, res, d);
        CameraTool.result(this, req, res);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= 30
                && !Environment.isExternalStorageManager()) {
            startActivity(new Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        }
    }
}
