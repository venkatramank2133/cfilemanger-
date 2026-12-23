package com.cfilemanager;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class UsbTool {
    static Uri tree;
    static List<String> stack = new ArrayList<>();
    static List<String[]> shown = new ArrayList<>();

    public static void open(MainActivity a) {
        if (tree == null && !a.getContentResolver()
                .getPersistedUriPermissions().isEmpty())
            tree = a.getContentResolver()
                .getPersistedUriPermissions().get(0).getUri();

        if (tree == null) {
            a.toast("USB select பண்ணி Allow குடுங்க 🔑");
            a.startActivityForResult(new Intent(
                Intent.ACTION_OPEN_DOCUMENT_TREE), 77);
            return;
        }
        stack.clear();
        stack.add(DocumentsContract.getTreeDocumentId(tree));
        show(a);
    }

    static void result(MainActivity a, int req, int res, Intent d) {
        if (req != 77 || res != -1 || d == null) return;
        tree = d.getData();
        a.getContentResolver().takePersistableUriPermission(tree,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        stack.clear();
        stack.add(DocumentsContract.getTreeDocumentId(tree));
        show(a);
    }

    static void show(MainActivity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(a);
        Button back = new Button(a);
        back.setText("⬅");
        back.setOnClickListener(v -> {
            if (stack.size() > 1) {
                stack.remove(stack.size() - 1);
                show(a);
            } else a.recreate();
        });
        TextView title = new TextView(a);
        title.setText("🔌 USB / Memory card");
        title.setTextSize(17);
        title.setPadding(20, 25, 20, 25);
        top.addView(back);
        top.addView(title, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(top);

        ListView list = new ListView(a);
        root.addView(list, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        a.setContentView(root);

        new Thread(() -> {
            shown = children(a, stack.get(stack.size() - 1));
            List<String> names = new ArrayList<>();
            int n = 1;
            for (String[] f : shown)
                names.add((n++) + ". "
                    + (isDir(f) ? "📁 " : "📄 ") + f[1]);
            a.runOnUiThread(() -> {
                title.setText("🔌 USB (" + shown.size() + ")");
                list.setAdapter(new ArrayAdapter<>(a,
                    android.R.layout.simple_list_item_1, names));
                list.setOnItemClickListener((p, v, pos, id) -> {
                    String[] f = shown.get(pos);
                    if (isDir(f)) {
                        stack.add(f[0]);
                        show(a);
                    } else openFile(a, f);
                });
            });
        }).start();
    }

    static boolean isDir(String[] f) {
        return DocumentsContract.Document.MIME_TYPE_DIR
            .equals(f[2]);
    }

    static List<String[]> children(MainActivity a, String docId) {
        List<String[]> out = new ArrayList<>();
        Uri uri = DocumentsContract
            .buildChildDocumentsUriUsingTree(tree, docId);
        try (Cursor c = a.getContentResolver().query(uri,
                new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE},
                null, null, null)) {
            while (c != null && c.moveToNext())
                out.add(new String[]{
                    c.getString(0), c.getString(1), c.getString(2)});
        } catch (Exception e) {
            a.runOnUiThread(() -> a.toast("Read ஆகல: " + e));
        }
        out.sort((x, y) -> isDir(x) == isDir(y)
            ? x[1].compareToIgnoreCase(y[1])
            : isDir(x) ? -1 : 1);
        return out;
    }

    static void openFile(MainActivity a, String[] f) {
        try {
            Uri uri = DocumentsContract
                .buildDocumentUriUsingTree(tree, f[0]);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, f[2]);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(i);
        } catch (Exception e) {
            a.toast("Open ஆகல மேதாவி 😁");
        }
    }
}
