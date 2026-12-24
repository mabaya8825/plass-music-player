package com.plass.music;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
public class Player extends MediaSessionService {
 private MediaSession session;
 @Override public void onCreate(){super.onCreate(); ExoPlayer p=new ExoPlayer.Builder(this).build();p.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true);p.setWakeMode(C.WAKE_MODE_LOCAL);p.setHandleAudioBecomingNoisy(true);session=new MediaSession.Builder(this,p).build();}
 @Override public MediaSession onGetSession(MediaSession.ControllerInfo info){return session;}
 @Override public void onDestroy(){if(session!=null){session.getPlayer().release();session.release();session=null;}super.onDestroy();}
}
