package fr.reveiladaptatif;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.PowerManager;

/** Stable keys: adding or reordering sounds does not change existing selections. */
enum Tone {
    CLASSIC("classic", "Classique", "La sonnerie originale.", R.raw.wake),
    SOFT("soft", "Réveil doux", "Une mélodie calme et progressive.", R.raw.wake_soft),
    BELLS("bells", "Carillon", "Des notes claires, façon petites cloches.", R.raw.wake_bells),
    DIGITAL("digital", "Digital", "Des bips électroniques rythmés.", R.raw.wake_digital),
    STRONG("strong", "Énergique", "Un motif plus marqué et répétitif.", R.raw.wake_strong);

    final String key, label, description;
    final int resource;
    Tone(String key, String label, String description, int resource) {
        this.key=key; this.label=label; this.description=description; this.resource=resource;
    }
    static Tone selected(Context context) {
        String key=Store.prefs(context).getString("alarmTone", CLASSIC.key);
        for (Tone tone: values()) if(tone.key.equals(key)) return tone;
        return CLASSIC;
    }
    boolean select(Context context) {
        return Store.prefs(context).edit().putString("alarmTone", key).commit();
    }
    MediaPlayer createPlayer(Context context, boolean loop) throws Exception {
        MediaPlayer player=new MediaPlayer();
        try {
            player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            if(loop) player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
            try (var afd=context.getResources().openRawResourceFd(resource)) {
                player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            }
            player.setLooping(loop);
            player.prepare();
            return player;
        } catch(Exception e) { player.release(); throw e; }
    }
}
