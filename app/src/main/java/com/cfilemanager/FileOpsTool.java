package com.cfilemanager;

import android.app.AlertDialog;
import android.widget.EditText;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FileOpsTool {

    static void rename(MainActivity a, File f) {
        EditText et = new EditText(a);
        et.setText(f.getName());
        new AlertDialog.Builder(a)
            .setTitle("✏️ Rename")
            .setView(et)
            .setPositiveButton("OK", (d, w) -> {
                File dst = new File(f.getParent(),
                    et.getText().toString());
                a.toast(f.renameTo(dst) ? "✅ மாறிடுச்சு" : "மாறல 😢");
                FolderTool.open(a, a.current);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    static void delete(MainActivity a, File f) {
        new AlertDialog.Builder(a)
            .setTitle("🗑️ Delete?")
            .setMessage(f.getName())
            .setPositiveButton("Delete", (d, w) -> {
                CopyPasteTool.deleteAll(f);
                a.toast("🗑️ Delete ஆயிடுச்சு");
                FolderTool.open(a, a.current);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    static void details(MainActivity a, File f) {
        String date = new SimpleDateFormat("dd-MM-yyyy hh:mm a",
            Locale.ENGLISH).format(new Date(f.lastModified()));
        new AlertDialog.Builder(a)
            .setTitle("ℹ️ " + f.getName())
            .setMessage("Path: " + f.getPath()
                + "\nSize: " + size(f.length())
                + "\nDate: " + date)
            .setPositiveButton("OK", null)
            .show();
    }

    static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return (b / 1024) + " KB";
        if (b < 1024L * 1024 * 1024)
            return (b / (1024 * 1024)) + " MB";
        return String.format(Locale.ENGLISH, "%.2f GB",
            b / (1024.0 * 1024 * 1024));
    }
}
