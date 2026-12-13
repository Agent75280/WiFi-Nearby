package ru.local.wificheck;
class Test {
 public static void main(String[] args) {
    assert Diagnostics.security("[WPA2-PSK-CCMP][ESS]").equals("WPA2");
    assert Diagnostics.security("[RSN-SAE-CCMP][ESS]").equals("WPA3");
    assert Diagnostics.security("[RSN-PSK+SAE-CCMP]").equals("WPA2/WPA3");
    assert Diagnostics.security("[ESS]").equals("Открытая");
    assert Diagnostics.security("[OWE]").equals("OWE");
    assert Diagnostics.security("[WEP]").equals("WEP");
    assert Diagnostics.security("[XYZ]").equals("Неизвестно");
    assert Diagnostics.estimate("abc").startsWith("Короткий");
    assert Diagnostics.estimate("абвгабвгабвгабвг").startsWith("Легко");
    assert Diagnostics.estimate("").startsWith("Введите");
    assert Diagnostics.estimate("12345678901234567").startsWith("Легко");
    assert Diagnostics.estimate("тестовая строка из слов").startsWith("Хорошая");
    assert Metrics.channel(2412)==1;
    assert Metrics.channel(2484)==14;
    assert Metrics.channel(5180)==36;
    assert Metrics.channel(5955)==1;
    assert Metrics.channel(5935)==2;
    assert Metrics.channel(0)==-1;
    assert Metrics.band(6115).equals("6");
    assert Metrics.subnet("192.168.3.74/26").contains("192.168.3.64/26");
    assert Metrics.subnet("192.168.3.74/26").contains("192.168.3.127");
    assert Metrics.subnet("0.0.0.0/0").contains("4294967296");
    assert Metrics.subnet("255.255.255.255/32").endsWith(" 1");
    assert Metrics.subnet("256.0.0.0/8").contains("255");
    assert Metrics.subnet("1.2.3.4/33").contains("32");
    assert Metrics.generate().length()==20;
    assert Metrics.strength(-80).equals("Слабый");
    assert Latency.parse("64 bytes from 1.1.1.1: icmp_seq=1 ttl=52 time=24.35 ms")==24.35;
    assert Latency.parse("time=1,2 ms")==1.2;
    assert Latency.parse("timeout")==Latency.LOST;
    assert Latency.parse("time<1 ms")==1;
    Latency q=new Latency();
    q.add(10);q.add(15);q.add(12);
    assert q.jitter==4;
    assert q.peak==15;
    assert q.average==37.0/3;
    q.add(-1);q.add(100);
    assert q.loss()==20;
    assert q.jitter==4;
    q.add(-2);
    assert q.loss()==20;
    q.reset();
    assert q.points.isEmpty() && q.pairs==0;
    for(int i=0;i<10;i++)q.add(i%2==0?10:50);
    assert q.unstable();
    for(int i=0;i<60;i++)q.add(20);
    assert q.points.size()==60;
    assert q.jitter==0 && !q.unstable();
    assert Latency.busyPercent((byte)255)==100;
    assert Latency.busyPercent((byte)128)==50;
    assert Latency.busyPercent(0)==0;
    for(int i=0;i<6;i++)assert DockMotion.slot(DockMotion.page(i))==i;
    assert DockMotion.settle(0,true,1.9f,0)==2;
    assert DockMotion.settle(2,false,-1,0)==3;
    assert DockMotion.settle(2,false,1,0)==1;
    assert DockMotion.settle(4,true,2,0)==5;
    assert DockMotion.settle(0,true,-2,0)==0;
    assert DockMotion.settle(1,true,.2f,3)==2;
    assert DockMotion.settle(2,true,.1f,0)==2;
    for(String a:new String[]{"192.168.31.1","10.0.0.1:8080","172.16.0.1","172.31.0.1:65535"})assert RouterAddress.valid(a);
    for(String a:new String[]{"172.32.0.1","1.1.1.1","192.168.1.1:65536","192.168.0.1:0","192.168.0.256","10.0.0.1@site","10.0.0.1/path","010.0.0.1"})assert !RouterAddress.valid(a);
    for(int fps:new int[]{30,60,90,120,144}) {
        LensPhysics spring=new LensPhysics();
        spring.snap(0);spring.aim(4);
        float peak=0;
        for(int i=0;i<fps*2;i++){
            spring.tick(1f/fps,false);
            peak=Math.max(peak,spring.strain);
            assert Float.isFinite(spring.x) && spring.x<=4.2;
        }
        assert peak>.1f && !spring.moving();
        spring.aim(1);
        for(int i=0;i<fps;i++)spring.tick(1f/fps,true);
        assert Math.abs(spring.x-1)<.001f;
    }
    float before=0;
    for(int i=1;i<=100;i++){
        float r=i/100f,after=r*(1+LensPhysics.bend(r));
        assert after>before && after<=1;
        before=after;
    }
    String[] expected={"Отлично","Хорошо","Средне","Плохо","Очень плохо"};
    int[][] cases={{-55,30,3,5,20,0,100},{-67,60,8,10,40,2,30},{-75,100,15,20,60,5,10},{-82,180,30,40,75,10,3},{-83,181,31,41,76,11,2}};
    for(int i=0;i<5;i++){
        int[] sample=cases[i];
        assert Quality.signal(sample[0]).equals(expected[i]);
        assert Quality.latency(sample[1],false).equals(expected[i]);
        assert Quality.latency(sample[2],true).equals(expected[i]);
        assert Quality.jitter(sample[3]).equals(expected[i]);
        assert Quality.busy(sample[4]).equals(expected[i]);
        assert Quality.loss(sample[5]).equals(expected[i]);
        assert Quality.speed(sample[6]).equals(expected[i]);
    }
    assert Quality.signal(-127).equals(Quality.none());
    assert Quality.speed(Double.NaN).equals(Quality.none());
    assert Quality.latency(-1,false).equals(Quality.none());
    Frost frost=new Frost(101,23);
    java.util.Arrays.fill(frost.pixels,0xff264567);
    frost.blur(6);
    for(int col:frost.pixels)assert col==0xff264567;
    for(int y=0;y<23;y++)for(int x=0;x<101;x++)frost.pixels[y*101+x]=x<=50?0xff000000:0xffffffff;
    frost.blur(2);
    int prior=frost.pixels[49]&255;
    frost.blur(6);frost.blur(6);
    assert (frost.pixels[49]&255)>prior;
    for(int x=1;x<101;x++)assert (frost.pixels[x]&255)>=(frost.pixels[x-1]&255);
    assert frost.pixels[0]==0xff000000 && frost.pixels[100]==0xffffffff;
    Frost tiny=new Frost(1,1);tiny.pixels[0]=0xff38ff90;tiny.blur(6);
    assert tiny.pixels[0]==0xff38ff90;
    L.english=true;
    assert Quality.signal(-40).equals("Excellent");
    assert Quality.signal(-127).equals("No data");
    assert Metrics.radio(2412).contains("2.4 GHz");
    assert Diagnostics.security("[ESS]").equals("Open");
    assert DockMotion.page(5)==5;
    L.english=false;
    assert Quality.signal(-40).equals("Отлично");
    System.out.println("Logic, localization and navigation checks OK");
 }
}



