package ru.local.wificheck;

final class Quality {
    static String none(){return L.text("Нет данных","No data");}
    private static String[] names(){return new String[]{L.text("Отлично","Excellent"),L.text("Хорошо","Good"),L.text("Средне","Fair"),L.text("Плохо","Poor"),L.text("Очень плохо","Very poor")};}
    private static String scale(double v,double a,double b,double c,double d){
        if(!Double.isFinite(v)||v<0)return none();
        return names()[v<=a?0:v<=b?1:v<=c?2:v<=d?3:4];
    }
    static String signal(int v){return v>=0||v<=-127?none():scale(-v,55,67,75,82);}
    static String latency(double v,boolean local){return local?scale(v,3,8,15,30):scale(v,30,60,100,180);}
    static String jitter(double v){return scale(v,5,10,20,40);}
    static String busy(int v){return v>100?none():scale(v,20,40,60,75);}
    static String loss(int v){return v>100?none():scale(v,0,2,5,10);}
    static String speed(double v){
        if(!Double.isFinite(v)||v<0)return none();
        return names()[v>=100?0:v>=30?1:v>=10?2:v>=3?3:4];
    }
}
