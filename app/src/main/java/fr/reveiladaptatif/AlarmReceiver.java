package fr.reveiladaptatif;
import android.content.*;
import java.time.*;
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if(RingService.ACTION_STOP.equals(i.getAction())) { RingService.stopRinging(c); return; }
        int id=i.getIntExtra("id",-1); long at=i.getLongExtra("at",0);
        if(id!=Store.TEST) {
            if(!Store.enabled(c) || Store.scheduled(c).optLong(String.valueOf(id))!=at) return;
            Store.prefs(c).edit().putString("lastRungDay",LocalDate.ofEpochDay(id-100000L).toString()).commit();
        }
        try { c.startForegroundService(new Intent(c,RingService.class).putExtra("test",id==Store.TEST)); }
        catch(Exception e) { Store.prefs(c).edit().putString("error","Android n’a pas autorisé la sonnerie. Vérifie les réglages de batterie.").apply(); }
    }
}
