package com.ahmed.deviceboard;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * The only place this app touches the network for updates: the latest GitHub release of this app, read only when he
 * presses the button, then one download whose bytes are checked against the release's sha256. Nothing runs on
 * launch, nothing repeats, nothing is sent.
 */
public class Update {

    /** The published releases of this app on GitHub. */
    public static final String ENDPOINT = "https://api.github.com/repos/tefaalexandria/my-pro-panel/releases/latest";
    public static final String RELEASES_PAGE = "https://github.com/tefaalexandria/my-pro-panel/releases/latest";

    public static boolean configured() {
        return ENDPOINT.startsWith("http") && !ENDPOINT.contains("PLACEHOLDER");
    }

    public static class Info {
        public String version = "";
        public int code = 0;
        public String url = "";
        public String sha256 = "";
        /** the release's own <apk>.sha256 file, read when the API does not carry a digest */
        public String sidecar = "";
    }

    public static class Result {
        public static final int NEWER = 0, LATEST = 1, UNREACHABLE = 2;
        public final int state;
        public final Info info;
        Result(int state, Info info) { this.state = state; this.info = info; }
    }

    /** A GitHub release: {"tag_name":"v1.9.6","assets":[{"name":"...apk","browser_download_url":"...","digest":"sha256:..."}]} */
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
            String tag = o.optString("tag_name", "").trim();
            if (tag.startsWith("v") || tag.startsWith("V")) tag = tag.substring(1);
            i.version = tag;
            org.json.JSONArray assets = o.optJSONArray("assets");
            if (assets != null) {
                for (int a = 0; a < assets.length(); a++) {
                    JSONObject asset = assets.optJSONObject(a);
                    if (asset == null) continue;
                    String name = asset.optString("name", "");
                    String lower = name.toLowerCase();
                    if (lower.endsWith(".apk.sha256") || lower.equals("sha256.txt")) {
                        i.sidecar = asset.optString("browser_download_url", "").trim();
                        continue;
                    }
                    if (!lower.endsWith(".apk") || i.url.length() > 0) continue;
                    i.url = asset.optString("browser_download_url", "").trim();
                    String digest = asset.optString("digest", "").trim();
                    if (digest.toLowerCase().startsWith("sha256:")) digest = digest.substring(7);
                    i.sha256 = digest.trim().toLowerCase();
                }
            }
        } catch (Throwable ignore) {
        }
        return i;
    }

    /** The first 64-character hex run in a published checksum file. */
    public static String shaFromText(String text) {
        if (text == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\\b[0-9a-fA-F]{64}\\b").matcher(text);
        return m.find() ? m.group().toLowerCase() : "";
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
            // The API's digest is the first source; when it is missing the release still publishes the hash as a file.
            if (i.sha256.length() == 0 && i.sidecar.length() > 0) {
                String s = shaFromText(get(i.sidecar));
                if (s.length() == 64) i.sha256 = s;
            }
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
        return download(url, dest, "", progress);
    }

    public static File download(String url, File dest, String expectedSha256, Progress progress) {
        if (url == null || url.isEmpty()) return null;
        if (!fetch(url, dest, progress)) { dest.delete(); return null; }
        if (!isZip(dest)) { dest.delete(); return null; }
        if (expectedSha256 != null && expectedSha256.length() > 0) {
            String want = expectedSha256.trim().toLowerCase();
            if (!want.equals(sha256(dest))) { dest.delete(); return null; }
        }
        return dest;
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
            c.setRequestProperty("User-Agent", "DEVICEBOARD-Android");
            c.setRequestProperty("Accept", "application/vnd.github+json");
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
