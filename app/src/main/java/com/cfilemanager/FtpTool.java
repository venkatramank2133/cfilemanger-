package com.cfilemanager;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class FtpTool {
    static ServerSocket server;
    static String pass;
    static boolean running = false;

    public static void open(MainActivity a) {
        if (!running) start(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(50, 50, 50, 50);

        TextView t = new TextView(a);
        t.setTextSize(28);
        t.setText("🌐 Network\n\n"
            + "Username: pc\n\n"
            + "Password\n" + pass + "\n");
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
            for (NetworkInterface n :
                    Collections.list(NetworkInterface
                        .getNetworkInterfaces())) {
                String name = n.getName();
                for (InetAddress i :
                        Collections.list(n.getInetAddresses())) {
                    if (!(i instanceof Inet4Address)
                            || i.isLoopbackAddress()) continue;
                    if (name.startsWith("ap")
                            || name.startsWith("swlan")
                            || name.startsWith("wlan"))
                        return i.getHostAddress();
                    other = i.getHostAddress();
                }
            }
        } catch (Exception e) {}
        return other;
    }

    static void start(MainActivity a) {
        pass = String.valueOf(100000
            + new Random().nextInt(900000));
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
            BufferedReader in = new BufferedReader(
                new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(
                s.getOutputStream(), true);
            out.println("220 CFileManager FTP");
            String line;
            boolean ok = false;
            while ((line = in.readLine()) != null) {
                String[] p = line.split(" ", 2);
                String cmd = p[0].toUpperCase();
                String arg = p.length > 1 ? p[1] : "";
                switch (cmd) {
                    case "USER": out.println("331 Password?"); break;
                    case "PASS":
                        ok = arg.equals(pass);
                        out.println(ok ? "230 OK" : "530 Wrong");
                        break;
                    case "SYST": out.println("215 UNIX Type: L8"); break;
                    case "FEAT": out.println("211 no features"); break;
                    case "OPTS": out.println("200 OK"); break;
                    case "TYPE": out.println("200 OK"); break;
                    case "PWD":
                        out.println("257 \"" + rel(cwd) + "\""); break;
                    case "CWD": {
                        File f = new File(arg.startsWith("/")
                            ? "/storage/emulated/0" + arg
                            : cwd + "/" + arg);
                        if (f.isDirectory()) {
                            cwd = f.getCanonicalPath();
                            out
