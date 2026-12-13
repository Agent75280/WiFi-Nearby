package ru.local.wificheck;

import java.io.*;
import java.util.concurrent.*;
import android.content.Context;
import android.net.*;
import android.os.Handler;
import android.os.Looper;
import static android.net.NetworkCapabilities.*;

final class Monitor {
    private final ConnectivityManager cm;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable changed;
    final Latency internet=new Latency(),local=new Latency();
    private ScheduledExecutorService pool;
    private volatile int generation;
    String route=L.text("Ожидание сети","Waiting for network");
    private String previous="";
    Monitor(Context c,Runnable changed){
        this.changed=changed;
        cm=c.getSystemService(ConnectivityManager.class);
    }
    boolean running(){return pool!=null;}
    void stop(){
        generation++;
        if(pool!=null)pool.shutdownNow();
        pool=null;
    }
    void clear(){internet.reset();local.reset();previous="";changed.run();}
    void start(){
        if(running())return;
        clear();
        final int token=++generation;
        ScheduledExecutorService executor=pool=Executors.newScheduledThreadPool(2);
        executor.scheduleAtFixedRate(()->{
            if(token!=generation)return;
            try {
                Network net=cm.getActiveNetwork();
                NetworkCapabilities cap=net==null?null:cm.getNetworkCapabilities(net);
                boolean wifi=cap!=null && cap.hasTransport(TRANSPORT_WIFI) && !cap.hasTransport(TRANSPORT_VPN);
                String gw=null;
                LinkProperties props=wifi?cm.getLinkProperties(net):null;
                if(props!=null)for(RouteInfo r:props.getRoutes()){
                    if(r.isDefaultRoute() && r.getGateway() instanceof java.net.Inet4Address && !r.getGateway().isAnyLocalAddress()){
                        gw=r.getGateway().getHostAddress();break;
                    }
                }
                final String gateway=gw;
                String label=cap==null?L.text("Нет сети","Offline"):cap.hasTransport(TRANSPORT_VPN)?"VPN":wifi?"Wi-Fi":cap.hasTransport(TRANSPORT_CELLULAR)?L.text("Мобильная сеть","Mobile data"):L.text("Другая сеть","Other network");
                String id=net+"/"+gateway;
                Future<Double> near=gateway==null?null:executor.submit(()->ping(gateway));
                double far=cap==null?Latency.UNAVAILABLE:ping("1.1.1.1");
                double lan=near==null?Latency.UNAVAILABLE:near.get();
                ui.post(()->{
                    if(token!=generation)return;
                    if(!previous.equals(id)){internet.reset();local.reset();previous=id;}
                    route=label+(gateway==null?L.text("   ·   без локального замера","   ·   local ping unavailable"):"   ·   "+gateway);
                    internet.add(far);local.add(lan);changed.run();
                });
            }catch(InterruptedException e){Thread.currentThread().interrupt();}
            catch(Exception e){ui.post(()->{if(token==generation){route=L.text("Замер недоступен","Measurement unavailable");internet.add(-2);local.add(-2);changed.run();}});}
        },0,1,TimeUnit.SECONDS);
    }
    private static double ping(String address){
        Process process=null;
        try{
            process=new ProcessBuilder("/system/bin/ping","-n","-c","1","-W","1",address).redirectErrorStream(true).start();
            if(!process.waitFor(900,TimeUnit.MILLISECONDS))return Latency.LOST;
            try(BufferedReader in=new BufferedReader(new InputStreamReader(process.getInputStream()))){
                String line;
                while((line=in.readLine())!=null){
                    double v=Latency.parse(line);
                    if(v>=0)return v;
                }
            }
            return process.exitValue()==1?Latency.LOST:Latency.UNAVAILABLE;
        }catch(InterruptedException e){Thread.currentThread().interrupt();return Latency.UNAVAILABLE;}
        catch(Exception e){return Latency.UNAVAILABLE;}
        finally{if(process!=null)process.destroy();}
    }
}
