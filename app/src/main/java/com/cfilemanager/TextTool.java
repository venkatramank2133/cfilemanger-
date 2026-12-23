package com.cfilemanager;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class TextTool {
    static EditText editor;
    static String path = "";

    public static void open(MainActivity a, String p) {
        path = p;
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
        Button save = new Button(a);
        save.setText("💾 Save");
        save.setOnClickListener(v -> save(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        top.addView(save);
        root.addView(top);

        editor = new EditText(a);
        editor.setGravity(android.view.Gravity.TOP);
        try {
            FileInputStream in = new FileInputStream(p);
            byte[] buf = new byte[in.available()];
            in.read(buf); in.close();
            editor.setText(new String(buf));
        } catch (Exception e) {
            a.toast("File படிக்கல பாய் 😢");
        }
        root.addView(editor, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);
    }

    static void save(MainActivity a) {
        try {
            FileOutputStream out = new FileOutputStream(path);
            out.write(editor.getText().toString().getBytes());
            out.close();
            a.toast("💾 Save ஆயிடுச்சு பாய்");
        } catch (Exception e) {
            a.toast("Save ஆகல பாய் 😢");
        }
    }

    static boolean openNow() { return editor != null; }

    static void addText(String s) {
        if (editor != null)
            editor.append(s + " ");
    }
}
