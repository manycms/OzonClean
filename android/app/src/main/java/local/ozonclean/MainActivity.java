package local.ozonclean;

import android.app.Activity;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Switch;

public final class MainActivity extends Activity {
    private TextView status, details;
    private SharedPreferences prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->update();
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int sp,int color){TextView v=new TextView(this);v.setText(value);v.setTextSize(sp);v.setTextColor(color);return v;}
    private void add(LinearLayout parent,View view,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(view,lp);}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);
        getWindow().setStatusBarColor(Color.rgb(20,33,45));
        getWindow().setNavigationBarColor(Color.rgb(20,33,45));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(246,248,250));
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(24),dp(32),dp(24),dp(24));scroll.addView(layout);
        TextView heading=text("Ozon Clean",32,0xff14212d);heading.setTypeface(null,android.graphics.Typeface.BOLD);add(layout,heading,0);
        add(layout,text("Автоматическое закрытие карточки «Поблагодарите продавца»",17,0xff364553),12);
        status=text("",20,0xff14212d);status.setTypeface(null,android.graphics.Typeface.BOLD);add(layout,status,30);
        Button settings=new Button(this);settings.setText("Открыть специальные возможности");settings.setAllCaps(false);settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));add(layout,settings,12);
        prefs=getSharedPreferences(CleanService.PREFS,MODE_PRIVATE);
        Switch visual=new Switch(this);visual.setText("Визуальное распознавание (Android 11+)");
        visual.setChecked(prefs.getBoolean("visual",true));visual.setEnabled(android.os.Build.VERSION.SDK_INT>=30);
        visual.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("visual",checked).apply());add(layout,visual,20);
        details=text("",15,0xff364553);add(layout,details,24);
        Button reset=new Button(this);reset.setText("Сбросить диагностику");reset.setAllCaps(false);
        reset.setOnClickListener(v->{boolean keep=prefs.getBoolean("visual",true);prefs.edit().clear().putBoolean("visual",keep).apply();update();});add(layout,reset,12);
        add(layout,text("Работает только в Ozon. При включенном визуальном режиме анализирует снимок экрана в памяти и нажимает распознанный крестик только после двух совпадений. Снимки не сохраняются и не передаются. Не использует интернет. Отключение - в специальных возможностях Android.",15,0xff364553),28);
        add(layout,text("1.0.1 · экспериментальная версия",12,0xff68737e),32);
        prefs=getSharedPreferences(CleanService.PREFS,MODE_PRIVATE);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();prefs.registerOnSharedPreferenceChangeListener(listener);update();}
    @Override protected void onPause(){prefs.unregisterOnSharedPreferenceChangeListener(listener);super.onPause();}
    private void update(){
        AccessibilityManager am=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        ComponentName wanted=new ComponentName(this,CleanService.class);boolean enabled=false;
        for(AccessibilityServiceInfo info:am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            if(info.getResolveInfo()!=null && info.getResolveInfo().serviceInfo!=null){
                ComponentName actual=new ComponentName(info.getResolveInfo().serviceInfo.packageName,info.getResolveInfo().serviceInfo.name);
                if(wanted.equals(actual)){enabled=true;break;}
            }
        }
        status.setText(enabled?"Служба включена":"Служба выключена");status.setTextColor(enabled?0xff16704a:0xff9b5422);
        details.setText("Команд закрытия: "+prefs.getInt("count",0)
            +"\nСобытия Ozon: "+prefs.getInt("events",0)+" · Проверки окна: "+prefs.getInt("scans",0)
            +"\nЗаголовки Accessibility: "+prefs.getInt("titles",0)+" · Нажатия: "+prefs.getInt("nodeClicks",0)
            +"\nКадры: "+prefs.getInt("frames",0)+" · Визуальные совпадения: "+prefs.getInt("matches",0)
            +"\nВизуальные нажатия: "+prefs.getInt("visualClicks",0)
            +"\n\nПоследний результат: "+prefs.getString("state","Пока нет событий."));
    }
}
