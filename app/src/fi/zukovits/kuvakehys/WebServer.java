package fi.zukovits.kuvakehys;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;

/**
 * Pieni HTTP-palvelin kotiverkkoon: Home Assistantin ohjausrajapinta (/api/...) ja valinnainen selainetäohjaus (/).
 */
public class WebServer {
    static final String TAG = "Kuvakehys";
    final int port;
    private final Context c;
    private ServerSocket server;
    private volatile boolean running;

    WebServer(Context c, int port) { this.c = c; this.port = port; }

    void start() {
        running = true;
        new Thread(new Runnable() { public void run() { loop(); } }, "web").start();
    }

    void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (IOException ignored) {}
    }

    private void loop() {
        try {
            server = new ServerSocket(port);
            Log.i(TAG, "web-palvelin portissa " + port);
            while (running) {
                final Socket s = server.accept();
                new Thread(new Runnable() { public void run() { handle(s); } }).start();
            }
        } catch (IOException e) {
            if (running) Log.w(TAG, "web: " + e.getMessage());
        }
    }

    private void handle(Socket s) {
        try {
            s.setSoTimeout(10000);
            InputStream in = new BufferedInputStream(s.getInputStream());
            String requestLine = readLine(in);
            if (requestLine == null) { s.close(); return; }
            int contentLength = 0;
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) contentLength = Integer.parseInt(line.substring(15).trim());
            }
            byte[] body = new byte[Math.min(contentLength, 65536)];
            int read = 0;
            while (read < body.length) { int n = in.read(body, read, body.length - read); if (n < 0) break; read += n; }
            String[] parts = requestLine.split(" ");
            String method = parts[0], path = parts.length > 1 ? parts[1] : "/";
            String query = "";
            if (path.contains("?")) { query = path.substring(path.indexOf('?') + 1); path = path.substring(0, path.indexOf('?')); }
            route(s.getOutputStream(), method, path, query, new String(body, 0, read, "UTF-8"));
            s.close();
        } catch (Exception e) {
            try { s.close(); } catch (IOException ignored) {}
        }
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int ch;
        while ((ch = in.read()) >= 0) {
            if (ch == '\n') break;
            if (ch != '\r') b.write(ch);
            if (b.size() > 8192) break;
        }
        if (ch < 0 && b.size() == 0) return null;
        return b.toString("UTF-8");
    }

    private void route(OutputStream out, String method, String path, String query, String body) throws IOException {
        Prefs p = new Prefs(c);
        switch (path) {
            case "/api/status": send(out, 200, "application/json", status().toString()); return;
            case "/api/wake": service("wake"); send(out, 200, "application/json", "{\"ok\":true}"); return;
            case "/api/sleep": service("sleep"); send(out, 200, "application/json", "{\"ok\":true}"); return;
            case "/api/next":
                c.sendBroadcast(new Intent(SlideshowActivity.ACTION_NEXT).setPackage(c.getPackageName()));
                send(out, 200, "application/json", "{\"ok\":true}"); return;
            case "/api/sync": ImmichSync.syncNow(c); send(out, 200, "application/json", "{\"ok\":true}"); return;
        }
        if (!p.b("webRemote")) { send(out, 404, "text/plain; charset=utf-8", "Selainetäohjaus ei ole päällä"); return; }
        if (path.equals("/set") && method.equals("POST")) {
            Map<String, String> form = parseForm(body);
            String oldUrl = p.shareUrl();
            for (Prefs.Section sec : Prefs.SECTIONS) for (Prefs.Group g : sec.groups) for (Prefs.Def d : g.defs) {
                if (d.type == Prefs.Type.BOOL) p.putFromString(d, form.containsKey(d.key) ? "on" : "off");
                else if (form.containsKey(d.key)) p.putFromString(d, form.get(d.key));
            }
            service("refreshInfo");
            if (!oldUrl.equals(p.shareUrl())) ImmichSync.syncNow(c);
            out.write(("HTTP/1.1 303 See Other\r\nLocation: /?saved=1\r\nContent-Length: 0\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            return;
        }
        if (path.equals("/")) { send(out, 200, "text/html; charset=utf-8", page(p, query.contains("saved=1"))); return; }
        send(out, 404, "text/plain", "404");
    }

    private void service(String action) {
        c.startService(new Intent(c, MotionService.class).setAction(action));
    }

    static JSONObject status() {
        JSONObject o = new JSONObject();
        try {
            o.put("screen", State.screenOn && !State.sleeping ? "on" : "off");
            o.put("sleeping", State.sleeping);
            o.put("last_motion_seconds", (SystemClock.elapsedRealtime() - State.lastMotion) / 1000);
            o.put("motion_score", Math.round(State.lastScore * 10) / 10.0);
            o.put("images", State.imageCount);
            o.put("sync", State.syncStatus);
            o.put("camera", State.cameraStatus);
        } catch (Exception ignored) {}
        return o;
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> m = new HashMap<>();
        for (String kv : body.split("&")) {
            int i = kv.indexOf('=');
            if (i <= 0) continue;
            try { m.put(URLDecoder.decode(kv.substring(0, i), "UTF-8"), URLDecoder.decode(kv.substring(i + 1), "UTF-8")); } catch (Exception ignored) {}
        }
        return m;
    }

    private static void send(OutputStream out, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes("UTF-8");
        String head = "HTTP/1.1 " + code + (code == 200 ? " OK" : " Error") + "\r\nContent-Type: " + type
                + "\r\nContent-Length: " + b.length + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes("UTF-8"));
        out.write(b);
        out.flush();
    }

    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /** iOS-tyylinen asetussivu, rakennetaan samasta skeemasta kuin tabletin asetukset. */
    private String page(Prefs p, boolean saved) {
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang=fi><head><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>")
         .append("<title>Kuvakehys</title><style>")
         .append("body{margin:0;font:17px -apple-system,BlinkMacSystemFont,'SF Pro Text',Segoe UI,Roboto,sans-serif;background:linear-gradient(160deg,#e9eefc,#f6eef5 60%,#eef6f2);min-height:100vh;color:#000}")
         .append(".w{max-width:720px;margin:0 auto;padding:28px 18px 80px}h1{font-size:34px;font-weight:700;margin:8px 4px 18px}")
         .append("h2{font-size:22px;font-weight:700;margin:30px 4px 10px;display:flex;align-items:center;gap:10px}")
         .append(".ic{width:30px;height:30px;border-radius:8px;color:#fff;display:inline-flex;align-items:center;justify-content:center;font-size:16px}")
         .append(".hd{font-size:13px;color:#6d6d72;text-transform:uppercase;margin:18px 16px 6px}.ft{font-size:13px;color:#6d6d72;margin:6px 16px 0}")
         .append(".card{background:rgba(255,255,255,.72);backdrop-filter:blur(30px);-webkit-backdrop-filter:blur(30px);border:1px solid rgba(255,255,255,.8);border-radius:26px;overflow:hidden;box-shadow:0 8px 30px rgba(0,0,0,.06)}")
         .append(".row{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 18px;min-height:30px;border-top:.5px solid rgba(60,60,67,.2)}.row:first-child{border-top:0}")
         .append(".row input[type=text],.row input[type=number]{border:0;background:transparent;text-align:right;font:inherit;color:#3c3c43;flex:1;min-width:0;outline:0}")
         .append(".row input[type=number]{max-width:110px}.sub{font-size:13px;color:#8e8e93}")
         .append(".sw{position:relative;width:51px;height:31px;flex:none}.sw input{opacity:0;width:0;height:0}.sl{position:absolute;inset:0;background:#e9e9ea;border-radius:31px;transition:.25s}")
         .append(".sl:before{content:'';position:absolute;width:27px;height:27px;left:2px;top:2px;background:#fff;border-radius:50%;box-shadow:0 3px 8px rgba(0,0,0,.15);transition:.25s}")
         .append(".sw input:checked+.sl{background:#34c759}.sw input:checked+.sl:before{transform:translateX(20px)}")
         .append("input[type=range]{flex:1;accent-color:#007aff}")
         .append(".bar{position:sticky;bottom:16px;display:flex;gap:10px;justify-content:center;margin-top:28px;flex-wrap:wrap}")
         .append("button{font:600 17px inherit;border:0;border-radius:999px;padding:14px 22px;background:rgba(255,255,255,.75);backdrop-filter:blur(20px);-webkit-backdrop-filter:blur(20px);box-shadow:0 6px 20px rgba(0,0,0,.1);color:#007aff;cursor:pointer}")
         .append("button.p{background:#007aff;color:#fff}.ok{background:#34c759;color:#fff;border-radius:16px;padding:12px 18px;margin-bottom:14px}")
         .append(".st{font-size:15px;color:#3c3c43}</style></head><body><div class=w><h1>Kuvakehys</h1>");
        if (saved) h.append("<div class=ok>Tallennettu ✓</div>");
        h.append("<div class=card>")
         .append(row("Näyttö", State.sleeping || !State.screenOn ? "Valmiustila" : "Päällä"))
         .append(row("Immich", State.syncStatus))
         .append(row("Liike nyt", String.format(java.util.Locale.US, "%.1f %% (raja %.1f %%)", State.lastScore, State.threshold)))
         .append("</div><div class=bar style='position:static;margin-top:14px'>")
         .append(btn("/api/wake", "Herätä")).append(btn("/api/next", "Seuraava kuva")).append(btn("/api/sleep", "Valmiustilaan")).append(btn("/api/sync", "Päivitä kuvat"))
         .append("</div><form method=post action=/set>");
        for (Prefs.Section sec : Prefs.SECTIONS) {
            if (sec.groups.isEmpty()) continue;
            h.append("<h2><span class=ic style='background:#").append(String.format("%06X", sec.color & 0xFFFFFF)).append("'>")
             .append(esc(sec.glyph)).append("</span>").append(esc(sec.title)).append("</h2>");
            for (Prefs.Group g : sec.groups) {
                if (g.header != null) h.append("<div class=hd>").append(esc(g.header)).append("</div>");
                h.append("<div class=card>");
                for (Prefs.Def d : g.defs) {
                    h.append("<label class=row><span>").append(esc(d.title));
                    if (d.subtitle != null) h.append("<br><span class=sub>").append(esc(d.subtitle)).append("</span>");
                    h.append("</span>");
                    switch (d.type) {
                        case BOOL:
                            h.append("<span class=sw><input type=checkbox name=").append(d.key).append(p.b(d.key) ? " checked" : "").append("><span class=sl></span></span>");
                            break;
                        case SLIDER:
                            h.append("<input type=range name=").append(d.key).append(" min=").append(d.min).append(" max=").append(d.max)
                             .append(" value=").append(p.i(d.key)).append(">");
                            break;
                        case INT:
                            h.append("<input type=number name=").append(d.key).append(" min=").append(d.min).append(" max=").append(d.max)
                             .append(" value=").append(p.i(d.key)).append(">").append(d.unit != null ? "<span class=sub>" + esc(d.unit) + "</span>" : "");
                            break;
                        default:
                            h.append("<input type=text name=").append(d.key).append(" value=\"").append(esc(p.s(d.key))).append("\">");
                    }
                    h.append("</label>");
                }
                h.append("</div>");
                if (g.footer != null) h.append("<div class=ft>").append(esc(g.footer)).append("</div>");
            }
        }
        h.append("<div class=bar><button class=p type=submit>Tallenna</button></div></form></div>")
         .append("<script>document.querySelectorAll('[data-a]').forEach(b=>b.onclick=e=>{e.preventDefault();fetch(b.dataset.a,{method:'POST'}).then(()=>setTimeout(()=>location.reload(),800))})</script>")
         .append("</body></html>");
        return h.toString();
    }

    private static String row(String k, String v) {
        return "<div class=row><span>" + esc(k) + "</span><span class=st>" + esc(v) + "</span></div>";
    }

    private static String btn(String a, String t) { return "<button data-a='" + a + "'>" + esc(t) + "</button>"; }
}
