package com.cfilemanager;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.File;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static { System.loadLibrary("cfilemanager"); }
    public native String listFiles(String path);

    TextView title;
    ListView list;
    Button playBtn;
    String current = "/storage/emulated/0";
    ArrayList<String> items = new ArrayList<>();
    MediaPlayer player;
    String playingPath = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        title = new TextView(this);
        title.setTextSize(16);
        title.setPadding(30, 30, 30, 30);
        root.addView(title);

        list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        playBtn = new Button(this);
        playBtn.setText("🎵 No song");
        playBtn.setOnClickListener(v -> toggleAudio());
        root.addView(playBtn);
        setContentView(root);

        list.setOnItemClickListener((parent, view, pos, id) -> {
            String item = items.get(pos);
            String name = item.substring(3);
            String path = current + "/" + name;
            String low = name.toLowerCase();
            if (item.startsWith("📁")) {
                current = path;
                show();
            } else if (low.endsWith(".mp3") || low.endsWith(".m4a")
                    || low.endsWith(".wav") || low.endsWith(".ogg")
                    || low.endsWith(".flac") || low.endsWith(".aac")) {
                playAudio(path, name);
            } else if (low.endsWith(".mp4") || low.endsWith(".mkv")
                    || low.endsWith(".3gp") || low.endsWith(".webm")) {
                playVideo(path);
            } else {
                Toast.makeText(this, name, Toast.LENGTH_SHORT).show();
            }
        });
    }

    void playAudio(String path, String name) {
        try {
            if (path.equals(playingPath) && player != null) {
                toggleAudio();
                return;
            }
            if (player != null) player.release();
            player = new MediaPlayer();
            player.setDataSource(path);
            player.prepare();
            player.start();
            playingPath = path;
            playBtn.setText("⏸ " + name);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot play", Toast.LENGTH_SHORT).show();
        }
    }

    void toggleAudio() {
        if (player == null) return;
        if (player.isPlaying()) {
            player.pause();
            playBtn.setText("▶ " + new File(playingPath).getName());
        } else {
            player.start();
            playBtn.setText("⏸ " + new File(playingPath).getName());
        }
    }

    void playVideo(String path) {
        Dialog d = new Dialog(this,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        VideoView vv = new VideoView(this);
        vv.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT));
        MediaController mc = new MediaController(this);
        mc.setAnchorView(vv);
        vv.setMediaController(mc);
        vv.setVideoPath(path);
        d.setContentView(vv);
        d.setOnDismissListener(x -> vv.stopPlayback());
        d.show();
        vv.start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= 30
                && !Environment.isExternalStorageManager()) {
            Intent i = new Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } else {
            show();
        }
    }

    void show() {
        title.setText("📁 CFileManager\n" + current);
        items.clear();
        for (String line : listFiles(current).split("\n")) {
            if (!line.isEmpty()) items.add(line);
        }
        list.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_list_item_1, items));
    }

    @Override
    public void onBackPressed() {
        File parent = new File(current).getParentFile();
        if (parent != null && current.length() > 19) {
            current = parent.getAbsolutePath();
            show();
        } else {
            super.onBackPressed();
        }
    }
}
