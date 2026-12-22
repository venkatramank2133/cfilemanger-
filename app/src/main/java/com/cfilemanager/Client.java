package com.cfilemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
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
        EditText pass = field(a, "Password");

        lay.addView(host);
        lay.addView(port);
        lay.addView(user);
        lay.addView(pass);

        new AlertDialog.Builder(a)
                .setTitle("Connect to FTP")
                .setView(lay)
                .setPositiveButton("CONNECT", (d, w) -> {
                    String h = host.getText().toString().trim()
                            .replace("ftp://", "").split(":")[0].split("/")[0];
                    int p = 2948;
                    try { p = Integer.parseInt(port.getText().toString().trim()); }
                    catch (Exception ignored) {}
                    connect(a, h, p,
                            user.getText().toString().trim(),
                            pass.getText().toString().trim());
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    static EditText field(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setSingleLine(true);
        return e;
    }

    static void connect(Activity a, String host, int port, String user, String pass) {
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

                a.runOnUiThread(() -> {
                    List<String> items = new ArrayList<>();
                    if (!cwd.equals("/")) items.add("⬆ ..");
                    for (int i = 0; i < names.size(); i++)
                        items.add((dirs.get(i) ? "📁 " : "📄 ") + names.get(i));

                    new AlertDialog.Builder(a)
                            .setTitle(cwd)
                            .setItems(items.toArray(new String[0]), (d, which) -> {
                                if (!cwd.equals("/") && which == 0) {
                                    cwd = parent(cwd);
                                    cwdCmd(a);
                                    return;
                                }
                                int i = cwd.equals("/") ? which : which - 1;
                                if (dirs.get(i)) {
                                    cwd = cwd.equals("/") ? "/" + names.get(i)
                                            : cwd + "/" + names.get(i);
                                    cwdCmd(a);
                                } else {
                                    download(a, names.get(i));
                                }
                            })
                            .setPositiveButton("CLOSE", null)
                            .show();
                });
            } catch (Exception e) {
                toast(a, "List failed: " + e.getMessage());
            }
        }).start();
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

    static void download(Activity a, String name) {
        toast(a, "Downloading " + name);
        new Thread(() -> {
            try {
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
                toast(a, "Saved: Download/CFileManager/" + name);
                list(a);
            } catch (Exception e) {
                toast(a, "Download failed: " + e.getMessage());
            }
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
