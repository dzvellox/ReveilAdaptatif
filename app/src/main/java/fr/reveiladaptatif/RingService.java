package fr.reveiladaptatif;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;

public class RingService extends Service {
    static final String ACTION_STOP="fr.reveiladaptatif.STOP_RING";
    private static volatile boolean ringing=false;
    private static RingService current;
    static boolean isRinging(){return ringing;}
    // All callers (activities and receiver) run on the main thread. Silence immediately,
    // then stop the service; never start a fresh service just to deliver a stop command.
    static void stopRinging(Context c){
        if(current!=null){current.silence();current.stopForeground(STOP_FOREGROUND_REMOVE);}
        c.stopService(new Intent(c,RingService.class));
    }
    @Override public void onCreate(){super.onCreate();current=this;}
    private MediaPlayer player;
    private Vibrator vibrator;
    private final Handler handler=new Handler(Looper.getMainLooper());
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i,int flags,int startId) {
        if(i!=null && (ACTION_STOP.equals(i.getAction()) || "stop".equals(i.getAction()))) {silence();stopSelf();return START_NOT_STICKY;}
        Store.channels(this);
        boolean test=i!=null&&i.getBooleanExtra("test",false);
        PendingIntent show=PendingIntent.getActivity(this,20,new Intent(this,RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getBroadcast(this,21,new Intent(this,AlarmReceiver.class).setAction(ACTION_STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,Store.CHANNEL).setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(test?"Test du réveil":"C’est l’heure de te lever !").setContentText("Appuie sur Arrêter pour couper la sonnerie.").setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(show).setFullScreenIntent(show,true)
            .addAction(new Notification.Action.Builder(null,"Arrêter",stop).build());
        ToneActivity.stopActivePreview();
        ringing=true;
        startForeground(40,b.build());
        if(player==null) {
            Tone chosen=Tone.selected(this);
            if(!startTone(chosen) && chosen!=Tone.CLASSIC) startTone(Tone.CLASSIC);
        }
        vibrator=(Vibrator)getSystemService(VIBRATOR_SERVICE);
        if(vibrator!=null && vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,400,600,400,1800},0));
        handler.removeCallbacksAndMessages(null); handler.postDelayed(this::stopSelf,10*60*1000L);
        return START_NOT_STICKY;
    }
    private boolean startTone(Tone tone) {
        try { player=tone.createPlayer(this,true); player.start(); return true; }
        catch(Exception e) { if(player!=null){try{player.release();}catch(Exception ignored){}player=null;} return false; }
    }
    private void silence() {
        ringing=false;
        handler.removeCallbacksAndMessages(null);
        if(player!=null){try{player.stop();}catch(Exception ignored){}try{player.release();}catch(Exception ignored){}player=null;}
        if(vibrator!=null){try{vibrator.cancel();}catch(Exception ignored){}vibrator=null;}
    }
    @Override public void onDestroy() { silence(); if(current==this)current=null; stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy(); }
}
