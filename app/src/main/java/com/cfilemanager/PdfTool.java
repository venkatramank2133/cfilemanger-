package com.cfilemanager;

import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

public class PdfTool {
    static PdfRenderer renderer;
    static int page = 0;
    static ImageView iv;
    static TextView title;

    public static void open(MainActivity a, String p) {
        try {
            close();
            renderer = new PdfRenderer(ParcelFileDescriptor.open(
                new File(p), ParcelFileDescriptor.MODE_READ_ONLY));
            page = 0;
        } catch (Exception e) {
            a.toast("PDF திறக்கல பாய் 😢"); return;
        }

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> { close(); a.recreate(); });
        title = new TextView(a);
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(iv, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(a);
        Button prev = new Button(a);
        prev.setText("⬅ Back page");
        prev.setOnClickListener(v -> go(a, page - 1));
        Button next = new Button(a);
        next.setText("Next page ➡");
        next.setOnClickListener(v -> go(a, page + 1));
        bar.addView(prev, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(next, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(bar);

        a.setContentView(root);
        go(a, 0);
    }

    static void go(MainActivity a, int n) {
        if (renderer == null) return;
        if (n < 0 || n >= renderer.getPageCount()) {
            a.toast("Page இல்ல பாய் 😁"); return;
        }
        page = n;
        PdfRenderer.Page pg = renderer.openPage(page);
        Bitmap bmp = Bitmap.createBitmap(pg.getWidth() * 2,
            pg.getHeight() * 2, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(0xFFFFFFFF);
        pg.render(bmp, null, null,
            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        pg.close();
        iv.setImageBitmap(bmp);
        title.setText("📄 Page " + (page + 1)
            + " / " + renderer.getPageCount());
    }

    static void close() {
        if (renderer != null) renderer.close();
        renderer = null;
    }
}
