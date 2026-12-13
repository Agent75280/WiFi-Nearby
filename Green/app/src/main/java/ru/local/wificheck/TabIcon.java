package ru.local.wificheck;

import android.graphics.*;
import android.graphics.drawable.Drawable;

final class TabIcon extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int index;
    TabIcon(int index,int color,int size){
        this.index=index;
        setBounds(0,0,size,size);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.25f);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    @Override public void draw(Canvas c){
        c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);
        Path path=new Path();
        switch(index){
            case 0:
                path.moveTo(2,13);path.lineTo(6,13);path.lineTo(9,4);path.lineTo(14,20);path.lineTo(17,11);path.lineTo(22,11);break;
            case 1:
                for(int r:new int[]{7,12,17})c.drawArc(12-r,21-r,12+r,21+r,232,76,false,p);
                c.drawCircle(12,19,1,p);break;
            case 2:
                c.drawArc(2,5,22,25,160,220,false,p);c.drawLine(12,15,17,9,p);c.drawCircle(12,15,1.3f,p);break;
            case 3:
                c.drawRoundRect(2,12,22,20,3,3,p);
                c.drawLine(5,12,5,4,p);c.drawLine(19,12,19,4,p);
                c.drawPoint(7,16,p);c.drawPoint(11,16,p);break;
            case 7:
                c.drawCircle(12,12,7.8f,p);c.drawCircle(12,12,3,p);
                for(int i=0;i<8;i++){c.drawLine(12,2,12,4,p);c.rotate(45,12,12);}
                break;
            case 5:
                c.drawCircle(12,12,9,p);c.drawLine(12,11,12,16,p);c.drawPoint(12,7,p);break;
            case 6:
                path.moveTo(9,6);path.lineTo(15,12);path.lineTo(9,18);break;
            case 4:
                path.moveTo(2,6);path.lineTo(9,3);path.lineTo(15,6);path.lineTo(22,3);path.lineTo(22,18);
                path.lineTo(15,21);path.lineTo(9,18);path.lineTo(2,21);path.close();
                c.drawLine(9,3,9,18,p);c.drawLine(15,6,15,21,p);break;
        }
        c.drawPath(path,p);c.restore();
    }
    public int getIntrinsicWidth(){return getBounds().width();}
    public int getIntrinsicHeight(){return getBounds().height();}
    public void setAlpha(int a){p.setAlpha(a);}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
