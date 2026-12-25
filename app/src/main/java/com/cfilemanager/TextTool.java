package com.cfilemanager;

import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;

public class TextTool {

    static EditText curEdit = null;
    static String curPath = null;

    static void open(MainActivity a, String path) {
        String text = "";
        try {
            BufferedReader r = new BufferedReader(
                new InputStreamReader(
                    new FileInputStream(path), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null)
                sb.append(line).append("\n");
            r.close();
            text = sb.toString();
        } catch (Exception e) {
            a.toast("திறக்க முடியல மேதாவி 😢");
            return;
        }

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(a);
        Button back = btn(a, "⬅️");
        Button save = btn(a, "💾 Save");
        Button findBtn = btn(a, "🔍 Find");
        bar.addView(back, w(1));
        bar.addView(save, w(1));
        bar.addView(findBtn, w(1));
        root.addView(bar);

        LinearLayout findRow = new LinearLayout(a);
        findRow.setOrientation(LinearLayout.VERTICAL);
        findRow.setVisibility(View.GONE);
        EditText findIn = new EditText(a);
        findIn.setHint("Find 🔍");
        findIn.setSingleLine(true);
        EditText repIn = new EditText(a);
        repIn.setHint("Replace ✏️");
        repIn.setSingleLine(true);
        LinearLayout btnRow = new LinearLayout(a);
        Button next = btn(a, "➡️ Next");
        Button rep = btn(a, "Replace");
        Button repAll = btn(a, "Replace All");
        btnRow.addView(next, w(1));
        btnRow.addView(rep, w(1));
        btnRow.addView(repAll, w(1));
        findRow.addView(findIn);
        findRow.addView(repIn);
        findRow.addView(btnRow);
        root.addView(findRow);

        ScrollView sv = new ScrollView(a);
        HorizontalScrollView hsv =
            new HorizontalScrollView(a);
        LinearLayout editRow = new LinearLayout(a);
        TextView nums = new TextView(a);
        nums.setTextSize(14);
        nums.setTypeface(Typeface.MONOSPACE);
        nums.setTextColor(Color.GRAY);
        nums.setGravity(Gravity.RIGHT);
        nums.setPadding(10, 20, 15, 20);
        EditText edit = new EditText(a);
        edit.setText(text);
        edit.setTextSize(14);
        edit.setTypeface(Typeface.MONOSPACE);
        edit.setGravity(Gravity.TOP);
        edit.setPadding(15, 20, 15, 20);
        edit.setBackgroundColor(Color.TRANSPARENT);
        edit.setHorizontallyScrolling(true);
        edit.setSingleLine(false);
        edit.setMinWidth(5000);
        editRow.addView(nums);
        editRow.addView(edit,
            new LinearLayout.LayoutParams(-2, -2));
        hsv.addView(editRow);
        sv.addView(hsv);
        root.addView(sv,
            new LinearLayout.LayoutParams(-1, 0, 1));
        curEdit = edit;
        curPath = path;
        a.setContentView(root);

        Runnable updateNums = () -> {
            int count = 1;
            String s = edit.getText().toString();
            for (int i = 0; i < s.length(); i++)
                if (s.charAt(i) == '\n') count++;
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= count; i++)
                sb.append(i).append("\n");
            nums.setText(sb.toString());
        };
        updateNums.run();
        edit.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) {
                updateNums.run();
            }
            public void beforeTextChanged(CharSequence s,
                int a1, int b, int c) {}
            public void onTextChanged(CharSequence s,
                int a1, int b, int c) {}
        });

        back.setOnClickListener(v -> a.onBackPressed());
        findBtn.setOnClickListener(v ->
            findRow.setVisibility(
                findRow.getVisibility() == View.GONE
                    ? View.VISIBLE : View.GONE));

        save.setOnClickListener(v -> save(a));

        next.setOnClickListener(v ->
            findNext(a, edit, findIn.getText().toString()));

        rep.setOnClickListener(v -> {
            String f = findIn.getText().toString();
            if (f.isEmpty()) return;
            int s = edit.getSelectionStart();
            int e = edit.getSelectionEnd();
            String sel = (s >= 0 && e > s)
                ? edit.getText().subSequence(s, e).toString() : "";
            if (sel.equals(f)) {
                edit.getText().replace(s, e,
                    repIn.getText().toString());
                edit.setSelection(s
                    + repIn.getText().length());
            }
            findNext(a, edit, f);
        });

        repAll.setOnClickListener(v -> {
            String f = findIn.getText().toString();
            if (f.isEmpty()) return;
            String s = edit.getText().toString();
            int count = s.split(
                java.util.regex.Pattern.quote(f), -1).length - 1;
            edit.setText(s.replace(f,
                repIn.getText().toString()));
            a.toast("✅ " + count + " replace ஆச்சு மேதாவி");
        });
    }

    static boolean openNow() {
        return curEdit != null && curEdit.isShown();
    }

    static void addText(String s) {
        if (curEdit == null) return;
        int pos = Math.max(curEdit.getSelectionStart(), 0);
        curEdit.getText().insert(pos, s + " ");
        curEdit.setSelection(pos + s.length() + 1);
    }

    static void save(MainActivity a) {
        if (curEdit == null || curPath == null) return;
        try {
            OutputStreamWriter wr = new OutputStreamWriter(
                new FileOutputStream(curPath), "UTF-8");
            wr.write(curEdit.getText().toString());
            wr.close();
            a.toast("💾 Save ஆச்சு மேதாவி");
        } catch (Exception e) {
            a.toast("Save fail மேதாவி 😢");
        }
    }

    static void findNext(MainActivity a,
            EditText edit, String f) {
        if (f.isEmpty()) return;
        String s = edit.getText().toString();
        int from = Math.max(edit.getSelectionEnd(), 0);
        int i = s.indexOf(f, from);
        if (i < 0) i = s.indexOf(f);
        if (i < 0) {
            a.toast("கிடைக்கல மேதாவி 😢");
            return;
        }
        edit.requestFocus();
        edit.setSelection(i, i + f.length());
    }

    static Button btn(MainActivity a, String t) {
        Button b = new Button(a);
        b.setText(t);
        b.setAllCaps(false);
        return b;
    }

    static LinearLayout.LayoutParams w(int weight) {
        return new LinearLayout.LayoutParams(0, -2, weight);
    }
}
