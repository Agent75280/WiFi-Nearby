package ru.local.wificheck;

final class RouterAddress {
    static boolean valid(String host) {
        if(!host.matches("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}(?::[1-9][0-9]{0,4})?"))return false;
        String[] parts=host.split("[.:]");
        if(parts.length==5 && Integer.parseInt(parts[4])>65535)return false;
        for(int i=0;i<4;i++){
            if(parts[i].length()>1 && parts[i].startsWith("0"))return false;
            if(Integer.parseInt(parts[i])>255)return false;
        }
        int a=Integer.parseInt(parts[0]),b=Integer.parseInt(parts[1]);
        return a==10 || (a==192 && b==168) || (a==172 && b>=16 && b<=31);
    }
}
