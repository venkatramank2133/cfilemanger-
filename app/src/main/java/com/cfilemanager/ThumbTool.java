package com.cfilemanager;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.provider.MediaStore;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class ThumbTool extends BaseAdapter {
    MainActivity a;
    List<File> files;
    static LruCache<String, Bitmap> cache =
        new LruCache<>(30 * 1024 * 1024);
    static ExecutorService pool =
        Executors.newFixedThreadPool(4);

    ThumbTool(MainActivity a, List<File> files) {
        this.a = a;
        this.files = files;
    }

    public int getCount() { return files.size(); }
    public Object getItem(int i) { return files.get(i); }
    public long getItemId(int i) { return i; }

    public View getView(int i, View v, ViewGroup p) {
        File f = files.get(i);
        LinearLayout row;
        ImageView img;
        TextView txt;
        if (v == null) {
            row = new LinearLayout(a);
            row.setPadding(15, 15, 15, 15);
            img = new ImageView(a);
            img.setLayoutParams(
                new LinearLayout.LayoutParams(140, 140));
            img.setScaleType(
                ImageView.ScaleType.CENTER_CROP);
            txt = new TextView(a);
            txt.setTextSize(16);
            txt.setPadding(25, 10, 10, 10);
            row.addView(img);
            row.addView(txt);
            row.setTag(new Object[]{img, txt});
        } else {
            row = (LinearLayout) v;
            Object[] t = (Object[]) row.getTag();
            img = (ImageView) t[0];
            txt = (TextView) t[1];
        }
        txt.setText((i + 1) + ". " + FolderTool.icon(f)
            + " " + f.getName());
        img.setImageBitmap(null);
        img.setTag(f.getPath());
        load(img, f);
        return row;
    }

    void load(ImageView img, File f) {
        String n = f.getName().toLowerCase();
        boolean video = n.endsWith(".mp4")
            || n.endsWith(".mkv") || n.endsWith(".3gp")
            || n.endsWith(".webm") || n.endsWith(".avi")
            || n.endsWith(".mov");
        boolean image = n.endsWith(".jpg")
            || n.endsWith(".jpeg") || n.endsWith(".png")
            || n.endsWith(".webp") || n.endsWith(".gif");
        if (!video && !image) return;
        Bitmap hit = cache.get(f.getPath());
        if (hit != null) {
            img.setImageBitmap(hit);
            return;
        }
        pool.execute(() -> {
            Bitmap b = null;
            try {
                if (video) b = ThumbnailUtils
                    .createVideoThumbnail(f.getPath(),
                        MediaStore.Images.Thumbnails.MINI_KIND);
                else {
                    BitmapFactory.Options o =
                        new BitmapFactory.Options();
                    o.inSampleSize = 8;
                    b = BitmapFactory.decodeFile(
                        f.getPath(), o);
                }
            } catch (Exception e) { }
            if (b != null) {
                cache.put(f.getPath(), b);
                Bitmap thumb = b;
                a.runOnUiThread(() -> {
                    if (f.getPath().equals(img.getTag()))
                        img.setImageBitmap(thumb);
                });
            }
        });
    }
}
