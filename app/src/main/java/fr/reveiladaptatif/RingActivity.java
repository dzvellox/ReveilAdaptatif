package fr.reveiladaptatif;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class RingActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable monitor=new Runnable(){public void run(){if(!RingService.isRinging())finish();else handler.postDelayed(this,250);}};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void stop(){RingService.stopRinging(this);finish();}
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff174942);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        scroll.addView(l);
        TextView label=new TextView(this);
        label.setText("C’est l’heure !");
        label.setTextColor(0xffffdfa8);
        label.setTextSize(24);
        label.setPadding(0,dp(22),0,0);
        l.addView(label);
        TextClock clock=new TextClock(this);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTimeZone("Europe/Paris");
        clock.setGravity(Gravity.CENTER);
        clock.setTextColor(Color.WHITE);
        clock.setMaxLines(1);
        clock.setAutoSizeTextTypeUniformWithConfiguration(24,80,2,android.util.TypedValue.COMPLEX_UNIT_SP);
        l.addView(clock,-1,dp(120));
        Button stop=new Button(this);
        stop.setText("Arrêter le réveil");
        Morning.action(stop,false);
        stop.setTextSize(21);
        stop.setMinHeight(dp(80));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(24),dp(10),dp(24),dp(28));
        l.addView(stop,lp);
        stop.setOnClickListener(v->stop());
        Morning.horizon(l);
        setContentView(scroll);
        scroll.requestApplyInsets();
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(monitor);handler.postDelayed(monitor,300);}
    @Override protected void onPause(){handler.removeCallbacks(monitor);super.onPause();}
    @Override public void onBackPressed(){stop();}
}
