package com.cfilemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import androidx.core.content.FileProvider;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    static { System.loadLibrary("cfilemanager"); }
    public native String listFiles(String path);

    TextView title;
    ListView list;
    Button playBtn, pasteBtn, sortBtn;
    EditText search;
    String current = "/storage/emulated/0";
    ArrayList<String> items = new ArrayList<>();
    ArrayList<String> shown = new ArrayList<>();
    int sortMode = 0;
    MediaPlayer player;
    String playingPath = "";
    String clipPath = null;
    boolean clipCut = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        title = new TextView(this);
        title.setTextSize(16);
        title.setPadding(30, 30, 30, 10);
        root.addView(title);

        LinearLayout top = new LinearLayout(this);
        search = new EditText(this);
        search.setHint("🔍 Search");
        search.setSingleLine(true);
        search.setLayoutParams(new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        sortBtn = new Button(this);
        sortBtn.setText("↕ Name");
        sortBtn.setOnClickListener(v -> {
            sortMode = (sortMode + 1) % 3;
            sortBtn.setText(sortMode == 0 ? "↕ Name"
                : sortMode == 1 ? "↕ Size" : "↕ Date");
            show();
        });
        top.addView(search);
        top.addView(sortBtn);
                Button netBtn = new Button(this);
        netBtn.setText("🌐");
        netBtn.setOnClickListener(v -> Server.toggle(this));
        top.addView(netBtn);
                Button vidBtn = new Button(this);
        vidBtn.setText("🎬");
        vidBtn.setOnClickListener(v -> startActivity(
            new Intent(this, Videos.class)));
        top.addView(vidBtn);
                Button usbBtn = new Button(this);
        usbBtn.setText("💾");
        usbBtn.setOnClickListener(v -> showStorages());
        top.addView(usbBtn);
        root.addView(top);

        search.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) { refresh2(); }
            public void beforeTextChanged(CharSequence s,
                int a, int b, int c) {}
            public void onTextChanged(CharSequence s,
                int a, int b, int c) {}
        });

        list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        playBtn = new Button(this);
        playBtn.setText("🎵 No song");
        playBtn.setLayoutParams(new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        playBtn.setOnClickListener(v -> toggleAudio());
        pasteBtn = new Button(this);
        pasteBtn.setText("📋 Paste");
        pasteBtn.setVisibility(View.GONE);
        pasteBtn.setOnClickListener(v -> doPaste());
        bar.addView(playBtn);
        bar.addView(pasteBtn);
        root.addView(bar);
        setContentView(root);

        list.setOnItemClickListener((p, v, pos, id) -> {
            String item = shown.get(pos);
            String name = item.substring(3);
            String path = current + "/" + name;
            String low = name.toLowerCase();
            if (item.startsWith("📁")) {
                current = path;
                search.setText("");
                show();
            }
            else if (isAudio(low)) playAudio(path, name);
            else if (isVideo(low)) playVideo(path);
            else if (isImage(low)) showImage(path);
            else if (low.endsWith(".pdf")) showPdf(path);
            else if (isText(low)) showText(path, name);
            else if (low.endsWith(".apk")) installApk(path);
            else if (low.endsWith(".zip")) unzip(path);
            else toast(name);
        });

        list.setOnItemLongClickListener((p, v, pos, id) -> {
            String name = shown.get(pos).substring(3);
            showMenu(current + "/" + name, name);
            return true;
        });
    }

    String iconFor(String item) {
        if (item.startsWith("📁")) return "📁";
        String n = item.substring(3).toLowerCase();
        if (isAudio(n)) return "🎵";
        if (isVideo(n)) return "🎬";
        if (isImage(n)) return "🖼️";
        if (n.endsWith(".pdf")) return "📕";
        if (n.endsWith(".apk")) return "📦";
        if (n.endsWith(".zip")) return "🗜️";
        if (isText(n)) return "📝";
        return "📄";
    }

    String sizeText(File f) {
        if (f.isDirectory()) {
            String[] k = f.list();
            return (k == null ? 0 : k.length) + " items";
        }
        long s = f.length();
        if (s < 1024) return s + " B";
        if (s < 1024 * 1024)
            return String.format(Locale.US, "%.1f kB", s / 1024.0);
        if (s < 1024L * 1024 * 1024)
            return String.format(Locale.US, "%.2f MB",
                s / 1048576.0);
        return String.format(Locale.US, "%.2f GB",
            s / 1073741824.0);
    }

    void refresh() {
        String q = search.getText().toString().toLowerCase();
        shown.clear();
        for (String it : items)
            if (it.toLowerCase().contains(q)) shown.add(it);

        list.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_2,
                android.R.id.text1, shown) {
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                View v = super.getView(pos, cv, parent);
                String item = shown.get(pos);
                String name = item.substring(3);
                File f = new File(current, name);
                TextView t1 = v.findViewById(android.R.id.text1);
                TextView t2 = v.findViewById(android.R.id.text2);
                t1.setText(iconFor(item) + "  " + name);
                t1.setTextSize(17);
                String date = new SimpleDateFormat(
                    "MMM dd, yyyy", Locale.US)
                    .format(new Date(f.lastModified()));
                t2.setText(sizeText(f) + "   •   " + date);
                return v;
            }
        });
    }
    Bitmap thumbFor(File f, String name) {
        String n = name.toLowerCase();
        try {
            if (isImage(n)) {
                BitmapFactory.Options o =
                    new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(f.getPath(), o);
                int s = 1;
                while (o.outWidth / s > 160
                        || o.outHeight / s > 160) s *= 2;
                o.inJustDecodeBounds = false;
                o.inSampleSize = s;
                return BitmapFactory.decodeFile(f.getPath(), o);
            }
            if (n.endsWith(".apk")) {
                android.content.pm.PackageInfo pi =
                    getPackageManager().getPackageArchiveInfo(
                        f.getPath(), 0);
                if (pi != null) {
                    pi.applicationInfo.sourceDir = f.getPath();
                    pi.applicationInfo.publicSourceDir = f.getPath();
                    android.graphics.drawable.Drawable dr =
                        pi.applicationInfo.loadIcon(
                            getPackageManager());
                    Bitmap bmp = Bitmap.createBitmap(120, 120,
                        Bitmap.Config.ARGB_8888);
                    android.graphics.Canvas cv =
                        new android.graphics.Canvas(bmp);
                    dr.setBounds(0, 0, 120, 120);
                    dr.draw(cv);
                    return bmp;
                }
            }
        } catch (Exception e) {}
        return null;
    }

    void refresh2() {
        String q = search.getText().toString().toLowerCase();
        shown.clear();
        for (String it : items)
            if (it.toLowerCase().contains(q)) shown.add(it);

        list.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, shown) {
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                String item = shown.get(pos);
                String name = item.substring(3);
                File f = new File(current, name);

                LinearLayout row = new LinearLayout(
                    MainActivity.this);
                row.setPadding(24, 18, 24, 18);

                ImageView iv = new ImageView(MainActivity.this);
                int sz = (int) (56 * getResources()
                    .getDisplayMetrics().density);
                iv.setLayoutParams(new LinearLayout.LayoutParams(
                    sz, sz));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Bitmap bmp = thumbFor(f, name);
                if (bmp != null) iv.setImageBitmap(bmp);
                else {
                    TextView em = new TextView(MainActivity.this);
                    em.setText(iconFor(item));
                    em.setTextSize(34);
                    em.setGravity(android.view.Gravity.CENTER);
                    em.setLayoutParams(
                        new LinearLayout.LayoutParams(sz, sz));
                    row.addView(em);
                }
                if (bmp != null) row.addView(iv);

                LinearLayout col = new LinearLayout(
                    MainActivity.this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(28, 0, 0, 0);
                TextView t1 = new TextView(MainActivity.this);
                t1.setText(name);
                t1.setTextSize(17);
                t1.setTextColor(0xFF000000);
                TextView t2 = new TextView(MainActivity.this);
                String date = new SimpleDateFormat(
                    "MMM dd, yyyy", Locale.US)
                    .format(new Date(f.lastModified()));
                t2.setText(sizeText(f) + "   •   " + date);
                t2.setTextSize(13);
                col.addView(t1);
                col.addView(t2);
                row.addView(col);
                return row;
            }
        });
    }

        void showStorages() {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<String> paths = new ArrayList<>();

        labels.add("📱 Internal storage");
        paths.add("/storage/emulated/0");

        try {
            java.io.File[] dirs = getExternalFilesDirs(null);
            for (java.io.File d : dirs) {
                if (d == null) continue;
                String p = d.getAbsolutePath();
                int idx = p.indexOf("/Android");
                if (idx > 0) p = p.substring(0, idx);
                if (!paths.contains(p)) {
                    labels.add("💾 SD / USB: " + p);
                    paths.add(p);
                }
            }
        } catch (Exception e) {}

        try {
            java.io.File[] kids =
                new java.io.File("/storage").listFiles();
            if (kids != null) {
                for (java.io.File k : kids) {
                    String p = k.getAbsolutePath();
                    if (p.endsWith("emulated")
                            || p.endsWith("self")) continue;
                    if (!paths.contains(p) && k.canRead()) {
                        labels.add("🔌 USB / SSD: " + p);
                        paths.add(p);
                    }
                }
            }
        } catch (Exception e) {}

        String[] arr = new String[labels.size()];
        for (int i = 0; i < labels.size(); i++) {
            try {
                android.os.StatFs sf =
                    new android.os.StatFs(paths.get(i));
                long free = sf.getAvailableBytes();
                long total = sf.getTotalBytes();
                arr[i] = labels.get(i) + "\n"
                    + (free / 1073741824) + " GB free / "
                    + (total / 1073741824) + " GB";
            } catch (Exception e) {
                arr[i] = labels.get(i);
            }
        }

        new AlertDialog.Builder(this)
            .setTitle("💾 Storages")
            .setItems(arr, (d, w) -> {
                current = paths.get(w);
                search.setText("");
                show();
            }).show();
    }
    
    void show() {
        
        title.setText("📁 CFileManager\n" + current);
        items.clear();
        for (String line : listFiles(current).split("\n"))
            if (!line.isEmpty()) items.add(line);

        if (sortMode == 1) {
            Collections.sort(items, (a, b) -> Long.compare(
                new File(current, b.substring(3)).length(),
                new File(current, a.substring(3)).length()));
        } else if (sortMode == 2) {
            Collections.sort(items, (a, b) -> Long.compare(
                new File(current, b.substring(3)).lastModified(),
                new File(current, a.substring(3)).lastModified()));
        }
        refresh2();
    }

    boolean isAudio(String n) {
        return n.endsWith(".mp3") || n.endsWith(".m4a")
            || n.endsWith(".wav") || n.endsWith(".ogg")
            || n.endsWith(".flac") || n.endsWith(".aac");
    }
    boolean isVideo(String n) {
        return n.endsWith(".mp4") || n.endsWith(".mkv")
            || n.endsWith(".3gp") || n.endsWith(".webm");
    }
    boolean isImage(String n) {
        return n.endsWith(".jpg") || n.endsWith(".jpeg")
            || n.endsWith(".png") || n.endsWith(".gif")
            || n.endsWith(".webp") || n.endsWith(".bmp");
    }
    boolean isText(String n) {
        return n.endsWith(".txt") || n.endsWith(".java")
            || n.endsWith(".py") || n.endsWith(".xml")
            || n.endsWith(".json") || n.endsWith(".vcf")
            || n.endsWith(".md") || n.endsWith(".html")
            || n.endsWith(".css") || n.endsWith(".js")
            || n.endsWith(".c") || n.endsWith(".cpp")
            || n.endsWith(".gradle") || n.endsWith(".properties")
            || n.endsWith(".log") || n.endsWith(".csv");
    }
    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void showPdf(String path) {
        try {
            ParcelFileDescriptor fd = ParcelFileDescriptor.open(
                new File(path), ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer renderer = new PdfRenderer(fd);
            int[] pageNo = {0};
            Dialog d = new Dialog(this,
                android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            ImageView iv = new ImageView(this);
            iv.setBackgroundColor(0xFFFFFFFF);
            root.addView(iv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            LinearLayout bar = new LinearLayout(this);
            Button prev = new Button(this);
            prev.setText("⬅ Prev");
            TextView info = new TextView(this);
            info.setTextColor(0xFFFFFFFF);
            info.setPadding(20, 20, 20, 20);
            Button next = new Button(this);
            next.setText("Next ➡");
            bar.addView(prev);
            bar.addView(info);
            bar.addView(next);
            root.addView(bar);
            Runnable render = () -> {
                PdfRenderer.Page page = renderer.openPage(pageNo[0]);
                Bitmap bmp = Bitmap.createBitmap(
                    page.getWidth() * 2, page.getHeight() * 2,
                    Bitmap.Config.ARGB_8888);
                bmp.eraseColor(0xFFFFFFFF);
                page.render(bmp, null, null,
                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                page.close();
                iv.setImageBitmap(bmp);
                info.setText((pageNo[0] + 1) + " / "
                    + renderer.getPageCount());
            };
            prev.setOnClickListener(v -> {
                if (pageNo[0] > 0) { pageNo[0]--; render.run(); }
            });
            next.setOnClickListener(v -> {
                if (pageNo[0] < renderer.getPageCount() - 1) {
                    pageNo[0]++; render.run();
                }
            });
            d.setOnDismissListener(x -> {
                try { renderer.close(); fd.close(); }
                catch (Exception e) {}
            });
            d.setContentView(root);
            d.show();
            render.run();
        } catch (Exception e) { toast("PDF open failed"); }
    }

    void showText(String path, String name) {
        new Thread(() -> {
            StringBuilder sb = new StringBuilder();
            try {
                BufferedReader br = new BufferedReader(
                    new FileReader(path));
                String line;
                while ((line = br.readLine()) != null
                        && sb.length() < 200000)
                    sb.append(line).append("\n");
                br.close();
            } catch (Exception e) { sb.append("Cannot read file"); }
            runOnUiThread(() -> {
                Dialog d = new Dialog(this,
                    android.R.style.Theme_Material_Light_NoActionBar_Fullscreen);
                ScrollView sv = new ScrollView(this);
                TextView tv = new TextView(this);
                tv.setText(name + "\n\n" + sb);
                tv.setTextSize(14);
                tv.setPadding(30, 30, 30, 30);
                tv.setTextIsSelectable(true);
                sv.addView(tv);
                d.setContentView(sv);
                d.show();
            });
        }).start();
    }

    void installApk(String path) {
        try {
            Uri uri = FileProvider.getUriForFile(this,
                "com.cfilemanager.provider", new File(path));
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri,
                "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) { toast("Install failed"); }
    }
    void openWith(String path, String mime) {
        try {
            if (mime == null) {
                String ext = "";
                int dot = path.lastIndexOf('.');
                if (dot > 0) ext = path.substring(dot + 1)
                    .toLowerCase();
                mime = android.webkit.MimeTypeMap
                    .getSingleton().getMimeTypeFromExtension(ext);
                if (mime == null) mime = "*/*";
            }
            Uri uri = FileProvider.getUriForFile(this,
                "com.cfilemanager.provider", new File(path));
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, mime);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Open with"));
        } catch (Exception e) {
            toast("Open panna app illa");
        }
    }

    void openAs(String path) {
        String[] types = {"🖼️ Image", "🎬 Video", "🎵 Audio",
            "📝 Text", "📕 PDF", "📄 Any"};
        String[] mimes = {"image/*", "video/*", "audio/*",
            "text/*", "application/pdf", "*/*"};
        new AlertDialog.Builder(this)
            .setTitle("🎭 Open as")
            .setItems(types, (d, w) -> openWith(path, mimes[w]))
            .show();
    }

    void properties(String path, String name) {
        File f = new File(path);
        String date = new SimpleDateFormat(
            "MMM dd, yyyy hh:mm a", Locale.US)
            .format(new Date(f.lastModified()));
        String msg = "Name: " + name
            + "\n\nPath: " + path
            + "\n\nSize: " + sizeText(f)
            + (f.isDirectory() ? ""
                : " (" + f.length() + " bytes)")
            + "\n\nModified: " + date
            + "\n\nType: " + (f.isDirectory()
                ? "Folder" : "File");
        new AlertDialog.Builder(this)
            .setTitle("ℹ️ Properties")
            .setMessage(msg)
            .setPositiveButton("OK", null).show();
    }
    
    void showMenu(String path, String name) {
                String[] opts = {"✏️ Rename", "✂️ Cut", "📄 Copy",
            "🗑️ Delete", "📤 Share", "🗜️ Zip", "📂 Unzip here",
            "↗️ Open with", "🎭 Open as", "ℹ️ Properties"};
        new AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(opts, (d, w) -> {
                if (w == 0) rename(path, name);
                else if (w == 1) setClip(path, true);
                else if (w == 2) setClip(path, false);
                else if (w == 3) confirmDelete(path, name);
                else if (w == 4) share(path);
                else if (w == 5) zip(path, name);
                else if (w == 6) unzip(path);
                else if (w == 7) openWith(path, null);
                else if (w == 8) openAs(path);
                else if (w == 9) properties(path, name);
            }).show();
    }

    void setClip(String path, boolean cut) {
        clipPath = path;
        clipCut = cut;
        pasteBtn.setVisibility(View.VISIBLE);
        toast((cut ? "Cut: " : "Copied: ")
            + new File(path).getName());
    }

    void doPaste() {
        if (clipPath == null) return;
        File src = new File(clipPath);
        File dst = new File(current, src.getName());
        new Thread(() -> {
            boolean ok = copyRec(src, dst);
            if (ok && clipCut) deleteRec(src);
            runOnUiThread(() -> {
                toast(ok ? "Pasted ✅" : "Paste failed");
                clipPath = null;
                pasteBtn.setVisibility(View.GONE);
                show();
            });
        }).start();
    }

    boolean copyRec(File src, File dst) {
        try {
            if (src.isDirectory()) {
                dst.mkdirs();
                File[] kids = src.listFiles();
                if (kids != null)
                    for (File k : kids)
                        copyRec(k, new File(dst, k.getName()));
                return true;
            }
            InputStream in = new FileInputStream(src);
            FileOutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close(); out.close();
            return true;
        } catch (Exception e) { return false; }
    }

    boolean deleteRec(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRec(k);
        }
        return f.delete();
    }

    void confirmDelete(String path, String name) {
        new AlertDialog.Builder(this)
            .setTitle("Delete?")
            .setMessage(name)
            .setPositiveButton("Delete", (d, w) -> {
                deleteRec(new File(path));
                toast("Deleted 🗑️");
                show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    void rename(String path, String name) {
        EditText et = new EditText(this);
        et.setText(name);
        new AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(et)
            .setPositiveButton("OK", (d, w) -> {
                File dst = new File(current,
                    et.getText().toString().trim());
                toast(new File(path).renameTo(dst)
                    ? "Renamed ✅" : "Failed");
                show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    void share(String path) {
        try {
            Uri uri = FileProvider.getUriForFile(this,
                "com.cfilemanager.provider", new File(path));
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Share"));
        } catch (Exception e) { toast("Share failed"); }
    }

    void zip(String path, String name) {
        toast("Zipping...");
        new Thread(() -> {
            try {
                File src = new File(path);
                File out = new File(current, name + ".zip");
                ZipOutputStream zos = new ZipOutputStream(
                    new FileOutputStream(out));
                zipRec(src, src.getName(), zos);
                zos.close();
                runOnUiThread(() -> { toast("Zip ready ✅"); show(); });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Zip failed"));
            }
        }).start();
    }

    void zipRec(File f, String entry, ZipOutputStream zos)
            throws Exception {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null)
                for (File k : kids)
                    zipRec(k, entry + "/" + k.getName(), zos);
            return;
        }
        zos.putNextEntry(new ZipEntry(entry));
        InputStream in = new FileInputStream(f);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
        in.close();
        zos.closeEntry();
    }

    void unzip(String path) {
        if (!path.toLowerCase().endsWith(".zip")) {
            toast("Not a zip file");
            return;
        }
        toast("Unzipping...");
        new Thread(() -> {
            try {
                ZipInputStream zis = new ZipInputStream(
                    new FileInputStream(path));
                ZipEntry e;
                byte[] buf = new byte[8192];
                while ((e = zis.getNextEntry()) != null) {
                    File out = new File(current, e.getName());
                    if (e.isDirectory()) { out.mkdirs(); continue; }
                    out.getParentFile().mkdirs();
                    FileOutputStream fos = new FileOutputStream(out);
                    int n;
                    while ((n = zis.read(buf)) > 0)
                        fos.write(buf, 0, n);
                    fos.close();
                }
                zis.close();
                runOnUiThread(() -> { toast("Unzipped ✅"); show(); });
            } catch (Exception ex) {
                runOnUiThread(() -> toast("Unzip failed"));
            }
        }).start();
    }

    void showImage(String path) {
        Dialog d = new Dialog(this,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(BitmapFactory.decodeFile(path));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setOnClickListener(v -> d.dismiss());
        d.setContentView(iv);
        d.show();
    }

    void playAudio(String path, String name) {
        try {
            if (path.equals(playingPath) && player != null) {
                toggleAudio(); return;
            }
            if (player != null) player.release();
            player = new MediaPlayer();
            player.setDataSource(path);
            player.prepare();
            player.start();
            playingPath = path;
            playBtn.setText("⏸ " + name);
        } catch (Exception e) { toast("Cannot play"); }
    }

    void toggleAudio() {
        if (player == null) return;
        if (player.isPlaying()) {
            player.pause();
            playBtn.setText("▶ " + new File(playingPath).getName());
        } else {
            player.start();
            playBtn.setText("⏸ " + new File(playingPath).getName());
        }
    }

    void playVideo(String path) {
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

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= 30
                && !Environment.isExternalStorageManager()) {
            startActivity(new Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        } else show();
    }

        @Override
    public void onBackPressed() {
        if (current.equals("/")) {
           current = "/storage/emulated/0";
            search.setText("");
            show();
            return;
        }
        File parent = new File(current).getParentFile();
          if (parent != null && !current.equals("/storage/emulated/0")) {
            current = parent.getAbsolutePath();
            search.setText("");
            show();
        } else super.onBackPressed();
    }
}
