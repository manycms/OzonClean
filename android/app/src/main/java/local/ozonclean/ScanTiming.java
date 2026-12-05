package local.ozonclean;

/** Central timing policy; all values are milliseconds. */
final class ScanTiming {
    static final long EVENT_DELAY=40, SCAN_GAP=90, ACTIVE_PULSE=400, IDLE_PULSE=900;
    // AOSP limits requests to one screenshot per 333 ms. Leave a safety margin.
    static final long FRAME_GAP=400, SEARCH_GAP=400, FRAME_MAX_AGE=1100;
    static final long MATCH_MAX_GAP=1600, SCROLL_QUIET=180, VERIFY_SETTLE=650;
    static final long ACTION_COOLDOWN=1300, CAPTURE_BACKOFF=2000, RATE_RETRY=450;
    private ScanTiming(){}
    static long remaining(long now,long last,long interval){
        return Math.max(0,interval-(now-last));
    }
    static long captureDelay(long now,long last,boolean confirming,long backoffUntil){
        return Math.max(remaining(now,last,confirming?FRAME_GAP:SEARCH_GAP),Math.max(0,backoffUntil-now));
    }
    static boolean canConfirm(long first,long second){
        long gap=second-first;
        return gap>=FRAME_GAP && gap<=MATCH_MAX_GAP;
    }
    static boolean fresh(long request,long now){
        long age=now-request;return age>=0 && age<=FRAME_MAX_AGE;
    }
}
