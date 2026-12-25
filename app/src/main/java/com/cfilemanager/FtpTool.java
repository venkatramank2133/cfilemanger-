package com.cfilemanager;
import android.app.AlertDialog;
import android.content.Context;
import android.net.nsd.*;
import android.os.Build;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class FtpTool {
    static ServerSocket server;
    static String pass = "123456";
    static boolean running = false;
    static boolean randomPass = true;
    static boolean showHidden = false;
    static NsdManager nsd;
    static NsdManager.RegistrationListener regListener;
    static NsdManager.DiscoveryListener discListener;
    static ArrayList<String> names = new ArrayList<>();
    static ArrayList<String> hosts = new ArrayList<>();
    static ArrayList<Integer> ports = new ArrayList<>();

    public static void open(MainActivity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);
        ScrollView sv = new ScrollView(a);
        sv.addView(root);

        TextView title = new TextView(a);
        title.setTextSize(28);
        title.setText("🌐 Network");
        root.addView(title);

        TextView hot = new TextView(a);
        hot.setTextSize(20);
        String ip = ip();
        boolean hotspot = isHotspot();
        hot.setText(hotspot ? "\n📡 Hotspot is on\nIP: " + ip + "\n"
                : ip.equals("0.0.0.0") ? "\n⚠️ Hotspot / WiFi OFF மேதாவி\nSettings-ல Hotspot ON பண்ணுங்க பாய்\n"
                : "\n📶 WiFi connected\nIP: " + ip + "\n");
        root.addView(hot);

        CheckBox cb1 = new CheckBox(a);
        cb1.setText("Random password");
        cb1.setChecked(randomPass);
        cb1.setOnCheckedChangeListener((v, c) -> randomPass = c);
        root.addView(cb1);

        CheckBox cb2 = new CheckBox(a);
        cb2.setText("Show hidden files");
        cb2.setChecked(showHidden);
        cb2.setOnCheckedChangeListener((v, c) -> showHidden = c);
        root.addView(cb2);

        TextView info = new TextView(a);
        info.setTextSize(22);
        if (running) info.setText("\n✅ Service ON\n\nftp://" + ip + ":3900\n\nUsername: pc\nPassword: " + pass + "\n");
        root.addView(info);

        Button startBtn = new Button(a);
        startBtn.setText(running ? "STOP SERVICE" : "START SERVICE");
        startBtn.setOnClickListener(v -> {
            if (running) stop(a); else { start(a); }
            open(a);
        });
        root.addView(startBtn);

        Button refresh = new Button(a);
        refresh.setText("🔄 Refresh / Search phones");
        refresh.setOnClickListener(v -> open(a));
        root.addView(refresh);

        TextView near = new TextView(a);
        near.setTextSize(22);
        near.setText("\n📱 Nearby phones (receive):");
        root.addView(near);

        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        discover(a, list);

        a.setContentView(sv);
    }

    static boolean isHotspot() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String name = n.getName();
                if ((name.startsWith("ap") || name.startsWith("swlan")) && n.isUp()) return true;
            }
        } catch (Exception e) {}
        return false;
    }

    static String ip() {
        String other = "0.0.0.0";
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String name = n.getName();
                for (InetAddress i : Collections.list(n.getInetAddresses())) {
                    if (!(i instanceof Inet4Address) || i.isLoopbackAddress()) continue;
                    if (name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("wlan"))
                        return i.getHostAddress();
                    other = i.getHostAddress();
                }
            }
        } catch (Exception e) {}
        return other;
    }

    static void start(MainActivity a) {
        pass = randomPass ? String.valueOf(100000 + new Random().nextInt(900000)) : "123456";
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
        register(a);
    }

    static void stop(MainActivity a) {
        running = false;
        try { server.close(); } catch (Exception e) {}
        try { if (nsd != null && regListener != null) nsd.unregisterService(regListener); } catch (Exception e) {}
    }

    static void register(MainActivity a) {
        try {
            nsd = (NsdManager) a.getSystemService(Context.NSD_SERVICE);
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceName(Build.MODEL);
            info.setServiceType("_cfile._tcp.");
            info.setPort(3900);
            regListener = new NsdManager.RegistrationListener() {
                public void onServiceRegistered(NsdServiceInfo i) {}
                public void onRegistrationFailed(NsdServiceInfo i, int e) {}
                public void onServiceUnregistered(NsdServiceInfo i) {}
                public void onUnregistrationFailed(NsdServiceInfo i, int e) {}
            };
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, regListener);
        } catch (Exception e) {}
    }

    static void discover(MainActivity a, LinearLayout list) {
        names.clear(); hosts.clear(); ports.clear();
        try {
            if (nsd == null) nsd = (NsdManager) a.getSystemService(Context.NSD_SERVICE);
            if (discListener != null) try { nsd.stopServiceDiscovery(discListener); } catch (Exception e) {}
            discListener = new NsdManager.DiscoveryListener() {
                public void onDiscoveryStarted(String t) {}
                public void onDiscoveryStopped(String t) {}
                public void onStartDiscoveryFailed(String t, int e) {}
                public void onStopDiscoveryFailed(String t, int e) {}
                public void onServiceLost(NsdServiceInfo i) {}
                public void onServiceFound(NsdServiceInfo i) {
                    if (i.getServiceName().equals(Build.MODEL)) return;
                    nsd.resolveService(i, new NsdManager.ResolveListener() {
                        public void onResolveFailed(NsdServiceInfo s, int e) {}
                        public void onServiceResolved(NsdServiceInfo s) {
                            a.runOnUiThread(() -> {
                                String host = s.getHost().getHostAddress();
                                if (hosts.contains(host)) return;
                                names.add(s.getServiceName()); hosts.add(host); ports.add(s.getPort());
                                Button b = new Button(a);
                                b.setText("📱 " + s.getServiceName() + "\n" + host);
                                b.setOnClickListener(v -> askPass(a, host, s.getPort()));
                                list.addView(b);
                            });
                        }
                    });
                }
            };
            nsd.discoverServices("_cfile._tcp.", NsdManager.PROTOCOL_DNS_SD, discListener);
        } catch (Exception e) {}
        // Manual connect also
        Button manual = new Button(a);
        manual.setText("⌨️ Manual IP connect");
        manual.setOnClickListener(v -> {
            EditText et = new EditText(a); et.setHint("192.168.43.1");
            new AlertDialog.Builder(a).setTitle("IP address").setView(et)
                .setPositiveButton("Next", (d, w) -> askPass(a, et.getText().toString().trim(), 3900))
                .setNegativeButton("Cancel", null).show();
        });
        list.addView(manual);
    }

    static void askPass(MainActivity a, String host, int port) {
        EditText et = new EditText(a); et.setHint("Password");
        new AlertDialog.Builder(a).setTitle("🔑 " + host).setView(et)
            .setPositiveButton("Connect", (d, w) ->
                new Thread(() -> browse(a, host, port, et.getText().toString().trim(), "/")).start())
            .setNegativeButton("Cancel", null).show();
    }

    // ---------- FTP CLIENT (receive) ----------
    static Socket cs; static BufferedReader cin; static PrintWriter cout;
    static String reply() throws Exception {
        String l = cin.readLine();
        while (l != null && l.length() > 3 && l.charAt(3) == '-') l = cin.readLine();
        return l == null ? "" : l;
    }
    static String cmd(String c) throws Exception { cout.println(c); return reply(); }
    static Socket pasvSocket(String host) throws Exception {
        String r = cmd("PASV");
        int s = r.indexOf('('), e = r.indexOf(')');
        String[] p = r.substring(s + 1, e).split(",");
        int port = Integer.parseInt(p[4].trim()) * 256 + Integer.parseInt(p[5].trim());
        return new Socket(host, port);
    }
    static void browse(MainActivity a, String host, int port, String password, String path) {
        try {
            cs = new Socket(host, port);
            cin = new BufferedReader(new InputStreamReader(cs.getInputStream()));
            cout = new PrintWriter(cs.getOutputStream(), true);
            reply(); cmd("USER pc");
            String r = cmd("PASS " + password);
            if (!r.startsWith("230")) { toast(a, "❌ Wrong password மேதாவி"); return; }
            cmd("TYPE I");
            listRemote(a, host, path);
        } catch (Exception e) { toast(a, "❌ Connect fail: " + e.getMessage()); }
    }
    static void listRemote(MainActivity a, String host, String path) throws Exception {
        cmd("CWD " + path);
        Socket d = pasvSocket(host);
        cout.println("LIST");
        BufferedReader dr = new BufferedReader(new InputStreamReader(d.getInputStream()));
        ArrayList<String> items = new ArrayList<>();
        ArrayList<Boolean> dirs = new ArrayList<>();
        String line;
        while ((line = dr.readLine()) != null) {
            String[] p = line.split("\\s+", 9);
            if (p.length < 9) continue;
            items.add(p[8]); dirs.add(line.startsWith("d"));
        }
        dr.close(); d.close(); reply(); reply();
        a.runOnUiThread(() -> {
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL); root.setPadding(30,30,30,30);
            TextView t = new TextView(a); t.setTextSize(22);
            t.setText("📥 " + host + path); root.addView(t);
                        ScrollView sv = new ScrollView(a); LinearLayout ll = new LinearLayout(a);
            ll.setOrientation(LinearLayout.VERTICAL); sv.addView(ll);
            root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            for (int i = 0; i < items.size(); i++) {
                final String name = items.get(i); final boolean dir = dirs.get(i);
                Button b = new Button(a);
                b.setText((dir ? "📁 " : "📄 ") + name);
                b.setOnClickListener(v -> new Thread(() -> {
                    try {
                        if (dir) listRemote(a, host, path.endsWith("/") ? path + name : path + "/" + name);
                        else download(a, host, name);
                    } catch (Exception e) { toast(a, "❌ " + e.getMessage()); }
                }).start());
                ll.addView(b);
            }
            Button back = new Button(a); back.setText("⬅️ Back");
            back.setOnClickListener(v -> open(a)); root.addView(back);
            a.setContentView(root);
        });
    }
    static void download(MainActivity a, String host, String name) throws Exception {
        Socket d = pasvSocket(host);
        cout.println("RETR " + name);
        String r = reply();
        if (!r.startsWith("150")) { toast(a, "❌ " + r); return; }
        File outDir = new File("/storage/emulated/0/Download/CFileReceived");
        outDir.mkdirs();
        try (OutputStream fo = new FileOutputStream(new File(outDir, name))) {
            d.getInputStream().transferTo(fo);
        }
        d.close(); reply();
        toast(a, "✅ Received: Download/CFileReceived/" + name);
    }
    static void toast(MainActivity a, String m) {
        a.runOnUiThread(() -> Toast.makeText(a, m, Toast.LENGTH_LONG).show());
    }    static void client(Socket s) {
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
                        File f = new File(arg.startsWith("/") ? "/storage/emulated/0" + arg : cwd + "/" + arg);
                        if (f.isDirectory()) { cwd = f.getCanonicalPath(); out.println("250 OK"); }
                        else out.println("550 No folder");
                        break;
                    }
                    case "CDUP": cwd = new File(cwd).getParent(); out.println("250 OK"); break;
                    case "PASV": {
                        if (pasv != null) pasv.close();
                        pasv = new ServerSocket(0);
                        int port = pasv.getLocalPort();
                        out.println("227 Entering Passive Mode (" + ip().replace(".", ",")
                            + "," + (port / 256) + "," + (port % 256) + ")");
                        break;
                    }
                                            case "LIST": case "NLST": {
                        out.println("150 Opening");
                        Socket d = pasv.accept();
                        PrintWriter dw = new PrintWriter(d.getOutputStream(), true);
                        File[] fs = new File(cwd).listFiles();
                        if (fs != null) for (File f : fs) {
                            if (!showHidden && f.getName().startsWith(".")) continue;
                            dw.println(listLine(f));
                        }
                        dw.close(); d.close(); out.println("226 Done");
                        break;
                    }
                    case "RETR": {
                        File f = new File(cwd, arg);
                        if (!f.isFile()) { out.println("550 No file"); break; }
                        out.println("150 Opening");
                        Socket d = pasv.accept();
                        try (InputStream fi = new FileInputStream(f)) { fi.transferTo(d.getOutputStream()); }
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
                    case "DELE": out.println(new File(cwd, arg).delete() ? "250 Deleted" : "550 No"); break;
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
        String date = new SimpleDateFormat("MMM dd HH:mm", Locale.US).format(new Date(f.lastModified()));
        return (f.isDirectory() ? "drwxr-xr-x" : "-rw-r--r--")
            + " 1 owner group " + f.length() + " " + date + " " + f.getName();
    }
}
    
