package local.ozonclean;
public final class ScanTimingTest {
    private static void test(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS: "+name);}
    public static void main(String[] args){
        test(ScanTiming.FRAME_GAP>=333,"Android screenshot minimum respected");
        test(ScanTiming.captureDelay(1000,900,false,0)==300,"normal frame rate limited");
        test(ScanTiming.captureDelay(1200,1000,true,0)==200,"confirmation requests next eligible frame");
        test(ScanTiming.captureDelay(1400,1000,true,0)==0,"second frame eligible at 400ms");
        test(ScanTiming.captureDelay(1400,1000,true,3000)==1600,"SDK error backoff");
        test(!ScanTiming.canConfirm(1000,1399),"reject too-early confirmation");
        test(ScanTiming.canConfirm(1000,1400),"accept timely second frame");
        test(!ScanTiming.canConfirm(1000,2601),"reject stale match");
        test(!ScanTiming.fresh(1000,2101),"reject stale analysis");
        test(ScanTiming.fresh(1000,1700),"accept recent analysis");
        test(ScanTiming.remaining(1000,950,ScanTiming.SCROLL_QUIET)==130,"scroll quiet period");
        test(ScanTiming.VERIFY_SETTLE>=ScanTiming.FRAME_GAP,"allow animation before verification");
    }
}
