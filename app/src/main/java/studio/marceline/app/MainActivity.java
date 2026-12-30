package studio.marceline.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.app.AlertDialog;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(16,16,24), panel = Color.rgb(29,27,40), text = Color.rgb(244,240,250), muted = Color.rgb(174,165,190), accent = Color.rgb(183,140,255);
    private final ArrayList<String> ideaList = new ArrayList<>();
    private LinearLayout root;
    @Override public void onCreate(Bundle state) { super.onCreate(state); loadIdeas(); buildDashboard(); }
    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,6,0,6);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return v;
    }
    private Button button(String value, Runnable action) {
        Button b = new Button(this); b.setText(value); b.setTextColor(text); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(bg);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(22,28,22,28); scroll.addView(root);
        root.addView(label("MARCELINE  /  STUDIOS",12,accent,true));
        root.addView(label("Your creator command center",27,text,true));
        root.addView(label("Independent studio • Android foundation 0.1.1",14,muted,false));
        root.addView(button("+ Add an idea", this::addIdea));
        root.addView(button("View idea desk", this::showIdeas));
        root.addView(card("RESEARCH & TRENDS","Public creator-format research and trend intelligence. Live research connectors are not connected yet."));
        root.addView(card("IDEA & SCRIPT DESK","Capture and organize original ideas locally on this device."));
        root.addView(card("PRODUCTION QUEUE","Production tracking is a starter workflow; no always-on worker is active."));
        root.addView(card("ASSET LIBRARY","Media catalog and cloud storage integration are not connected yet."));
        root.addView(card("QUALITY & APPROVAL","Review story, pacing, captions, rights, and platform fit before release."));
        root.addView(card("40-VIDEO LAUNCH TRACKER","YouTube: 20 videos • Facebook: 20 finance-education videos. Character/likeness tools remain locked until milestone and reference approval."));
        root.addView(label("MVP: local idea capture is active. Cloud sync, generation, research, rendering, and publishing remain future integrations.",13,muted,false));
        setContentView(scroll);
    }
    private void loadIdeas() { String saved=getSharedPreferences("studio",MODE_PRIVATE).getString("ideas",""); if(!saved.isEmpty()) for(String item:saved.split("\\n")) if(!item.trim().isEmpty()) ideaList.add(item); }\n    private void saveIdeas() { getSharedPreferences("studio",MODE_PRIVATE).edit().putString("ideas",String.join("\\n",ideaList)).apply(); }\n    private void addIdea() {
        EditText input = new EditText(this); input.setHint("Describe an original video idea"); input.setTextColor(text); input.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("New creator idea").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save", (d,w) -> {
            String value=input.getText().toString().trim(); if(!value.isEmpty()){ideaList.add(value); saveIdeas(); showIdeas();}
        }).show();
    }
    private void showIdeas() {
        root.removeAllViews(); root.addView(label("IDEA DESK",22,accent,true)); root.addView(button("← Back to studio",this::buildDashboard)); root.addView(button("+ Add idea",this::addIdea));
        if(ideaList.isEmpty()) root.addView(label("No ideas saved yet. Tap Add idea to start your local draft list.",15,muted,false));
        for(int i=0;i<ideaList.size();i++) root.addView(card("IDEA "+(i+1),ideaList.get(i)));
        setContentView(root);
    }
    private LinearLayout card(String title, String body) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(16,14,16,14); c.setBackgroundColor(panel);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); p.setMargins(0,14,0,0); c.setLayoutParams(p);
        c.addView(label(title,15,accent,true)); c.addView(label(body,14,text,false)); return c;
    }
}
