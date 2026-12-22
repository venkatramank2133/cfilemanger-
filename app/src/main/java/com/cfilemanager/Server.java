package com.cfilemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.wifi.WifiManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.net.URLEncoder;

public class Server {
    static ServerSocket socket;
    static boolean running = false;

    public static void toggle(Activity a) {
        if (running) {
            stop();
            new AlertDialog.Builder(a)
                .setTitle("🌐 Network OFF")
                .setMessage("Server stopped")
                .setPositiveButton("OK", null).show();
            return;
        }
        start(a);
        String ip = getIp(a);
        new AlertDialog.Builder(a)
            .setTitle("🌐 Access from network")
            .setMessage("Computer browser-la indha address podunga:\n\n"
                + "http://" + ip + ":8080\n\n"
                + "Phone-um computer-um ore Wi-Fi-la irukkanum.\n"
                + "Stop panna marubadiyum 🌐 button thodunga.")
            .setPositiveButton("OK", null).show();
    }

    static String getIp(Activity a) {
        try {
            WifiManager wm = (WifiManager) a.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
            int ip = wm.getConnectionInfo().getIpAddress();
            if (ip == 0) return "Wi-Fi connect pannunga";
            return (ip & 0xff) + "." + ((ip >> 8) & 0xff) + "."
                + ((ip >> 16) & 0xff) + "." + ((ip >> 24) & 0xff);
        } catch (Exception e) { return "?"; }
    }

    static void start(Activity a) {
        running = true;
        new Thread(() -> {
            try {
                socket = new ServerSocket(8080);
                while (running) {
                    Socket client = socket.accept();
                    new Thread(() -> handle(client)).start();
                }
            } catch (Exception e) { running = false; }
        }).start();
    }

    static void stop() {
        running = false;
        try { if (socket != null) socket.close(); }
        catch (Exception e) {}
    }

    static void handle(Socket client) {
        try {
            BufferedReader in = new BufferedReader(
                new InputStreamReader(client.getInputStream()));
            String line = in.readLine();
            if (line == null) { client.close(); return; }
            String path = line.split(" ")[1];
            path = URLDecoder.decode(path, "UTF-8");
            if (path.contains("..")) path = "/";
            File f = new File("/storage/emulated/0" + path);
            OutputStream out = client.getOutputStream();

            if (f.isDirectory()) {
                StringBuilder html = new StringBuilder();
                html.append("<html><head><meta charset='utf-8'>")
                    .append("<title>CFileManager</title></head><body>")
                    .append("<h2>📁 ").append(path).append("</h2>");
                File[] kids = f.listFiles();
                if (kids != null) {
                    java.util.Arrays.sort(kids, (x, y) ->
                        x.getName().compareToIgnoreCase(y.getName()));
                    for (File k : kids) {
                        String link = (path.equals("/") ? "" : path)
                            + "/" + URLEncoder.encode(
                                k.getName(), "UTF-8")
                                .replace("+", "%20");
                        html.append("<p><a href='").append(link)
                            .append("'>")
                            .append(k.isDirectory() ? "📁 " : "📄 ")
                            .append(k.getName())
                            .append("</a></p>");
                    }
                }
                html.append("</body></html>");
                byte[] body = html.toString().getBytes("UTF-8");
                out.write(("HTTP/1.1 200 OK\r\n"
                    + "Content-Type: text/html; charset=utf-8\r\n"
                    + "Content-Length: " + body.length
                    + "\r\n\r\n").getBytes());
                out.write(body);
            } else if (f.exists()) {
                out.write(("HTTP/1.1 200 OK\r\n"
                    + "Content-Type: application/octet-stream\r\n"
                    + "Content-Disposition: attachment; filename=\""
                    + f.getName() + "\"\r\n"
                    + "Content-Length: " + f.length()
                    + "\r\n\r\n").getBytes());
                FileInputStream fis = new FileInputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) > 0) out.write(buf, 0, n);
                fis.close();
            } else {
                out.write("HTTP/1.1 404 Not Found\r\n\r\n"
                    .getBytes());
            }
            out.flush();
            client.close();
        } catch (Exception e) {}
    }
}
