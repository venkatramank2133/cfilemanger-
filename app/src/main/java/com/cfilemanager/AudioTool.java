package com.cfilemanager;

import android.media.MediaPlayer;
import java.io.File;
import android.widget.*;
import android.os.Handler;
import android.media.*;
import java.nio.ByteBuffer;

public class AudioTool {

    public static void play(MainActivity a, String p, String name) {
        try {
            VideoTool.stop();
            if (a.player != null) a.player.release();
            a.player = new MediaPlayer();
            a.player.setDataSource(p);
            a.player.prepare();
            a.player.start();
            a.playingPath = p;
            a.playBtn.setText("⏸ " + name);
            a.toast("🎵 " + name);
        } catch (Exception e) {
            a.toast("Play ஆகல பாய் 😢");
        }
    }

    public static void toggle(MainActivity a) {
        if (a.player == null) { a.toast("பாட்டு இல்ல பாய்"); return; }
        if (a.player.isPlaying()) {
            a.player.pause();
            a.playBtn.setText("▶ " + new File(a.playingPath).getName());
        } else {
            a.player.start();
            a.playBtn.setText("⏸ " + new File(a.playingPath).getName());
        }
    }

    static void seekBy(MainActivity a, int ms) {
        if (a.player == null) return;
        int pos = a.player.getCurrentPosition() + ms;
        if (pos < 0) pos = 0;
        a.player.seekTo(pos);
    }

    static void stop(MainActivity a) {
        if (a.player != null) { a.player.stop(); a.player.release(); }
        a.player = null;
        a.playingPath = "";
        a.playBtn.setText("🎵 No song");
    }

    static void next(MainActivity a, int step) {
        int i = -1;
        for (int k = 0; k < CategoryTool.audioList.size(); k++)
            if (CategoryTool.audioList.get(k).getPath()
                    .equals(a.playingPath)) i = k;
        int j = i + step;
        if (j < 0 || j >= CategoryTool.audioList.size()) {
            a.toast("இனி இல்ல பாய் 😁"); return;
        }
        File f = CategoryTool.audioList.get(j);
        play(a, f.getPath(), f.getName());
    }
            public static void open(MainActivity a,
            String p, String name) {
        play(a, p, name);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 60, 40, 40);
        Button back = new Button(a);
        back.setText("⬅ Back");
        back.setOnClickListener(v -> a.recreate());
        root.addView(back);
        TextView title = new TextView(a);
        title.setText("🎵 " + name);
        title.setTextSize(20);
        title.setPadding(0, 60, 0, 20);
        root.addView(title);
        TextView time = new TextView(a);
        time.setTextSize(16);
        root.addView(time);
        SeekBar seek = new SeekBar(a);
        root.addView(seek);
        LinearLayout row = new LinearLayout(a);
        String[] btns = {"⏮", "⏪ 10", "⏸ Pause",
            "⏩ 10", "⏭"};
        Button[] bs = new Button[5];
        for (int i = 0; i < 5; i++) {
            bs[i] = new Button(a);
            bs[i].setText(btns[i]);
            row.addView(bs[i],
                new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(row);
        bs[0].setOnClickListener(v -> next(a, -1));
        bs[1].setOnClickListener(v -> seekBy(a, -10000));
        bs[2].setOnClickListener(v -> {
            toggle(a);
            bs[2].setText(a.player != null
                && a.player.isPlaying()
                ? "⏸ Pause" : "▶ Play");
        });
        bs[3].setOnClickListener(v -> seekBy(a, 10000));
        bs[4].setOnClickListener(v -> next(a, 1));
            TextView cutInfo = new TextView(a);
        cutInfo.setText("✂️ Start: 0:00  End: full");
        cutInfo.setPadding(0, 40, 0, 10);
        root.addView(cutInfo);
        LinearLayout crow = new LinearLayout(a);
        String[] cbtns = {"✂️ Start இங்க",
            "✂️ End இங்க", "✅ Cut பண்ணு"};
        Button[] cs = new Button[3];
        for (int i = 0; i < 3; i++) {
            cs[i] = new Button(a);
            cs[i].setText(cbtns[i]);
            crow.addView(cs[i],
                new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(crow);
        final int[] se = {0, -1};
        cs[0].setOnClickListener(v -> {
            se[0] = a.player.getCurrentPosition();
            cutInfo.setText("✂️ Start: " + fmt(se[0])
                + "  End: " + (se[1] < 0 ? "full"
                : fmt(se[1])));
        });
        cs[1].setOnClickListener(v -> {
            se[1] = a.player.getCurrentPosition();
            cutInfo.setText("✂️ Start: " + fmt(se[0])
                + "  End: " + fmt(se[1]));
        });
        cs[2].setOnClickListener(v ->
            cut(a, p, se[0], se[1]));   
        a.setContentView(root);
        Handler h = new Handler();
        h.post(new Runnable() {
            public void run() {
                if (a.player != null) {
                    int cur = a.player.getCurrentPosition();
                    int dur = a.player.getDuration();
                    seek.setMax(dur);
                    seek.setProgress(cur);
                    time.setText(fmt(cur) + " / " + fmt(dur));
                }
                h.postDelayed(this, 500);
            }
        });
        seek.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,
                    int v, boolean user) {
                if (user && a.player != null)
                    a.player.seekTo(v);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    static String fmt(int ms) {
        int s = ms / 1000;
        return (s / 60) + ":"
            + String.format("%02d", s % 60);
         } 
            static void cut(MainActivity a, String p,
            int startMs, int endMs) {
        a.toast("✂️ Cutting...");
        new Thread(() -> {
            try {
                MediaExtractor ex = new MediaExtractor();
                ex.setDataSource(p);
                int track = -1;
                MediaFormat fmt = null;
                for (int i = 0; i < ex.getTrackCount(); i++) {
                    MediaFormat f = ex.getTrackFormat(i);
                    if (f.getString(MediaFormat.KEY_MIME)
                            .startsWith("audio/")) {
                        track = i; fmt = f; break;
                    }
                }
                ex.selectTrack(track);
                String out = "/storage/emulated/0/Download/"
                    + "cut_" + System.currentTimeMillis()
                    + ".m4a";
                MediaMuxer mux = new MediaMuxer(out,
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                int ot = mux.addTrack(fmt);
                mux.start();
                ex.seekTo(startMs * 1000L,
                    MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                ByteBuffer buf = ByteBuffer.allocate(1024 * 1024);
                MediaCodec.BufferInfo info =
                    new MediaCodec.BufferInfo();
                while (true) {
                    int size = ex.readSampleData(buf, 0);
                    if (size < 0) break;
                    long t = ex.getSampleTime();
                    if (endMs > 0 && t > endMs * 1000L) break;
                    info.offset = 0;
                    info.size = size;
                    info.flags = ex.getSampleFlags();
                    info.presentationTimeUs =
                        t - startMs * 1000L;
                    if (info.presentationTimeUs < 0)
                        info.presentationTimeUs = 0;
                    mux.writeSampleData(ot, buf, info);
                    ex.advance();
                }
                mux.stop(); mux.release(); ex.release();
                a.runOnUiThread(() ->
                    a.toast("✅ Cut ஆச்சு: Download/" + out));
            } catch (Exception e) {
                a.runOnUiThread(() ->
                    a.toast("Cut ஆகல மேதாவி 😢 " + e));
            }
        }).start();
            }
    }
} 

