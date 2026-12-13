package ru.local.wificheck;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.os.SystemClock;
import android.animation.ValueAnimator;

final class Atmosphere extends View {
    static final boolean GREEN=false;
    static final int LIGHT=0xffff913c;
    private static final String GLYPHS="01アイウエオカキクケコサシスセソナニヌネノハフマミムヨラリルレロ<>[]{}XYZ789";
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private Shader halo;
    private boolean running;
    Atmosphere(Context c){
        super(c);d=getResources().getDisplayMetrics().density;
        p.setTypeface(Typeface.MONOSPACE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void play(boolean on){running=on;invalidate();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        if(w>0)halo=new RadialGradient(w*.85f,h*.12f,w*.96f,GREEN?0xff093e28:0xff522814,GREEN?0xff010804:0xff090909,Shader.TileMode.CLAMP);
    }
    static void rain(Canvas c,Paint p,int w,int h,float d,float opacity){
        float clock=(SystemClock.uptimeMillis()%600000L)*.001f;
        p.setTextSize(13*d);p.setTextAlign(Paint.Align.CENTER);
        for(int i=0;i<1+w/(18*d);i++){
            int length=7+i*19%11;
            float speed=(38+i*31%73)*d;
            float head=(clock*speed+i*97*d)%(h+length*16*d);
            for(int j=0;j<length;j++){
                float y=head-j*16*d;
                if(y<-16*d || y>h+16*d)continue;
                int ix=(i*17+j*31+(int)(clock*(j==0?9:1.8f)))%GLYPHS.length();
                p.setColor(j==0?0xffc9ffde:LIGHT);
                p.setAlpha((int)(opacity*(j==0?230:152)*(1-j/(float)length)));
                c.drawText(GLYPHS,ix,ix+1,(i+.5f)*18*d,y,p);
            }
        }
        p.setAlpha(255);
    }
    @Override protected void onDraw(Canvas c){
        p.setShader(halo);c.drawRect(0,0,getWidth(),getHeight(),p);p.setShader(null);
        if(GREEN) {
            rain(c,p,getWidth(),getHeight(),d,.48f);
            if(running && ValueAnimator.areAnimatorsEnabled())postInvalidateDelayed(45);
        }
    }
}
