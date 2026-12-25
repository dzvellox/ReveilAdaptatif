package fr.reveiladaptatif;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;

final class Morning {
    static int dp(View v,int n) {
        return Math.round(n*v.getResources().getDisplayMetrics().density);
    }

    static void action(Button b,boolean primary) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(primary?0xff13594f:0xffe1eee6);
        bg.setCornerRadius(dp(b,18));
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x25004638),bg,null));
        b.setTextColor(primary?Color.WHITE:0xff124c44);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(b,50));
        b.setPadding(dp(b,10),dp(b,10),dp(b,10),dp(b,10));
        b.setElevation(0);
        b.setStateListAnimator(null);
        b.setAllCaps(false);
    }

    static void horizon(LinearLayout panel) {
        ImageView hills=new ImageView(panel.getContext());
        hills.setScaleType(ImageView.ScaleType.FIT_XY);
        hills.setImageResource(R.drawable.horizon);
        hills.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int edge=panel.getPaddingLeft();
        panel.setPadding(edge,panel.getPaddingTop(),edge,0);
        panel.setClipToPadding(false);
        panel.setClipToOutline(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(panel,94));
        lp.setMargins(-edge,0,-edge,0);
        panel.addView(hills,lp);
    }
}
