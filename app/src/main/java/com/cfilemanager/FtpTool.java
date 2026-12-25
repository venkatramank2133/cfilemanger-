package com.cfilemanager;
import android.app.*;
import android.os.*;
import android.widget.*;
import android.view.*;
import java.io.*;
import java.net.*;
import java.text.*;
import java.util.*;

public class FtpTool {
 Activity act;
 TextView tv;
 boolean run=false;
 boolean hidden=false;
 ServerSocket server;

 static void open(Activity a){
  new FtpTool(a);
 }

 FtpTool(Activity a){
  act=a;
  LinearLayout l=
  new LinearLayout(act);
  l.setOrientation(1);
  l.setPadding(40,40,40,40);
  tv=new TextView(act);
  tv.setTextSize(18);
  Button btn=new Button(act);
  btn.setText("START FTP");
  btn.setOnClickListener(v->{
   if(!run) startFtp();
  });
  l.addView(tv);
  l.addView(btn);
  act.setContentView(l);
  tv.setText("FTP Share\n"
  +"Press START");
 } void ui(String s){
    act.runOnUiThread(()->tv.setText(s));
 }

 String ip(){
  try{
   Enumeration<NetworkInterface> e=
   NetworkInterface
   .getNetworkInterfaces();
   while(e.hasMoreElements()){
    NetworkInterface n=
    e.nextElement();
    Enumeration<InetAddress> a=
    n.getInetAddresses();
    while(a.hasMoreElements()){
     InetAddress i=a.nextElement();
     if(!i.isLoopbackAddress()
     && i instanceof Inet4Address)
      return i.getHostAddress();
    }
   }
  }catch(Exception x){}
  return "0.0.0.0";
 }

 void startFtp(){
  run=true;
  new Thread(()->{
   try{
    server=new ServerSocket(2121);
    ui("FTP RUNNING\n\n"
    +"ftp://"+ip()+":2121\n\n"
    +"User: anonymous\n"
    +"Pass: empty");
    while(run){
     Socket s=server.accept();
     new Thread(()->handle(s))
     .start();
    }
   }catch(Exception e){
    ui("Error: "+e);
   }
  }).start();
 }
     void handle(Socket s){
  String cwd="/storage/emulated/0";
  ServerSocket pasv=null;
  try{
   BufferedReader in=
   new BufferedReader(
   new InputStreamReader(
   s.getInputStream()));
   PrintWriter out=
   new PrintWriter(
   s.getOutputStream(),true);
   out.println("220 FTP Ready");
   String line;
   while((line=in.readLine())
   !=null){
    String cmd=line.split(" ")[0]
    .toUpperCase();
    String arg=line.length()>4
    ?line.substring(4).trim():"";
    switch(cmd){
     case "USER":
      out.println("331 OK");break;
     case "PASS":
      out.println("230 OK");break;
     case "SYST":
      out.println("215 UNIX");break;
     case "FEAT":
      out.println("211-Features");
      out.println(" UTF8");
      out.println("211 End");break;
     case "OPTS":
      out.println("200 OK");break;
     case "TYPE":
      out.println("200 OK");break;
     case "PWD": case "XPWD":
      out.println("257 \""
      +rel(cwd)+"\"");break;
     case "CWD":
      File f=arg.startsWith("/")
      ?new File("/storage/emulated/0"
      +arg):new File(cwd,arg);
      if(f.isDirectory()){
       cwd=f.getCanonicalPath();
       out.println("250 OK");
      }else out.println("550 No");
      break;
     case "CDUP":
      cwd=new File(cwd).getParent();
      out.println("250 OK");break;
     case "PASV":
      if(pasv!=null)pasv.close();
      pasv=new ServerSocket(0);
      int p=pasv.getLocalPort();
      String i=ip().replace(".",",");
      out.println("227 Entering ("
      +i+","+(p/256)+","+(p%256)
      +")");break;
     case "EPSV":
      if(pasv!=null)pasv.close();
      pasv=new ServerSocket(0);
      out.println("229 Entering (|||"
      +pasv.getLocalPort()+"|)");
      break;
      case "LIST": case "NLST":
      out.println("150 Open");
      Socket d=pasv.accept();
      PrintWriter dw=
      new PrintWriter(
      d.getOutputStream(),true);
      File[] fs=new File(cwd)
      .listFiles();
      if(fs!=null)
      for(File x:fs){
       if(!hidden&&x.getName()
       .startsWith("."))continue;
       dw.println(listLine(x));
      }
      dw.close();d.close();
      out.println("226 Done");
      break;
     case "RETR":
      File rf=new File(cwd,arg);
      if(!rf.isFile()){
       out.println("550 No");break;
      }
      out.println("150 Open");
      Socket rd=pasv.accept();
      FileInputStream fi=
      new FileInputStream(rf);
      fi.transferTo(
      rd.getOutputStream());
      fi.close();rd.close();
      out.println("226 Done");
      break;
     case "STOR":
      out.println("150 Open");
      Socket sd=pasv.accept();
      FileOutputStream fo=
      new FileOutputStream(
      new File(cwd,arg));
      sd.getInputStream()
      .transferTo(fo);
      fo.close();sd.close();
      out.println("226 Done");
      break;
     case "SIZE":
      File sf=new File(cwd,arg);
      out.println(sf.isFile()
      ?"213 "+sf.length():"550 No");
      break;
     case "DELE":
      out.println(
      new File(cwd,arg).delete()
      ?"250 Deleted":"550 No");
      break;
     case "QUIT":
      out.println("221 Bye");
      s.close();return;
     default:
      out.println("502 No");
    }
   }
  }catch(Exception e){}
 }

 String rel(String c){
  String r=c.replace(
  "/storage/emulated/0","");
  return r.isEmpty()?"/":r;
 }

 String listLine(File f){
  String dt=new SimpleDateFormat(
  "MMM dd HH:mm",Locale.US)
  .format(new Date(
  f.lastModified()));
  return (f.isDirectory()
  ?"drwxr-xr-x":"-rw-r--r--")
  +" 1 owner group "+f.length()
  +" "+dt+" "+f.getName();
 }
}
    
    
