package com.cfilemanager;

import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class CameraTool {
    static Uri uri;
    static boolean video;

    public static void open(MainActivity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(a);
        title.setText("📷 Camera\n");
        title.setTextSize(24);
        root.addView(title);

        Button photo = new Button(a);
        photo.setText("📸 PHOTO எடு");
        photo.setTextSize(22);
        photo.setOnClickListener(v -> shoot(a, false));
        root.addView(photo);

        Button vid = new Button(a);
        vid.setText("🎬 VIDEO எடு");
        vid.setTextSize(22);
        vid.setOnClickListener(v -> shoot(a, true));
        root.addView(vid);

        TextView note = new TextView(a);
        note.setText("\nSave ஆகுற இடம்: DCIM/Camera 😁\n"
            + "எடுத்தத பாக்க 🖼️ Images / 🎬 Videos tile பாருங்க மேதாவி");
        note.setTextSize(15);
        root.addView(note);
        a.setContentView(root);
    }

    static void shoot(MainActivity a, boolean isVideo) {
        video = isVideo;
        String time = new SimpleDateFormat(
            "yyyyMMdd_HHmmss", Locale.US).format(new Date());
        ContentValues v = new ContentValues();
        if (isVideo) {
            v.put(MediaStore.Video.Media.DISPLAY_NAME,
                "VID_" + time + ".mp4");
            v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            v.put(MediaStore.Video.Media.RELATIVE_PATH,
                "DCIM/Camera");
            uri = a.getContentResolver().insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
        } else {
            v.put(MediaStore.Images.Media.DISPLAY_NAME,
                "IMG_" + time + ".jpg");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,
                "DCIM/Camera");
            uri = a.getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        }
        Intent i = new Intent(isVideo
            ? MediaStore.ACTION_VIDEO_CAPTURE
            : MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
        a.startActivityForResult(i, 88);
    }

    static void result(MainActivity a, int req, int res) {
        if (req != 88) return;
        if (res == -1) {
            a.toast(video ? "🎬 Video save ஆச்சு மேதாவி 😁"
                          : "📸 Photo save ஆச்சு மேதாவி 😁");
        } else {
            if (uri != null)
                a.getContentResolver().delete(uri, null, null);
            a.toast("Cancel பண்ணிட்டீங்க பாய் 😁");
        }
        open(a);
    }
}
