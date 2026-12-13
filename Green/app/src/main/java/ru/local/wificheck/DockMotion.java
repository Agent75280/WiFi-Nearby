package ru.local.wificheck;

final class DockMotion {
    private static final int[] ORDER={0,4,1,2,3,5};
    static int page(int slot){return ORDER[slot];}
    static int slot(int page){
        for(int i=0;i<ORDER.length;i++) if(ORDER[i]==page)return i;
        throw new IllegalArgumentException();
    }
    static float clamp(float x){return Math.max(0,Math.min(ORDER.length-1,x));}
    static float position(int active,boolean grabbed,float delta){
        return clamp(active+(grabbed?delta:-delta));
    }
    static int settle(int active,boolean grabbed,float delta,float velocity){
        float x=position(active,grabbed,delta);
        int target=Math.round(x);
        if(target==active && (Math.abs(delta)>.32f ||
                (Math.abs(velocity)>2.5f && velocity*delta>0 && Math.abs(delta)>.12f))){
            target=Math.round(clamp(active+Math.signum(delta)*(grabbed?1:-1)));
        }
        return target;
    }
}
