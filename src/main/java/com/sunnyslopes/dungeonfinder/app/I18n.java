package com.sunnyslopes.dungeonfinder.app;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public final class I18n {
    private static Locale currentLocale = Locale.US;
    private static ResourceBundle messages = ResourceBundle.getBundle("messages", currentLocale);

    private I18n() {}

    public static void initFromSystemDefault() {
        Locale system = Locale.getDefault();
        if ("zh".equals(system.getLanguage())) {
            setLocale(Locale.SIMPLIFIED_CHINESE);
        } else {
            setLocale(Locale.US);
        }
    }

    public static void setLocale(Locale locale) {
        currentLocale = locale;
        try {
            messages = ResourceBundle.getBundle("messages", currentLocale);
        } catch (Exception e) {
            currentLocale = Locale.US;
            messages = ResourceBundle.getBundle("messages", currentLocale);
        }
    }

    public static Locale getCurrentLocale() {
        return currentLocale;
    }

    public static String get(String key) {
        try {
            return messages.getString(key);
        } catch (Exception e) {
            return key;
        }
    }

    public static String get(String key, Object... args) {
        try {
            return MessageFormat.format(messages.getString(key), args);
        } catch (Exception e) {
            return key;
        }
    }
}