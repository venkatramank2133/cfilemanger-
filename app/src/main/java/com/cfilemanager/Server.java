package com.cfilemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class Server {
    static ServerSocket socket;
    static boolean running = false;
    static String password = "123456";
    static boolean showHidden = false;
    static final int PORT = 2948;
    static final String ROOT = "/storage/emulated/0";

    public static void toggle(Activity a) {
        LinearLayout lay = new LinearLayout(a);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(50, 30, 50, 30);

        TextView info = new TextView(a);
        info.setTextSize(16);
        lay.addView(info);

        CheckBox rand = new CheckBox(a);
        rand.setText("Random password");
        rand.setChecked(true);
        lay.addView(rand);

        CheckBox hidden = new CheckBox(a);
        hidden.setText("Show hidden files");
        lay.addView(hidden);

        Button btn = new Button(a);
        btn.setTextColor(Color.WHITE);
        lay.addView(btn);

        Button connectBtn = new Button(a);
        connectBtn.setText("CONNECT TO FTP");
        connectBtn.setOnClickListener(v -> Client.show(a));
        lay.addView(connectBtn);

        Runnable refresh = () -> {
            if (running) {
                info.setText("Enter this address in the FTP client:\n\n"
                        + "ftp://" + getIp() + ":" + PORT + "\n\n"
                        + "Username: pc\n"
                        + "Password: " + password + "\n");
                btn.setText("STOP SERVICE");
                btn.setBackgroundColor(Color.parseColor("#C62828"));
            } else {
                info.setText("Service is stopped.\n"
                        + "Phone and PC must be on the same Wi-Fi / Hotspot.\n");
                btn.setText("START SERVICE");
                btn.setBackgroundColor(Color.parseColor("#2E7D32"));
            }
        };
        refresh.run();

        btn.setOnClickListener(v -> {
            if (running) {
                stop();
            } else {
                showHidden = hidden.isChecked();
                password = rand.isChecked()
                        ? String.format(Locale.US, "%06d", new Random().nextInt(1000000))
                        : "123456";
                start();
            }
            refresh.run();
        });

        new AlertDialog.Builder(a)
                .setTitle("Access from network")
                .setView(lay)
                .setPositiveButton("CLOSE", null)
                .show();
    }

    static void start() {
        try {
            socket = new ServerSocket(PORT);
            running = true;
            new Thread(() -> {
                while (running) {
                    try {
                        Socket c = socket.accept();
                        new Thread(() -> handle(c)).start();
                    } catch (Exception e) {
                        break;
                    }
                }
            }).start();
        } catch (Exception e) {
            running = false;
        }
    }

    static void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
    }

    static String getIp() {
        String fallback = "192.168.1.1";
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress ad : Collections.list(ni.getInetAddresses())) {
                    if (!(ad instanceof Inet4Address)) continue;
                    String ip = ad.getHostAddress();
                    String name = ni.getName().toLowerCase();
                    if (name.contains("wlan") || name.contains("ap") || name.contains("swlan"))
                        return ip;
                    if (ip.startsWith("192.168.") || ip.startsWith("10."))
                        fallback = ip;
                }
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    static void handle(Socket c) {
        String cwd = "/";
        String user = "";
        String rnfr = null;
        ServerSocket pasv = null;
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), "UTF-8"));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(c.getOutputStream(), "UTF-8"), true);
            out.println("220 CFileManager FTP ready");
            String line;
            while ((line = in.readLine()) != null) {
                String cmd = line.split(" ")[0].toUpperCase(Locale.US);
                String arg = line.length() > cmd.length()
                        ? line.substring(cmd.length()).trim() : "";
                switch (cmd) {
                    case "USER":
                        user = arg;
                        out.println("331 Password required");
                        break;
                    case "PASS":
                        if (user.equals("pc") && arg.equals(password))
                            out.println("230 Login successful");
                        else
                            out.println("530 Login incorrect");
                        break;
                    case "SYST":
                        out.println("215 UNIX Type: L8");
                        break;
                    case "FEAT":
                        out.println("211-Features:");
                        out.println(" UTF8");
                        out.println("211 End");
                        break;
                    case "OPTS":
                        out.println("200 OK");
                        break;
                    case "TYPE":
                        out.println("200 Type set");
                        break;
                    case "PWD":
                    case "XPWD":
                        out.println("257 \"" + cwd + "\" is current directory");
                        break;
                    case "CWD": {
                        String n = resolve(cwd, arg);
                        if (new File(ROOT + n).isDirectory()) {
                            cwd = n;
                            out.println("250 Directory changed");
                        } else out.println("550 No such directory");
                        break;
                    }
                    case "CDUP":
                        cwd = parent(cwd);
                        out.println("250 Directory changed");
                        break;
                    case "PASV": {
                        if (pasv != null) pasv.close();
                        pasv = new ServerSocket(0);
                        pasv.setSoTimeout(30000);
                        int p = pasv.getLocalPort();
                        out.println("227 Entering Passive Mode ("
                                + getIp().replace(".", ",")
                                + "," + (p / 256) + "," + (p % 256) + ")");
                        break;
                    }
                    case "EPSV": {
                        if (pasv != null) pasv.close();
                        pasv = new ServerSocket(0);
                        pasv.setSoTimeout(30000);
                        out.println("229 Entering Extended Passive Mode (|||"
                                + pasv.getLocalPort() + "|)");
                        break;
                    }
                    case "LIST":
                    case "NLST": {
                        String target = cwd;
                        if (!arg.isEmpty() && !arg.startsWith("-"))
                            target = resolve(cwd, arg);
                        File dir = new File(ROOT + target);
                        out.println("150 Opening data connection");
                        try (Socket d = pasv.accept();
                             PrintWriter dw = new PrintWriter(
                                     new OutputStreamWriter(d.getOutputStream(), "UTF-8"), true)) {
                            File[] files = dir.isDirectory() ? dir.listFiles() : new File[]{dir};
                            if (files != null) {
                                for (File f : files) {
                                    if (!showHidden && f.getName().startsWith(".")) continue;
                                    if (cmd.equals("NLST")) dw.println(f.getName());
                                    else dw.println(listLine(f));
                                }
                            }
                        }
                        out.println("226 Transfer complete");
                        break;
                    }
                    case "RETR": {
                        File f = new File(ROOT + resolve(cwd, arg));
                        if (!f.isFile()) { out.println("550 No such file"); break; }
                        out.println("150 Opening data connection");
                        try (Socket d = pasv.accept();
                             InputStream fi = new FileInputStream(f);
                             OutputStream o = d.getOutputStream()) {
                            byte[] buf = new byte[65536];
                            int n;
                            while ((n = fi.read(buf)) > 0) o.write(buf, 0, n);
                        }
                        out.println("226 Transfer complete");
                        break;
                    }
                    case "STOR": {
                        File f = new File(ROOT + resolve(cwd, arg));
                        if (f.getParentFile() != null) f.getParentFile().mkdirs();
                        out.println("150 Opening data connection");
                        try (Socket d = pasv.accept();
                             InputStream di = d.getInputStream();
                             OutputStream fo = new FileOutputStream(f)) {
                            byte[] buf = new byte[65536];
                            int n;
                            while ((n = di.read(buf)) > 0) fo.write(buf, 0, n);
                        }
                        out.println("226 Transfer complete");
                        break;
                    }
                    case "DELE":
                        out.println(new File(ROOT + resolve(cwd, arg)).delete()
                                ? "250 Deleted" : "550 Delete failed");
                        break;
                    case "MKD":
                        out.println(new File(ROOT + resolve(cwd, arg)).mkdirs()
                                ? "257 Directory created" : "550 Create failed");
                        break;
                    case "RMD":
                        out.println(new File(ROOT + resolve(cwd, arg)).delete()
                                ? "250 Removed" : "550 Remove failed");
                        break;
                    case "RNFR":
                        rnfr = resolve(cwd, arg);
                        out.println("350 Ready for RNTO");
                        break;
                    case "RNTO":
                        out.println(rnfr != null && new File(ROOT + rnfr)
                                .renameTo(new File(ROOT + resolve(cwd, arg)))
                                ? "250 Renamed" : "550 Rename failed");
                        rnfr = null;
                        break;
                    case "SIZE": {
                        File f = new File(ROOT + resolve(cwd, arg));
                        out.println(f.isFile() ? "213 " + f.length() : "550 No such file");
                        break;
                    }
                    case "MDTM": {
                        File f = new File(ROOT + resolve(cwd, arg));
                        out.println(f.exists() ? "213 " + new SimpleDateFormat(
                                "yyyyMMddHHmmss", Locale.US).format(new Date(f.lastModified()))
                                : "550 No such file");
                        break;
                    }
                    case "NOOP":
                        out.println("200 OK");
                        break;
                    case "QUIT":
                        out.println("221 Bye");
                        c.close();
                        return;
                    default:
                        out.println("502 Command not implemented");
                }
            }
        } catch (Exception ignored) {
        } finally {
            try { if (pasv != null) pasv.close(); } catch (Exception ignored) {}
            try { c.close(); } catch (Exception ignored) {}
        }
    }

    static String listLine(File f) {
        String date = new SimpleDateFormat("MMM dd HH:mm", Locale.US)
                .format(new Date(f.lastModified()));
        return (f.isDirectory() ? "drwxr-xr-x" : "-rw-r--r--")
                + " 1 owner group " + f.length() + " " + date + " " + f.getName();
    }

    static String parent(String p) {
        if (p.equals("/")) return "/";
        int i = p.lastIndexOf('/');
        return i <= 0 ? "/" : p.substring(0, i);
    }

    static String resolve(String cwd, String arg) {
        if (arg.isEmpty()) return cwd;
        String p = arg.startsWith("/") ? arg : (cwd.equals("/") ? "/" + arg : cwd + "/" + arg);
        java.util.ArrayDeque<String> parts = new java.util.ArrayDeque<>();
        for (String s : p.split("/")) {
            if (s.isEmpty() || s.equals(".")) continue;
            if (s.equals("..")) parts.pollLast();
            else parts.addLast(s);
        }
        return "/" + String.join("/", parts);
    }
}
