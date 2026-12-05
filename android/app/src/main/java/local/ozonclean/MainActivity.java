package local.ozonclean;

import android.app.Activity;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int INK=0xff172335, MUTED=0xff536272, BLUE=0xff1856e3,
        GREEN=0xff16704a, ORANGE=0xff9b5422, BG=0xfff3f5f8;
    private TextView status, hint, details, stepOneText;
    private Button appInfo, accessibility, openOzon;
    private SharedPreferences prefs;
    private boolean returningFromInfo, returningFromAccessibility;
    private int setupStage;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->update();
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int sp,int color){
        TextView v=new TextView(this);v.setText(value);v.setTextSize(sp);v.setTextColor(color);return v;
    }
    private TextView bold(String value,int sp,int color){TextView v=text(value,sp,color);v.setTypeface(null,Typeface.BOLD);return v;}
    private void add(LinearLayout parent,View view,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(view,lp);
    }
    private GradientDrawable rounded(int fill,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));return g;
    }
    private LinearLayout card(){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18),dp(17),dp(18),dp(17));c.setBackground(rounded(Color.WHITE,18));return c;
    }
    private Button button(String label, boolean primary, View.OnClickListener action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(15);
        b.setMinHeight(dp(48));b.setTextColor(primary?Color.WHITE:INK);
        b.setBackgroundTintList(ColorStateList.valueOf(primary?BLUE:0xffe6ebf2));
        b.setOnClickListener(action);return b;
    }
    private void startSetting(Intent i,Intent fallback){
        try{startActivity(i);}
        catch(ActivityNotFoundException|SecurityException e){
            if(fallback!=null)try{startActivity(fallback);return;}catch(ActivityNotFoundException|SecurityException ignored){}
            Toast.makeText(this,"Откройте нужный раздел в настройках Android вручную.",Toast.LENGTH_LONG).show();
        }
    }
    private void appDetails(){
        returningFromInfo=true;
        startSetting(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())),
            new Intent(Settings.ACTION_APPLICATION_SETTINGS));
    }
    private void accessibilitySettings(){
        returningFromAccessibility=true;
        startSetting(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),new Intent(Settings.ACTION_SETTINGS));
    }
    private void launchOzon(){
        try{
            Intent i=getPackageManager().getLaunchIntentForPackage(CloseRules.PACKAGE);
            if(i==null)throw new ActivityNotFoundException();
            startActivity(i);
        }catch(ActivityNotFoundException|SecurityException e){
            Toast.makeText(this,"Откройте приложение Ozon вручную.",Toast.LENGTH_LONG).show();
        }
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);prefs=getSharedPreferences(CleanService.PREFS,MODE_PRIVATE);setupStage=prefs.getInt("setupStage",0);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18),dp(25),dp(18),dp(24));scroll.addView(layout);
        android.widget.ImageView logo=new android.widget.ImageView(this);
        logo.setImageResource(local.ozonclean.R.drawable.ic_ozonclean);
        LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(dp(64),dp(64));layout.addView(logo,logoParams);
        add(layout,bold("OzonClean",30,INK),7);
        add(layout,text("Убирает карточку «Поблагодарите продавца» в Ozon.",15,MUTED),7);
        LinearLayout setup=card();add(layout,setup,18);
        status=bold("",21,INK);add(setup,status,0);
        hint=text("",14,MUTED);add(setup,hint,8);
        add(setup,bold("1. Откройте специальные возможности",16,INK),18);
        add(setup,text("Найдите OzonClean и попробуйте включить службу. Если Android запрещает доступ, закройте предупреждение и вернитесь сюда.",14,MUTED),6);
        accessibility=button("Открыть специальные возможности",true,v->accessibilitySettings());add(setup,accessibility,6);
        add(setup,bold("2. Разрешите доступ к настройкам",16,INK),15);
        stepOneText=text(Build.VERSION.SDK_INT>=33
            ?"После предупреждения откройте «О приложении». Нажмите три точки сверху справа и выберите «Разрешить доступ к настройкам». Подтвердите действие. Если служба уже включена, этот шаг пропустите."
            :"Если система не блокирует службу, этот шаг не нужен.",14,MUTED);
        add(setup,stepOneText,6);
        appInfo=button("Открыть «О приложении»",false,v->appDetails());add(setup,appInfo,6);
        Button retry=button("3. Вернуться в специальные возможности",true,v->accessibilitySettings());add(setup,retry,10);
        add(setup,text("Включите OzonClean, подтвердите системный диалог и вернитесь в приложение.",14,MUTED),6);
        openOzon=button("4. Открыть Ozon",true,v->launchOzon());add(setup,openOzon,10);
        LinearLayout options=card();add(layout,options,13);
        add(options,bold("Распознавание",17,INK),0);
        Switch visual=new Switch(this);visual.setText("Визуальный режим (Android 11+)");
        visual.setTextColor(INK);visual.setChecked(prefs.getBoolean("visual",true));
        visual.setEnabled(Build.VERSION.SDK_INT>=30);
        visual.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("visual",checked).apply());add(options,visual,9);
        add(options,text("Проверяет заголовок и крестик на двух кадрах. Диагностика показывает реальное время захвата и анализа. Снимки обрабатываются в памяти только в Ozon, не сохраняются и не передаются. При прокрутке нажатие может быть отложено.",13,MUTED),8);
        LinearLayout diag=card();add(layout,diag,13);
        add(diag,bold("Диагностика",17,INK),0);
        details=text("",14,MUTED);add(diag,details,8);
        Button reset=button("Сбросить диагностику",false,v->{
            // Keep the visual setting; reset only persisted diagnostic counters.
            SharedPreferences.Editor e=prefs.edit();
            for(String key:new String[]{"count","events","scans","titles","nodeClicks","frames","matches","visualClicks","state","captureMs","analysisMs","closeMs","captureErrors","captureErrorCode"})e.remove(key);
            e.apply();update();
        });add(diag,reset,10);
        add(layout,text("Версия 1.0.3 · Без root, VPN и доступа к интернету.\nОтключение - в специальных возможностях Android.",12,MUTED),18);
        setContentView(scroll);
    }
    @Override protected void onResume(){
        super.onResume();prefs.registerOnSharedPreferenceChangeListener(listener);update();
        if(returningFromAccessibility){
            returningFromAccessibility=false;
            if(!serviceEnabled()){setupStage=1;prefs.edit().putInt("setupStage",1).apply();}
        }
        if(returningFromInfo){
            returningFromInfo=false;
            if(!serviceEnabled()){setupStage=2;prefs.edit().putInt("setupStage",2).apply();}
        }
        update();
    }
    @Override protected void onPause(){prefs.unregisterOnSharedPreferenceChangeListener(listener);super.onPause();}
    private boolean serviceEnabled(){
        AccessibilityManager am=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        if(am==null)return false;
        ComponentName wanted=new ComponentName(this,CleanService.class);
        for(AccessibilityServiceInfo info:am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            if(info.getResolveInfo()!=null&&info.getResolveInfo().serviceInfo!=null){
                ComponentName actual=new ComponentName(info.getResolveInfo().serviceInfo.packageName,info.getResolveInfo().serviceInfo.name);
                if(wanted.equals(actual))return true;
            }
        }
        return false;
    }
    private void update(){
        if(status==null||details==null)return;
        boolean enabled=serviceEnabled();
        status.setText(enabled?"Служба включена":"Требуется настройка");
        status.setTextColor(enabled?GREEN:ORANGE);
        hint.setText(enabled?"Готово. OzonClean будет работать при открытом Ozon.":setupStage==2?"Если разрешили доступ, нажмите кнопку шага 3.":setupStage==1?"Если Android показал предупреждение, теперь откройте «О приложении» (шаг 2).":"Начните со специальных возможностей (шаг 1).");
        accessibility.setText(enabled?"Настройки службы":"Открыть специальные возможности");
        openOzon.setEnabled(enabled);openOzon.setAlpha(enabled?1f:.55f);
        details.setText("Команд закрытия: "+prefs.getInt("count",0)
            +"\nСобытия Ozon: "+prefs.getInt("events",0)+" · Проверки: "+prefs.getInt("scans",0)
            +"\nЗаголовки Accessibility: "+prefs.getInt("titles",0)+" · Нажатия: "+prefs.getInt("nodeClicks",0)
            +"\nКадры: "+prefs.getInt("frames",0)+" · Совпадения: "+prefs.getInt("matches",0)
            +"\nВизуальные нажатия: "+prefs.getInt("visualClicks",0)
            +"\nПоследний кадр: "+prefs.getInt("captureMs",0)+" мс · Анализ: "+prefs.getInt("analysisMs",0)+" мс"
            +"\nОт первого совпадения до команды: "+prefs.getInt("closeMs",0)+" мс"
            +"\nОшибки захвата: "+prefs.getInt("captureErrors",0)+" · Код: "+prefs.getInt("captureErrorCode",0)
            +"\n\nПоследний результат: "+prefs.getString("state","Пока нет событий."));
    }
}
