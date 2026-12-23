package com.cfilemanager;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

public class RecorderTool {
    static MediaRecorder rec;
    static String file;
    static boolean recording = false;

    public static void open(MainActivity a) {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO}, 55);
            a.toast("Allow குடுத்துட்டு திரும்ப தொடுங்க மேதாவி 🎤");
            return;
        }

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(a);
        title.setText("🎙️ Voice Recorder");
        title.setTextSize(24);
        root.addView(title);

        TextView status = new TextView(a);
        status.setText("\nReady 😁\n");
        status.setTextSize(18);
        root.addView(status);

        Button btn = new Button(a);
        btn.setText(recording ? "⏹️ STOP" : "🔴 RECORD");
        btn.setTextSize(22);
        root.addView(btn);

        TextView head = new TextView(a);
        head.setText("\n🎵 Recordings (தொட்டா ஓடும்)");
        head.setTextSize(16);
        root.addView(head);

        ListView list = new ListView(a);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);
        showList(a, list);

        btn.setOnClickListener(v -> {
            if (!recording) {
                try {
                    String name = "REC_" + new SimpleDateFormat(
                        "yyyyMMdd_HHmmss", Locale.US)
                        .format(new Date()) + ".m4a";
                    file = "/storage/emulated/0/Download/" + name;
                    rec = new MediaRecorder();
                    rec.setAudioSource(
                        MediaRecorder.AudioSource.MIC);
                    rec.setOutputFormat(
                        MediaRecorder.OutputFormat.MPEG_4);
                    rec.setAudioEncoder(
                        MediaRecorder.AudioEncoder.AAC);
                    rec.setOutputFile(file);
                    rec.prepare();
                    rec.start();
                    recording = true;
                    btn.setText("⏹️ STOP");
                    status.setText("\n🔴 Recording...\n" + name + "\n");
                } catch (Exception e) {
                    a.toast("Record ஆகல: " + e);
                }
            } else {
                try {
                    rec.stop();
                    rec.release();
                } catch (Exception e) {}
                recording = false;
                btn.setText("🔴 RECORD");
                status.setText("\n✅ Save ஆச்சு மேதாவி\n"
                    + new File(file).getName() + "\n");
                showList(a, list);
            }
        });
    }

    static void showList(MainActivity a, ListView list) {
        File[] fs = new File("/storage/emulated/0/Download")
            .listFiles((d, n) -> n.startsWith("REC_"));
        List<File> recs = new ArrayList<>();
        if (fs != null) recs.addAll(Arrays.asList(fs));
        recs.sort((x, y) ->
            Long.compare(y.lastModified(), x.lastModified()));
        List<String> names = new ArrayList<>();
        int n = 1;
        for (File f : recs) names.add((n++) + ". 🎙️ " + f.getName());
        list.setAdapter(new ArrayAdapter<>(a,
            android.R.layout.simple_list_item_1, names));
        list.setOnItemClickListener((p, v, pos, id) ->
            a.playAudio(recs.get(pos).getPath(),
                recs.get(pos).getName()));
    }
}
