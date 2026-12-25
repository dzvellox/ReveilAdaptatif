package fr.reveiladaptatif;
import android.app.job.*;
import android.os.*;
public class SyncJob extends JobService {
    private volatile JobParameters running;
    @Override public boolean onStartJob(JobParameters p) {
        running=p;
        new Thread(()->{ Store.sync(this); new Handler(Looper.getMainLooper()).post(()->{if(running==p){running=null;jobFinished(p,false);}}); },"upplanning-sync").start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { running=null; return true; }
}
