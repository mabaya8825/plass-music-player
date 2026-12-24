package com.plass.music;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.session.*;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
 int bg=0xff101916, panel=0xff20312a, green=0xff59d99a;
 LinearLayout root, body, nav; TextView now; Button play; MediaController player;
 ListenableFuture<MediaController> future; ArrayList<File> songs=new ArrayList<>();
 String tab="Albums"; android.os.Handler handler=new android.os.Handler();
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(12,12,12,12);return t;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);GradientDrawable d=new GradientDrawable();d.setColor(panel);d.setCornerRadius(20);b.setBackground(d);b.setOnClickListener(v->r.run());return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);root=column();root.setBackgroundColor(bg);root.setPadding(18,20,18,12);setContentView(root);
 TextView title=text("PLASS  /  MUSIC",26);title.setTypeface(null,Typeface.BOLD);title.setTextColor(green);root.addView(title);root.addView(text("Your collection. Your music.",14));
 nav=new LinearLayout(this);for(String s:new String[]{"Albums","Songs","Offline"}){Button n=button(s,()->{tab=s;refresh();});nav.addView(n,new LinearLayout.LayoutParams(0,52,1));}root.addView(nav);
 ScrollView scroll=new ScrollView(this);body=column();scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 now=text("Nothing playing",16);root.addView(now);LinearLayout controls=new LinearLayout(this);
 controls.addView(button("Previous",()->{if(player!=null)player.seekToPreviousMediaItem();}),new LinearLayout.LayoutParams(0,60,1));
 play=button("Play",()->{if(player!=null){if(player.isPlaying())player.pause();else player.play();}});controls.addView(play,new LinearLayout.LayoutParams(0,60,1));
 controls.addView(button("Next",()->{if(player!=null)player.seekToNextMediaItem();}),new LinearLayout.LayoutParams(0,60,1));root.addView(controls);
 future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,Player.class))).buildAsync();future.addListener(()->{try{player=future.get();}catch(Exception e){now.setText("Playback service unavailable");}},getMainExecutor());refresh();handler.post(tick);}
 Runnable tick=new Runnable(){public void run(){if(player!=null){MediaItem m=player.getCurrentMediaItem();now.setText(m==null?"Nothing playing":String.valueOf(m.mediaMetadata.title));play.setText(player.isPlaying()?"Pause":"Play");}handler.postDelayed(this,500);}};
 File library(){File f=new File(getFilesDir(),"music");f.mkdirs();return f;}
 void scan(File f){File[] a=f.listFiles();if(a!=null){Arrays.sort(a);for(File x:a)if(x.isDirectory())scan(x);else songs.add(x);}}
 void refresh(){songs.clear();scan(library());body.removeAllViews();body.addView(text(tab,25));body.addView(text(songs.size()+" downloaded tracks",14));body.addView(button("Import music from Drive or device",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(i,10);}));
 if(songs.isEmpty()){body.addView(text("Your library is empty",22));body.addView(text("Choose your audio files from Google Drive or your phone. Imported music is stored locally for offline listening.",16));}
 else {body.addView(button("Play all",()->start(songs,0)));if(tab.equals("Albums")){TreeMap<String,ArrayList<File>> albums=new TreeMap<>();for(File f:songs)albums.computeIfAbsent(f.getParentFile().getName(),k->new ArrayList<>()).add(f);for(String a:albums.keySet()){ArrayList<File> list=albums.get(a);body.addView(text(a+"  •  "+list.size()+" tracks",20));for(int j=0;j<list.size();j++){final int k=j;body.addView(button(list.get(j).getName(),()->start(list,k)));}}}else for(int j=0;j<songs.size();j++){final int k=j;body.addView(button(songs.get(j).getName(),()->start(songs,k)));}}}
 void start(List<File> list,int index){if(player==null)return;ArrayList<MediaItem> items=new ArrayList<>();for(File f:list)items.add(new MediaItem.Builder().setUri(Uri.fromFile(f)).setMediaMetadata(new MediaMetadata.Builder().setTitle(f.getName()).setAlbumTitle(f.getParentFile().getName()).build()).build());player.setMediaItems(items,index,0);player.prepare();player.play();}
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=10||res!=RESULT_OK||data==null)return;ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int j=0;j<data.getClipData().getItemCount();j++)uris.add(data.getClipData().getItemAt(j).getUri());}else if(data.getData()!=null)uris.add(data.getData());EditText input=new EditText(this);input.setHint("Album name");new android.app.AlertDialog.Builder(this).setTitle("Import to album").setView(input).setPositiveButton("Download",(d,w)->{String album=input.getText().toString().trim().replaceAll("[^a-zA-Z0-9 _.-]","_");if(album.isEmpty()||album.equals(".")||album.equals(".."))album="Imported";final String folder=album;Toast.makeText(this,"Importing music…",Toast.LENGTH_SHORT).show();Executors.newSingleThreadExecutor().execute(()->{int count=0;File dir=new File(library(),folder);dir.mkdirs();for(Uri u:uris){File temp=null;try{String name="track-"+System.nanoTime();try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int col=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(col>=0)name=c.getString(col);}}name=new File(name).getName();if(name.equals(".")||name.equals(".."))continue;File dest=new File(dir,name);if(dest.exists())continue;temp=File.createTempFile("import-",".part",getCacheDir());try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(temp)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}if(temp.renameTo(dest))count++;}catch(Exception e){}finally{if(temp!=null)temp.delete();}}final int done=count;runOnUiThread(()->{refresh();Toast.makeText(this,done+" tracks imported",Toast.LENGTH_LONG).show();});});}).setNegativeButton("Cancel",null).show();}
 @Override protected void onDestroy(){handler.removeCallbacks(tick);if(future!=null)MediaController.releaseFuture(future);super.onDestroy();}
}
