package com.cfilemanager;

import android.graphics.BitmapFactory;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;

public class ImageTool {
    static int index = -1;

    public static void open(MainActivity a, String p) {
        index = -1;
        for (int i = 0; i < CategoryTool.imageList.size(); i++)
            if (CategoryTool.imageList.get(i).getPath().equals(p))
                index = i;

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> a.recreate());
        TextView title = new TextView(a);
        title.setText(new File(p).getName());
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        ImageView iv = new ImageView(a);
        iv.setImageBitmap(BitmapFactory.decodeFile(p));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(iv, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(a);
        Button prev = new Button(a);
        prev.setText("⬅ Prev photo");
        prev.setOnClickListener(v -> move(a, -1));
        Button next = new Button(a);
        next.setText("Next photo ➡");
        next.setOnClickListener(v -> move(a, 1));
        bar.addView(prev, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(next, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(bar);
        a.setContentView(root);
    }

    static void move(MainActivity a, int step) {
        int j = index + step;
        if (j < 0 || j >= CategoryTool.imageList.size()) {
            a.toast("இனி photo இல்ல பாய் 😁"); return;
        }
        open(a, CategoryTool.imageList.get(j).getPath());
    }
}
