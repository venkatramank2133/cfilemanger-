package com.cfilemanager;
import android.app.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.text.*;
import java.util.*;

public class FtpTool {
 Activity act; TextView tv;
 EditText ipBox,passBox;
 ListView list;
 static boolean run=false;
 static ServerSocket server;
 static String pass="123456";
 Socket cs; BufferedReader cin;
 PrintWriter cout; String cpath="/";
 ArrayList<String> names=
 new ArrayList<>();
 ArrayList<Boolean> dirs=
 new ArrayList<>();
 static String clipName=null;
 static String clipDir="/";
 static String clipIp="",clipPass="";

 static void open(Activity a){
  new FtpTool(a);
 }
 FtpTool(Activity a){
  act=a;
  LinearLayout l=new LinearLayout(act);
  l.setOrientation(1);
  l.setPadding(30,30,30,30);
  tv=new TextView(act);
  tv.setTextSize(17);
  tv.setText(run?
  "FTP RUNNING\nIP: "+ip()
  +"\nPort: 2121\nPassword: "+pass
  :"FTP Share");
  Button start=new Button(act);
  start.setText("START FTP");
  start.setOnClickListener(v->{
   if(!run)startFtp();
  });
  ipBox=new EditText(act);
  ipBox.setHint("Other phone IP");
  passBox=new EditText(act);
  passBox.setHint("6 digit password");
  passBox.setInputType(2);
  Button con=new Button(act);
  con.setText("CONNECT");
  con.setOnClickListener(v->connect());
  list=new ListView(act);
  list.setOnItemClickListener(
  (p,v,i,id)->{
   Toast.makeText(act,
   "Copy: "+names.get(i),0).show();
   clickItem(i);
  });
  list.setOnItemLongClickListener(
  (p,v,i,id)->{
   if(dirs.get(i)){clickItem(i);
    return true;}
   clipName=names.get(i);
   clipDir=cpath;
   clipIp=ipBox.getText()
   .toString().trim();
   clipPass=passBox.getText()
   .toString().trim();
   Toast.makeText(act,
   "Copied: "+clipName,1).show();
   return true;
  });
  l.addView(tv);l.addView(start);
  l.addView(ipBox);l.addView(passBox);
  l.addView(con);l.addView(list);
  act.setContentView(l);
 }
 void ui(String s){
  act.runOnUiThread(()->tv.setText(s));
 }
 String ip(){
  try{
   Enumeration<NetworkInterface> e=
   NetworkInterface.getNetworkInterfaces();
   while(e.hasMoreElements()){
    Enumeration<InetAddress> a=
    e.nextElement().getInetAddresses();
    while(a.hasMoreElements()){
     InetAddress i=a.nextElement();
     if(!i.isLoopbackAddress()
     &&i instanceof Inet4Address)
      return i.getHostAddress();
    }
   }
  }catch(Exception x){}
  return "0.0.0.0";
 }
 String sdPath(){
  try{
   File[] d=act.getExternalFilesDirs(null);
   if(d.length>1&&d[1]!=null)
    return d[1].getAbsolutePath()
    .split("/Android")[0];
  }catch(Exception e){}
  return null;
 }
 void startFtp(){
  run=true;
  new Thread(()->{
   try{
    pass=String.format("%06d",
    new Random().nextInt(1000000));
    server=new ServerSocket(2121);
    ui("FTP RUNNING\nIP: "+ip()
    +"\nPort: 2121\nPassword: "+pass);
    while(run){
     Socket s=server.accept();
     new Thread(()->handle(s)).start();
    }
   }catch(Exception e){
    run=false;ui("Error: "+e);}
  }).start();
 }
 void handle(Socket s){
  String cwd="/storage";
  ServerSocket pasv=null;
  boolean auth=false;
  try{
   BufferedReader in=new BufferedReader(
   new InputStreamReader(s.getInputStream()));
   PrintWriter out=new PrintWriter(
   s.getOutputStream(),true);
   out.println("220 FTP Ready");
   String line;
   while((line=in.readLine())!=null){
    String cmd=line.split(" ")[0]
    .toUpperCase();
    String arg=line.length()>4?
    line.substring(4).trim():"";
    switch(cmd){
     case "USER":
      out.println("331 OK");break;
     case "PASS":
      auth=arg.equals(pass);
      out.println(auth?"230 OK":"530 Wrong");
      break;
     case "SYST":
      out.println("215 UNIX");break;
     case "FEAT":
      out.println("211-Features");
      out.println(" UTF8");
      out.println("211 End");break;
     case "OPTS":case "TYPE":
      out.println("200 OK");break;
     case "PWD":case "XPWD":
      out.println("257 \""+rel(cwd)+"\"");
      break;
     case "CWD":
      if(arg.equals("device")
      ||arg.equals("/device")){
       cwd="/storage/emulated/0";
       out.println("250 OK");break;
      }
      if(arg.equals("sdcard")
      ||arg.equals("/sdcard")){
       String sd=sdPath();
       if(sd!=null){cwd=sd;
        out.println("250 OK");
       }else out.println("550 No SD");
       break;
      }
      if(arg.equals("/")){
       cwd="/storage";
       out.println("250 OK");break;
      }
      String rp=arg;
      if(rp.startsWith("/device"))
       rp="/storage/emulated/0"
       +rp.substring(7);
      else if(rp.startsWith("/sdcard")
      &&sdPath()!=null)
       rp=sdPath()+rp.substring(7);
      File f=arg.startsWith("/")?
      new File(rp):new File(cwd,arg);
      if(f.isDirectory()){
       cwd=f.getCanonicalPath();
       out.println("250 OK");
      }else out.println("550 No");
      break;
     case "CDUP":
      if(cwd.equals("/storage/emulated/0")
      ||cwd.equals(sdPath()))
       cwd="/storage";
      else cwd=new File(cwd).getParent();
      out.println("250 OK");break;
     case "PASV":
      if(pasv!=null)pasv.close();
      pasv=new ServerSocket(0);
      int p=pasv.getLocalPort();
      out.println("227 Entering ("
      +ip().replace(".",",")+","
      +(p/256)+","+(p%256)+")");
      break;
     case "EPSV":
      if(pasv!=null)pasv.close();
      pasv=new ServerSocket(0);
      out.println("229 Entering (|||"
      +pasv.getLocalPort()+"|)");
      break;
     case "LIST":case "NLST":
      if(!auth){out.println("530 Login");
      break;}
      out.println("150 Open");
      Socket d=pasv.accept();
      PrintWriter dw=new PrintWriter(
      d.getOutputStream(),true);
      if(cwd.equals("/storage")){
       dw.println(fakeDir("device"));
       if(sdPath()!=null)
        dw.println(fakeDir("sdcard"));
      }else{
       File[] fs=new File(cwd).listFiles();
       if(fs!=null)for(File x:fs){
        if(x.getName().startsWith("."))
         continue;
        dw.println(listLine(x));
       }
      }
      dw.close();d.close();
      out.println("226 Done");break;
     case "RETR":
      File rf=new File(cwd,arg);
      if(!rf.isFile()){
       out.println("550 No");break;}
      out.println("150 Open");
      Socket rd=pasv.accept();
      FileInputStream fi=
      new FileInputStream(rf);
      fi.transferTo(rd.getOutputStream());
      fi.close();rd.close();
      out.println("226 Done");break;
     case "STOR":
      out.println("150 Open");
      Socket sd=pasv.accept();
      FileOutputStream fo=
      new FileOutputStream(
      new File(cwd,arg));
      sd.getInputStream().transferTo(fo);
      fo.close();sd.close();
      out.println("226 Done");break;
     case "SIZE":
      File sf=new File(cwd,arg);
      out.println(sf.isFile()?
      "213 "+sf.length():"550 No");
      break;
     case "DELE":
      out.println(new File(cwd,arg)
      .delete()?"250 Deleted":"550 No");
      break;
     case "QUIT":
      out.println("221 Bye");
      s.close();return;
     default:out.println("502 No");
    }
   }
  }catch(Exception e){}
 }
 String rel(String c){
  if(c.equals("/storage"))return "/";
  if(c.equals("/storage/emulated/0"))
   return "/device";
  String sd=sdPath();
  if(sd!=null&&c.equals(sd))
   return "/sdcard";
  String r=c.replace(
  "/storage/emulated/0","/device");
  if(sd!=null)r=r.replace(sd,"/sdcard");
  return r;
 }
 String fakeDir(String n){
  return "drwxr-xr-x 1 owner group 0 "
  +"Jan 01 00:00 "+n;
 }
 String listLine(File f){
  String dt=new SimpleDateFormat(
  "MMM dd HH:mm",Locale.US).format(
  new Date(f.lastModified()));
  return (f.isDirectory()?
  "drwxr-xr-x":"-rw-r--r--")
  +" 1 owner group "+f.length()
  +" "+dt+" "+f.getName();
 }
 String resp()throws Exception{
  String l=cin.readLine();
  if(l!=null&&l.length()>3
  &&l.charAt(3)=='-'){
   String code=l.substring(0,3)+" ";
   while((l=cin.readLine())!=null
   &&!l.startsWith(code)){}
  }
  return l;
 }
 Socket data()throws Exception{
  cout.println("PASV");
  String r=resp();
  String n=r.substring(r.indexOf('(')+1,
  r.indexOf(')'));
  String[] a=n.split(",");
  int p=Integer.parseInt(a[4])*256
  +Integer.parseInt(a[5]);
  return new Socket(
  ipBox.getText().toString().trim(),p);
 }
 void connect(){
  new Thread(()->{
   try{
    cs=new Socket(ipBox.getText()
    .toString().trim(),2121);
    cin=new BufferedReader(
    new InputStreamReader(
    cs.getInputStream()));
    cout=new PrintWriter(
    cs.getOutputStream(),true);
    resp();
    cout.println("USER anonymous");resp();
    cout.println("PASS "+passBox
    .getText().toString().trim());
    String r=resp();
    if(!r.startsWith("230")){
     ui("Wrong password");return;}
    cout.println("TYPE I");resp();
    cpath="/";listDir();
   }catch(Exception e){ui("Error: "+e);}
  }).start();
 }
 void listDir(){
  new Thread(()->{
   try{
    Socket d=data();
    cout.println("LIST");
    resp();
    BufferedReader dr=new BufferedReader(
    new InputStreamReader(
    d.getInputStream()));
    names.clear();dirs.clear();
    String l;
    while((l=dr.readLine())!=null){
     String[] a=l.split("\\s+",9);
     if(a.length<9)continue;
     names.add(a[8]);
     dirs.add(l.startsWith("d"));
    }
    d.close();resp();
    act.runOnUiThread(()->{
     tv.setText("Connected: "+cpath);
     ArrayList<String> show=
     new ArrayList<>();
     for(int i=0;i<names.size();i++)
      show.add((dirs.get(i)?"📁 ":"📄 ")
      +names.get(i));
     list.setAdapter(new ArrayAdapter<>(
     act,android.R.layout
     .simple_list_item_1,show));
    });
   }catch(Exception e){ui("Error: "+e);}
  }).start();
 }
 void clickItem(int i){
  String name=names.get(i);
  if(dirs.get(i)){
   new Thread(()->{
    try{
     cout.println("CWD "+name);
     if(resp().startsWith("250")){
      cpath+=name+"/";listDir();}
    }catch(Exception e){}
   }).start();
  }else download(name);
 }
 void download(String name){
  new Thread(()->{
   try{
    ui("Copying "+name+" ...");
    Socket d=data();
    cout.println("RETR "+name);
    resp();
    File out=new File(
    "/storage/emulated/0/Download",name);
    FileOutputStream fo=
    new FileOutputStream(out);
    d.getInputStream().transferTo(fo);
    fo.close();d.close();resp();
    ui("Copied to Download:\n"+name);
   }catch(Exception e){ui("Error: "+e);}
  }).start();
 }
 static void pasteTo(Activity act,
 String dest,Runnable done){
  if(clipName==null){
   Toast.makeText(act,
   "First Copy in FTP",0).show();
   return;
  }
  Toast.makeText(act,
  "Pasting "+clipName,0).show();
  new Thread(()->{
   try{
    Socket s=new Socket(clipIp,2121);
    BufferedReader in=new BufferedReader(
    new InputStreamReader(
    s.getInputStream()));
    PrintWriter out=new PrintWriter(
    s.getOutputStream(),true);
    in.readLine();
    out.println("USER anonymous");
    in.readLine();
    out.println("PASS "+clipPass);
    in.readLine();
    out.println("TYPE I");in.readLine();
    out.println("CWD "+clipDir);
    in.readLine();
    out.println("PASV");
    String r=in.readLine();
    String n=r.substring(
    r.indexOf('(')+1,r.indexOf(')'));
    String[] a=n.split(",");
    int p=Integer.parseInt(a[4])*256
    +Integer.parseInt(a[5]);
    Socket d=new Socket(clipIp,p);
    out.println("RETR "+clipName);
    in.readLine();
    File df=new File(dest,clipName);
    if(df.exists())
     df=new File(dest,"copy_"+clipName);
    FileOutputStream fo=
    new FileOutputStream(df);
    d.getInputStream().transferTo(fo);
    fo.close();d.close();s.close();
    act.runOnUiThread(()->{
     Toast.makeText(act,
     "Pasted: "+clipName,1).show();
     if(done!=null)done.run();
    });
   }catch(Exception e){
    act.runOnUiThread(()->
    Toast.makeText(act,
    "Paste Error: "+e,1).show());
   }
  }).start();
 }
}
