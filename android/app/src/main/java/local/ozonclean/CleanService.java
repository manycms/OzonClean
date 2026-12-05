package local.ozonclean;

import android.accessibilityservice.AccessibilityService;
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
    private boolean scheduled;
    private final Runnable scan = () -> { scheduled=false; inspect(); };
    private long lastAttempt = -3000;
    private static final int MAX_NODES = 250;
    static final String PREFS = "clean_status";
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || !CloseRules.PACKAGE.contentEquals(event.getPackageName() == null ? "" : event.getPackageName())) return;
        // Coalesce bursts without postponing the scan indefinitely.
        if (!scheduled) { scheduled=true; handler.postDelayed(scan,110); }
    }
    @Override public void onInterrupt() { handler.removeCallbacks(scan); scheduled=false; }
    @Override public void onDestroy() { handler.removeCallbacks(scan); super.onDestroy(); }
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
        if(SystemClock.uptimeMillis()-lastAttempt<1800)return;
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return;
        List<AccessibilityNodeInfo> hits=null;
        try {
            if(!ozon(root))return;
            hits=root.findAccessibilityNodeInfosByText(CloseRules.TITLE);
            if(hits==null)return;
            AccessibilityNodeInfo title=null;
            for(AccessibilityNodeInfo n:hits)if(exactTitle(n)){
                if(title!=null && !title.equals(n)) {state("Найдено несколько заголовков. Ничего не нажато.",false);return;}
                title=n;
            }
            if(title==null)return;
            AccessibilityNodeInfo button=findButton(title);
            if(button==null){state("Заголовок найден, но однозначная кнопка закрытия недоступна.",false);return;}
            try {
                AccessibilityNodeInfo active=getRootInActiveWindow();
                boolean same=ozon(active) && active.getWindowId()==root.getWindowId();
                if(active!=null)active.recycle();
                if(!same || !title.refresh() || !exactTitle(title) || !button.refresh() || !ozon(button)
                    || !button.isVisibleToUser() || !button.isEnabled() || !clickable(button) || !inHeader(title,button))return;
                // Recheck identity after refresh: a virtualized control may have been replaced.
                AccessibilityNodeInfo verified=findButton(title);
                boolean valid=verified!=null && verified.equals(button);
                if(verified!=null)verified.recycle();
                if(!valid)return;
                lastAttempt=SystemClock.uptimeMillis();
                boolean clicked=button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                state(clicked?"Команда закрытия выполнена.":"Ozon отклонил команду закрытия.",clicked);
            }finally{button.recycle();}
        }finally{if(hits!=null)for(AccessibilityNodeInfo n:hits)n.recycle();root.recycle();}
    }
}
