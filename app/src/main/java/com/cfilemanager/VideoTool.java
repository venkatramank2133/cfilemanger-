package com.cfilemanager;

import android.content.pm.ActivityInfo;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.VideoView;
import java.io.File;

public class VideoTool {
    static VideoView vv;
    static String path = "";

    public static void play(MainActivity a, String p) {
        path = p;
        if (a.player != null && a.player.isPlaying())
            a.player.pause();
        a.setRequestedOrientation(
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF000000);

        vv = new VideoView(a);
        vv.setVideoPath(p);
        MediaController mc = new MediaController(a);
        mc.setAnchorView(vv);
        vv.setMediaController(mc);
        root.addView(vv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
            Gravity.CENTER));

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> {
            stop();
            a.setRequestedOrientation(
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            a.recreate();
        });
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(new android.widget.TextView(a),
            new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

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
        root.addView(bar, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM));
        android.os.Handler h =
            new android.os.Handler(
            android.os.Looper.getMainLooper());
        Runnable hide = () -> {
            top.setVisibility(
                android.view.View.GONE);
            bar.setVisibility(
                android.view.View.GONE);
        };
        Runnable show = () -> {
            top.setVisibility(
                android.view.View.VISIBLE);
            bar.setVisibility(
                android.view.View.VISIBLE);
            h.removeCallbacks(hide);
            h.postDelayed(hide, 5000);
        };
        root.setOnTouchListener((v, e) -> {
            if (e.getAction() ==
                android.view.MotionEvent
                .ACTION_DOWN)
                show.run();
            return false;
        });
        top.setOnTouchListener((v, e) -> {
            show.run(); return false;
        });
        bar.setOnTouchListener((v, e) -> {
            show.run(); return false;
        });
        show.run();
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
