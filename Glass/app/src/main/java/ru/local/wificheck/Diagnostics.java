package ru.local.wificheck;

import java.util.Locale;

final class Diagnostics {
    static String security(String flags) {
        String f = flags.toUpperCase(Locale.ROOT);
        if (f.contains("WEP")) return "WEP";
        if (f.contains("SAE")) return f.contains("PSK") ? "WPA2/WPA3" : "WPA3";
        if (f.contains("OWE_TRANSITION")) return L.text("Открытая / OWE","Open / OWE");
        if (f.contains("OWE")) return "OWE";
        if (f.contains("EAP_SUITE_B_192")) return "WPA3 Enterprise";
        if (f.contains("EAP")) return "Enterprise";
        if (f.contains("WPA2") || f.contains("RSN-PSK")) return "WPA2";
        if (f.contains("WPA-PSK")) return "WPA";
        if (f.equals("[ESS]") || f.equals("[WPS][ESS]")) return L.text("Открытая","Open");
        return L.text("Неизвестно","Unknown");
    }

    static String estimate(String input) {
        int n = input.codePointCount(0, input.length());
        if (n == 0) return L.text("Введите пароль для оценки.","Enter a password to check it.");
        String s = input.toLowerCase(Locale.ROOT);
        if (s.matches("(?s)(.{1,8})\\1+") || s.contains("123456") ||
            s.contains("qwerty") || s.contains("password") || s.contains("пароль"))
            return L.text("Легко угадать. Избегайте повторов и знакомых последовательностей.","Easy to guess. Avoid repeats and common patterns.");
        if (n < 12) return L.text("Короткий пароль. Попробуйте фразу из нескольких случайных слов.","Too short. Try a phrase with several random words.");
        if (n < 16 || s.matches("[0-9]+")) return L.text("Стоит усилить. Используйте хотя бы 16 символов и разные слова.","Use at least 16 characters and different words.");
        return L.text("Хорошая длина. Убедитесь, что фраза уникальна и её трудно угадать.","Good length. Make sure the phrase is unique and hard to guess.");
    }
}
