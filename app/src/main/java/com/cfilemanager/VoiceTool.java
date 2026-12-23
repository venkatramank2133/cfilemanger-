package com.cfilemanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

public class VoiceTool {
    static SpeechRecognizer rec;

    public static void listen(MainActivity a) {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO}, 7);
            a.toast("Mic permission குடுங்க பாய் 🎤");
            return;
        }
        if (Build.VERSION.SDK_INT < 31
                || !SpeechRecognizer
                    .isOnDeviceRecognitionAvailable(a)) {
            a.toast("Offline English pack இல்ல பாய் 😢");
            return;
        }
        if (rec != null) rec.destroy();
        rec = SpeechRecognizer.createOnDeviceSpeechRecognizer(a);
        rec.setRecognitionListener(new RecognitionListener() {
            public void onResults(Bundle b) {
                ArrayList<String> list = b.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty())
                    handle(a, list.get(0));
            }
            public void onError(int e) {
                a.toast("கேக்கல பாய், மறுபடியும் 🎤");
            }
            public void onReadyForSpeech(Bundle b) {
                a.toast("🎤 சொல்லுங்க பாய்...");
            }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int t, Bundle b) {}
        });
        Intent i = new Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        rec.startListening(i);
    }

    static void handle(MainActivity a, String heard) {
        String s = heard.toLowerCase(Locale.ENGLISH)
            .replace("elveepee", "lvp")
            .replace("el ess pee", "lsp")
            .replace("el pee ess", "lps")
            .replace(" ", "");
        a.toast("🎤 " + heard);
        int num = number(s);

        if (s.contains("lvp") || s.contains("lastvideo")
                || s.contains("newvideo"))
            withLists(a, () -> playN(a, "video", 1));
        else if (s.contains("lsp") || s.contains("lastsong")
                || s.contains("newsong"))
            withLists(a, () -> playN(a, "audio", 1));
        else if (s.contains("lps") || s.contains("lastphoto")
                || s.contains("newphoto"))
            withLists(a, () -> playN(a, "image", 1));
        else if (s.contains("lpp") || s.contains("lastpdf"))
            withLists(a, () -> playN(a, "document", 1));
        else if (s.startsWith("v") && num > 0)
            withLists(a, () -> playN(a, "video", num));
        else if (s.startsWith("s") && num > 0
                && !s.startsWith("save") && !s.startsWith("stop"))
            withLists(a, () -> playN(a, "audio", num));
        else if (s.contains("forward") || s.startsWith("f"))
            seek(a, num >= 5 ? 300000 : num == 1 ? 60000 : 10000);
        else if (s.contains("back") && !s.contains("photo")
                && !s.contains("page"))
            seek(a, num == 1 ? -60000 : -10000);
        else if (s.startsWith("b") && num > 0)
            seek(a, num == 1 ? -60000 : -10000);
        else if (s.contains("nextphoto"))
            ImageTool.move(a, 1);
        else if (s.contains("backphoto")
                || s.contains("previousphoto"))
            ImageTool.move(a, -1);
        else if (s.contains("nextpage"))
            PdfTool.go(a, PdfTool.page + 1);
        else if (s.contains("backpage"))
            PdfTool.go(a, PdfTool.page - 1);
        else if (s.contains("page") && num > 0)
            PdfTool.go(a, num - 1);
        else if (s.contains("next"))
            AudioTool.next(a, 1);
        else if (s.contains("previous"))
            AudioTool.next(a, -1);
        else if (s.contains("pause") || s.equals("play"))
            toggle(a);
        else if (s.contains("stop")) {
            VideoTool.stop();
            AudioTool.stop(a);
        } else if (s.contains("save"))
            TextTool.save(a);
        else if (TextTool.openNow())
            TextTool.addText(heard);
        else a.toast("புரியல பாய் 😁 " + heard);
    }

    static void withLists(MainActivity a, Runnable r) {
        if (CategoryTool.videoList.isEmpty()
                && CategoryTool.audioList.isEmpty())
            CategoryTool.loadAll(a, r);
        else r.run();
    }

    static void playN(MainActivity a, String type, int n) {
        java.util.List<File> l = type.equals("video")
            ? CategoryTool.videoList
            : type.equals("audio") ? CategoryTool.audioList
            : type.equals("image") ? CategoryTool.imageList
            : CategoryTool.docList;
        if (n < 1 || n > l.size()) {
            a.toast(n + " இல்ல பாய் 😁"); return;
        }
        FolderTool.tap(a, l.get(n - 1));
    }

    static void seek(MainActivity a, int ms) {
        if (VideoTool.playing()) VideoTool.seekBy(ms);
        else AudioTool.seekBy(a, ms);
    }

    static void toggle(MainActivity a) {
        if (VideoTool.playing()) VideoTool.toggle();
        else AudioTool.toggle(a);
    }

    static int number(String s) {
        String[] words = {"zero","one","two","three","four",
            "five","six","seven","eight","nine","ten",
            "eleven","twelve","thirteen","fourteen","fifteen",
            "sixteen","seventeen","eighteen","nineteen","twenty"};
        for (int i = 0; i < words.length; i++)
            if (s.contains(words[i])) return i;
        String d = s.replaceAll("[^0-9]", "");
        return d.isEmpty() ? 0 : Integer.parseInt(d);
    }
}
