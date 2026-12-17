package fi.zukovits.kuvakehys;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Kaikki asetukset ja niiden skeema. Sama skeema rakentaa tabletin asetusnakyman ja selaimen etaohjaussivun.
 */
public final class Prefs {
    public enum Type { BOOL, INT, SLIDER, TEXT, DECIMAL }

    /** Yksi asetus. */
    public static final class Def {
        public final String key, title, subtitle, unit;
        public final Type type;
        public final Object def;
        public final int min, max, step;
        Def(String key, Type type, String title, String subtitle, Object def, int min, int max, int step, String unit) {
            this.key = key; this.type = type; this.title = title; this.subtitle = subtitle; this.def = def;
            this.min = min; this.max = max; this.step = step; this.unit = unit;
        }
    }

    /** Ryhma (iOS-kortti) otsikolla ja alatekstilla. */
    public static final class Group {
        public final String header, footer;
        public final List<Def> defs = new ArrayList<>();
        Group(String header, String footer) { this.header = header; this.footer = footer; }
    }

    /** Sivupalkin osio. */
    public static final class Section {
        public final String id, title, glyph;
        public final int color;
        public final List<Group> groups = new ArrayList<>();
        Section(String id, String title, String glyph, int color) { this.id = id; this.title = title; this.glyph = glyph; this.color = color; }
    }

    public static final List<Section> SECTIONS = new ArrayList<>();
    private static Section cur;
    private static Group grp;

    private static void section(String id, String title, String glyph, int color) { cur = new Section(id, title, glyph, color); SECTIONS.add(cur); }
    private static void group(String header, String footer) { grp = new Group(header, footer); cur.groups.add(grp); }
    private static void bool(String k, String t, String s, boolean d) { grp.defs.add(new Def(k, Type.BOOL, t, s, d, 0, 0, 0, null)); }
    private static void num(String k, String t, String s, int d, int min, int max, int step, String unit) { grp.defs.add(new Def(k, Type.INT, t, s, d, min, max, step, unit)); }
    private static void slider(String k, String t, String s, int d, int min, int max) { grp.defs.add(new Def(k, Type.SLIDER, t, s, d, min, max, 1, null)); }
    private static void text(String k, String t, String s, String d) { grp.defs.add(new Def(k, Type.TEXT, t, s, d, 0, 0, 0, null)); }
    private static void dec(String k, String t, String s, String d) { grp.defs.add(new Def(k, Type.DECIMAL, t, s, d, 0, 0, 0, null)); }

    // iOS-jarjestelmavarit
    public static final int BLUE = 0xFF007AFF, GREEN = 0xFF34C759, ORANGE = 0xFFFF9500, RED = 0xFFFF3B30,
            INDIGO = 0xFF5856D6, TEAL = 0xFF30B0C7, PINK = 0xFFFF2D55, GRAY = 0xFF8E8E93, PURPLE = 0xFFAF52DE, YELLOW = 0xFFFFCC00;

    static {
        section("general", "Esitys", "\u25B6", BLUE);
        group("Kuvat", "Napautus näytöllä vaihtaa seuraavaan kuvaan.");
        num("slideSeconds", "Kuvan näyttöaika", null, 20, 3, 600, 1, "s");
        bool("shuffle", "Satunnainen järjestys", null, true);
        group("Tehosteet", "Ken Burns liikuttaa ja zoomaa kuvaa hitaasti. Pystykuvat rinnakkain käyttää vaakanäytön koko leveyden.");
        bool("kenBurns", "Ken Burns -liike", null, true);
        bool("splitView", "Pystykuvat rinnakkain", null, true);

        section("immich", "Kuvat & Immich", "\u21BB", TEAL);
        group("Immich", "Jakolinkki muodossa http://palvelin:2283/share/... Android 6 toimii varmimmin paikallisella http-osoitteella.");
        text("shareUrl", "Jakolinkki", null, "");
        num("syncMinutes", "Päivitysväli", null, 60, 5, 1440, 5, "min");
        group("Älykäs järjestys", "Samana päivänä aiempina vuosina otetut kuvat ja jakoon juuri lisätyt kuvat näkyvät useammin.");
        bool("onThisDay", "Tänä päivänä vuosia sitten", null, true);
        bool("recencyBoost", "Painota uusia kuvia", null, true);
        num("recencyDays", "Uutena pidetään", null, 14, 1, 90, 1, "pv");

        section("info", "Tiedot näytöllä", "\u25F7", ORANGE);
        group("Kuvan päällä", null);
        bool("showClock", "Kello ja päivämäärä", null, true);
        bool("showInfo", "Kuvan tiedot", "Päivämäärä, paikka ja henkilöt", true);
        group("Sää", "Säätiedot: Open-Meteo, ei vaadi tunnusta.");
        bool("weather", "Näytä sää", null, true);
        text("placeName", "Paikkakunta", null, "Helsinki");
        dec("lat", "Leveysaste", null, "60.1699");
        dec("lon", "Pituusaste", null, "24.9384");
        group("Kalenteri", "Julkinen .ics-osoite, esim. Google- tai Outlook-kalenterin julkaisulinkki. Näyttää seuraavan 7 päivän tapahtumat.");
        text("calendarUrl", "iCal-osoite", null, "");

        section("motion", "Liiketunnistus", "\u25CE", GREEN);
        group("Tunnistus", "Seuraa Liike nyt -mittaria ja säädä herkkyys niin, että käden heilautus ylittää rajan mutta tyhjä huone ei.");
        slider("sensitivity", "Herkkyys", null, 6, 1, 10);
        bool("cameraFront", "Etukamera", "Pois = takakamera", true);
        group("Valmiustila", null);
        num("awakeMinutes", "Valmiustilaan liikkeen jälkeen", null, 30, 1, 240, 1, "min");

        section("display", "Näyttö & yö", "\u263E", INDIGO);
        group("Kirkkaus", "Käyttää tabletin valoisuusanturia: pimeässä huoneessa näyttö himmenee.");
        bool("autoBrightness", "Automaattinen kirkkaus", null, true);
        group("Yöaikataulu", "Yöllä liike ei herätä näyttöä. Kosketus herättää silti.");
        bool("nightEnabled", "Yötila", null, false);
        num("nightStart", "Alkaa", null, 23, 0, 23, 1, ":00");
        num("nightEnd", "Päättyy", null, 6, 0, 23, 1, ":00");

        section("home", "Kotiautomaatio", "\u2302", PINK);
        group("Home Assistant", "Lähettää webhookiin tapahtumat motion, screen_on ja screen_off. Home Assistant voi ohjata tablettia osoitteista /api/wake, /api/sleep, /api/next ja /api/status.");
        bool("haEnabled", "Home Assistant", null, true);
        text("haWebhook", "Webhook-osoite", null, "");
        group("Etäohjaus", "Asetukset selaimella kotiverkosta. Ei salasanaa, käytä vain luotetussa verkossa.");
        bool("webRemote", "Selainetäohjaus", null, false);
        num("webPort", "Portti", null, 8080, 1024, 65000, 1, null);

        section("system", "Järjestelmä", "\u2699", GRAY);
    }

    public static Def find(String key) {
        for (Section s : SECTIONS) for (Group g : s.groups) for (Def d : g.defs) if (d.key.equals(key)) return d;
        return null;
    }

    // ------------------------------------------------------------------

    private final SharedPreferences sp;

    /** Paikalliset oletukset assets/local.properties -tiedostosta (ei gitissä), esim. shareUrl=... */
    private static java.util.Properties local;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("asetukset", Context.MODE_PRIVATE);
        // Versio 1 tallensi kaikki asetukset kerralla (myös kellon pois päältä) -> palautetaan uudet oletukset
        if (sp.getInt("schema", 1) < 2) {
            sp.edit().remove("showClock").remove("cameraFront").putInt("schema", 2).apply();
        }
        synchronized (Prefs.class) {
            if (local == null) {
                local = new java.util.Properties();
                try {
                    java.io.InputStream in = c.getAssets().open("local.properties");
                    local.load(new java.io.InputStreamReader(in, "UTF-8"));
                    in.close();
                } catch (Exception ignored) {}
            }
        }
    }

    private static String localDefault(String key, String def) {
        return local != null && local.containsKey(key) ? local.getProperty(key) : def;
    }

    public SharedPreferences raw() { return sp; }

    public boolean b(String key) {
        Def d = find(key);
        boolean def = d != null && (Boolean) d.def;
        // vanha versio tallensi kameran int-arvona
        if (key.equals("cameraFront") && sp.contains(key)) {
            try { return sp.getBoolean(key, def); } catch (ClassCastException e) { return sp.getInt(key, 1) == 1; }
        }
        return sp.getBoolean(key, def);
    }

    public int i(String key) {
        Def d = find(key);
        int def = d != null ? (Integer) d.def : 0;
        int v = sp.getInt(key, def);
        if (d != null && d.max > d.min) v = Math.max(d.min, Math.min(d.max, v));
        return v;
    }

    public String s(String key) {
        Def d = find(key);
        return sp.getString(key, localDefault(key, d != null ? (String) d.def : ""));
    }

    public double d(String key) {
        try { return Double.parseDouble(s(key).trim().replace(',', '.')); } catch (Exception e) {
            Def d = find(key);
            return d != null ? Double.parseDouble((String) d.def) : 0;
        }
    }

    public void put(String key, Object v) {
        SharedPreferences.Editor e = sp.edit();
        if (v instanceof Boolean) e.putBoolean(key, (Boolean) v);
        else if (v instanceof Integer) e.putInt(key, (Integer) v);
        else e.putString(key, String.valueOf(v));
        e.apply();
    }

    /** Asettaa arvon tekstimuodosta (selaimen lomake). */
    public void putFromString(Def d, String v) {
        switch (d.type) {
            case BOOL: put(d.key, "on".equals(v) || "true".equals(v) || "1".equals(v)); break;
            case INT: case SLIDER:
                try { int n = Integer.parseInt(v.trim()); put(d.key, Math.max(d.min, Math.min(d.max, n))); } catch (Exception ignored) {}
                break;
            default: put(d.key, v.trim());
        }
    }

    // Pikakutsut
    public String shareUrl() { return s("shareUrl"); }
    public int slideSeconds() { return i("slideSeconds"); }
    public int awakeMinutes() { return i("awakeMinutes"); }
    public int sensitivity() { return i("sensitivity"); }
    public int syncMinutes() { return i("syncMinutes"); }

    /** Onko nyt yoaika. */
    public boolean isNight() {
        if (!b("nightEnabled")) return false;
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        int s = i("nightStart"), e = i("nightEnd");
        if (s == e) return false;
        return s < e ? (h >= s && h < e) : (h >= s || h < e);
    }
}
