package ru.local.wificheck;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;

import android.widget.LinearLayout;
import android.widget.ScrollView;

final class GlassDock extends LinearLayout {
    interface Listener {void choose(int index);}
    private final Listener listener;
    private final float d;
    private final int slop;
    private final Paint glass=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF(),lens=new RectF();
    private final Path clip=new Path();
    private final int[] xy=new int[2];
    private int current;
    private float pos,startX,startY;
    private boolean grabbed,dragging;
    private VelocityTracker tracker;

    private Shader shade,rim,highlight;
    private Bitmap frost,detail;
    private Frost filter;
    private final Matrix shineMatrix=new Matrix();
    private Shader shine;
    private float press;
    private Canvas sampler;
    private ScrollView source;
    private boolean dirty=true;
    GlassDock(Context c,Listener listener){
        super(c);
        this.listener=listener;
        d=getResources().getDisplayMetrics().density;
        slop=ViewConfiguration.get(c).getScaledTouchSlop();
        int inset=Math.round(5*d);
        setPadding(inset,inset,inset,inset);
        setWillNotDraw(false);
        setOrientation(HORIZONTAL);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View view,Outline out){
                out.setRoundRect(0,0,getWidth(),getHeight(),getHeight()/2f);
                out.setAlpha(.75f);
            }
        });
        setElevation(10*d);
    }
    void refreshGlass(){dirty=true;postInvalidateOnAnimation();}
    void selectPage(int page,ScrollView content){
        source=content;
        refreshGlass();
        current=DockMotion.slot(page);
        animateTo(current);
    }
    private float step(){return Math.max(1,(getWidth()-getPaddingLeft()-getPaddingRight())/(float)Math.max(1,getChildCount()));}
    private void move(float x){
        pos=x;
        for(int i=0;i<getChildCount();i++){
            View child=getChildAt(i);
            float focus=Math.max(0,1-Math.abs(x-i));
            child.setScaleX(1+focus*.045f);
            child.setScaleY(child.getScaleX());
            child.setTranslationY(-focus*d);
            child.setAlpha(.82f+.18f*focus);
        }
        invalidate();
    }
    private final LensPhysics spring=new LensPhysics();
    private long frame;
    private static final int COLS=72,ROWS=16;
    private final float[] mesh=new float[(COLS+1)*(ROWS+1)*2];
    private final Path mask=new Path();
    private void animateTo(float target){
        spring.aim(target);
        if(!isLaidOut() || !ValueAnimator.areAnimatorsEnabled()){
            spring.snap(target);move(target);
        }
        postInvalidateOnAnimation();
    }
    private void updateLens(){
        long now=System.nanoTime();
        if(spring.moving()){
            spring.tick(frame==0?1f/60:Math.min(.032f,(now-frame)*1e-9f),dragging);
            frame=now;
            if(!spring.moving()){spring.snap(spring.target);frame=0;}
            move(spring.x); if(frame!=0)postInvalidateOnAnimation();
        }else frame=0;
    }
    private void refract(Canvas canvas){
        float cx=lens.centerX(),cy=lens.centerY(),rx=lens.width()/2,ry=lens.height()/2;
        int offset=0;
        for(int j=0;j<=ROWS;j++){
            float y=getHeight()*j/(float)ROWS;
            for(int i=0;i<=COLS;i++){
                float x=getWidth()*i/(float)COLS;
                float u=(x-cx)/rx,v=(y-cy)/ry;
                float r2=u*u+v*v;
                float scale=r2<1?LensPhysics.bend((float)Math.sqrt(r2)):0;
                mesh[offset++]=x+scale*(x-cx);
                mesh[offset++]=y+scale*(y-cy);
            }
        }
        canvas.save();
        mask.reset();mask.addRoundRect(lens,ry,ry,Path.Direction.CW);
        canvas.clipPath(mask);
        glass.setStyle(Paint.Style.FILL);glass.setShader(null);glass.setColor(0x99ffffff);
        canvas.drawBitmapMesh(detail,COLS,ROWS,mesh,0,null,0,glass);
        glass.setColor(0x55000000);canvas.drawRect(lens,glass);
        glass.setColor(Color.WHITE);glass.setShader(highlight);canvas.drawRect(lens,glass);
        float shift=Math.max(-.55f,Math.min(.55f,spring.v*.025f));
        shineMatrix.setTranslate(cx+shift*rx,lens.top);
        shine.setLocalMatrix(shineMatrix);
        glass.setShader(shine);
        canvas.drawRect(lens,glass);
        glass.setShader(null);glass.setColor(0x30ffffff);
        canvas.drawOval(cx-rx*.82f+shift*rx,lens.top-ry*.25f,cx+rx*.46f+shift*rx,lens.top+ry*.28f,glass);
        canvas.restore();
        glass.setStyle(Paint.Style.STROKE);glass.setStrokeWidth(d);glass.setShader(rim);glass.setAlpha(255);
        canvas.drawRoundRect(lens,ry,ry,glass);
        glass.setShader(null);glass.setColor(0xabffffff);
        canvas.drawArc(lens,217+shift*30,37,false,glass);
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        if(w<=0||h<=0)return;
        bounds.set(d/2,d/2,w-d/2,h-d/2);
        clip.reset();clip.addRoundRect(bounds,h/2f,h/2f,Path.Direction.CW);
        shade=new LinearGradient(0,0,0,h,new int[]{0x80555555,0x97202020,0xbc141414},null,Shader.TileMode.CLAMP);
        rim=new LinearGradient(0,0,0,h,new int[]{0xbdffffff,0x19ffffff,0x75ffffff},null,Shader.TileMode.CLAMP);
        highlight=new LinearGradient(0,0,0,h,new int[]{0xabff9a4f,0x3dff923f,0x5aff7923},null,Shader.TileMode.CLAMP);
        shine=new RadialGradient(0,0,h*.88f,0x65ffffff,0x00ffffff,Shader.TileMode.CLAMP);
        frost=Bitmap.createBitmap(Math.max(1,(int)(w/(3*d))),Math.max(1,(int)(h/(3*d))),Bitmap.Config.ARGB_8888);
        detail=Bitmap.createBitmap(frost.getWidth(),frost.getHeight(),Bitmap.Config.ARGB_8888);
        filter=new Frost(frost.getWidth(),frost.getHeight());
        sampler=new Canvas(frost);
        dirty=true;
    }
    // Sample only the native page beneath the dock. Never capture the WebView or other windows.
    private void sample(){
        dirty=false;
        frost.eraseColor(0xff141414);
        if(source==null || !source.isShown() || source.getChildCount()==0){
            glass.setStyle(Paint.Style.FILL);glass.setShader(null);
            glass.setColor(0x44ff923f);
            sampler.drawCircle(frost.getWidth()*.26f,0,frost.getHeight()*.98f,glass);
            return;
        }
        View content=source.getChildAt(0);
        getLocationInWindow(xy);
        int x=xy[0],y=xy[1];
        content.getLocationInWindow(xy);
        sampler.save();
        sampler.scale((float)frost.getWidth()/getWidth(),(float)frost.getHeight()/getHeight());
        sampler.translate(xy[0]-x,xy[1]-y);
        content.draw(sampler);
        sampler.restore();
    }
    private void diffuse(){
        int w=frost.getWidth(),h=frost.getHeight();
        frost.getPixels(filter.pixels,0,w,0,0,w,h);
        filter.blur(2);
        detail.setPixels(filter.pixels,0,w,0,0,w,h);
        filter.blur(6);
        filter.blur(6);
        frost.setPixels(filter.pixels,0,w,0,0,w,h);
    }
    @Override protected void onDraw(Canvas c){
        if(frost==null)return;
        updateLens();
        if(dirty){sample();diffuse();}
        float aim=dragging?1:0;
        press=ValueAnimator.areAnimatorsEnabled()?press+.24f*(aim-press):aim;
        if(Math.abs(press-aim)>.01f)postInvalidateOnAnimation();
        c.save();c.clipPath(clip);
        glass.setStyle(Paint.Style.FILL);glass.setShader(null);glass.setColor(Color.WHITE);
        c.drawBitmap(frost,null,bounds,glass);
        glass.setShader(shade);c.drawRect(bounds,glass);
        c.restore();
        float radius=getHeight()/2f;
        glass.setShader(null);glass.setStyle(Paint.Style.STROKE);
        glass.setColor(0x25ffffff);glass.setStrokeWidth(3*d);
        c.drawRoundRect(bounds,radius,radius,glass);
        glass.setColor(Color.WHITE);
        glass.setStyle(Paint.Style.STROKE);glass.setStrokeWidth(d);glass.setShader(rim);
        c.drawRoundRect(bounds,radius,radius,glass);
        float stretch=Math.min(.56f,Math.max(-.08f,spring.strain));
        float half=step()*.495f*(1+stretch+.06f*press);
        float center=getPaddingLeft()+step()*(pos+.5f);
        float edge=(5-2.5f*press)*d+stretch*getHeight()*.21f;
        lens.set(Math.max(d,center-half),edge,Math.min(getWidth()-d,center+half),getHeight()-edge);
        refract(c);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                startX=e.getX();startY=e.getY();dragging=false;
                grabbed=Math.abs(startX-getPaddingLeft()-(current+.5f)*step())<=step()/2;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx=Math.abs(e.getX()-startX);
                if(dx>slop && dx>Math.abs(e.getY()-startY)){

                    dragging=true;
                    tracker=VelocityTracker.obtain();
                    tracker.addMovement(e);
                    animateTo(DockMotion.position(current,grabbed,(e.getX()-startX)/step()));
                    return true;
                }
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!dragging)return true;
        tracker.addMovement(e);
        float dx=(e.getX()-startX)/step();
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
            animateTo(DockMotion.position(current,grabbed,dx));
        }else if(e.getActionMasked()==MotionEvent.ACTION_UP || e.getActionMasked()==MotionEvent.ACTION_CANCEL){
            tracker.computeCurrentVelocity(1000);
            int next=DockMotion.settle(current,grabbed,dx,tracker.getXVelocity()/step());
            tracker.recycle();tracker=null;dragging=false;
            if(next==current || e.getActionMasked()==MotionEvent.ACTION_CANCEL)animateTo(current);
            else {performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);listener.choose(DockMotion.page(next));}
        }
        return true;
    }
}

