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
