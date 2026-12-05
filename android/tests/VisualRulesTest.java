package local.ozonclean;
import java.util.Arrays;
import java.lang.reflect.Field;

public class VisualRulesTest {
    static void check(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS: "+label);}
    static String[] pattern(String name)throws Exception{Field f=VisualRules.class.getDeclaredField(name);f.setAccessible(true);return (String[])f.get(null);}
    static void draw(int[] a,int w,int h,String[] mask,int l,int t,int r,int b,int dark,int bg){
        for(int y=t;y<b;y++)for(int x=l;x<r;x++){
            int j=(y-t)*mask.length/(b-t),i=(x-l)*mask[0].length()/(r-l);
            a[y*w+x]=mask[j].charAt(i)=='#'?dark:bg;
        }
    }
    static int[] frame(int w,int h,boolean title,boolean cross,boolean doubleCard)throws Exception{
        int[] a=new int[w*h];Arrays.fill(a,0xfffefefe);
        for(int row=0;row<(doubleCard?2:1);row++){
            int cy=Math.round(h*(row==0?.73f:.47f));
            int cx=Math.round(w*.915f),rad=Math.round(w*.016f),tw=Math.round(w*.669f),th=Math.round(tw/13.45f);
            int l=Math.round(w*.046f),t=cy-th/2+Math.round(w*.003f);
            if(title)draw(a,w,h,pattern("TITLE"),l,t,l+tw,t+th,0xff101010,0xffffffff);
            if(cross)draw(a,w,h,pattern("CROSS"),cx-rad,cy-rad,cx+rad+1,cy+rad+1,0xff68737e,0xffeceff1);
        }
        return a;
    }
    public static void main(String[] args)throws Exception{
        for(int w:new int[]{480,600,720,926,1080}){
            int h=Math.round(w*2.21f);VisualRules.Match m=VisualRules.find(frame(w,h,true,true,false),w,h);
            check(m!=null&&Math.abs(m.x-w*.915)<w*.02&&Math.abs(m.y-h*.73)<w*.02,"visual match at width "+w);
        }
        int w=926,h=2048;
        check(VisualRules.find(frame(w,h,false,true,false),w,h)==null,"cross without title");
        check(VisualRules.find(frame(w,h,true,false,false),w,h)==null,"title without cross");
        check(VisualRules.find(frame(w,h,true,true,true),w,h)==null,"ambiguous two cards");
        int[] blank=new int[w*h];Arrays.fill(blank,0xffffffff);
        check(VisualRules.find(blank,w,h)==null,"blank screen");
        check(VisualRules.find(new int[0],w,h)==null,"invalid pixels");
        VisualRules.Match a=new VisualRules.Match(847,1496,15,w,h,1.8);
        check(a.same(new VisualRules.Match(851,1500,15,w,h,1.8)),"stable position");
        check(!a.same(new VisualRules.Match(847,1540,15,w,h,1.8)),"moved card");
    }
}
