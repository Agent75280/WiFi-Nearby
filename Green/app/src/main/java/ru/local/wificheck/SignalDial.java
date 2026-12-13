package ru.local.wificheck;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.animation.ValueAnimator;
import android.os.SystemClock;

final class SignalDial extends View {
    private final Typeface rounded;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc=new RectF();
    private final float d;
    private int reading=-127;
    private float level;
    private Shader glow;
    SignalDial(Context context){super(context);rounded=RoundFace.get(context,true);d=getResources().getDisplayMetrics().density;}
    void setSignal(int n){
        if(n==reading)return;
        reading=n;
        setContentDescription(n<=-127?L.text("Нет данных Wi-Fi","No Wi-Fi data"):L.text("Сигнал ","Signal ")+n+L.text(" дБм"," dBm"));
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int a,int b){
        if(w>0)glow=new RadialGradient(w*.5f,h*.58f,h*.68f,(Atmosphere.LIGHT&0xffffff)|0x38_000000,0,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();
        boolean motion=ValueAnimator.areAnimatorsEnabled();
        float goal=reading<=-127?0:Math.max(.02f,Math.min(1,(reading+95)/54f));
        level=motion?level+(goal-level)*.14f:goal;
        p.setStyle(Paint.Style.FILL);p.setShader(glow);c.drawRect(0,0,w,h,p);p.setShader(null);
        if(Atmosphere.GREEN){
            p.setTypeface(Typeface.MONOSPACE);
            Atmosphere.rain(c,p,w,h,d,.32f);
        }
        float r=Math.min(w*.44f,h*.51f),cx=w*.5f,cy=h*.585f;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<=64;i++){
            double a=Math.toRadians(145+i*250/64f);
            float x=(float)Math.cos(a),y=(float)Math.sin(a);
            float len=(i%8==0?13:7)*d;
            p.setColor(i<=64*level && reading>-127?Atmosphere.LIGHT:0x42ffffff);
            p.setStrokeWidth(2*d);
            c.drawLine(cx+x*r,cy+y*r,cx+x*(r-len),cy+y*(r-len),p);
        }
        r-=21*d;
        arc.set(cx-r,cy-r,cx+r,cy+r);
        p.setColor(0x20ffffff);p.setStrokeWidth(5*d);c.drawArc(arc,145,250,false,p);
        p.setColor(Atmosphere.LIGHT);c.drawArc(arc,145,level*250,false,p);
        if(reading>-127){
            double t=Math.toRadians(145+level*250);
            float x=cx+(float)Math.cos(t)*r,y=cy+(float)Math.sin(t)*r;
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(44);c.drawCircle(x,y,10*d,p);p.setColor(Color.WHITE);c.drawCircle(x,y,3.8f*d,p);
        }
        p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(rounded);
        p.setTextSize(Math.min(42*d,r*.61f));
        c.drawText(reading<=-127?"—":String.valueOf(reading),cx,cy+4*d,p);
        p.setTextSize(14*d);p.setColor(0xffcdcdcd);c.drawText(L.text("дБм","dBm"),cx,cy+25*d,p);
        if(motion && Math.abs(goal-level)>.002f)postInvalidateOnAnimation();
        else if(motion && Atmosphere.GREEN)postInvalidateDelayed(54);
    }
}
