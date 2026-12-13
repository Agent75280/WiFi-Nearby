package ru.local.wificheck;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Pulse extends View {
    private final Monitor source;
    private final Typeface rounded;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    Pulse(Context c,Monitor m){super(c);rounded=RoundFace.get(c,true);p.setTypeface(rounded);source=m;d=getResources().getDisplayMetrics().density;}
    @Override protected void onDraw(Canvas c){
        float w=getWidth()-6*d,h=getHeight()-27*d;
        double top=Math.max(20,Math.ceil(Math.max(source.internet.peak,source.local.peak)/20)*20);
        p.setTextSize(11*d);p.setStrokeWidth(d);
        for(int i=0;i<5;i++){
            float y=11*d+h*i/4;
            p.setColor(0xff9b9b9b);c.drawText(""+Math.round(top*(4-i)/4),0,y+3*d,p);
            p.setColor(0x23ffffff);c.drawLine(31*d,y,w,y,p);
        }
        for(Latency series:new Latency[]{source.internet,source.local}){
            int color=series==source.internet?0xffff923f:0xffe6e6e6;
            p.setStrokeWidth(2*d);p.setStrokeCap(Paint.Cap.ROUND);
            float prev=-1,step=(w-31*d)/59;
            for(int i=0;i<series.points.size();i++){
                double v=series.points.get(i);
                float x=w-step*(series.points.size()-i-1),y=11*d+h*(1-(float)(v/top));
                p.setColor(color);
                if(v>=0){
                    if(prev>=0)c.drawLine(x-step,prev,x,y,p);
                    c.drawCircle(x,y,(i==series.points.size()-1?3:1.2f)*d,p);
                    prev=y;
                }else{
                    prev=-1;
                    if(v==Latency.LOST){float base=h+(series==source.internet?17:23)*d;c.drawLine(x,base,x,base+3*d,p);}
                }
            }
        }
    }
}
