package fi.zukovits.kuvakehys;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Rakentaa painotetun esityslistan: tänä päivänä -kuvat ja uudet kuvat näkyvät useammin. */
public final class Playlist {
    public static List<File> build(Context c, Prefs p) {
        List<File> all = new ArrayList<>();
        add(all, ImmichSync.dir(c));
        add(all, new File(Environment.getExternalStorageDirectory(), "Kuvakehys"));
        if (all.isEmpty()) return all;

        boolean shuffle = p.b("shuffle");
        if (!shuffle) {
            Collections.sort(all, new Comparator<File>() {
                public int compare(File a, File b) {
                    Meta ma = Meta.of(a), mb = Meta.of(b);
                    int ka = ma.year * 10000 + ma.month * 100 + ma.day, kb = mb.year * 10000 + mb.month * 100 + mb.day;
                    return ka != kb ? Integer.compare(ka, kb) : a.getName().compareTo(b.getName());
                }
            });
            return all;
        }

        boolean onThisDay = p.b("onThisDay"), recency = p.b("recencyBoost");
        long recentMs = p.i("recencyDays") * 86400000L;
        long now = System.currentTimeMillis();
        List<File> list = new ArrayList<>();
        List<File> today = new ArrayList<>();
        for (File f : all) {
            int w = 1;
            if (onThisDay && Meta.of(f).yearsAgoToday() > 0) { w = 3; today.add(f); }
            else if (recency && now - f.lastModified() < recentMs) w = 2;
            for (int k = 0; k < w; k++) list.add(f);
        }
        Random r = new Random();
        Collections.shuffle(list, r);
        // Ei samaa kuvaa peräkkäin
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).equals(list.get(i - 1))) {
                for (int t = 0; t < 10; t++) {
                    int j = r.nextInt(list.size());
                    if (!list.get(j).equals(list.get(i)) && (j == 0 || !list.get(j - 1).equals(list.get(i)))) {
                        Collections.swap(list, i, j);
                        break;
                    }
                }
            }
        }
        // Kierros alkaa tänä päivänä -kuvalla
        if (!today.isEmpty()) {
            File first = today.get(r.nextInt(today.size()));
            list.remove(first);
            list.add(0, first);
        }
        return list;
    }

    private static void add(List<File> out, File d) {
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String n = f.getName().toLowerCase();
            if (f.isFile() && f.length() > 0 && (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")))
                out.add(f);
        }
    }

    private Playlist() {}
}
