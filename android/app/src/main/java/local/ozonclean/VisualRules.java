package local.ozonclean;

/** Pixel-only recognition. No screenshots, text or product information are retained. */
final class VisualRules {
    private static final String[] TITLE={
        "#####........###............................................................................................",
        "#####.......####............................................................................................",
        "#...#...#...#.....##...#...##...#...###...#.....#.......####..#......###...#....#....##...##..##..........#.",
        "#...#..###.####..####.###.####.###..####.###..####.#..######.###....####.####..###..####.####.####.#..#.####",
        "#...#.##.#######.####.#.#.##..##.##.#.##.#.##.####.#.###.##..#.##...##.#.##.####.##.####.#.##.#.##.#..#.####",
        "#...#.#..####..#.#.##..#####..#..##.#.##..###.#..#.#.###.##..####...#..#.#..####..#.#.##..###.####.#..#..###",
        "#...#.#..####..#.#.##.######..#..##.#.##.####.#..#.#####.##.#####...#..#.#..####..#.#.##.####.####.#..#.####",
        "#...#.##.##.#.##.#.####.####..##.####.##.#.##.##.#.##.##.##..#..#...#..#.##.####.####.##.#.##.#.##.#.##.#..#",
        "#...#..###..###.##.##.######...###.#####.####.####.##.##.##..####...#..#.####..###.#####.####.####.#########",
        "#...#...#....#..................#..#####..#...#.#.............#.....#..#.###....#..#####..#.#.##...#####.#.#",
        "...................................#...#......#..........................#.........#...#..............##....",
        "..............................................#..........................#.................................."
    };
    private static final String[] CROSS={
        "##........#.","###......###",".###....###.","..###..###..","...######...","...#####....",
        "....####....","...######...","..###..###..",".###....###.","###......###","##........#."
    };
    static final class Match {
        final int x,y,r,w,h;
        final double score;
        Match(int x,int y,int r,int w,int h,double score){this.x=x;this.y=y;this.r=r;this.w=w;this.h=h;this.score=score;}
        boolean same(Match b){return b!=null && w==b.w && h==b.h && Math.abs(x-b.x)<=Math.max(4,w/95) && Math.abs(y-b.y)<=Math.max(4,w/95);}
    }
    private final int w,h,stride;
    private final byte[] lum;
    private final int[] sum;
    private VisualRules(int[] argb,int w,int h){
        this.w=w;this.h=h;stride=w+1;lum=new byte[w*h];sum=new int[(w+1)*(h+1)];
        for(int y=0;y<h;y++){
            int row=0;
            for(int x=0;x<w;x++){
                int c=argb[y*w+x],v=(77*((c>>>16)&255)+150*((c>>>8)&255)+29*(c&255))>>>8;
                lum[y*w+x]=(byte)v;row+=v;sum[(y+1)*stride+x+1]=sum[y*stride+x+1]+row;
            }
        }
    }
    private int p(int x,int y){return lum[y*w+x]&255;}
    private double mean(int l,int t,int r,int b){
        return (sum[b*stride+r]-sum[t*stride+r]-sum[b*stride+l]+sum[t*stride+l])/(double)((r-l)*(b-t));
    }
    private double similarity(String[] pattern,int l,int t,int r,int b,int threshold){
        int cols=pattern[0].length(),rows=pattern.length,yes=0,no=0,hit=0,clear=0;
        for(int j=0;j<rows;j++){
            int y0=t+(j*(b-t))/rows,y1=Math.max(y0+1,t+((j+1)*(b-t))/rows);
            for(int i=0;i<cols;i++){
                int x0=l+i*(r-l)/cols,x1=Math.max(x0+1,l+(i+1)*(r-l)/cols);
                boolean dark=mean(x0,y0,x1,y1)<threshold;
                if(pattern[j].charAt(i)=='#'){yes++;if(dark)hit++;}
                else {no++;if(!dark)clear++;}
            }
        }
        return (hit/(double)yes+clear/(double)no)*.5;
    }
    static Match find(int[] argb,int w,int h){
        if(w<320||w>1400||h<w*1.35||h>w*3.3||argb.length!=w*h)return null;
        return new VisualRules(argb,w,h).search();
    }
    private Match search(){
        Match best=null;boolean ambiguous=false;
        int step=Math.max(2,Math.round(w*3f/926f)),rstep=Math.max(1,Math.round(w*.002f));
        int rmax=Math.round(w*.025f);
        for(int r=Math.max(4,Math.round(w*.010f));r<=rmax;r+=rstep){
            int d=Math.max(1,Math.round(r*.65f)),s=Math.max(1,Math.round(r*.8f));
            for(int y=(int)(h*.27);y<Math.min(h-r-1,(int)(h*.93));y+=step){
                for(int x=(int)(w*.84);x<Math.min(w-r-1,(int)(w*.975));x+=step){
                    int center=p(x,y);if(center>=165)continue;
                    int diag=p(x-d,y-d)+p(x-d,y+d)+p(x+d,y-d)+p(x+d,y+d);
                    int axis=p(x-s,y)+p(x+s,y)+p(x,y-s)+p(x,y+s);
                    if(axis<=740||diag>=680||axis-diag<=200)continue;
                    // X must be dark diagonals on a light, approximately neutral background.
                    double cross=similarity(CROSS,x-r,y-r,x+r+1,y+r+1,180);
                    if(cross<.76)continue;
                    int l=Math.round(w*.018f),rr=x-Math.round(3.1f*r),t=y-Math.round(2.2f*r),b=y+Math.round(2.3f*r);
                    if(rr<=l||t<0||b>h)continue;
                    int left=rr,right=l,top=b,bottom=t;
                    for(int yy=t;yy<b;yy++)for(int xx=l;xx<rr;xx++)if(p(xx,yy)<100){
                        left=Math.min(left,xx);right=Math.max(right,xx+1);top=Math.min(top,yy);bottom=Math.max(bottom,yy+1);
                    }
                    int tw=right-left,th=bottom-top;
                    if(th<8||tw<w*.32||tw>w*.83||tw/(double)th<10.5||tw/(double)th>16.4
                        ||left<w*.026||left>w*.11||Math.abs((top+bottom)*.5-y)>r*.8)continue;
                    // Check light card background as well as exact title shape.
                    if(mean(l,t,rr,b)<175)continue;
                    double title=similarity(TITLE,left,top,right,bottom,155);
                    if(title<.84)continue;
                    Match m=new Match(x,y,r,w,h,cross+title);
                    if(best!=null && !best.same(m)) ambiguous=true;
                    if(best==null||m.score>best.score)best=m;
                }
            }
        }
        return ambiguous?null:best;
    }
}
