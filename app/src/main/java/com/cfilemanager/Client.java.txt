package com.cfilemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Client {
    static Socket sock;
    static BufferedReader in;
    static PrintWriter out;
    static String cwd = "/";

    public static void show(Activity a) {
        LinearLayout lay = new LinearLayout(a);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(50, 20, 50, 20);

        EditText host = field(a, "Host  (eg: 192.168.240.159)");
        EditText port = field(a, "Port");
        port.setText("2948");
        EditText user = field(a, "Username");
        user.setText("pc");
        EditText pass = field(a, "Password (6 number)");
        pass.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        lay.addView(host);
        lay.addView(port);
        lay.addView(user);
        lay.addView(pass);

        AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle("Connect to FTP")
                .setView(lay)
                .setPositiveButton("CONNECT", null)
                .setNegativeButton("CANCEL", null)
                .create();

        Runnable go = () -> {
            String h = host.getText().toString().trim()
                    .replace("ftp://", "").split(":")[0].split("/")[0];
            int p = 2948;
            try { p = Integer.parseInt(port.getText().toString().trim()); }
            catch (Exception ignored) {}
            dialog.dismiss();
            connect(a, h, p,
                    user.getText().toString().trim(),
                    pass.getText().toString().trim());
        };

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> go.run()));

        pass.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable s) {
                if (s.length() == 6 && host.getText().length() > 0) go.run();
            }
        });

        dialog.show();
    }

    static EditText field(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setSingleLine(true);
        return e;
    }

    static void connect(Activity a, String host, int port, String user, String pass) {
        if (host.isEmpty()) {
            toast(a, "Host IP type pannunga");
            return;
        }
        toast(a, "Connecting...");
        new Thread(() -> {
            try {
                sock = new Socket(host, port);
                sock.setSoTimeout(15000);
                in = new BufferedReader(new InputStreamReader(sock.getInputStream(), "UTF-8"));
                out = new PrintWriter(new OutputStreamWriter(sock.getOutputStream(), "UTF-8"), true);
                readReply();
                send("USER " + user);
                String r = send("PASS " + pass);
                if (!r.startsWith("230")) {
                    toast(a, "Wrong username / password");
                    return;
                }
                send("TYPE I");
                cwd = "/";
                list(a);
            } catch (Exception e) {
                toast(a, "Connect failed: " + e.getMessage());
            }
        }).start();
    }

    static void list(Activity a) {
        new Thread(() -> {
            try {
                Socket data = pasv();
                sendOnly("LIST");
                List<String> names = new ArrayList<>();
                List<Boolean> dirs = new ArrayList<>();
                BufferedReader din = new BufferedReader(
                        new InputStreamReader(data.getInputStream(), "UTF-8"));
                String line;
                while ((line = din.readLine()) != null) {
                    String[] parts = line.split("\\s+", 9);
                    if (parts.length == 9) {
                        dirs.add(line.startsWith("d"));
                        names.add(parts[8]);
                    }
                }
                data.close();
                readReply();
                a.runOnUiThread(() -> showList(a, names, dirs));
            } catch (Exception e) {
                toast(a, "List failed: " + e.getMessage());
            }
        }).start();
    }

    static void showList(Activity a, List<String> names, List<Boolean> dirs) {
        boolean[] checked = new boolean[names.size()];

        LinearLayout lay = new LinearLayout(a);
        lay.setOrientation(LinearLayout.VERTICAL);

        ListView lv = new ListView(a);
        lay.addView(lv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout btnRow = new LinearLayout(a);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button downloadBtn = new Button(a);
        downloadBtn.setText("⬇ PASTE HERE (0)");
        btnRow.addView(downloadBtn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button uploadBtn = new Button(a);
        uploadBtn.setText("⬆ PASTE THERE");
        btnRow.addView(uploadBtn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        lay.addView(btnRow);

        AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle("📋 Copy mark pannunga\n" + cwd)
                .setView(lay)
                .setPositiveButton("CLOSE", null)
                .create();

        List<String> items = new ArrayList<>();
        if (!cwd.equals("/")) items.add("⬆ ..");
        items.addAll(names);

        lv.setAdapter(new ArrayAdapter<String>(a,
                android.R.layout.simple_list_item_1, items) {
            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(20, 25, 20, 25);

                int i = cwd.equals("/") ? pos : pos - 1;
                boolean isUp = !cwd.equals("/") && pos == 0;

                if (!isUp && !dirs.get(i)) {
                    CheckBox cb = new CheckBox(a);
                    cb.setChecked(checked[i]);
                    cb.setOnCheckedChangeListener((b, isChecked) -> {
                        checked[i] = isChecked;
                        int count = 0;
                        for (boolean c : checked) if (c) count++;
                        downloadBtn.setText("⬇ PASTE HERE (" + count + ")");
                    });
                    row.addView(cb);
                }

                TextView tv = new TextView(a);
                tv.setTextSize(16);
                tv.setText(isUp ? "⬆ .."
                        : (dirs.get(i) ? "📁 " : "📄 ") + names.get(i));
                row.addView(tv);
                return row;
            }
        });

        lv.setOnItemClickListener((parent, view, pos, id) -> {
            if (!cwd.equals("/") && pos == 0) {
                cwd = parent(cwd);
                dialog.dismiss();
                cwdCmd(a);
                return;
            }
            int i = cwd.equals("/") ? pos : pos - 1;
            if (dirs.get(i)) {
                cwd = cwd.equals("/") ? "/" + names.get(i)
                        : cwd + "/" + names.get(i);
                dialog.dismiss();
                cwdCmd(a);
            }
        });

        downloadBtn.setOnClickListener(v -> {
            List<String> selected = new ArrayList<>();
            for (int i = 0; i < names.size(); i++)
                if (checked[i]) selected.add(names.get(i));
            if (selected.isEmpty()) {
                toast(a, "First copy mark pannunga ☑️");
                return;
            }
            dialog.dismiss();
            downloadAll(a, selected);
        });

        uploadBtn.setOnClickListener(v -> {
            dialog.dismiss();
            showLocal(a, new File("/storage/emulated/0"));
        });

        dialog.show();
    }

    static void showLocal(Activity a, File dir) {
        File[] arr = dir.listFiles();
        List<File> files = new ArrayList<>();
        if (arr != null) {
            Arrays.sort(arr, (x, y) -> {
                if (x.isDirectory() != y.isDirectory())
                    return x.isDirectory() ? -1 : 1;
                return x.getName().compareToIgnoreCase(y.getName());
            });
            for (File f : arr) if (!f.getName().startsWith(".")) files.add(f);
        }
        boolean[] checked = new boolean[files.size()];

        LinearLayout lay = new LinearLayout(a);
        lay.setOrientation(LinearLayout.VERTICAL);

        ListView lv = new ListView(a);
        lay.addView(lv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        Button pasteBtn = new Button(a);
        pasteBtn.setText("⬆ PASTE THERE (0)");
        lay.addView(pasteBtn);

        AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle("📋 Indha phone copy mark\n" + dir.getAbsolutePath())
                .setView(lay)
                .setPositiveButton("BACK", (d, w) -> list(a))
                .create();

        List<String> items = new ArrayList<>();
        if (!dir.getAbsolutePath().equals("/storage"))
            items.add("⬆ ..");
        for (File f : files) items.add(f.getName());

        lv.setAdapter(new ArrayAdapter<String>(a,
                android.R.layout.simple_list_item_1, items) {
            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(20, 25, 20, 25);

                boolean isUp = pos == 0
                        && !dir.getAbsolutePath().equals("/storage");
                int i = isUp ? -1 : (dir.getAbsolutePath().equals("/storage")
                        ? pos : pos - 1);

                if (!isUp && !files.get(i).isDirectory()) {
                    CheckBox cb = new CheckBox(a);
                    cb.setChecked(checked[i]);
                    cb.setOnCheckedChangeListener((b, isChecked) -> {
                        checked[i] = isChecked;
                        int count = 0;
                        for (boolean c : checked) if (c) count++;
                        pasteBtn.setText("⬆ PASTE THERE (" + count + ")");
                    });
                    row.addView(cb);
                }

                TextView tv = new TextView(a);
                tv.setTextSize(16);
                tv.setText(isUp ? "⬆ .."
                        : (files.get(i).isDirectory() ? "📁 " : "📄 ")
                        + files.get(i).getName());
                row.addView(tv);
                return row;
            }
        });

        lv.setOnItemClickListener((parent, view, pos, id) -> {
            boolean isUp = pos == 0
                    && !dir.getAbsolutePath().equals("/storage");
            if (isUp) {
                dialog.dismiss();
                showLocal(a, dir.getParentFile());
                return;
            }
            int i = dir.getAbsolutePath().equals("/storage") ? pos : pos - 1;
            if (files.get(i).isDirectory()) {
                dialog.dismiss();
                showLocal(a, files.get(i));
            }
        });

        pasteBtn.setOnClickListener(v -> {
            List<File> selected = new ArrayList<>();
            for (int i = 0; i < files.size(); i++)
                if (checked[i]) selected.add(files.get(i));
            if (selected.isEmpty()) {
                toast(a, "First copy mark pannunga ☑️");
                return;
            }
            dialog.dismiss();
            uploadAll(a, selected);
        });

        dialog.show();
    }

    static void cwdCmd(Activity a) {
        new Thread(() -> {
            try {
                send("CWD " + cwd);
                list(a);
            } catch (Exception e) {
                toast(a, e.getMessage());
            }
        }).start();
    }

    static void downloadAll(Activity a, List<String> selected) {
        new Thread(() -> {
            int done = 0;
            for (String name : selected) {
                try {
                    toast(a, "Paste here " + (done + 1) + "/" + selected.size()
                            + " : " + name);
                    Socket data = pasv();
                    sendOnly("RETR " + name);
                    File dir = new File("/storage/emulated/0/Download/CFileManager");
                    dir.mkdirs();
                    try (InputStream di = data.getInputStream();
                         OutputStream fo = new FileOutputStream(new File(dir, name))) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = di.read(buf)) > 0) fo.write(buf, 0, n);
                    }
                    data.close();
                    readReply();
                    done++;
                } catch (Exception e) {
                    toast(a, "Failed: " + name);
                }
            }
            toast(a, done + " file(s) paste aachu: Download/CFileManager");
            list(a);
        }).start();
    }

    static void uploadAll(Activity a, List<File> selected) {
        new Thread(() -> {
            int done = 0;
            for (File f : selected) {
                try {
                    toast(a, "Paste there " + (done + 1) + "/" + selected.size()
                            + " : " + f.getName());
                    Socket data = pasv();
                    sendOnly("STOR " + f.getName());
                    try (InputStream fi = new FileInputStream(f);
                         OutputStream o = data.getOutputStream()) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = fi.read(buf)) > 0) o.write(buf, 0, n);
                    }
                    data.close();
                    readReply();
                    done++;
                } catch (Exception e) {
                    toast(a, "Failed: " + f.getName());
                }
            }
            toast(a, done + " file(s) andha phone-la paste aachu ✅");
            list(a);
        }).start();
    }

    static Socket pasv() throws Exception {
        String r = send("PASV");
        int s = r.indexOf('('), e = r.indexOf(')');
        String[] p = r.substring(s + 1, e).split(",");
        String ip = p[0] + "." + p[1] + "." + p[2] + "." + p[3];
        int port = Integer.parseInt(p[4]) * 256 + Integer.parseInt(p[5]);
        return new Socket(ip, port);
    }

    static void sendOnly(String cmd) throws Exception {
        out.println(cmd);
        readReply();
    }

    static String send(String cmd) throws Exception {
        out.println(cmd);
        return readReply();
    }

    static String readReply() throws Exception {
        String line = in.readLine();
        if (line == null) return "";
        if (line.length() > 3 && line.charAt(3) == '-') {
            String code = line.substring(0, 3);
            String l;
            while ((l = in.readLine()) != null) {
                if (l.startsWith(code + " ")) return l;
            }
        }
        return line;
    }

    static String parent(String p) {
        int i = p.lastIndexOf('/');
        return i <= 0 ? "/" : p.substring(0, i);
    }

    static void toast(Activity a, String msg) {
        a.runOnUiThread(() -> Toast.makeText(a, msg, Toast.LENGTH_LONG).show());
    }
}
