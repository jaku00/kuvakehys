package fi.zukovits.kuvakehys;

import android.graphics.Bitmap;

/** Prosessin sisäinen jaettu tila palvelun ja näkymien välillä. */
public final class State {
    public static volatile long lastMotion = 0;
    public static volatile long lastLightChange = 0;
    /** Käsin (kosketus, HA, selain) herätetty: yöaikataulu ei sammuta ennen tätä. */
    public static volatile long forceAwakeUntil = 0;
    public static volatile float lastScore = 0f;
    public static volatile float threshold = 0f;
    public static volatile String cameraStatus = "ei käynnissä";
    public static volatile String syncStatus = "ei vielä ajettu";
    public static volatile int imageCount = 0;
    public static volatile boolean slideshowVisible = false;
    public static volatile boolean sleeping = false;
    public static volatile boolean screenOn = true;

    // Sää
    public static volatile String weatherText = null;     // esim. "☁  −3°"
    public static volatile String weatherDetail = null;   // esim. "Pilvistä · ↑ −1° ↓ −6°"
    public static volatile String calendarStatus = "";
    public static volatile String weatherError = null;
    public static volatile int certCount = 0;
    /** Tulevat kalenteritapahtumat valmiina riveinä. */
    public static volatile java.util.List<String> events = new java.util.ArrayList<>();

    /** Viimeksi näytetty kuva asetusnäkymän sumeaa taustaa varten. */
    public static volatile Bitmap lastShown = null;

    private State() {}
}
