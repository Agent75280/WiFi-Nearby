package ru.local.wificheck;

// Three separable box passes approximate a Gaussian on the downsampled backdrop.
final class Frost {
    private final int w,h;
    final int[] pixels;
    private final int[] temp;
    Frost(int width,int height){
        w=width;h=height;
        pixels=new int[w*h];temp=new int[w*h];
    }
    void blur(int radius){
        pass(pixels,temp,w,h,1,w,radius);
        pass(temp,pixels,h,w,w,1,radius);
    }
    private static void pass(int[] src,int[] dst,int n,int lines,int stride,int offset,int r){
        int count=2*r+1;
        for(int line=0;line<lines;line++){
            int base=line*offset,red=0,g=0,b=0;
            for(int i=-r;i<=r;i++){
                int c=src[base+Math.max(0,Math.min(n-1,i))*stride];
                red+=(c>>16)&255;g+=(c>>8)&255;b+=c&255;
            }
            for(int i=0;i<n;i++){
                dst[base+i*stride]=0xff000000|((red+r)/count<<16)|((g+r)/count<<8)|(b+r)/count;
                int a=src[base+Math.max(0,i-r)*stride];
                int z=src[base+Math.min(n-1,i+r+1)*stride];
                red+=((z>>16)&255)-((a>>16)&255);
                g+=((z>>8)&255)-((a>>8)&255);
                b+=(z&255)-(a&255);
            }
        }
    }
}
