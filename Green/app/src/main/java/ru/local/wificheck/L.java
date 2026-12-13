package ru.local.wificheck;

final class L {
    static volatile boolean english;
    static String text(String ru,String en){return english?en:ru;}
}
