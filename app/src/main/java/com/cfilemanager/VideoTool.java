package com.cfilemanager;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.File;

public class VideoTool {
    static VideoView vv;
    static String path = "";

    public static void play(MainActivity a, String p) {
        path = p;
        if (a.player != null && a.player.isPlaying())
            a.player.pause();

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> { stop(); a.recreate(); });
        TextView title = new TextView(a);
        title.setText(new File(p).getName());
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        vv = new VideoView(a);
        vv.setVideoPath(p);
        MediaController mc = new MediaController(a);
        mc.setAnchorView(vv);
        vv.setMediaController(mc);
        root.addView(vv, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(a);
        bar.addView(btn(a, "⏪1m", -60000));
        bar.addView(btn(a, "⏪10s", -10000));
        Button pp = new Button(a);
        pp.setText("⏸");
        pp.setOnClickListener(v -> toggle());
        bar.addView(pp);
        bar.addView(btn(a, "10s⏩", 10000));
        bar.addView(btn(a, "1m⏩", 60000));
        bar.addView(btn(a, "5m⏩", 300000));
        root.addView(bar);

        a.setContentView(root);
        vv.start();
    }

    static Button btn(MainActivity a, String t, int ms) {
        Button b = new Button(a);
        b.setText(t);
        b.setOnClickListener(v -> seekBy(ms));
        return b;
    }

    static void seekBy(int ms) {
        if (vv == null) return;
        int pos = vv.getCurrentPosition() + ms;
        if (pos < 0) pos = 0;
        vv.seekTo(pos);
    }

    static void toggle() {
        if (vv == null) return;
        if (vv.isPlaying()) vv.pause(); else vv.start();
    }

    static void stop() {
        if (vv != null) vv.stopPlayback();
        vv = null;
    }

    static boolean playing() {
        return vv != null;
    }
}
