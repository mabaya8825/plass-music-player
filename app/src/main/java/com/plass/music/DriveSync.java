package com.plass.music;
import android.net.Uri;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
final class DriveSync {
 static final class Track { String id,name,album; long size; Track(String i,String n,String a,long s){id=i;name=n;album=a;size=s;} }
 final String key; DriveSync(String k){key=k;}
 String endpoint(String path){return "https://www.googleapis.com/drive/v3/"+path;}
 HttpURLConnection connect(String url)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(20000);c.setReadTimeout(60000);if(c.getResponseCode()!=200){int status=c.getResponseCode();c.disconnect();throw new IOException("Drive HTTP "+status);}return c;}
 ArrayList<Track> scan(String root)throws Exception{ArrayList<Track> result=new ArrayList<>();walk(root,"",result,new HashSet<>());return result;}
 void walk(String id,String album,ArrayList<Track> out,Set<String> visited)throws Exception{
 if(!visited.add(id))return;String page="";
 do{String url=endpoint("files?q="+Uri.encode("'"+id+"' in parents and trashed = false")+"&fields="+Uri.encode("nextPageToken,files(id,name,mimeType,size)")+"&pageSize=1000&key="+Uri.encode(key)+(page.isEmpty()?"":"&pageToken="+Uri.encode(page)));
 HttpURLConnection c=connect(url);JSONObject data;try(InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);data=new JSONObject(b.toString("UTF-8"));}finally{c.disconnect();}
 JSONArray files=data.getJSONArray("files");for(int j=0;j<files.length();j++){JSONObject f=files.getJSONObject(j);String name=f.getString("name"), fid=f.getString("id");if(f.getString("mimeType").equals("application/vnd.google-apps.folder"))walk(fid,album.isEmpty()?name:album+" / "+name,out,visited);else if(name.toLowerCase(Locale.ROOT).endsWith(".mp3"))out.add(new Track(fid,name,album.isEmpty()?"Singles":album,f.optLong("size",-1)));}page=data.optString("nextPageToken","");
 }while(!page.isEmpty());}
 static String safe(String s){String v=s.replaceAll("[^\\p{L}\\p{N} ._()&!'-]","_");return v.isEmpty()||v.equals(".")||v.equals("..")?"Music":v;}
 File local(File root,Track t){return new File(new File(root,safe(t.album)+"_"+Integer.toHexString(t.album.hashCode())),safe(t.name));}
 void download(File root,Track t)throws Exception{File dest=local(root,t);if(dest.isFile()&&(t.size<0||dest.length()==t.size))return;dest.getParentFile().mkdirs();File temp=File.createTempFile("track-",".part",root.getParentFile());HttpURLConnection c=null;try{c=connect("https://drive.google.com/uc?export=download&id="+Uri.encode(t.id));if(c.getContentType()!=null&&c.getContentType().contains("text/html"))throw new IOException("Drive returned a confirmation page");try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(temp)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}if(t.size>=0&&temp.length()!=t.size)throw new IOException("Incomplete download");if(!temp.renameTo(dest))throw new IOException("Cannot save track");}finally{if(c!=null)c.disconnect();temp.delete();}}
}
