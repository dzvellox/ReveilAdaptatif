package fr.reveiladaptatif;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=0xfffbf8f1, INK=0xff152e28, GREEN=0xff13594f, MUTED=0xff52675f, WHITE=Color.WHITE;
    private EditText url,prep,trip,margin;
    private Switch enabled;
    private LinearLayout list;
    private TextView heroTime,heroDetail,status,permissions;
    private Button save, toneButton, stopButton;
    private boolean syncing=false;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable ticker=new Runnable(){public void run(){render();handler.postDelayed(this,5000);}};
    private final DateTimeFormatter time=DateTimeFormatter.ofPattern("HH:mm",Locale.FRANCE), date=DateTimeFormatter.ofPattern("EEEE d MMMM",Locale.FRANCE);
    private int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private void add(LinearLayout l,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);l.addView(v,p);}
    private LinearLayout card(int color){LinearLayout l=col();l.setBackground(shape(color,20));l.setPadding(dp(18),dp(17),dp(18),dp(17));return l;}
    private Button button(String s,boolean filled,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(filled?WHITE:GREEN);b.setTextSize(15);Morning.action(b,filled);b.setOnClickListener(v->r.run());return b;}
    private EditText field(String s,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setMinHeight(dp(48));e.setText(s);e.setTextSize(16);e.setInputType(type);e.setPadding(dp(10),dp(9),dp(10),dp(9));e.setBackground(shape(0xffedf2ed,10));return e;}
    @Override public void onCreate(Bundle b){super.onCreate(b); Store.channels(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout root=col();root.setPadding(dp(20),dp(20),dp(20),dp(32));scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets.consumeSystemWindowInsets();});scroll.requestApplyInsets();
        var now=LocalTime.now(CalendarEngine.PARIS);
        add(root,text("POITIERS    /    "+date.format(LocalDate.now(CalendarEngine.PARIS)).toUpperCase(Locale.FRANCE),12,GREEN,true),0);
        add(root,text(now.getHour()<18?"Bonjour !":"Bonsoir !",32,INK,true),5);
        LinearLayout hero=card(0xff174942);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        add(root,hero,16);
        TextView caption=text("PROCHAIN RÉVEIL",12,0xffd0e7dc,true);
        caption.setLetterSpacing(.14f);
        caption.setGravity(Gravity.CENTER);
        add(hero,caption,4);
        heroTime=text("--:--",70,WHITE,true);
        heroTime.setGravity(Gravity.CENTER);
        heroTime.setLetterSpacing(-.04f);
        heroTime.setIncludeFontPadding(false);
        heroTime.setMaxLines(1);
        heroTime.setAutoSizeTextTypeUniformWithConfiguration(22,70,2,android.util.TypedValue.COMPLEX_UNIT_SP);
        add(hero,heroTime,4);
        heroDetail=text("",16,0xffffdfa8,false);
        heroDetail.setGravity(Gravity.CENTER);
        add(hero,heroDetail,2);
        Morning.horizon(hero);
        stopButton=button("Arrêter le réveil",true,()->RingService.stopRinging(this));
        add(root,stopButton,10);
        LinearLayout shortcuts=new LinearLayout(this);
        add(root,shortcuts,12);
        var half=new LinearLayout.LayoutParams(0,-1,1);
        half.rightMargin=dp(5);
        shortcuts.addView(button("Mes cours du jour",true,()->startActivity(new Intent(this,AgendaActivity.class))),half);
        toneButton=button("Sonneries",false,()->startActivity(new Intent(this,ToneActivity.class)));
        shortcuts.addView(toneButton,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout controls=card(WHITE);
        LinearLayout access=card(WHITE);
        boolean setup=Store.prefs(this).getString("url","").isEmpty();
        Button settings=button("",false,()->{});
        Runnable showSettings=()->{
            boolean open=controls.getVisibility()==View.VISIBLE;
            access.setVisibility(controls.getVisibility());
            settings.setText(open?"Masquer les réglages":"Réglages et test du réveil");
        };
        controls.setVisibility(setup || !Store.allowed(this) || !Store.enabled(this)?View.VISIBLE:View.GONE);
        settings.setOnClickListener(v->{
            controls.setVisibility(controls.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);
            showSettings.run();
        });
        showSettings.run();
        add(root,settings,10);
        status=text("",13,MUTED,false);
        add(root,status,9);
        add(root,controls,12);
        enabled=new Switch(this);enabled.setText("Réveil automatique");enabled.setTextColor(INK);enabled.setTextSize(17);enabled.setChecked(Store.enabled(this));add(controls,enabled,0);
        enabled.setOnCheckedChangeListener((v,on)->{if(!on){var p=Store.prefs(this);Store.save(this,p.getString("url",""),p.getInt("prep",45),p.getInt("trip",20),p.getInt("margin",10),false);RingService.stopRinging(this);render();}else status.setText("Enregistre les réglages pour activer le réveil.");});
        add(controls,text("Lien iCalendar UPplanning",14,INK,true),16);
        url=field(Store.prefs(this).getString("url",""),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);url.setHint("https://…/anonymous_cal.jsp?…");add(controls,url,7);
        add(controls,button("Ouvrir le tutoriel de l’université",false,()->open("https://tuto.appli.univ-poitiers.fr/tutos/messagerie-collaborative-ajout-dun-calendrier-upplanning/")),4);
        add(controls,text("Temps avant le premier cours (minutes)",14,INK,true),15);
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);add(controls,row,6);
        prep=number(row,"Préparation",Store.prefs(this).getInt("prep",45));trip=number(row,"Trajet",Store.prefs(this).getInt("trip",20));margin=number(row,"Marge",Store.prefs(this).getInt("margin",10));
        save=button("Enregistrer et synchroniser",true,this::saveAndSync);add(controls,save,15);

        add(root,access,15);add(access,text("Vérifier le réveil",19,INK,true),0);
        permissions=text("",14,MUTED,false);add(access,permissions,7);
        if(Build.VERSION.SDK_INT>=31)add(access,button("Autoriser les alarmes exactes",false,()->openSetting(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)),6);
        if(Build.VERSION.SDK_INT>=33)add(access,button("Autoriser les notifications",false,this::notificationPermission),5);
        if(Build.VERSION.SDK_INT>=34)add(access,button("Autoriser l’écran de réveil",false,()->openSetting(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)),5);
        add(access,button("Tester dans 15 secondes",true,this::test),7);
        add(access,text("Monte le volume des alarmes et teste aussi écran verrouillé.",12,MUTED,false),7);
        add(root,text("Ta semaine",21,INK,true),20);add(root,text("Les horaires sont calculés dans le fuseau de Paris.",13,MUTED,false),4);
        list=col();add(root,list,10);add(root,text("Sans cours, pas de réveil. Les données restent sur ton téléphone.",13,MUTED,false),12);
        Store.ensureJob(this);Store.restore(this);render();
    }
    private EditText number(LinearLayout row,String label,int value){LinearLayout cell=col();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);row.addView(cell,p);add(cell,text(label,12,MUTED,false),0);EditText e=field(String.valueOf(value),InputType.TYPE_CLASS_NUMBER);add(cell,e,5);return e;}
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("Aucun navigateur disponible.");}}
    private void openSetting(String action){try{startActivity(new Intent(action,Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Ouvre les paramètres Android de l’application.");}}
    private void notificationPermission(){if(Build.VERSION.SDK_INT>=33){if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)toast("Notifications déjà autorisées.");else requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);}}
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void saveAndSync(){if(syncing)return;try{
        int a=Integer.parseInt(prep.getText().toString()),b=Integer.parseInt(trip.getText().toString()),c=Integer.parseInt(margin.getText().toString());
        if(a<0||b<0||c<0||a>720||b>720||c>720||a+b+c>720)throw new IllegalArgumentException("Le délai total doit être compris entre 0 et 720 minutes.");
        String link=Store.normalize(url.getText().toString());if(link.isEmpty())throw new IllegalArgumentException("Ajoute ton lien iCalendar UPplanning.");
        url.setText(link);Store.save(this,link,a,b,c,enabled.isChecked());syncing=true;save.setEnabled(false);render();
        new Thread(()->{Store.sync(getApplicationContext());runOnUiThread(()->{syncing=false;save.setEnabled(true);render();});},"manual-sync").start();
        if(enabled.isChecked()&&!Store.allowed(this))toast("Autorise les alarmes exactes pour programmer le réveil.");
        }catch(NumberFormatException e){toast("Renseigne les trois durées en minutes.");}catch(Exception e){toast(e.getMessage()==null?"Réglages invalides.":e.getMessage());}}
    private void test(){if(!Store.allowed(this)){toast("Autorise d’abord les alarmes exactes.");return;}try{Store.setAlarm(this,Store.TEST,System.currentTimeMillis()+15000);toast("Test programmé dans 15 secondes. Verrouille ton écran.");}catch(Exception e){toast("Test impossible.");}}
    @Override protected void onResume(){super.onResume();Store.restore(this);Store.ensureJob(this);handler.removeCallbacks(ticker);handler.post(ticker);}
    @Override protected void onPause(){handler.removeCallbacks(ticker);super.onPause();}
    private void render(){if(list==null)return;stopButton.setVisibility(RingService.isRinging()?View.VISIBLE:View.GONE);toneButton.setText("Sonneries · "+Tone.selected(this).label);var p=Store.prefs(this);long now=System.currentTimeMillis(),next=Long.MAX_VALUE;var alarms=Store.scheduled(this);var keys=alarms.keys();while(keys.hasNext()){long at=alarms.optLong(keys.next());if(at>now&&at<next)next=at;}
        boolean exact=Store.allowed(this), on=Store.enabled(this);if(on&&exact&&next!=Long.MAX_VALUE){var d=Instant.ofEpochMilli(next).atZone(CalendarEngine.PARIS);heroTime.setText(time.format(d));heroDetail.setText(date.format(d));}else{heroTime.setText("--:--");heroDetail.setText(p.getString("url","").isEmpty()?"Ajoute ton agenda pour commencer":!on?"Réveil automatique désactivé":!exact?"Autorisation des alarmes requise":"Aucun réveil à venir dans l’agenda");}
        boolean notif=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
        boolean full=Build.VERSION.SDK_INT<34||getSystemService(NotificationManager.class).canUseFullScreenIntent();
        permissions.setText((exact?"✓":"!")+" Alarmes exactes  ·  "+(notif?"✓":"!")+" Notifications\n"+(full?"✓":"!")+" Écran verrouillé");
        long last=p.getLong("lastSync",0);String error=p.getString("error", "");boolean sourceChanged=!p.getString("url","").equals(p.getString("cachedUrl",""));
        String msg=syncing?"Synchronisation en cours…":last==0?"Agenda pas encore synchronisé.":"Dernière synchronisation : "+DateTimeFormatter.ofPattern("dd/MM à HH:mm",Locale.FRANCE).format(Instant.ofEpochMilli(last).atZone(CalendarEngine.PARIS));
        if(!error.isEmpty())msg+="\n"+error+" Les anciens réveils sont conservés si possible.";
        if(sourceChanged&&last>0)msg+="\nAncien agenda conservé : nouveau lien non validé.";
        if(last>0&&now-last>24*3600000L)msg+="\nAttention : données de plus de 24 h.";
        if(on&&!exact)msg+="\nAucun réveil garanti sans autorisation.";
        status.setText(msg);list.removeAllViews();
        var days=Store.preview(this);if(days.isEmpty()){add(list,text("Le planning apparaîtra après la première synchronisation.",14,MUTED,false),0);return;}
        for(int i=0;i<Math.min(7,days.size());i++){var d=days.get(i);LinearLayout card=card(i==0?0xffffebcc:WHITE);add(list,card,i==0?0:7);add(card,text(date.format(d.date()),16,INK,true),0);
            if(d.course()==null){add(card,text("Aucun cours prévu",14,MUTED,false),4);continue;}
            String course=d.course().title();add(card,text("Premier cours : "+time.format(d.course().start().atZone(CalendarEngine.PARIS))+" · "+course,14,MUTED,false),5);
            long at=alarms.optLong(String.valueOf(Store.idFor(d.date())));boolean active=on&&exact&&at>now;
            add(card,text(active?"Réveil à "+time.format(Instant.ofEpochMilli(at).atZone(CalendarEngine.PARIS)):(d.wake().toEpochMilli()<=now?"Heure du réveil passée":"Prévu : "+time.format(d.wake().atZone(CalendarEngine.PARIS))+" · non armé"),18,active?GREEN:MUTED,true),6);
        }
    }
}
