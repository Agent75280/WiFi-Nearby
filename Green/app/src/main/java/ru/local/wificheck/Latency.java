package ru.local.wificheck;

import java.util.*;
import java.util.regex.*;

final class Latency {
    static final Pattern RTT=Pattern.compile("time[=<]\\s*([0-9]+(?:[.,][0-9]+)?)\\s*ms");
    static final double LOST=-1, UNAVAILABLE=-2;
    final List<Double> points=new ArrayList<>();
    int received,missing;
    double average,jitter,peak;
    int pairs;
    static double parse(String line) {
        Matcher m=RTT.matcher(line);
        return m.find()?Double.parseDouble(m.group(1).replace(',','.')):LOST;
    }
    void reset(){points.clear();recompute();}
    void add(double ms){
        if(points.size()==60)points.remove(0);
        points.add(ms);
        recompute();
    }
    void recompute(){
        received=missing=pairs=0;
        average=jitter=peak=0;
        double previous=-1;
        for(double v:points){
            if(v>=0){
                received++; average+=v; peak=Math.max(peak,v);
                if(previous>=0){jitter+=Math.abs(previous-v);pairs++;}
            }else if(v==LOST)missing++;
            previous=v;
        }
        if(received>0)average/=received;
        if(pairs>0)jitter/=pairs;
    }
    double last(){return points.isEmpty()?UNAVAILABLE:points.get(points.size()-1);}
    int loss(){return Math.round(100f*missing/Math.max(1,received+missing));}
    boolean unstable(){return received+missing>=10 && received>0 && (loss()>=5 || (pairs>=4 && jitter>=15));}
    String latest(){return last()>=0?fmt(last()):last()==LOST?"×":"—";}
    static String fmt(double v){return String.format(Locale.getDefault(),"%.1f",v);}
    String summary(boolean local){
        if(points.isEmpty())return L.text("Нет замеров","No measurements");
        if(last()==UNAVAILABLE)return L.text("Нет данных для проверки","No data available");
        if(received==0)return L.text("Устройство не ответило","Device did not respond");
        return L.text("В среднем ","Average ")+fmt(average)+L.text(" мс  ·  "," ms  ·  ")+Quality.latency(average,local)+
            L.text("\nСамый долгий ответ ","\nLongest response ")+fmt(peak)+L.text(" мс  ·  "," ms  ·  ")+Quality.latency(peak,local)+
            L.text("\nСкачки ","\nJitter ")+(pairs>0?fmt(jitter)+L.text(" мс  ·  "," ms  ·  ")+Quality.jitter(jitter):"—")+
            L.text("\nБез ответа ","\nNo reply ")+loss()+"%  ·  "+Quality.loss(loss());
    }
    static int busyPercent(int raw){return Math.round(100f*(raw&255)/255);}
}
