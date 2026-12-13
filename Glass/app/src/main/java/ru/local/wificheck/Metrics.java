package ru.local.wificheck;

import java.util.*;
import java.security.SecureRandom;

final class Metrics {
    static int channel(int f) {
        if(f==2484) return 14;
        if(f>=2412 && f<=2472) return (f-2407)/5;
        if(f==5935) return 2;
        if(f>=5955 && f<=7115) return (f-5950)/5;
        if(f>=4910 && f<=4980) return (f-4000)/5;
        if(f>=5160 && f<=5885) return (f-5000)/5;
        return -1;
    }
    static String band(int f) {
        return f>=2400 && f<=2500 ? L.text("2,4","2.4") : f>=4900 && f<5935 ? "5" :
            f>=5935 && f<=7115 ? "6" : f>=58320 ? "60" : "—";
    }
    static String radio(int f) {
        return band(f)+L.text(" ГГц  ·  "," GHz  ·  ")+f+L.text(" МГц"," MHz")+(channel(f)>0 ? L.text("  ·  канал ","  ·  channel ")+channel(f) : "");
    }
    static String strength(int r) {
        return r>=-55 ? L.text("Отличный","Excellent") : r>=-67 ? L.text("Хороший","Good") : r>=-75 ? L.text("Средний","Fair") : L.text("Слабый","Weak");
    }
    static String generate() {
        SecureRandom random=new SecureRandom();
        String chars="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@%-_";
        StringBuilder out=new StringBuilder();
        for(int i=0;i<20;i++) out.append(chars.charAt(random.nextInt(chars.length())));
        return out.toString();
    }
    static String ip(long v) {
        return ((v>>24)&255)+"."+((v>>16)&255)+"."+((v>>8)&255)+"."+(v&255);
    }
    static String subnet(String input) {
        if(!input.matches("([0-9]{1,3}\\.){3}[0-9]{1,3}/[0-9]{1,2}")) return L.text("Пример ввода — 192.168.1.15/24","Example — 192.168.1.15/24");
        String[] parts=input.split("[./]");
        int prefix=Integer.parseInt(parts[4]);
        if(prefix>32) return L.text("Длина префикса от 0 до 32","Prefix length must be between 0 and 32");
        long addr=0;
        for(int i=0;i<4;i++) {
            int b=Integer.parseInt(parts[i]);
            if(b>255) return L.text("Каждое число адреса должно быть от 0 до 255","Each number must be between 0 and 255");
            addr=addr*256+b;
        }
        long count=1L<<(32-prefix), mask=(1L<<32)-count, net=addr&mask;
        return L.text("Сеть   ","Network   ")+ip(net)+"/"+prefix+L.text("\nМаска   ","\nMask   ")+ip(mask)+L.text("\nПоследний адрес   ","\nLast address   ")+ip(net+count-1)+L.text("\nВсего адресов   ","\nTotal addresses   ")+count;
    }
}
