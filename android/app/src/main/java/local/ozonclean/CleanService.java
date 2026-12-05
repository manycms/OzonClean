package local.ozonclean;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Point;
import android.hardware.HardwareBuffer;
import android.os.Build;
import android.view.Display;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class CleanService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean alive, foreground, captureBusy, awaitingVerify, gesturePending;
    private long nextScan=Long.MAX_VALUE, lastScan=-3000, lastCapture=-3000, priorTime;
    private long lastScroll=-3000, captureBackoffUntil, verifyAfter;
    private int verifyChecks, activeWindow=-1;
    private final java.util.HashMap<String,Integer> counters=new java.util.HashMap<>();
    private VisualRules.Match prior, blocked;
    private int priorWindow=-1;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Runnable scan=()->{nextScan=Long.MAX_VALUE;inspect();};
    private boolean flushScheduled;
    private final Runnable flush=()->{flushScheduled=false;flushCounters();};
    private final Runnable pulse=new Runnable(){
        @Override public void run(){
            if(!alive)return;
            requestScan(0);
            handler.postDelayed(this,foreground?ScanTiming.ACTIVE_PULSE:ScanTiming.IDLE_PULSE);
        }
    };
    private void requestScan(long delay){
        if(!alive)return;
        long at=SystemClock.uptimeMillis()+Math.max(0,delay);
        if(at>=nextScan)return;
        handler.removeCallbacks(scan);nextScan=at;handler.postAtTime(scan,at);
    }
    private long lastAttempt = -3000;
    private static final int MAX_NODES = 250;
    static final String PREFS = "clean_status";
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || !CloseRules.PACKAGE.contentEquals(event.getPackageName() == null ? "" : event.getPackageName())) return;
        bump("events");
        if(event.getEventType()==AccessibilityEvent.TYPE_VIEW_SCROLLED)lastScroll=SystemClock.uptimeMillis();
        requestScan(ScanTiming.EVENT_DELAY);
    }
    @Override protected void onServiceConnected(){
        super.onServiceConnected();alive=true;
        state("Служба подключена. Ожидание окна Ozon.",false);
        handler.removeCallbacks(pulse);handler.post(pulse);
    }
    @Override public void onInterrupt(){handler.removeCallbacks(scan);nextScan=Long.MAX_VALUE;prior=null;}
    @Override public void onDestroy(){
        alive=false;flushCounters();handler.removeCallbacksAndMessages(null);
        worker.shutdownNow();super.onDestroy();
    }
    private void metric(String key,long value){getSharedPreferences(PREFS,MODE_PRIVATE).edit().putInt(key,(int)Math.min(Integer.MAX_VALUE,Math.max(0,value))).apply();}
    private void bump(String key){
        counters.put(key,counters.getOrDefault(key,0)+1);
        if(!flushScheduled){flushScheduled=true;handler.postDelayed(flush,500);}
    }
    private void flushCounters(){
        if(counters.isEmpty())return;
        SharedPreferences p=getSharedPreferences(PREFS,MODE_PRIVATE);
        SharedPreferences.Editor e=p.edit();
        for(java.util.Map.Entry<String,Integer> item:counters.entrySet())
            e.putInt(item.getKey(),p.getInt(item.getKey(),0)+item.getValue());
        counters.clear();e.apply();
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private boolean ozon(AccessibilityNodeInfo node) { return node != null && CloseRules.PACKAGE.contentEquals(node.getPackageName() == null ? "" : node.getPackageName()); }
    private void state(String value, boolean click) {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!click && value.equals(p.getString("state", ""))) return;
        SharedPreferences.Editor e=p.edit().putString("state", value);
        if (click) e.putInt("count", p.getInt("count",0)+1);
        e.apply();
    }
    private boolean exactTitle(AccessibilityNodeInfo n) {
        return ozon(n) && n.isVisibleToUser() && (CloseRules.title(n.getText()) || CloseRules.title(n.getContentDescription()));
    }
    private boolean closeSignal(AccessibilityNodeInfo n) {
        return ozon(n) && n.isVisibleToUser() && n.isEnabled()
            && (CloseRules.closeLabel(n.getText()) || CloseRules.closeLabel(n.getContentDescription()) || CloseRules.closeId(n.getViewIdResourceName()));
    }
    private boolean inHeader(AccessibilityNodeInfo title, AccessibilityNodeInfo button) {
        Rect t=new Rect(), b=new Rect(); title.getBoundsInScreen(t); button.getBoundsInScreen(b);
        return CloseRules.geometry(t.left,t.top,t.right,t.bottom,b.left,b.top,b.right,b.bottom,dp(80),dp(26));
    }
    private boolean clickable(AccessibilityNodeInfo n) {
        return n.isClickable() || (n.getActions() & AccessibilityNodeInfo.ACTION_CLICK) != 0;
    }
    private AccessibilityNodeInfo clickableAncestor(AccessibilityNodeInfo n, AccessibilityNodeInfo boundary, AccessibilityNodeInfo title) {
        AccessibilityNodeInfo current=AccessibilityNodeInfo.obtain(n);
        for(int i=0;current!=null && i<3;i++) {
            if (current.equals(boundary) || current.equals(title) || !ozon(current) || !inHeader(title,current)) {current.recycle();return null;}
            if (current.isEnabled() && current.isVisibleToUser() && clickable(current)) return current;
            AccessibilityNodeInfo parent=current.getParent();current.recycle();current=parent;
        }
        if(current!=null) current.recycle();
        return null;
    }
    private List<AccessibilityNodeInfo> candidates(AccessibilityNodeInfo scope, AccessibilityNodeInfo title) {
        ArrayList<AccessibilityNodeInfo> result=new ArrayList<>();
        ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();queue.add(AccessibilityNodeInfo.obtain(scope));
        int inspected=0;
        while(!queue.isEmpty() && inspected++<MAX_NODES) {
            AccessibilityNodeInfo n=queue.removeFirst();
            try {
                if (!ozon(n) || !n.isVisibleToUser()) continue;
                if (closeSignal(n) && inHeader(title,n)) {
                    AccessibilityNodeInfo b=clickableAncestor(n,scope,title);
                    if (b!=null) {
                        if (result.contains(b)) b.recycle(); else result.add(b);
                    }
                }
                for(int i=0;i<n.getChildCount() && queue.size()<MAX_NODES;i++) {
                    AccessibilityNodeInfo child=n.getChild(i);if(child!=null)queue.addLast(child);
                }
            } finally { n.recycle(); }
        }
        boolean incomplete=!queue.isEmpty();
        while(!queue.isEmpty()) queue.removeFirst().recycle();
        if(incomplete) { for(AccessibilityNodeInfo n:result)n.recycle(); result.clear(); }
        return result;
    }
    private AccessibilityNodeInfo findButton(AccessibilityNodeInfo title) {
        AccessibilityNodeInfo scope=title.getParent();
        for(int depth=0;scope!=null && depth<5;depth++) {
            AccessibilityNodeInfo parent=null;
            try {
                if(!ozon(scope)) return null;
                Rect bounds=new Rect();scope.getBoundsInScreen(bounds);
                // Limit the search to a header/card-sized common ancestor, not the whole page.
                if(bounds.height()>dp(360)) return null;
                List<AccessibilityNodeInfo> found=candidates(scope,title);
                if(found.size()==1) return found.get(0);
                if(found.size()>1) { for(AccessibilityNodeInfo n:found)n.recycle();return null; }
                parent=scope.getParent();
            } finally {scope.recycle();}
            scope=parent;
        }
        if(scope!=null)scope.recycle();
        return null;
    }
    private void inspect() {
        long now=SystemClock.uptimeMillis();
        if(!alive)return;
        long delay=ScanTiming.remaining(now,lastScan,ScanTiming.SCAN_GAP);
        if(delay>0){requestScan(delay);return;}
        lastScan=now;
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null || !ozon(root)){
            if(root!=null)root.recycle();
            foreground=false;activeWindow=-1;prior=null;blocked=null;awaitingVerify=false;return;
        }
        foreground=true;bump("scans");
        try {
            int window=root.getWindowId();
            if(activeWindow!=window){activeWindow=window;prior=null;blocked=null;awaitingVerify=false;}
            if(gesturePending)return;
            if(awaitingVerify&&visualEnabled()){
                if(now<verifyAfter){requestScan(verifyAfter-now);return;}
                captureVisual(window);return;
            }else if(awaitingVerify)awaitingVerify=false;
            if(now-lastAttempt<ScanTiming.ACTION_COOLDOWN){
                requestScan(ScanTiming.remaining(now,lastAttempt,ScanTiming.ACTION_COOLDOWN));return;
            }
            if(Build.VERSION.SDK_INT>=30&&visualEnabled()&&(prior!=null||blocked!=null)){
                captureVisual(window);return;
            }
            List<AccessibilityNodeInfo> hits=root.findAccessibilityNodeInfosByText(CloseRules.TITLE);
            try {
                AccessibilityNodeInfo title=null;
                boolean multiple=false;
                if(hits!=null)for(AccessibilityNodeInfo n:hits)if(exactTitle(n)){
                    if(title!=null&&!title.equals(n)){multiple=true;break;}
                    title=n;
                }
                if(title!=null&&!multiple){
                    bump("titles");
                    AccessibilityNodeInfo button=findButton(title);
                    if(button!=null)try{
                        if(active(window,null) && title.refresh() && exactTitle(title) && button.refresh()
                            && ozon(button)&&button.isEnabled()&&button.isVisibleToUser()&&clickable(button)&&inHeader(title,button)){
                            AccessibilityNodeInfo verified=findButton(title);
                            boolean valid=verified!=null&&verified.equals(button);
                            if(verified!=null)verified.recycle();
                            if(valid){
                                lastAttempt=now;
                                if(button.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                                    prior=null;beginVerification();bump("nodeClicks");
                                    state("Команда закрытия через Accessibility отправлена.",true);return;
                                }
                            }
                        }
                    }finally{button.recycle();}
                }
                if(Build.VERSION.SDK_INT<30){
                    state(title==null?"Заголовок не доступен через Accessibility.":"Однозначная кнопка закрытия недоступна.",false);
                    return;
                }
                captureVisual(window);
            }finally{if(hits!=null)for(AccessibilityNodeInfo n:hits)n.recycle();}
        }catch(RuntimeException e){state("Ошибка проверки окна: "+e.getClass().getSimpleName(),false);}
        finally{root.recycle();}
    }

    private boolean active(int window,Point point){
        AccessibilityNodeInfo n=getRootInActiveWindow();
        try{
            if(!alive||!ozon(n)||n.getWindowId()!=window)return false;
            if(point==null)return true;
            Rect b=new Rect();n.getBoundsInScreen(b);
            if(!b.contains(point.x,point.y))return false;
            // Do not touch if a higher window (keyboard, dialog, overlay) covers the target.
            List<AccessibilityWindowInfo> windows=getWindows();
            if(windows==null||windows.isEmpty())return false;
            int layer=Integer.MIN_VALUE;
            for(AccessibilityWindowInfo w:windows)if(w.getId()==window)layer=w.getLayer();
            if(layer==Integer.MIN_VALUE)return false;
            for(AccessibilityWindowInfo w:windows)if(w.getId()!=window&&w.getLayer()>=layer){
                Rect other=new Rect();w.getBoundsInScreen(other);
                if(other.contains(point.x,point.y))return false;
            }
            return true;
        }finally{if(n!=null)n.recycle();}
    }
    private Point displaySize(){
        Point p=new Point();
        ((WindowManager)getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealSize(p);
        return p;
    }
    private boolean visualEnabled(){
        return getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean("visual",true);
    }
    private void captureVisual(int window){
        if(Build.VERSION.SDK_INT<30||!visualEnabled()||captureBusy||!active(window,null))return;
        long now=SystemClock.uptimeMillis();
        long delay=ScanTiming.captureDelay(now,lastCapture,prior!=null||awaitingVerify,captureBackoffUntil);
        if(delay>0){requestScan(delay);return;}
        Point size=displaySize();
        if(size.y<=size.x||size.x<320){state("Визуальный режим: нужен вертикальный экран.",false);return;}
        captureBusy=true;lastCapture=now;
        try{
            takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
                @Override public void onFailure(int error){
                    captureBusy=false;prior=null;bump("captureErrors");metric("captureErrorCode",error);
                    long retry=error==ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT?ScanTiming.RATE_RETRY:ScanTiming.CAPTURE_BACKOFF;
                    captureBackoffUntil=SystemClock.uptimeMillis()+retry;
                    if(alive&&active(window,null)){
                        state("Захват экрана недоступен. Код Android: "+error,false);
                        requestScan(retry);
                    }
                }
                @Override public void onSuccess(ScreenshotResult result){
                    metric("captureMs",SystemClock.uptimeMillis()-now);
                    HardwareBuffer buffer=result.getHardwareBuffer();
                    Bitmap hardware=null,copy=null,scaled=null;
                    boolean submitted=false;
                    try{
                        if(!active(window,null)||!visualEnabled())return;
                        hardware=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
                        if(hardware==null)return;
                        int ow=hardware.getWidth(),oh=hardware.getHeight();
                        if(Math.abs(ow/(double)oh-size.x/(double)size.y)>.025)return;
                        copy=hardware.copy(Bitmap.Config.ARGB_8888,false);
                        if(copy==null)return;
                        int w=Math.min(720,ow),h=Math.round(oh*w/(float)ow);
                        scaled=(w==ow&&h==oh)?copy:Bitmap.createScaledBitmap(copy,w,h,true);
                        int[] pixels=new int[w*h];
                        scaled.getPixels(pixels,0,w,0,0,w,h);
                        bump("frames");
                        worker.execute(()->{
                            long began=SystemClock.uptimeMillis();
                            VisualRules.Match match=null;boolean failed=false;
                            try{match=VisualRules.find(pixels,w,h);}catch(RuntimeException e){failed=true;}
                            finally{java.util.Arrays.fill(pixels,0);}
                            final VisualRules.Match found=match;final boolean bad=failed;final long elapsed=SystemClock.uptimeMillis()-began;
                            handler.post(()->{
                                captureBusy=false;metric("analysisMs",elapsed);
                                if(bad){prior=null;state("Ошибка распознавания кадра.",false);requestScan(ScanTiming.CAPTURE_BACKOFF);}
                                else handleVisual(window,size,now,found);
                            });
                        });
                        submitted=true;
                    }catch(RuntimeException e){state("Ошибка визуального анализа: "+e.getClass().getSimpleName(),false);}
                    finally{
                        if(scaled!=null&&scaled!=copy)scaled.recycle();
                        if(copy!=null)copy.recycle();
                        if(hardware!=null)hardware.recycle();
                        buffer.close();
                        if(!submitted)captureBusy=false;
                    }
                }
            });
        }catch(RuntimeException e){captureBusy=false;prior=null;state("Не удалось запустить визуальную проверку.",false);}
    }
    private void beginVerification(){
        awaitingVerify=Build.VERSION.SDK_INT>=30&&visualEnabled();
        verifyChecks=0;verifyAfter=SystemClock.uptimeMillis()+ScanTiming.VERIFY_SETTLE;
        if(awaitingVerify)requestScan(ScanTiming.VERIFY_SETTLE);
    }
    private void handleVisual(int window,Point size,long requested,VisualRules.Match match){
        long now=SystemClock.uptimeMillis();
        if(!visualEnabled()||!active(window,null)||!size.equals(displaySize())||!ScanTiming.fresh(requested,now)){
            prior=null;requestScan(ScanTiming.EVENT_DELAY);return;
        }
        if(match==null){
            prior=null;blocked=null;
            if(awaitingVerify){awaitingVerify=false;state("После закрытия визуальная карточка больше не распознается.",false);}
            else state("Ozon открыт. Точный визуальный шаблон карточки не найден.",false);
            return;
        }
        bump("matches");
        if(awaitingVerify){
            if(++verifyChecks<2){
                verifyAfter=now+ScanTiming.FRAME_GAP;requestScan(ScanTiming.FRAME_GAP);return;
            }
            awaitingVerify=false;blocked=match;prior=null;
            state("Карточка еще видна после команды. Повторное нажатие заблокировано.",false);return;
        }
        if(blocked!=null&&blocked.same(match))return;
        if(blocked!=null)blocked=null;
        if(priorWindow!=window||!match.same(prior)||!ScanTiming.canConfirm(priorTime,requested)){
            prior=match;priorWindow=window;priorTime=requested;
            state("Визуальная карточка найдена. Проверяю второй кадр.",false);
            requestScan(ScanTiming.remaining(now,lastCapture,ScanTiming.FRAME_GAP));return;
        }
        // Accessibility gestures cancel an ongoing touch. Avoid acting during recent scrolling.
        if(now-lastScroll<ScanTiming.SCROLL_QUIET){
            prior=match;priorTime=requested;
            requestScan(Math.max(ScanTiming.remaining(now,lastCapture,ScanTiming.FRAME_GAP),
                ScanTiming.remaining(now,lastScroll,ScanTiming.SCROLL_QUIET)));return;
        }
        prior=null;
        Point tap=new Point(Math.round(match.x*size.x/(float)match.w),Math.round(match.y*size.y/(float)match.h));
        if(!active(window,tap)){state("Нажатие отменено: другое окно перекрывает крестик.",false);return;}
        metric("closeMs",now-priorTime);
        lastAttempt=now;blocked=match;gesturePending=true;
        Path path=new Path();path.moveTo(tap.x,tap.y);
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,60)).build();
        boolean sent=dispatchGesture(g,new GestureResultCallback(){
            @Override public void onCompleted(GestureDescription gesture){
                gesturePending=false;
                if(active(window,null))beginVerification();
                bump("visualClicks");state("Визуальное нажатие выполнено. Проверяю исчезновение.",true);
            }
            @Override public void onCancelled(GestureDescription gesture){
                gesturePending=false;state("Android отменил визуальное нажатие.",false);
            }
        },handler);
        if(!sent){gesturePending=false;state("Android не принял визуальное нажатие.",false);}
    }
}
