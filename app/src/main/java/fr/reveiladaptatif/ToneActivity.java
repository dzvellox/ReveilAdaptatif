package fr.reveiladaptatif;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.EnumMap;

public class ToneActivity extends Activity {
    private static final int BG=0xfffbf8f1, GREEN=0xff13594f, INK=0xff152e28, MUTED=0xff52675f;
    private final EnumMap<Tone, RadioButton> radios=new EnumMap<>(Tone.class);
    private final EnumMap<Tone, Button> buttons=new EnumMap<>(Tone.class);
    private MediaPlayer preview;
    private Tone playing;
    private TextView status;
    // Both activities and the alarm service operate on the main thread.
    private static ToneActivity visible;
    static void stopActivePreview(){if(visible!=null)visible.stopPreview();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void add(LinearLayout parent,View child,int margin){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);parent.addView(child,lp);}
    private LinearLayout card(){LinearLayout l=col();GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(22));l.setBackground(d);l.setPadding(dp(16),dp(12),dp(16),dp(12));return l;}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(GREEN);Morning.action(b,false);b.setOnClickListener(v->action.run());return b;}
    @Override public void onCreate(Bundle state){super.onCreate(state);setVolumeControlStream(AudioManager.STREAM_ALARM);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout root=col();root.setPadding(dp(20),dp(16),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});scroll.requestApplyInsets();
        add(root,button("‹ Retour au réveil",this::finish),0);
        add(root,text("PERSONNALISATION",12,GREEN,true),16);
        add(root,text("Mes sonneries",28,INK,true),5);
        add(root,text("Écoute un extrait, puis touche le nom pour choisir ta sonnerie.",15,MUTED,false),5);
        status=text("",15,GREEN,true);add(root,status,14);
        for(Tone tone:Tone.values()){
            LinearLayout c=card();add(root,c,10);
            RadioButton radio=new RadioButton(this);radio.setText(tone.label);radio.setTextColor(INK);radio.setTextSize(17);radio.setMinHeight(dp(48));radio.setButtonTintList(ColorStateList.valueOf(GREEN));
            radio.setOnClickListener(v->select(tone));radios.put(tone,radio);add(c,radio,0);
            add(c,text(tone.description,14,MUTED,false),2);
            Button listen=button("Écouter",()->play(tone));buttons.put(tone,listen);add(c,listen,7);
        }
        add(root,text("Le choix est enregistré automatiquement. Les sons sont intégrés à l’application et disponibles hors connexion. Le volume est celui des alarmes Android.",13,MUTED,false),16);
        updateSelection();
    }
    @Override protected void onResume(){super.onResume();visible=this;updateSelection();}
    @Override protected void onPause(){stopPreview();if(visible==this)visible=null;super.onPause();}
    @Override protected void onDestroy(){stopPreview();if(visible==this)visible=null;super.onDestroy();}
    private void select(Tone tone){
        if(!tone.select(this))Toast.makeText(this,"Impossible d’enregistrer la sonnerie.",Toast.LENGTH_SHORT).show();
        updateSelection();
    }
    private void updateSelection(){Tone selected=Tone.selected(this);status.setText("Sonnerie choisie : "+selected.label);for(Tone t:Tone.values()){RadioButton r=radios.get(t);if(r!=null){
            r.setChecked(t==selected);
            LinearLayout panel=(LinearLayout)r.getParent();
            ((GradientDrawable)panel.getBackground()).setColor(t==selected?0xffffebcc:Color.WHITE);
            Morning.action(buttons.get(t),t==selected);
            buttons.get(t).setContentDescription(buttons.get(t).getText()+" · "+t.label);
        }}}
    private void play(Tone tone){
        if(RingService.isRinging()){stopPreview();Toast.makeText(this,"Arrête le réveil avant d’écouter un extrait.",Toast.LENGTH_SHORT).show();return;}
        if(playing==tone){stopPreview();return;}
        stopPreview();
        try {
            preview=tone.createPlayer(this,false);playing=tone;
            preview.setOnCompletionListener(p->{if(preview==p)stopPreview();});
            preview.setOnErrorListener((p,what,extra)->{if(preview==p)stopPreview();return true;});
            buttons.get(tone).setText("Arrêter l’extrait");updateSelection();preview.start();
        }catch(Exception e){stopPreview();Toast.makeText(this,"Impossible de lire cet extrait.",Toast.LENGTH_SHORT).show();}
    }
    private void stopPreview(){
        MediaPlayer p=preview;preview=null;playing=null;
        if(p!=null){try{p.release();}catch(Exception ignored){}}
        for(Button b:buttons.values())b.setText("Écouter");updateSelection();
    }
}
