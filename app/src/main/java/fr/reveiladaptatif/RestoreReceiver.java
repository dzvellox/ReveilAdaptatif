package fr.reveiladaptatif;
import android.content.*;
public class RestoreReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        Store.restore(c); Store.ensureJob(c);
    }
}
