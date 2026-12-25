package com.cfilemanager;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.media.MediaMetadataRetriever;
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
            if (parent == null || path.equals("/storage/emulated/0")) a.recreate();
            else open(a, parent);
        });
        TextView title = new TextView(a);
        title.setText(new File(path).getName() + "\n" + used());
        title.setTextSize(16);
        title.setPadding(20, 15, 20, 15);
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button paste = new Button(a);
        paste.setText("📋 Paste");
        paste.setVisibility(a.clipPath == null
            ? View.GONE : View.VISIBLE);
        paste.setOnClickListener(v -> CopyPasteTool.paste(a));
        a.pasteBtn = paste;
        top.addView(paste);
        Button plus = new Button(a);
        plus.setText("➕");
        plus.setOnClickListener(
            v -> CopyPasteTool.create(a, path));
        top.addView(plus);
        root.addView(top);
        ListView list = new ListView(a);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(SelectTool.makeBar(a,
            () -> open(a, path)));
        a.setContentView(root);
        new Thread(() -> {
            File[] fs = new File(path).listFiles();
            files = new ArrayList<>();
            if (fs != null) files.addAll(Arrays.asList(fs));
            files.sort((x, y) -> x.isDirectory() == y.isDirectory()
                ? x.getName().compareToIgnoreCase(y.getName())
                : x.isDirectory() ? -1 : 1);
            a.runOnUiThread(() -> {
                title.setText(new File(path).getName() + " (" + files.size() + ")\n" + used());
                list.setAdapter(adapter(a));
            });
        }).start();
        list.setOnItemClickListener((p, v, pos, id) -> {
            if (SelectTool.active) {
                SelectTool.toggle(files.get(pos));
                ((BaseAdapter) list.getAdapter())
                    .notifyDataSetChanged();
            } else tap(a, files.get(pos));
        });
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            if (SelectTool.active) menu(a, files.get(pos), path);
            else {
                SelectTool.start(files.get(pos));
                ((BaseAdapter) list.getAdapter())
                    .notifyDataSetChanged();
            }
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
                if (isImage(f) || isVideo(f)
                        || ext(f).equals("apk")) {
                    ImageView icon = new ImageView(a);
                    icon.setLayoutParams(
                        new LinearLayout.LayoutParams(110, 110));
                    icon.setScaleType(
                        ImageView.ScaleType.CENTER_CROP);
                    if (isImage(f)) thumb(a, f, icon);
                    else if (ext(f).equals("apk"))
                        apkIcon(a, f, icon);
                    else vthumb(a, f, icon);
                    row.addView(icon);
                } else {
                    TextView icon = new TextView(a);
                    icon.setLayoutParams(
                        new LinearLayout.LayoutParams(110, 110));
                    icon.setGravity(android.view.Gravity.CENTER);
                    icon.setTextSize(34);
                    icon.setText(icon(f));
                    row.addView(icon);
                }
                LinearLayout mid = new LinearLayout(a);
                mid.setOrientation(LinearLayout.VERTICAL);
                mid.setPadding(25, 0, 0, 0);
                TextView name = new TextView(a);
                name.setText((SelectTool.has(f) ? "✅ " : "")
                    + (i + 1) + ". " + f.getName());
                name.setTextSize(16);
                TextView sub = new TextView(a);
                sub.setText(f.isDirectory() ? items(f) : size(f.length()));
                sub.setTextSize(12);
                mid.addView(name);
                mid.addView(sub);
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
                TextView date = new TextView(a);
                date.setText(new SimpleDateFormat("MMM d, yyyy", Locale.US)
                    .format(new Date(f.lastModified())));
                date.setTextSize(12);
                row.addView(date);
                return row;
            }
        };
    }

    static void apkIcon(MainActivity a, File f,
            ImageView icon) {
        icon.setImageResource(
            android.R.drawable.sym_def_app_icon);
        new Thread(() -> {
            try {
                android.content.pm.PackageManager pm =
                    a.getPackageManager();
                android.content.pm.PackageInfo pi =
                    pm.getPackageArchiveInfo(f.getPath(), 0);
                if (pi == null) return;
                pi.applicationInfo.sourceDir = f.getPath();
                pi.applicationInfo.publicSourceDir =
                    f.getPath();
                android.graphics.drawable.Drawable d =
                    pi.applicationInfo.loadIcon(pm);
                a.runOnUiThread(() -> icon.setImageDrawable(d));
            } catch (Exception e) {}
        }).start();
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

    static void vthumb(MainActivity a, File f,
            ImageView icon) {
        Bitmap b = cache.get(f.getPath());
        if (b != null) { icon.setImageBitmap(b); return; }
        icon.setImageResource(
            android.R.drawable.ic_media_play);
        new Thread(() -> {
            try {
                MediaMetadataRetriever r =
                    new MediaMetadataRetriever();
                r.setDataSource(f.getPath());
                Bitmap bmp = r.getFrameAtTime(1000000);
                r.release();
                if (bmp != null) {
                    cache.put(f.getPath(), bmp);
                    a.runOnUiThread(
                        () -> icon.setImageBitmap(bmp));
                }
            } catch (Exception e) {}
        }).start();
    }

    static void showImage(MainActivity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        TextView title = new TextView(a);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(25, 20, 25, 20);
        File f = images.get(imgPos);
        title.setText((imgPos + 1) + "/" + images.size() + "  " + f.getName());
        root.addView(title);
        ImageView img = new ImageView(a);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setImageBitmap(BitmapFactory.decodeFile(f.getPath()));
        root.addView(img, new LinearLayout.LayoutParams(-1, 0, 1));
        a.setContentView(root);
        final float[] xy = new float[2];
        img.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { xy[0] = e.getX(); xy[1] = e.getY(); }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - xy[0], dy = e.getY() - xy[1];
                if (dy < -150 && Math.abs(dy) > Math.abs(dx)) open(a, a.current);
                else if (dx < -100 && imgPos < images.size() - 1) { imgPos++; showImage(a); }
                else if (dx > 100 && imgPos > 0) { imgPos--; showImage(a); }
            }
            return true;
        });
    }

    static void menu(MainActivity a, File f) { menu(a, f, f.getParent()); }

    static void menu(MainActivity a, File f, String path) {
        String[] opts = {"📋 Copy", "✂️ Move", "✏️ Rename",
            "🗑️ Delete", "📤 Share", "🔖 Add Bookmark",
            "🏠 Add to Home screen", "🗜️ Compress",
            "↗️ Open with", "🎭 Open as", "ℹ️ Properties"};
        new AlertDialog.Builder(a).setTitle(f.getName())
            .setItems(opts, (d, w) -> {
                if (w == 0 || w == 1) {
                    a.clipPath = f.getPath();
                    a.clipCut = w == 1;
                    if (a.pasteBtn != null)
                        a.pasteBtn.setVisibility(View.VISIBLE);
                    a.toast(opts[w] + " " + f.getName());
                } else if (w == 2) {
                    rename(a, f, path);
                } else if (w == 3) {
                    delete(f);
                    open(a, path);
                } else if (w == 4) {
                    ShareTool.share(a, f);
                } else if (w == 8 || w == 9) {
                    openOther(a, f);
                } else if (w == 10) {
                    properties(a, f);
                } else {
                    a.toast(opts[w] + " வரும் 😁");
                }
            }).show();
    }

    static void rename(MainActivity a, File f, String path) {
        EditText et = new EditText(a);
        et.setText(f.getName());
        new AlertDialog.Builder(a).setTitle("✏️ Rename")
            .setView(et)
            .setPositiveButton("OK", (d, w) -> {
                File to = new File(f.getParent(),
                    et.getText().toString());
                a.toast(f.renameTo(to) ? "✅ " + to.getName()
                    : "Rename ஆகல 😁");
                open(a, path);
            })
            .setNegativeButton("Cancel", null).show();
    }

    static void properties(MainActivity a, File f) {
        String msg = "📁 " + f.getPath()
            + "\n📏 " + (f.isDirectory() ? items(f)
                : size(f.length()))
            + "\n📅 " + new SimpleDateFormat(
                "MMM d, yyyy h:mm a", Locale.US)
                .format(new Date(f.lastModified()));
        new AlertDialog.Builder(a)
            .setTitle("ℹ️ " + f.getName())
            .setMessage(msg)
            .setPositiveButton("OK", null).show();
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
        else if (isText(f)) TextTool.open(a, f.getPath());
        else if (isAudio(f)) AudioTool.open(a, f.getPath(), f.getName());
        else if (isVideo(f)) a.playVideo(f.getPath());
        else if (ext(f).equals("apk"))
            ApkTool.install(a, f.getPath());
        else if (ext(f).equals("zip")
                || ext(f).equals("jar"))
            ArchiveTool.open(a, f.getPath());
        else if (ext(f).equals("pdf"))
            PdfTool.open(a, f.getPath());
        else openOther(a, f);
    }

    static String icon(File f) {
        if (f.isDirectory()) return "📁";
        if (isImage(f)) return "🖼️";
        if (isAudio(f)) return "🎵";
        if (isVideo(f)) return "🎬";
        String e = ext(f);
        if (e.equals("apk")) return "📦";
        if (e.equals("zip") || e.equals("rar")
                || e.equals("7z")) return "🗜️";
        if (e.equals("pdf")) return "📕";
        if (e.equals("vcf")) return "👤";
        if (isText(f)) return "📝";
        return "📄";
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
        } catch (Exception e) { a.toast("Open ஆகல மேதாவி 😁"); }
    }

    static String used() {
        StatFs s = new StatFs("/storage/emulated/0");
        long total = s.getTotalBytes(), free = s.getAvailableBytes();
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
        return Arrays.asList("jpg","jpeg","png","gif","webp","bmp").contains(ext(f));
    }

    static boolean isAudio(File f) {
        return Arrays.asList("mp3","m4a","wav","ogg","flac").contains(ext(f));
    }

    static boolean isVideo(File f) {
        return Arrays.asList("mp4","mkv","avi","mov","webm","3gp").contains(ext(f));
    }

    static boolean isText(File f) {
        return Arrays.asList("txt","md","log","json",
            "xml","html","css","js","java","csv")
            .contains(ext(f));
    }
}
