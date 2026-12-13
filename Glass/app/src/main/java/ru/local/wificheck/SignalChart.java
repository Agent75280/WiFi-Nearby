package ru.local.wificheck;

import android.view.View;
import android.content.Context;
import android.graphics.*;
import java.util.*;

final class SignalChart extends View {
    private final Typeface rounded;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Integer> samples=new ArrayList<>();
    private final float d;
    SignalChart(Context c) { super(c);rounded=RoundFace.get(c,true);p.setTypeface(rounded); d=getResources().getDisplayMetrics().density; }
    void clear() { samples.clear(); invalidate(); }
    void record(int value) {
        if(samples.size()==60) samples.remove(0);
        samples.add(value);
        invalidate();
    }
    String range() {
        return samples.isEmpty() ? L.text("Нет данных","No data") : L.text("Минимум ","Minimum ")+Collections.min(samples)+L.text(" дБм  ·  "," dBm  ·  ")+Quality.signal(Collections.min(samples))+L.text("\nМаксимум ","\nMaximum ")+Collections.max(samples)+L.text(" дБм  ·  "," dBm  ·  ")+Quality.signal(Collections.max(samples));
    }
    @Override protected void onDraw(Canvas c) {
        float left=34*d,right=getWidth()-6*d,top=12*d,h=getHeight()-24*d;
        p.setTextSize(11*d);
        p.setStrokeWidth(d);
        for(int i=0;i<4;i++){
            float y=top+h*i/3;
            p.setColor(0xffbcbcbc);
            c.drawText(""+(-30-i*20),0,y+4*d,p);
            p.setColor(0xff414141);
            c.drawLine(left,y,right,y,p);
        }
        float x0=0,y0=0;
        p.setColor(0xffff923f);
        p.setStrokeWidth(2.4f*d);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<samples.size();i++){
            float x=right-(right-left)*(samples.size()-1-i)/59;
            float y=top+h*Math.max(0,Math.min(60,-30-samples.get(i)))/60;
            if(i>0) c.drawLine(x0,y0,x,y,p);
            if(i==samples.size()-1) c.drawCircle(x,y,4*d,p);
            x0=x;y0=y;
        }
    }
}
