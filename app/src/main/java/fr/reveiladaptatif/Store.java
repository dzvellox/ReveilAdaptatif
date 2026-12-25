package fr.reveiladaptatif;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

final class Store {
    static final String CHANNEL = "wake_alarm_v1", STATUS_CHANNEL = "wake_changes_v1";
    static final int TEST = 9, JOB = 100;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("wake", Context.MODE_PRIVATE); }
    static int delay(Context c) { var p=prefs(c); return p.getInt("prep",45)+p.getInt("trip",20)+p.getInt("margin",10); }
    static boolean allowed(Context c) { return Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms(); }
    static boolean enabled(Context c) { return prefs(c).getBoolean("enabled",false); }
    static synchronized void save(Context c, String url, int prep, int trip, int margin, boolean on) {
        var p=prefs(c);
        p.edit().putString("url",url).putInt("prep",prep).putInt("trip",trip).putInt("margin",margin).putBoolean("enabled",on).commit();
        if (!on) cancelAll(c);
        else if (p.getString("cachedUrl","").equals(url)) restore(c);
        ensureJob(c);
    }
    static void ensureJob(Context c) {
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if (prefs(c).getString("url", "").isEmpty()) { js.cancel(JOB); return; }
        if (js.getPendingJob(JOB)==null) js.schedule(new JobInfo.Builder(JOB,new ComponentName(c,SyncJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(30*60*1000L).build());
    }
    static String normalize(String url) {
        url=url.trim();
        if (url.startsWith("webcal://")) url="https://"+url.substring(9);
        if (url.startsWith("http://")) url="https://"+url.substring(7);
        if (url.isEmpty()) return url;
        try { URL u=new URL(url); if (!u.getProtocol().equals("https") || u.getHost().isEmpty() || u.getUserInfo()!=null) throw new Exception(); }
        catch(Exception e) { throw new IllegalArgumentException("Colle une URL iCalendar HTTPS valide."); }
        return url;
    }
    static String download(String url) throws Exception {
        URL current = new URL(url);
        for (int i=0;i<5;i++) {
            if (!current.getProtocol().equals("https")) throw new IOException("Redirection non sécurisée refusée.");
            HttpURLConnection conn=(HttpURLConnection)current.openConnection();
            conn.setInstanceFollowRedirects(false); conn.setConnectTimeout(12000); conn.setReadTimeout(12000);
            conn.setRequestProperty("Accept","text/calendar, */*");
            try {
                int code=conn.getResponseCode();
                if (code>=300 && code<400) { String location=conn.getHeaderField("Location"); if(location==null) throw new IOException("Redirection invalide."); current=new URL(current,location); continue; }
                if(code!=200) throw new IOException("Serveur UPplanning : HTTP "+code);
                try(InputStream in=conn.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                    byte[] buf=new byte[8192]; int n;
                    while((n=in.read(buf))!=-1) { if(out.size()+n>4*1024*1024) throw new IOException("Agenda trop volumineux."); out.write(buf,0,n); }
                    return new String(out.toByteArray(),StandardCharsets.UTF_8);
                }
            } finally { conn.disconnect(); }
        }
        throw new IOException("Trop de redirections.");
    }
    private static final Object SYNC_LOCK=new Object();
    static void sync(Context c) { synchronized(SYNC_LOCK){syncOnce(c);} }
    private static void syncOnce(Context c) {
        var p=prefs(c); String url=p.getString("url", "");
        if(url.isEmpty()) return;
        try {
            String raw=download(url);
            var courses=CalendarEngine.parse(raw);
            synchronized(Store.class) {
                if (!url.equals(p.getString("url",""))) return;
                p.edit().putString("cache",raw).putString("cachedUrl",url).putLong("lastSync",System.currentTimeMillis()).putString("error", "").commit();
                if(enabled(c)) apply(c,CalendarEngine.plan(courses,Instant.now(),delay(c)),true);
            }
        } catch(Exception e) {
            synchronized(Store.class) {
                if(url.equals(p.getString("url",""))) {
                    // Do not leak calendar URLs in logs or in the UI.
                    String msg = e instanceof IllegalArgumentException && e.getMessage()!=null && !e.getMessage().contains("://") ? e.getMessage() : "Impossible de synchroniser. Vérifie le lien et la connexion.";
                    p.edit().putString("error",msg).apply();
                }
            }
        }
    }
    static List<CalendarEngine.Day> preview(Context c) {
        String raw=prefs(c).getString("cache","");
        if(raw.isEmpty()) return Collections.emptyList();
        try { return CalendarEngine.plan(CalendarEngine.parse(raw),Instant.now(),delay(c)); }
        catch(Exception e) { return Collections.emptyList(); }
    }
    static JSONObject scheduled(Context c) {
        try { return new JSONObject(prefs(c).getString("alarms","{}")); } catch(Exception e) { return new JSONObject(); }
    }
    static int idFor(LocalDate date) { return (int)date.toEpochDay()+100000; }
    static PendingIntent alarmIntent(Context c, int id, long at, int flags) {
        return PendingIntent.getBroadcast(c,id,new Intent(c,AlarmReceiver.class).putExtra("id",id).putExtra("at",at),flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static void setAlarm(Context c,int id,long at) {
        PendingIntent show=PendingIntent.getActivity(c,id,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(at,show),alarmIntent(c,id,at,PendingIntent.FLAG_UPDATE_CURRENT));
    }
    static void cancel(Context c,int id) {
        PendingIntent pi=alarmIntent(c,id,0,PendingIntent.FLAG_NO_CREATE);
        if(pi!=null) { c.getSystemService(AlarmManager.class).cancel(pi); pi.cancel(); }
    }
    static synchronized void cancelAll(Context c) {
        var old=scheduled(c); var keys=old.keys(); while(keys.hasNext()) cancel(c,Integer.parseInt(keys.next()));
        prefs(c).edit().putString("alarms","{}").commit();
    }
    static synchronized void restore(Context c) {
        if(!enabled(c)) return;
        if(!allowed(c)) return;
        var p=prefs(c);
        // If a new source is awaiting validation, keep the old actual schedule, even after reboot.
        if(!p.getString("url", "").equals(p.getString("cachedUrl",""))) {
            var old=scheduled(c); var keys=old.keys();
            while(keys.hasNext()) { String k=keys.next(); long at=old.optLong(k); if(at>System.currentTimeMillis()) try {setAlarm(c,Integer.parseInt(k),at);} catch(SecurityException ignored){} }
            return;
        }
        var days=preview(c); if(!days.isEmpty()) apply(c,days,false);
    }
    static synchronized void apply(Context c,List<CalendarEngine.Day> days,boolean notify) {
        if(!enabled(c) || !allowed(c)) return;
        JSONObject old=scheduled(c), next=new JSONObject(); long now=System.currentTimeMillis();
        try {
            for(var day:days) {
                if(day.wake()==null || day.wake().toEpochMilli()<=now) continue;
                // A day whose alarm already rang must not be re-armed by a later class change.
                if(prefs(c).getString("lastRungDay", "").equals(day.date().toString())) continue;
                int id=idFor(day.date()); long at=day.wake().toEpochMilli();
                setAlarm(c,id,at); next.put(String.valueOf(id),at);
            }
            var keys=old.keys(); while(keys.hasNext()) { String k=keys.next(); if(!next.has(k)) cancel(c,Integer.parseInt(k)); }
            prefs(c).edit().putString("alarms",next.toString()).commit();
            if(notify && old.length()>0 && !sameFuture(old,next,now)) changed(c);
        } catch(Exception e) { prefs(c).edit().putString("error","Programmation des réveils impossible. Vérifie les autorisations.").apply(); }
    }
    static boolean sameFuture(JSONObject a, JSONObject b,long now) {
        var keys=a.keys(); while(keys.hasNext()){String k=keys.next(); if(a.optLong(k)>now && a.optLong(k)!=b.optLong(k)) return false;}
        keys=b.keys(); while(keys.hasNext()){String k=keys.next(); if(a.optLong(k)!=b.optLong(k)) return false;} return true;
    }
    static void channels(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel(CHANNEL,"Réveil",NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null,null); ch.enableVibration(false); ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC); nm.createNotificationChannel(ch);
        nm.createNotificationChannel(new NotificationChannel(STATUS_CHANNEL,"Modifications du planning",NotificationManager.IMPORTANCE_DEFAULT));
    }
    static void changed(Context c) {
        channels(c);
        var pi=PendingIntent.getActivity(c,5,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try { c.getSystemService(NotificationManager.class).notify(5,new Notification.Builder(c,STATUS_CHANNEL).setSmallIcon(fr.reveiladaptatif.R.drawable.ic_alarm).setContentTitle("Réveils actualisés").setContentText("Ton emploi du temps a changé.").setContentIntent(pi).setAutoCancel(true).build()); } catch(SecurityException ignored) {}
    }
}
