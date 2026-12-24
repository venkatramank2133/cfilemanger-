package com.cfilemanager;

import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.LruCache;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GalleryTool {
    static Map<String, List<String>> albums =
        new LinkedHashMap<>();
    static List<String> photos = new ArrayList<>();
    static int index = 0;
    static LruCache<String, Bitmap> cache =
        new LruCache<>(40 * 1024 * 1024);
    static ExecutorService pool =
        Executors.newFixedThreadPool(4);

    public static void open(MainActivity a) {
        albums.clear();
        Uri uri = MediaStore.Images.Media
            .EXTERNAL_CONTENT_URI;
        String[] cols = {
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME };
        Cursor c = a.getContentResolver().query(uri, cols,
            null, null,
            MediaStore.Images.Media.DATE_MODIFIED + " DESC");
        if (c != null) {
            while (c.moveToNext()) {
                String path = c.getString(0);
                String bucket = c.getString(1);
                if (path == null || bucket == null) continue;
                if (!albums.containsKey(bucket))
                    albums.put(bucket, new ArrayList<>());
                albums.get(bucket).add(path);
            }
            c.close();
        }
        showAlbums(a);
    }

    static void load(MainActivity a, ImageView iv,
            String path, int size) {
        iv.setTag(path);
        Bitmap hit = cache.get(path + size);
        if (hit != null) {
            iv.setImageBitmap(hit);
            return;
        }
        iv.setImageBitmap(null);
        pool.execute(() -> {
            Bitmap b = thumb(path, size);
            if (b == null) return;
            cache.put(path + size, b);
            a.runOnUiThread(() -> {
                if (path.equals(iv.getTag()))
                    iv.setImageBitmap(b);
            });
        });
    }

    static void showAlbums(MainActivity a) {
        List<String> names =
            new ArrayList<>(albums.keySet());
        LinearLayout root = screen(a, "🖼️ Images", () ->
            a.recreate());
        GridView grid = new GridView(a);
        grid.setNumColumns(3);
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return names.size(); }
            public Object getItem(int i) { return names.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                String name = names.get(i);
                List<String> list = albums.get(name);
                LinearLayout cell;
                ImageView iv;
                TextView tv;
                if (v == null) {
                    cell = new LinearLayout(a);
                    cell.setOrientation(LinearLayout.VERTICAL);
                    cell.setPadding(6, 6, 6, 6);
                    iv = new ImageView(a);
                    iv.setScaleType(
                        ImageView.ScaleType.CENTER_CROP);
                    cell.addView(iv,
                        new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        320));
                    tv = new TextView(a);
                    tv.setGravity(Gravity.CENTER);
                    cell.addView(tv);
                    cell.setTag(new Object[]{iv, tv});
                } else {
                    cell = (LinearLayout) v;
                    Object[] t = (Object[]) cell.getTag();
                    iv = (ImageView) t[0];
                    tv = (TextView) t[1];
                }
                load(a, iv, list.get(0), 300);
                tv.setText(name + " (" + list.size() + ")");
                return cell;
            }
        });
        grid.setOnItemClickListener((p, v, pos, id) -> {
            photos = albums.get(names.get(pos));
            showGrid(a, names.get(pos));
        });
        root.addView(grid);
        a.setContentView(root);
    }

    static void showGrid(MainActivity a, String title) {
        LinearLayout root = screen(a,
            title + " (" + photos.size() + ")",
            () -> showAlbums(a));
        GridView grid = new GridView(a);
        grid.setNumColumns(4);
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return photos.size(); }
            public Object getItem(int i) { return photos.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                FrameLayout cell;
                ImageView iv;
                TextView num;
                if (v == null) {
                    cell = new FrameLayout(a);
                    cell.setPadding(3, 3, 3, 3);
                    iv = new ImageView(a);
                    iv.setScaleType(
                        ImageView.ScaleType.CENTER_CROP);
                    cell.addView(iv,
                        new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        240));
                    num = new TextView(a);
                    num.setTextColor(Color.WHITE);
                    num.setBackgroundColor(0x88000000);
                    num.setPadding(8, 2, 8, 2);
                    cell.addView(num);
                    cell.setTag(new Object[]{iv, num});
                } else {
                    cell = (FrameLayout) v;
                    Object[] t = (Object[]) cell.getTag();
                    iv = (ImageView) t[0];
                    num = (TextView) t[1];
                }
                load(a, iv, photos.get(i), 200);
                num.setText(String.valueOf(i + 1));
                return cell;
            }
        });
        grid.setOnItemClickListener((p, v, pos, id) -> {
            index = pos;
            showPhoto(a, title);
        });
        root.addView(grid);
        a.setContentView(root);
    }

    static void showPhoto(MainActivity a, String title) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(Color.BLACK);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        load(a, iv, photos.get(index), 1600);
        root.addView(iv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        float[] down = new float[2];
        iv.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                down[0] = e.getX();
                down[1] = e.getY();
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - down[0];
                float dy = e.getY() - down[1];
                if (dy < -150
                    && Math.abs(dy) > Math.abs(dx)) {
                    showGrid(a, title);
                } else if (dx < -120) {
                    if (index < photos.size() - 1) index++;
                    showPhoto(a, title);
                } else if (dx > 120) {
                    if (index > 0) index--;
                    showPhoto(a, title);
                }
            }
            return true;
        });
        LinearLayout top = new LinearLayout(a);
        top.setBackgroundColor(0x66000000);
        top.addView(tbtn(a, "←", v -> showGrid(a, title)));
        TextView tv = new TextView(a);
        tv.setText((index + 1) + "/" + photos.size() + "  "
            + new File(photos.get(index)).getName());
        tv.setTextColor(Color.WHITE);
        tv.setPadding(10, 20, 10, 20);
        top.addView(tv, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(tbtn(a, "🎤", v -> VoiceTool.listen(a)));
        root.addView(top, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP));
        LinearLayout bar = new LinearLayout(a);
        bar.setBackgroundColor(0x66000000);
        bar.addView(tbtn(a, "⬅ PREV", v -> {
            if (index > 0) index--;
            showPhoto(a, title);
        }), new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(tbtn(a, "NEXT ➡", v -> {
            if (index < photos.size() - 1) index++;
            showPhoto(a, title);
        }), new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(bar, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM));
        a.setContentView(root);
    }

    static LinearLayout screen(MainActivity a, String title,
            Runnable back) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(a);
        Button b = new Button(a);
        b.setText("⬅");
        b.setOnClickListener(v -> back.run());
        TextView tv = new TextView(a);
        tv.setText(title);
        tv.setTextSize(18);
        tv.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(b);
        top.addView(tv, new LinearLayout.LayoutParams(0,
            LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);
        return root;
    }

    static Button tbtn(MainActivity a, String t,
            View.OnClickListener click) {
        Button b = new Button(a);
        b.setText(t);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(click);
        return b;
    }

    static Bitmap thumb(String path, int size) {
        try {
            BitmapFactory.Options o =
                new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int scale = 1;
            while (o.outWidth / scale > size
                || o.outHeight / scale > size) scale *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = scale;
            return BitmapFactory.decodeFile(path, o);
        } catch (Exception e) {
            return null;
        }
    }
}
