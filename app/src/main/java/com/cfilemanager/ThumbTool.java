package com.cfilemanager;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.List;

public class ThumbTool extends BaseAdapter {
    MainActivity a;
    List<File> files;

    ThumbTool(MainActivity a, List<File> files) {
        this.a = a;
        this.files = files;
    }

    public int getCount() { return files.size(); }
    public Object getItem(int i) { return files.get(i); }
    public long getItemId(int i) { return i; }

    public View getView(int i, View v, ViewGroup p) {
        File f = files.get(i);
        LinearLayout row = new LinearLayout(a);
        row.setPadding(15, 15, 15, 15);
        ImageView img = new ImageView(a);
        img.setLayoutParams(new LinearLayout.LayoutParams(
            180, 180));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        TextView txt = new TextView(a);
        txt.setText((i + 1) + ". " + FolderTool.icon(f)
            + " " + f.getName());
        txt.setTextSize(16);
        txt.setPadding(25, 10, 10, 10);
        row.addView(img);
        row.addView(txt);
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
        new Thread(() -> {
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
                Bitmap thumb = b;
                a.runOnUiThread(() ->
                    img.setImageBitmap(thumb));
            }
        }).start();
    }
}
