package com.cfilemanager;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class FtpTool {
    static ServerSocket server;
    static String pass;
    static boolean running = false;

    public static void open(MainActivity a) {
        if (!running) start();
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(50, 50, 50, 50);
        TextView t = new TextView(a);
        t.setTextSize(28);
        t.setText("🌐 Network\n\nUsername: pc\n\nPassword\n" + pass + "\n");
        root.addView(t);
        Button stop = new Button(a);
        stop.setText("STOP SERVICE");
        stop.setOnClickListener(v -> {
            running = false;
            try { server.close(); } catch (Exception e) {}
            a.recreate();
        });
        root.addView(stop);
        a.setContentView(root);
    }

    static String ip() {
        String other = "0.0.0.0";
        try {
            for (NetworkInterface n : Collections.list(
                    NetworkInterface.getNetworkInterfaces())) {
                String name = n.getName();
                for (InetAddress i : Collections.list(n.getInetAddresses())) {
                    if (!(i instanceof Inet4Address) || i.isLoopbackAddress()) continue;
                    if (name.startsWith("ap") || name.startsWith("swlan")
                            || name.startsWith("wlan")) return i.getHostAddress();
                    other = i.getHostAddress();
                }
            }
        } catch (Exception e) {}
        return other;
    }

    static void start() {
        pass = String.valueOf(100000 + new Random().nextInt(900000));
        running = true;
        new Thread(() -> {
            try {
                server = new ServerSocket(3900);
                while (running) {
                    Socket s = server.accept();
                    new Thread(() -> client(s)).start();
                }
            } catch (Exception e) {}
        }).start();
    }

    static void client(Socket s) {
        String cwd = "/storage/emulated/0";
        ServerSocket pasv = null;
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true);
            out.println("220 CFileManager FTP");
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split(" ", 2);
                String cmd = p[0].toUpperCase();
                String arg = p.length > 1 ? p[1] : "";
                switch (cmd) {
                    case "USER": out.println("331 Password?"); break;
                    case "PASS": out.println(arg.equals(pass) ? "230 OK" : "530 Wrong"); break;
                    case "SYST": out.println("215 UNIX Type: L8"); break;
                    case "FEAT": out.println("211 no features"); break;
                    case "OPTS": case "TYPE": out.println("200 OK"); break;
                    case "PWD": out.println("257 \"" + rel(cwd) + "\""); break;
                    case "CWD": {
                        File f = new File(arg.startsWith("/")
                            ? "/storage/emulated/0" + arg : cwd + "/" + arg);
                        if (f.isDirectory()) { cwd = f.getCanonicalPath(); out.println("250 OK"); }
                        else out.println("550 No folder");
                        break;
                    }
                    case "CDUP": cwd = new File(cwd).getParent(); out.println("250 OK"); break;
                    case "PASV": {
                        if (pasv != null) pasv.close();
                        pasv = new ServerSocket(0);
                        int port = pasv.getLocalPort();
                        out.println("227 Entering Passive Mode ("
                            + ip().replace(".", ",") + ","
                            + (port / 256) + "," + (port % 256) + ")");
                        break;
                    }
                    case "LIST": case "NLST": {
                        out.println("150 Opening");
                        Socket d = pasv.accept();
                        PrintWriter dw = new PrintWriter(d.getOutputStream(), true);
                        File[] fs = new File(cwd).listFiles();
                        if (fs != null) for (File f : fs) dw.println(listLine(f));
                        dw.close(); d.close();
                        out.println("226 Done");
                        break;
                    }
                    case "RETR": {
                        File f = new File(cwd, arg);
                        if (!f.isFile()) { out.println("550 No file"); break; }
                        out.println("150 Opening");
                        Socket d = pasv.accept();
                        try (InputStream fi = new FileInputStream(f)) {
                            fi.transferTo(d.getOutputStream());
                        }
                        d.close(); out.println("226 Done");
                        break;
                    }
                    case "STOR": {
                        out.println("150 Opening");
                        Socket d = pasv.accept();
                        try (OutputStream fo = new FileOutputStream(new File(cwd, arg))) {
                            d.getInputStream().transferTo(fo);
                        }
                        d.close(); out.println("226 Done");
                        break;
                    }
                    case "SIZE": {
                        File f = new File(cwd, arg);
                        out.println(f.isFile() ? "213 " + f.length() : "550 No");
                        break;
                    }
                    case "DELE":
                        out.println(new File(cwd, arg).delete() ? "250 Deleted" : "550 No");
                        break;
                    case "QUIT": out.println("221 Bye"); s.close(); return;
                    default: out.println("502 Not done yet");
                }
            }
        } catch (Exception e) {}
    }

    static String rel(String cwd) {
        String r = cwd.replace("/storage/emulated/0", "");
        return r.isEmpty() ? "/" : r;
    }

    static String listLine(File f) {
        String date = new SimpleDateFormat("MMM dd HH:mm", Locale.US)
            .format(new Date(f.lastModified()));
        return (f.isDirectory() ? "drwxr-xr-x" : "-rw-r--r--")
            + " 1 owner group " + f.length() + " " + date + " " + f.getName();
    }
}
