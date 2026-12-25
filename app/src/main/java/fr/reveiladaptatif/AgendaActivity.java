package fr.reveiladaptatif;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class AgendaActivity extends Activity {
    private static final int BG=0xfffbf8f1,GREEN=0xff13594f,INK=0xff152e28,MUTED=0xff52675f;
    private final DateTimeFormatter time=DateTimeFormatter.ofPattern("HH:mm",Locale.FRANCE),dayFormat=DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",Locale.FRANCE),syncFormat=DateTimeFormatter.ofPattern("dd/MM à HH:mm",Locale.FRANCE);
    private LocalDate day=LocalDate.now(CalendarEngine.PARIS);
    private TextView heading,summary,status;
    private LinearLayout courses;
    private Button refresh;
    private boolean syncing;
    private long renderedSync=-1,minute=-1;
    private String renderedError="";
    private LocalDate renderedToday;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable ticker=new Runnable(){public void run(){var p=Store.prefs(AgendaActivity.this);if(System.currentTimeMillis()/60000!=minute||p.getLong("lastSync",0)!=renderedSync||!p.getString("error","").equals(renderedError)||!LocalDate.now(CalendarEngine.PARIS).equals(renderedToday))render();handler.postDelayed(this,3000);}};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void add(LinearLayout parent,View child,int margin){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);parent.addView(child,lp);}
    private LinearLayout card(){LinearLayout l=col();GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(22));l.setBackground(d);l.setPadding(dp(16),dp(14),dp(16),dp(14));return l;}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(GREEN);Morning.action(b,false);b.setOnClickListener(v->action.run());return b;}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null){String saved=state.getString("date");if(saved!=null)day=LocalDate.parse(saved);}
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);LinearLayout root=col();root.setPadding(dp(20),dp(16),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});scroll.requestApplyInsets();
        add(root,button("‹ Retour au réveil",this::finish),0);add(root,text("UPPLANNING    /    POITIERS",12,GREEN,true),16);add(root,text("Mes cours",28,INK,true),5);
        LinearLayout nav=new LinearLayout(this);nav.setOrientation(0);add(root,nav,16);
        Button prev=button("‹",()->{day=day.minusDays(1);render();});prev.setContentDescription("Jour précédent");nav.addView(prev,new LinearLayout.LayoutParams(dp(54),-2));
        Button today=button("Aujourd’hui",()->{day=LocalDate.now(CalendarEngine.PARIS);render();});Morning.action(today,true);nav.addView(today,new LinearLayout.LayoutParams(0,-2,1));
        Button next=button("›",()->{day=day.plusDays(1);render();});next.setContentDescription("Jour suivant");nav.addView(next,new LinearLayout.LayoutParams(dp(54),-2));
        heading=text("",23,INK,true);add(root,heading,15);summary=text("",15,MUTED,false);add(root,summary,4);
        courses=col();add(root,courses,8);refresh=button("Actualiser l’emploi du temps",this::sync);add(root,refresh,16);status=text("",13,MUTED,false);add(root,status,5);render();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("date",day.toString());}
    @Override protected void onResume(){super.onResume();render();handler.removeCallbacks(ticker);handler.postDelayed(ticker,3000);}
    @Override protected void onPause(){handler.removeCallbacks(ticker);super.onPause();}
    private void sync(){if(syncing)return;if(Store.prefs(this).getString("url","").isEmpty()){Toast.makeText(this,"Ajoute ton lien UPplanning sur la page Réveil.",Toast.LENGTH_LONG).show();return;}syncing=true;refresh.setEnabled(false);render();new Thread(()->{Store.sync(getApplicationContext());runOnUiThread(()->{if(isDestroyed())return;syncing=false;refresh.setEnabled(true);render();});},"agenda-sync").start();}
    private void render(){var p=Store.prefs(this);if(day.equals(renderedToday))day=LocalDate.now(CalendarEngine.PARIS);minute=System.currentTimeMillis()/60000;renderedToday=LocalDate.now(CalendarEngine.PARIS);renderedSync=p.getLong("lastSync",0);renderedError=p.getString("error","");heading.setText(dayFormat.format(day));courses.removeAllViews();
        String raw=p.getString("cache","");String message=syncing?"Actualisation en cours…":renderedSync==0?"Agenda pas encore synchronisé.":"Dernière synchronisation : "+syncFormat.format(Instant.ofEpochMilli(renderedSync).atZone(CalendarEngine.PARIS));
        if(!renderedError.isEmpty())message+="\n"+renderedError;if(renderedSync>0&&!p.getString("url","").equals(p.getString("cachedUrl","")))message+="\nAncien agenda affiché : nouveau lien non validé.";if(renderedSync>0&&System.currentTimeMillis()-renderedSync>24*3600000L)message+="\nAttention : données de plus de 24 h.";status.setText(message);
        if(raw.isEmpty()){summary.setText("Aucun agenda enregistré");add(courses,text("Configure ton lien UPplanning puis synchronise.",15,MUTED,false),12);return;}
        List<CalendarEngine.Course> all;try{all=CalendarEngine.coursesOn(CalendarEngine.parse(raw),day);}catch(RuntimeException e){summary.setText("Agenda indisponible");add(courses,text("Actualise l’emploi du temps.",15,MUTED,false),12);return;}
        summary.setText(all.size()==0?"Aucun cours dans l’agenda":all.size()==1?"1 cours":all.size()+" cours");
        if(all.isEmpty()){LinearLayout c=card();add(c,text("Aucun cours affiché",20,GREEN,true),0);add(c,text("Aucun cours enregistré à cette date.",14,MUTED,false),5);add(courses,c,8);return;}
        Instant now=Instant.now();
        boolean upcoming=false;
        for(var course:all){
            LinearLayout c=card();
            boolean current=course.end()!=null&&!course.start().isAfter(now)&&course.end().isAfter(now);
            boolean next=day.equals(renderedToday)&&!upcoming&&course.start().isAfter(now);
            if(next) upcoming=true;
            if(current||next){
                ((GradientDrawable)c.getBackground()).setColor(current?0xffffebcc:0xffe1eee6);
                add(c,text(current?"EN COURS":"À VENIR",12,GREEN,true),0);
            }
            String hours=time.format(course.start().atZone(CalendarEngine.PARIS));if(course.end()!=null){var end=course.end().atZone(CalendarEngine.PARIS);hours+=" – "+time.format(end);if(!end.toLocalDate().equals(day))hours+=" (+"+java.time.temporal.ChronoUnit.DAYS.between(day,end.toLocalDate())+" j)";}
            add(c,text(hours,17,GREEN,true),0);add(c,text(course.title(),19,INK,true),5);if(!course.location().trim().isEmpty())add(c,text("Salle / lieu : "+course.location(),14,MUTED,false),6);add(courses,c,8);}
    }
}
