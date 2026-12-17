package fi.zukovits.kuvakehys;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Sää (Open-Meteo) ja kalenteri (iCal). Ajetaan palvelun verkkosäikeessä. */
public final class Info {
    static final String TAG = "Kuvakehys";

    public static void refreshWeather(Context c) {
        Prefs p = new Prefs(c);
        if (!p.b("weather")) { State.weatherText = null; State.weatherDetail = null; return; }
        try {
            String url = String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                    + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",
                    p.d("lat"), p.d("lon"));
            JSONObject o = new JSONObject(Net.getString(url));
            JSONObject cur = o.getJSONObject("current");
            int code = cur.optInt("weather_code", 0);
            boolean day = cur.optInt("is_day", 1) == 1;
            long t = Math.round(cur.getDouble("temperature_2m"));
            JSONObject d = o.optJSONObject("daily");
            String range = "";
            if (d != null) {
                long hi = Math.round(d.getJSONArray("temperature_2m_max").getDouble(0));
                long lo = Math.round(d.getJSONArray("temperature_2m_min").getDouble(0));
                range = "  ↑" + deg(hi) + "  ↓" + deg(lo);
            }
            State.weatherText = symbol(code, day) + "  " + deg(t);
            String place = p.s("placeName").trim();
            State.weatherDetail = (place.isEmpty() ? "" : place + " · ") + describe(code) + range;
            State.weatherError = null;
        } catch (Exception e) {
            Log.e(TAG, "sää: " + e);
            State.weatherError = e.toString();
        }
    }

    static String deg(long v) { return (v < 0 ? "−" + (-v) : String.valueOf(v)) + "°"; }

    static String symbol(int c, boolean day) {
        if (c == 0) return day ? "☀" : "☾";
        if (c <= 2) return day ? "⛅" : "☁";
        if (c == 3) return "☁";
        if (c == 45 || c == 48) return "≋";
        if (c >= 71 && c <= 77 || c == 85 || c == 86) return "❄";
        if (c >= 95) return "ϟ";
        return "☂";
    }

    static String describe(int c) {
        if (c == 0) return "Selkeää";
        if (c == 1) return "Enimmäkseen selkeää";
        if (c == 2) return "Puolipilvistä";
        if (c == 3) return "Pilvistä";
        if (c == 45 || c == 48) return "Sumua";
        if (c >= 51 && c <= 57) return "Tihkusadetta";
        if (c >= 61 && c <= 67) return "Sadetta";
        if (c >= 71 && c <= 77) return "Lumisadetta";
        if (c >= 80 && c <= 82) return "Sadekuuroja";
        if (c == 85 || c == 86) return "Lumikuuroja";
        if (c >= 95) return "Ukkosta";
        return "";
    }

    // ---------------- Kalenteri ----------------

    static final String[] WD = {"su", "ma", "ti", "ke", "to", "pe", "la"};

    static final class Ev { long start; boolean allDay; String title; }

    public static void refreshCalendar(Context c) {
        Prefs p = new Prefs(c);
        String url = p.s("calendarUrl").trim();
        if (url.isEmpty()) { State.events = new ArrayList<>(); State.calendarStatus = "ei asetettu"; return; }
        if (url.startsWith("webcal://")) url = "https://" + url.substring(9);
        try {
            String ics = Net.getString(url);
            List<Ev> evs = parse(ics);
            long now = System.currentTimeMillis(), end = now + 7 * 86400000L;
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0); today.set(Calendar.MINUTE, 0); today.set(Calendar.SECOND, 0); today.set(Calendar.MILLISECOND, 0);
            List<Ev> up = new ArrayList<>();
            for (Ev e : evs) {
                if (e.allDay ? (e.start >= today.getTimeInMillis() && e.start < end) : (e.start >= now - 3600000 && e.start < end)) up.add(e);
            }
            Collections.sort(up, new Comparator<Ev>() { public int compare(Ev a, Ev b) { return Long.compare(a.start, b.start); } });
            List<String> lines = new ArrayList<>();
            Calendar ec = Calendar.getInstance();
            for (int i = 0; i < up.size() && i < 4; i++) {
                Ev e = up.get(i);
                ec.setTimeInMillis(e.start);
                String day;
                long dd = (e.start - today.getTimeInMillis()) / 86400000L;
                if (dd == 0) day = "Tänään"; else if (dd == 1) day = "Huomenna";
                else day = WD[ec.get(Calendar.DAY_OF_WEEK) - 1] + " " + ec.get(Calendar.DAY_OF_MONTH) + "." + (ec.get(Calendar.MONTH) + 1) + ".";
                String time = e.allDay ? "" : String.format(Locale.US, " %d.%02d", ec.get(Calendar.HOUR_OF_DAY), ec.get(Calendar.MINUTE));
                lines.add(day + time + "   " + e.title);
            }
            State.events = lines;
            State.calendarStatus = evs.size() + " tapahtumaa, tulevia " + up.size();
        } catch (Exception e) {
            Log.e(TAG, "kalenteri: " + e);
            State.calendarStatus = "virhe: " + e.getMessage();
        }
    }

    /** Kevyt iCal-jäsennin (VEVENT: DTSTART + SUMMARY). Toistuvia tapahtumia ei laajenneta. */
    static List<Ev> parse(String ics) {
        List<Ev> out = new ArrayList<>();
        String unfolded = ics.replace("\r\n ", "").replace("\r\n\t", "").replace("\n ", "").replace("\n\t", "");
        Ev cur = null;
        for (String raw : unfolded.split("\r?\n")) {
            String line = raw.trim();
            if (line.equals("BEGIN:VEVENT")) cur = new Ev();
            else if (line.equals("END:VEVENT")) { if (cur != null && cur.start > 0 && cur.title != null) out.add(cur); cur = null; }
            else if (cur != null) {
                int colon = line.indexOf(':');
                if (colon < 0) continue;
                String name = line.substring(0, colon), val = line.substring(colon + 1);
                String base = name.contains(";") ? name.substring(0, name.indexOf(';')) : name;
                if (base.equals("SUMMARY")) cur.title = val.replace("\\,", ",").replace("\\;", ";").replace("\\n", " ");
                else if (base.equals("DTSTART")) {
                    try {
                        if (val.length() == 8) {
                            cur.allDay = true;
                            cur.start = new SimpleDateFormat("yyyyMMdd", Locale.US).parse(val).getTime();
                        } else {
                            SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US);
                            if (val.endsWith("Z")) f.setTimeZone(TimeZone.getTimeZone("UTC"));
                            else if (name.contains("TZID=")) {
                                String tz = name.substring(name.indexOf("TZID=") + 5);
                                if (tz.contains(";")) tz = tz.substring(0, tz.indexOf(';'));
                                f.setTimeZone(TimeZone.getTimeZone(tz.replace("\"", "")));
                            }
                            Date d = f.parse(val.replace("Z", ""));
                            cur.start = d.getTime();
                        }
                    } catch (Exception ignored) {}
                }
            }
        }
        return out;
    }

    private Info() {}
}
