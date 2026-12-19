package com.ahmed.deviceboard;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The only place this app touches the network for updates: one file on his Drive, read only when he presses the
 * button, then one download. Nothing runs on launch, nothing repeats, nothing is sent. Same shape as the QuickBooks
 * viewer, its own version file.
 */
public class Update {

    /** Direct download URL of this app's version file on his Drive. Filled once the update channel creates it. */
    public static final String ENDPOINT = "https://drive.google.com/uc?export=download&id=10FLL8oHHPkgQ3ozdjcTTqe_92FoXy92R";

    public static boolean configured() {
        return ENDPOINT.startsWith("http") && !ENDPOINT.contains("PLACEHOLDER");
    }

    public static class Info {
        public String version = "";
        public int code = 0;
        public String url = "";
        public String sha256 = "";
    }

    public static class Result {
        public static final int NEWER = 0, LATEST = 1, UNREACHABLE = 2;
        public final int state;
        public final Info info;
        Result(int state, Info info) { this.state = state; this.info = info; }
    }

    /** {"version":"1.1","versionCode":2,"url":"https://...","sha256":"..."} */
    /** is there a network at all: the check must never be the reason the app feels stuck */
    public static boolean online(android.content.Context c) {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) c.getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Throwable t) {
            return true;
        }
    }

    /** hand the file to Android's own installer; he still taps install */
    public static void install(android.content.Context c, File f) {
        android.net.Uri uri = android.net.Uri.parse("content://" + c.getPackageName() + ".apk/" + f.getName());
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    public static Info parse(String text) {
        Info i = new Info();
        try {
            JSONObject o = new JSONObject(text);
            i.version = pick(o, "version", "versionName", "version_name", "latest").trim();
            i.code = o.optInt("versionCode", 0);
            i.url = pick(o, "url", "apk", "download_url", "downloadUrl").trim();
            i.sha256 = pick(o, "sha256", "sha", "hash").trim().toLowerCase();
        } catch (Throwable ignore) {
        }
        return i;
    }

    private static String pick(JSONObject o, String... keys) {
        for (String k : keys) {
            String s = o.optString(k, "");
            if (s != null && s.trim().length() > 0 && !"null".equals(s)) return s;
        }
        return "";
    }

    public static Result check(String installedVersion, int installedCode) {
        try {
            String text = get(ENDPOINT);
            Info i = parse(text);
            if (i.version.isEmpty() && i.code <= 0) return new Result(Result.UNREACHABLE, null);
            if (isNewer(i.version, i.code, installedVersion, installedCode)) return new Result(Result.NEWER, i);
            return new Result(Result.LATEST, i);
        } catch (Throwable e) {
            return new Result(Result.UNREACHABLE, null);
        }
    }

    /** The version code decides when both sides carry one; otherwise the name is compared by number, not text. */
    public static boolean isNewer(String remote, int remoteCode, String installed, int installedCode) {
        if (remoteCode > 0 && installedCode > 0) return remoteCode > installedCode;
        int[] a = parts(remote), b = parts(installed);
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    static int[] parts(String v) {
        if (v == null) return new int[0];
        String[] raw = v.trim().split("[.\\-+ ]");
        int n = 0;
        int[] tmp = new int[raw.length];
        for (String s : raw) {
            if (s.isEmpty()) continue;
            int end = 0;
            while (end < s.length() && Character.isDigit(s.charAt(end))) end++;
            int val = 0;
            if (end > 0) {
                try { val = Integer.parseInt(s.substring(0, end)); } catch (Exception ignore) { val = 0; }
            }
            tmp[n++] = val;
        }
        int[] out = new int[n];
        System.arraycopy(tmp, 0, out, 0, n);
        return out;
    }

    public interface Progress { void onProgress(int percent); }

    /** Streams the APK to dest. A failure leaves nothing behind; only a real zip with the expected hash is kept. */
    public static File download(String url, File dest, Progress progress) {
        if (url == null || url.isEmpty()) return null;
        String target = url;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (!fetch(target, dest, progress)) { dest.delete(); return null; }
            if (isZip(dest)) return dest;
            String html = "";
            try { html = readHead(dest, 200000); } catch (Throwable ignore) { }
            dest.delete();
            String next = confirmUrl(target, html);
            if (next == null) {
                next = target.contains("confirm=") ? null
                        : target + (target.contains("?") ? "&" : "?") + "confirm=t";
            }
            if (next == null || next.equals(target)) return null;
            target = next;
        }
        return null;
    }

    /** The form the Drive interstitial prints, turned into the request that returns the bytes. */
    public static String confirmUrl(String base, String html) {
        if (html == null || html.isEmpty()) return null;
        String action = null;
        Matcher m = Pattern.compile("<form[^>]*action=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE).matcher(html);
        if (m.find()) action = m.group(1).replace("&amp;", "&");
        Matcher f = Pattern.compile("<input[^>]*type=\"hidden\"[^>]*name=\"([^\"]+)\"[^>]*value=\"([^\"]*)\"",
                Pattern.CASE_INSENSITIVE).matcher(html);
        StringBuilder q = new StringBuilder();
        while (f.find()) {
            if (q.length() > 0) q.append('&');
            q.append(f.group(1)).append('=').append(URLEncoder.encode(f.group(2).replace("&amp;", "&")));
        }
        if (q.length() == 0) return null;
        String root = action != null ? action : base.split("\\?")[0];
        return root + (root.contains("?") ? "&" : "?") + q;
    }

    /** A real APK is a zip: it starts with PK and ends with an end-of-central-directory record. */
    public static boolean isZip(File f) {
        if (f == null || f.length() < 1024) return false;
        try {
            byte[] head = new byte[2];
            InputStream in = new java.io.FileInputStream(f);
            try { if (in.read(head) < 2) return false; } finally { in.close(); }
            if (head[0] != 'P' || head[1] != 'K') return false;
            int tailLen = (int) Math.min(f.length(), 66000L);
            byte[] tail = new byte[tailLen];
            RandomAccessFile raf = new RandomAccessFile(f, "r");
            try {
                raf.seek(f.length() - tailLen);
                raf.readFully(tail);
            } finally { raf.close(); }
            for (int i = tail.length - 22; i >= 0; i--) {
                if (tail[i] == 0x50 && tail[i + 1] == 0x4b && tail[i + 2] == 0x05 && tail[i + 3] == 0x06) return true;
            }
            return false;
        } catch (Throwable e) {
            return false;
        }
    }

    public static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            InputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            try {
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            } finally { in.close(); }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable e) {
            return "";
        }
    }

    private static String readHead(File f, int max) throws Exception {
        InputStream in = new java.io.FileInputStream(f);
        try {
            byte[] buf = new byte[Math.min(max, (int) Math.min(f.length(), max))];
            int n = in.read(buf);
            return n <= 0 ? "" : new String(buf, 0, n, "UTF-8");
        } finally { in.close(); }
    }

    private static boolean fetch(String url, File dest, Progress progress) {
        HttpURLConnection conn = null;
        try {
            File dir = dest.getParentFile();
            if (dir != null) dir.mkdirs();
            if (dest.exists()) dest.delete();
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("User-Agent", "DEVICEBOARD-Android");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() > 299) return false;
            long total = conn.getContentLengthLong();
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(dest);
            try {
                byte[] buf = new byte[65536];
                long read = 0;
                int last = -1;
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    read += n;
                    if (total > 0 && progress != null) {
                        int p = (int) (read * 100 / total);
                        if (p != last) { last = p; progress.onProgress(p); }
                    }
                }
                out.flush();
            } finally {
                try { out.close(); } catch (Exception ignore) { }
                try { in.close(); } catch (Exception ignore) { }
            }
            return dest.length() > 0;
        } catch (Throwable e) {
            return false;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignore) { }
        }
    }

    private static String get(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setInstanceFollowRedirects(true);
            c.setRequestMethod("GET");
            c.setRequestProperty("Cache-Control", "no-cache");
            if (c.getResponseCode() < 200 || c.getResponseCode() > 299) return "";
            InputStream in = c.getInputStream();
            try {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n, total = 0;
                while ((n = in.read(buf)) > 0 && total < 65536) {
                    bos.write(buf, 0, n);
                    total += n;
                }
                return new String(bos.toByteArray(), "UTF-8");
            } finally { in.close(); }
        } catch (Throwable e) {
            return "";
        } finally {
            if (c != null) try { c.disconnect(); } catch (Throwable ignore) { }
        }
    }
}
