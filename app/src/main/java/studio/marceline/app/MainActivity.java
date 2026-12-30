package studio.marceline.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(16,16,24), panel = Color.rgb(29,27,40), text = Color.rgb(244,240,250), muted = Color.rgb(174,165,190), accent = Color.rgb(183,140,255);
    @Override public void onCreate(Bundle state) { super.onCreate(state); buildDashboard(); }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,6,0,6);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return v;
    }
    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(bg);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(22,28,22,28); scroll.addView(root);
        root.addView(label("MARCELINE  /  STUDIOS",12,accent,true));
        root.addView(label("Your creator command center",27,text,true));
        root.addView(label("Independent studio • Android foundation 0.1.0",14,muted,false));
        root.addView(card("RESEARCH & TRENDS","Explore public creator formats, audience signals, and fresh story angles. Research integrations are not connected yet."));
        root.addView(card("IDEA & SCRIPT DESK","Turn an original concept into a hook, beat sheet, short script, and production checklist."));
        root.addView(card("PRODUCTION QUEUE","Track ideas, drafts, assets, review, and approved production tasks. No always-on worker is active yet."));
        root.addView(card("ASSET LIBRARY","Plan and organize reusable media assets. Cloud storage and media generation are not wired into this Android shell."));
        root.addView(card("QUALITY & APPROVAL","Review story clarity, pacing, audio, captions, rights, and platform fit before release."));
        root.addView(card("40-VIDEO LAUNCH TRACKER","YouTube: 20 videos • Facebook: 20 finance-education videos. Character/likeness tools remain locked until the stated milestone and reference approval."));
        root.addView(label("NEXT: connect the existing Marceline backend safely, then implement working module screens and queue services.",13,muted,false));
        setContentView(scroll);
    }
    private LinearLayout card(String title, String body) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(16,14,16,14); c.setBackgroundColor(panel);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); p.setMargins(0,14,0,0); c.setLayoutParams(p);
        c.addView(label(title,15,accent,true)); c.addView(label(body,14,text,false)); return c;
    }
}
