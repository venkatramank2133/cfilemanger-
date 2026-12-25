package com.cfilemanager;

import android.app.Activity;
import android.app.Dialog;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class Videos extends Activity {
    ArrayList<String> paths = new ArrayList<>();
    ArrayList<String> names = new ArrayList<>();
    ArrayList<Long> sizes = new ArrayList<>();
    ArrayList<Long> durs = new ArrayList<>();
    ArrayList<Integer> shown = new ArrayList<>();
    HashMap<String, Bitmap> cache = new HashMap<>();
    ListView list;
    EditText search;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText("🎬 Videos");
        title.setTextSize(20);
        title.setPadding(30, 30, 30, 10);
        root.addView(title);

        search = new EditText(this);
        search.setHint("🔍 Search video");
        search.setSingleLine(true);
        root.addView(search);

        list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);

        load();

        search.addTextChangedListener(
            new android.text.TextWatcher() {
            public void afterTextChanged(
                android.text.Editable s) { refresh(); }
            public void beforeTextChanged(CharSequence s,
                int a, int c, int d) {}
            public void onTextChanged(CharSequence s,
                int a, int c, int d) {}
        });

        list.setOnItemClickListener((p, v, pos, id) ->
            play(paths.get(shown.get(pos))));
    }

    void load() {
        String[] cols = {
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION
        };
        Cursor c = getContentResolver().query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            cols, null, null,
            MediaStore.Video.Media.DATE_MODIFIED + " DESC");
        if (c != null) {
            while (c.moveToNext()) {
                String path = c.getString(0);
                if (path == null || !new File(path).exists())
                    continue;
                paths.add(path);
                names.add(c.getString(1));
                sizes.add(c.getLong(2));
                durs.add(c.getLong(3));
            }
            c.close();
        }
        refresh();
    }

    String durText(long ms) {
        long s = ms / 1000;
        if (s >= 3600)
            return String.format(Locale.US, "%d:%02d:%02d",
                s / 3600, (s % 3600) / 60, s % 60);
        return String.format(Locale.US, "%d:%02d",
            s / 60, s % 60);
    }

    String sizeText(long s) {
        if (s < 1048576)
            return String.format(Locale.US, "%.1f kB", s / 1024.0);
        if (s < 1073741824L)
            return String.format(Locale.US, "%.2f MB",
                s / 1048576.0);
        return String.format(Locale.US, "%.2f GB",
            s / 1073741824.0);
    }

    void refresh() {
        String q = search.getText().toString().toLowerCase();
        shown.clear();
        for (int i = 0; i < names.size(); i++)
            if (names.get(i).toLowerCase().contains(q))
                shown.add(i);

        list.setAdapter(new ArrayAdapter<Integer>(this,
                android.R.layout.simple_list_item_1, shown) {
            @Override
            public View getView(int pos, View cv,
                    ViewGroup parent) {
                int i = shown.get(pos);
                LinearLayout row = new LinearLayout(Videos.this);
                row.setPadding(24, 18, 24, 18);

                ImageView iv = new ImageView(Videos.this);
                int w = (int) (96 * getResources()
                    .getDisplayMetrics().density);
                int h = (int) (56 * getResources()
                    .getDisplayMetrics().density);
                iv.setLayoutParams(
                    new LinearLayout.LayoutParams(w, h));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Bitmap bmp = cache.get(paths.get(i));
                if (bmp == null) {
                    bmp = ThumbnailUtils.createVideoThumbnail(
                        paths.get(i),
                        MediaStore.Images.Thumbnails.MINI_KIND);
                    if (bmp != null) cache.put(paths.get(i), bmp);
                }
                if (bmp != null) iv.setImageBitmap(bmp);
                row.addView(iv);

                LinearLayout col = new LinearLayout(Videos.this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(28, 0, 0, 0);
                TextView t1 = new TextView(Videos.this);
                t1.setText(names.get(i));
                t1.setTextSize(16);
                t1.setTextColor(0xFF000000);
                TextView t2 = new TextView(Videos.this);
                t2.setText("⏱ " + durText(durs.get(i))
                    + "   •   " + sizeText(sizes.get(i)));
                t2.setTextSize(13);
                col.addView(t1);
                col.addView(t2);
                row.addView(col);
                return row;
            }
        });
    }

    void play(String path) {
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
}
