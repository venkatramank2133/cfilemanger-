package com.cfilemanager;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class AppsTool {
    static List<ApplicationInfo> apps = new ArrayList<>();

    public static void open(MainActivity a) {
        PackageManager pm = a.getPackageManager();
        apps.clear();
        for (ApplicationInfo info : pm.getInstalledApplications(0)) {
            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) == 0)
                apps.add(info);
        }
        apps.sort((x, y) -> pm.getApplicationLabel(x).toString()
            .compareToIgnoreCase(
                pm.getApplicationLabel(y).toString()));

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> a.recreate());
        TextView title = new TextView(a);
        title.setText("📦 Apps (" + apps.size() + ")");
        title.setTextSize(17);
        title.setPadding(20, 25, 20, 25);
        Button mic = new Button(a);
        mic.setText("🎤");
        mic.setOnClickListener(v -> VoiceTool.listen(a));
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        top.addView(mic);
        root.addView(top);

        List<String> names = new ArrayList<>();
        int n = 1;
        for (ApplicationInfo info : apps)
            names.add((n++) + ". 📦 "
                + pm.getApplicationLabel(info));

        ListView list = new ListView(a);
        list.setAdapter(new ArrayAdapter<>(a,
            android.R.layout.simple_list_item_1, names));
        list.setOnItemClickListener((p, v, pos, id) -> {
            Intent i = pm.getLaunchIntentForPackage(
                apps.get(pos).packageName);
            if (i != null) a.startActivity(i);
            else a.toast("Open ஆகல பாய் 😢");
        });
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            menu(a, apps.get(pos));
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);
    }

    static void menu(MainActivity a, ApplicationInfo info) {
        PackageManager pm = a.getPackageManager();
        String name = pm.getApplicationLabel(info).toString();
        String[] opts = {"💾 Backup APK", "↗️ Share APK",
            "ℹ️ App info", "🗑️ Uninstall"};
        new AlertDialog.Builder(a)
            .setTitle(name)
            .setItems(opts, (d, w) -> {
                File apk = new File(info.sourceDir);
                if (w == 0) backup(a, apk, name);
                else if (w == 1) ShareTool.share(a, apk);
                else if (w == 2) {
                    Intent i = new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + info.packageName));
                    a.startActivity(i);
                } else {
                    Intent i = new Intent(Intent.ACTION_DELETE,
                        Uri.parse("package:" + info.packageName));
                    a.startActivity(i);
                }
            }).show();
    }

    static void backup(MainActivity a, File apk, String name) {
        File dir = new File("/storage/emulated/0/Download/CFileManager");
        dir.mkdirs();
        File dst = new File(dir, name + ".apk");
        new Thread(() -> {
            boolean ok = CopyPasteTool.copyFile(apk, dst);
            a.runOnUiThread(() -> a.toast(ok
                ? "✅ Backup: Download/CFileManager"
                : "Backup ஆகல 😢"));
        }).start();
    }
}
