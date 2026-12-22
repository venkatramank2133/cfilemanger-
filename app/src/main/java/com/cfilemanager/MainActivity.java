package com.cfilemanager;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static { System.loadLibrary("cfilemanager"); }
    public native String listFiles(String path);

    TextView title;
    ListView list;
    String current = "/storage/emulated/0";
    ArrayList<String> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        title = new TextView(this);
        title.setTextSize(16);
        title.setPadding(30, 30, 30, 30);
        root.addView(title);

        list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);

        list.setOnItemClickListener((parent, view, pos, id) -> {
            String item = items.get(pos);
            String name = item.substring(3);
            if (item.startsWith("📁")) {
                current = current + "/" + name;
                show();
            } else {
                Toast.makeText(this, name, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= 30
                && !Environment.isExternalStorageManager()) {
            Intent i = new Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } else {
            show();
        }
    }

    void show() {
        title.setText("📁 CFileManager\n" + current);
        items.clear();
        String result = listFiles(current);
        for (String line : result.split("\n")) {
            if (!line.isEmpty()) items.add(line);
        }
        list.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_list_item_1, items));
    }

    @Override
    public void onBackPressed() {
        File parent = new File(current).getParentFile();
        if (parent != null && current.length() > 19) {
            current = parent.getAbsolutePath();
            show();
        } else {
            super.onBackPressed();
        }
    }
}
