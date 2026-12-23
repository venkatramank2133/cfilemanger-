package com.cfilemanager;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.StatFs;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

public class FolderTool {
    static List<File> files = new ArrayList<>();
    static List<File> images = new ArrayList<>();
    static int imgPos = 0;
    static Map<String, Bitmap> cache = new HashMap<>();

    public static void open(MainActivity a, String path) {
        a.current = path;
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> {
            String parent = new File(path).getParent();
            if (parent == null
                    || path.equals("/storage/emulated/0"))
                a.recreate();
            else open(a, parent);
        });
        TextView title = new TextView(a);
        title.setText(new File(path).getName() + "\n" + used());
        title.setTextSize(16);
        title.setPadding(20, 15, 20, 15);
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(top);

        ListView list = new ListView(a);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);

        new Thread(() -> {
            File[] fs = new File(path).listFiles();
            files = new ArrayList<>();
            if (fs != null) files.addAll(Arrays.asList(fs));
            files.sort((x, y) -> x.isDirectory() == y.isDirectory()
                ? x.getName().compareToIgnoreCase(y.getName())
                : x.isDirectory() ? -1 : 1);
            a.runOnUiThread(() -> {
                title.setText(new File(path).getName()
                    + " (" + files.size() + ")\n" + used());
                list.setAdapter(adapter(a));
            });
        }).start();

        list.setOnItemClickListener((p, v, pos, id) -> {
            File f = files.get(pos);
            if (f.isDirectory()) open(a, f.getPath());
            else if (isImage(f)) viewer(a, f);
            else if (isAudio(f)) a.playAudio(f.getPath(), f.getName());
            else if (isVideo(f)) a.playVideo(f.getPath());
            else openOther(a, f);
        });
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            menu(a, files.get(pos), path);
            return true;
        });
    }

    static BaseAdapter adapter(MainActivity a) {
        return new BaseAdapter() {
            public int getCount() { return files.size(); }
            public Object getItem(int i) { return files.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                File f = files.get(i);
                LinearLayout row = new LinearLayout(a);
                row.setPadding(20, 15, 20, 15);

                ImageView icon = new ImageView(a);
                icon.setLayoutParams(new LinearLayout.LayoutParams(110, 110));
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
                if (isImage(f)) thumb(a, f, icon);
                else icon.setImageResource(f.isDirectory()
                    ? android.R.drawable.ic_dialog_dialer
                    : android.R.drawable.ic_dialog_info);
                row.addView(icon);

                LinearLayout mid = new LinearLayout(a);
                mid.setOrientation(LinearLayout.VERTICAL);
                mid.setPadding(25, 0, 0, 0);
                TextView name = new TextView(a);
                name.setText((i + 1) + ". " + f.getName());
                name.setTextSize(16);
                TextView sub = new TextView(a);
                sub.setText(f.isDirectory()
                    ? items(f) : size(f.length()));
                sub.setTextSize(12);
                mid.addView(name);
                mid.addView(sub);
                row.addView(mid, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

                TextView date = new TextView(a);
                date.setText(new SimpleDateFormat("MMM d, yyyy",
                    Locale.US).format(new Date(f.lastModified())));
                date.setTextSize(12);
                row.addView(date);
                return row;
            }
        };
    }

    static void thumb(MainActivity a, File f, ImageView icon) {
        Bitmap b = cache.get(f.getPath());
        if (b != null) { icon.setImageBitmap(b); return; }
        icon.setImageResource(android.R.drawable.ic_menu_gallery);
        new Thread(() -> {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 8;
            Bitmap bmp = BitmapFactory.decodeFile(f.getPath(), o);
            if (bmp != null) {
                cache.put(f.getPath(), bmp);
                a.runOnUiThread(() -> icon.setImageBitmap(bmp));
            }
        }).start();
    }

    static void viewer(MainActivity a, File start) {
        images = new ArrayList<>();
        for (File f : files) if (isImage(f)) images.add(f);
        imgPos = images.indexOf(start);
        showImage(a);
    }

    static void showImage(MainActivity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        TextView title = new TextView(a);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(25, 20, 25, 20);
        File f = images.get(imgPos);
        title.setText((imgPos + 1) + "/" + images.size()
            + "  " + f.getName());
        root.addView(title);

        ImageView img = new ImageView(a);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setImageBitmap(BitmapFactory.decodeFile(f.getPath()));
        root.addView(img, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);

        final float[] xy = new float[2];
        img.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                xy[0] = e.getX(); xy[1] = e.getY();
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - xy[0];
                float dy = e.getY() - xy[1];
                if (dy < -150 && Math.abs(dy) > Math.abs(dx))
                    open(a, a.current);
                else if (dx < -100 && imgPos < images.size() - 1) {
                    imgPos++; showImage(a);
                } else if (dx > 100 && imgPos > 0) {
                    imgPos--; showImage(a);
                }
            }
            return true;
        });
    }

    static void menu(MainActivity a, File f, String path) {
        String[] opts = {"📋 Copy", "✂️ Cut", "🗑️ Delete", "📤 Share"};
        new AlertDialog.Builder(a).setTitle(f.getName())
            .setItems(opts, (d, w) -> {
                if (w == 0 || w == 1) {
                    a.clipPath = f.getPath();
                    a.clipCut = w == 1;
                    a.pasteBtn.setVisibility(View.VISIBLE);
                    a.toast(opts[w] + " " + f.getName());
                } else if (w == 2) {
                    delete(f);
                    open(a, path);
                } else {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("*/*");
                    i.putExtra(Intent.EXTRA_STREAM,
                        Uri.fromFile(f));
                    a.startActivity(Intent.createChooser(i, "Share"));
                }
            }).show();
    }

    static void delete(File f) {
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File c : fs) delete(c);
        }
        f.delete();
    }

    static void openOther(MainActivity a, File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.fromFile(f), "*/*");
            a.startActivity(i);
        } catch (Exception e) {
            a.toast("Open ஆகல மேதாவி 😁");
        }
    }

    static String used() {
        StatFs s = new StatFs("/storage/emulated/0");
        long total = s.getTotalBytes();
        long free = s.getAvailableBytes();
        return ((total - free) * 100 / total) + "% USED  "
            + size(total - free) + " / " + size(total);
    }

    static String items(File f) {
        String[] s = f.list();
        return (s == null ? 0 : s.length) + " items";
    }

    static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return (b / 1024) + " kB";
        if (b < 1024L * 1024 * 1024)
            return String.format(Locale.US, "%.1f MB", b / 1048576.0);
        return String.format(Locale.US, "%.1f GB", b / 1073741824.0);
    }

    static String ext(File f) {
        String n = f.getName().toLowerCase();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1);
    }
    static boolean isImage(File f) {
        return Arrays.asList("jpg","jpeg","png","gif","webp","bmp")
            .contains(ext(f));
    }
    static boolean isAudio(File f) {
        return Arrays.asList("mp3","m4a","wav","ogg","flac")
            .contains(ext(f));
    }
    static boolean isVideo(File f) {
        return Arrays.asList("mp4","mkv","avi","mov","webm","3gp")
            .contains(ext(f));
            static String icon(File f) {
        if (f.isDirectory()) return "📁";
        if (isImage(f)) return "🖼️";
        if (isAudio(f)) return "🎵";
        if (isVideo(f)) return "🎬";
        return "📄";
    }

    static void tap(MainActivity a, File f) {
        if (f.isDirectory()) open(a, f.getPath());
        else if (isImage(f)) {
            File[] fs = f.getParentFile().listFiles();
            files = new ArrayList<>();
            if (fs != null) files.addAll(Arrays.asList(fs));
            a.current = f.getParent();
            viewer(a, f);
        }
        else if (isAudio(f)) a.playAudio(f.getPath(), f.getName());
        else if (isVideo(f)) a.playVideo(f.getPath());
        else openOther(a, f);
    }

    static void menu(MainActivity a, File f) {
        menu(a, f, f.getParent());
    }
}
