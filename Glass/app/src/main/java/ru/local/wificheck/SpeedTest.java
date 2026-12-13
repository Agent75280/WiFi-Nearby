package ru.local.wificheck;

import android.net.Network;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.util.Locale;

final class SpeedTest {
    private volatile HttpURLConnection current;
    private volatile boolean stopped;
    private java.util.function.IntConsumer listener;
    void stop() { stopped=true; }
    private void check() throws IOException {
        if(stopped) throw new InterruptedIOException();
    }
    private long fetch(Network network,int size) throws IOException {
        check();
        URL url=new URL("https://speed.cloudflare.com/__down?bytes="+size);
        current=(HttpURLConnection)network.openConnection(url);
        current.setUseCaches(false);
        current.setInstanceFollowRedirects(false);
        current.setConnectTimeout(5000);
        current.setReadTimeout(6000);
        current.setRequestProperty("Accept-Encoding","identity");
        long start=SystemClock.elapsedRealtime();
        try {
            if(current.getResponseCode()!=200) throw new IOException();
            try(InputStream in=current.getInputStream()) {
                byte[] buf=new byte[16384];
                int total=0,previous=-1;
                while(total<size) {
                    check();
                    if(SystemClock.elapsedRealtime()-start>20000) throw new IOException();
                    int n=in.read(buf,0,Math.min(buf.length,size-total));
                    if(n<0) throw new EOFException();
                    total+=n;
                    int percent=total*100/size;
                    if(size>1 && percent!=previous){listener.accept(percent);previous=percent;}
                }
            }
            return Math.max(1,SystemClock.elapsedRealtime()-start);
        } finally { current.disconnect(); }
    }
    String run(Network network,boolean speed,java.util.function.IntConsumer callback) {
        listener=callback;
        try {
            long start=SystemClock.elapsedRealtime();
            network.getAllByName("speed.cloudflare.com");
            long dns=SystemClock.elapsedRealtime()-start;
            fetch(network,1);
            long a=fetch(network,1),b=fetch(network,1),c=fetch(network,1);
            long avg=(a+b+c)/3, spread=Math.max(a,Math.max(b,c))-Math.min(a,Math.min(b,c));
            String summary=L.text("Поиск адреса ","DNS lookup ")+dns+L.text(" мс  ·  "," ms  ·  ")+Quality.latency(dns,false)+
                L.text("\nОтвет сайта ","\nSite response ")+avg+L.text(" мс  ·  "," ms  ·  ")+Quality.latency(avg,false)+
                L.text("\nРазброс ","\nSpread ")+spread+L.text(" мс  ·  "," ms  ·  ")+Quality.jitter(spread);
            if(!speed) return summary;
            double rate=40000.0/fetch(network,5000000);
            return String.format(Locale.getDefault(),L.text("%.2f Мбит/с  ·  %s\n\n","%.2f Mbps  ·  %s\n\n"),rate,Quality.speed(rate))+summary;
        } catch(UnknownHostException e) { return L.text("DNS не смог определить адрес сервера.","DNS could not find the server address."); }
        catch(Exception e) { return L.text("Тест не завершён. Проверьте доступ к интернету или повторите позже.","Test incomplete. Check your connection or try again later."); }
    }
}
