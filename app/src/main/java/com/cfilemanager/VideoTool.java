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
    static long cutStart = -1, cutEnd = -1;

    public static void play(MainActivity a, String p) {
        path = p;
        cutStart = -1; cutEnd = -1;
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
        Button cs = new Button(a);
        cs.setText("✂️S");
        cs.setOnClickListener(v -> {
            cutStart = vv.getCurrentPosition();
            a.toast("✂️ Start: " + time(cutStart));
        });
        bar.addView(cs);
        Button ce = new Button(a);
        ce.setText("✂️E");
        ce.setOnClickListener(v -> {
            cutEnd = vv.getCurrentPosition();
            a.toast("✂️ End: " + time(cutEnd));
        });
        bar.addView(ce);
        Button save = new Button(a);
        save.setText("💾");
        save.setOnClickListener(v -> saveCut(a));
        bar.addView(save);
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

    static String time(long ms) {
        long s = ms / 1000;
        return (s / 60) + ":" +
            String.format("%02d", s % 60);
    }

    static void saveCut(MainActivity a) {
        if (cutStart < 0 || cutEnd <= cutStart) {
            a.toast("முதல்ல ✂️S அப்புறம் ✂️E மேதாவி 😁");
            return;
        }
        a.toast("✂️ Cutting... கொஞ்சம் wait பாய்");
        new Thread(() -> {
            String msg;
            try {
                msg = "✅ Save ஆயிடுச்சு: "
                    + cutFile().getName();
            } catch (Exception e) {
                msg = "Cut ஆகல மேதாவி 😢 " + e;
            }
            String m = msg;
            a.runOnUiThread(() -> a.toast(m));
        }).start();
    }

    static File cutFile() throws Exception {
        File src = new File(path);
        String name = src.getName();
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        File dst = new File(src.getParent(),
            name + "_cut.mp4");
        if (dst.exists())
            dst = new File(src.getParent(),
                name + "_cut_" +
                System.currentTimeMillis() + ".mp4");

        android.media.MediaExtractor ex =
            new android.media.MediaExtractor();
        ex.setDataSource(path);
        android.media.MediaMuxer mux =
            new android.media.MediaMuxer(
            dst.getPath(),
            android.media.MediaMuxer
            .OutputFormat.MUXER_OUTPUT_MPEG_4);
        int[] map = new int[ex.getTrackCount()];
        int bufSize = 1024 * 1024;
        for (int i = 0; i < ex.getTrackCount(); i++) {
            android.media.MediaFormat f =
                ex.getTrackFormat(i);
            String mime = f.getString(
                android.media.MediaFormat.KEY_MIME);
            if (mime == null ||
                (!mime.startsWith("video/") &&
                 !mime.startsWith("audio/"))) {
                map[i] = -1; continue;
            }
            ex.selectTrack(i);
            map[i] = mux.addTrack(f);
            if (f.containsKey(android.media
                .MediaFormat.KEY_MAX_INPUT_SIZE))
                bufSize = Math.max(bufSize,
                    f.getInteger(android.media
                    .MediaFormat.KEY_MAX_INPUT_SIZE));
        }
        long startUs = cutStart * 1000;
        long endUs = cutEnd * 1000;
        ex.seekTo(startUs,
            android.media.MediaExtractor
            .SEEK_TO_PREVIOUS_SYNC);
        mux.start();
        java.nio.ByteBuffer buf =
            java.nio.ByteBuffer.allocate(bufSize);
        android.media.MediaCodec.BufferInfo info =
            new android.media.MediaCodec.BufferInfo();
        long base = -1;
        while (true) {
            int track = ex.getSampleTrackIndex();
            if (track < 0) break;
            long pts = ex.getSampleTime();
            if (pts > endUs) break;
            info.size = ex.readSampleData(buf, 0);
            if (info.size < 0) break;
            if (map[track] >= 0) {
                if (base < 0) base = pts;
                info.offset = 0;
                info.presentationTimeUs = pts - base;
                info.flags = (ex.getSampleFlags() &
                    android.media.MediaExtractor
                    .SAMPLE_FLAG_SYNC) != 0
                    ? android.media.MediaCodec
                    .BUFFER_FLAG_KEY_FRAME : 0;
                mux.writeSampleData(
                    map[track], buf, info);
            }
            ex.advance();
        }
        mux.stop(); mux.release(); ex.release();
        return dst;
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
