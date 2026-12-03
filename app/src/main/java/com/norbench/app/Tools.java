package com.norbench.app;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeSet;

/**
 * Công cụ LAB: mỗi hàm trả một JSON về thông tin thật của máy. Giá trị -1 hoặc thiếu nghĩa là
 * Android không cho ứng dụng đọc (giao diện hiển thị "không đọc được", không điền số giả).
 */
final class Tools {

    private static File[] zoneDirs;

    private Tools() { }

    static String get(Context c, String name) {
        try {
            JSONObject o;
            if ("cpu".equals(name)) o = cpu();
            else if ("thermal".equals(name)) o = thermal(c);
            else if ("battery".equals(name)) o = battery(c);
            else if ("memory".equals(name)) o = memory(c);
            else if ("display".equals(name)) o = display(c);
            else if ("system".equals(name)) o = system();
            else o = new JSONObject();
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    // ---------- Bộ xử lý ----------

    private static JSONObject cpu() throws Exception {
        JSONObject o = new JSONObject();
        int n = Runtime.getRuntime().availableProcessors();
        String[] impl = new String[n];
        String[] part = new String[n];
        String hw = "";
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/cpuinfo"))) {
            String ln;
            int cur = -1;
            while ((ln = r.readLine()) != null) {
                int k = ln.indexOf(':');
                if (k < 0) continue;
                String key = ln.substring(0, k).trim();
                String val = ln.substring(k + 1).trim();
                if (key.equals("processor")) {
                    try {
                        cur = Integer.parseInt(val);
                    } catch (NumberFormatException e) {
                        cur = -1;
                    }
                } else if (key.equals("Hardware")) {
                    hw = val;
                } else if (cur >= 0 && cur < n) {
                    if (key.equals("CPU implementer")) impl[cur] = val;
                    else if (key.equals("CPU part")) part[cur] = val;
                }
            }
        } catch (Exception ignored) { }

        JSONArray cores = new JSONArray();
        for (int i = 0; i < n; i++) {
            String base = "/sys/devices/system/cpu/cpu" + i + "/cpufreq/";
            JSONObject c = new JSONObject();
            c.put("i", i);
            c.put("name", coreName(impl[i], part[i]));
            c.put("cur", readLong(base + "scaling_cur_freq"));
            c.put("max", readLong(base + "cpuinfo_max_freq"));
            c.put("min", readLong(base + "cpuinfo_min_freq"));
            String gov = readLine(new File(base + "scaling_governor")).trim();
            if (!gov.isEmpty()) c.put("gov", gov);
            cores.put(c);
        }
        o.put("cores", cores);
        o.put("hardware", hw.isEmpty() ? Build.HARDWARE : hw);
        o.put("abis", new JSONArray(Arrays.asList(Build.SUPPORTED_ABIS)));
        return o;
    }

    /** Tên lõi theo mã ARM (implementer 0x41). Mã lạ trả về chuỗi rỗng để giao diện ghi "không rõ". */
    private static String coreName(String impl, String part) {
        if (impl == null || part == null) return "";
        String p = part.toLowerCase();
        if ("0x41".equals(impl)) {
            if (p.equals("0xd03")) return "Cortex-A53";
            if (p.equals("0xd04")) return "Cortex-A35";
            if (p.equals("0xd05")) return "Cortex-A55";
            if (p.equals("0xd07")) return "Cortex-A57";
            if (p.equals("0xd08")) return "Cortex-A72";
            if (p.equals("0xd09")) return "Cortex-A73";
            if (p.equals("0xd0a")) return "Cortex-A75";
            if (p.equals("0xd0b")) return "Cortex-A76";
            if (p.equals("0xd0d")) return "Cortex-A77";
            if (p.equals("0xd41")) return "Cortex-A78";
            if (p.equals("0xd44")) return "Cortex-X1";
            if (p.equals("0xd46")) return "Cortex-A510";
            if (p.equals("0xd47")) return "Cortex-A710";
            if (p.equals("0xd48")) return "Cortex-X2";
            if (p.equals("0xd4d")) return "Cortex-A715";
            if (p.equals("0xd4e")) return "Cortex-X3";
            if (p.equals("0xd80")) return "Cortex-A520";
            if (p.equals("0xd81")) return "Cortex-A720";
            if (p.equals("0xd82")) return "Cortex-X4";
            if (p.equals("0xd85")) return "Cortex-X925";
            if (p.equals("0xd87")) return "Cortex-A725";
        }
        return "";
    }

    // ---------- Nhiệt ----------

    private static JSONObject thermal(Context c) throws Exception {
        JSONObject o = new JSONObject();
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int t = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            if (t > 0) o.put("tb", t / 10.0);
        }
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        o.put("th", pm.getCurrentThermalStatus());
        if (Build.VERSION.SDK_INT >= 30) {
            float h = pm.getThermalHeadroom(10);
            if (!Float.isNaN(h)) o.put("hr", (double) h);
        }
        if (zoneDirs == null) {
            File[] all = new File("/sys/class/thermal").listFiles();
            ArrayList<File> keep = new ArrayList<>();
            if (all != null) {
                for (File z : all) {
                    if (z.getName().startsWith("thermal_zone")) keep.add(z);
                }
            }
            zoneDirs = keep.toArray(new File[0]);
        }
        JSONArray zones = new JSONArray();
        for (File z : zoneDirs) {
            if (zones.length() >= 24) break;
            String s = readLine(new File(z, "temp")).trim();
            if (s.isEmpty()) continue;
            try {
                double v = Double.parseDouble(s);
                if (v > 1000) v /= 1000.0;
                if (v <= 0 || v >= 150) continue;
                JSONObject e = new JSONObject();
                e.put("n", readLine(new File(z, "type")).trim());
                e.put("t", v);
                zones.put(e);
            } catch (NumberFormatException ignored) { }
        }
        o.put("zones", zones);
        return o;
    }

    // ---------- Pin ----------

    private static JSONObject battery(Context c) throws Exception {
        JSONObject o = new JSONObject();
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int lv = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int sc = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (lv >= 0 && sc > 0) o.put("level", lv * 100.0 / sc);
            o.put("status", b.getIntExtra(BatteryManager.EXTRA_STATUS, 0));
            o.put("plug", b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0));
            o.put("health", b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0));
            o.put("mv", b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1));
            int t = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            if (t > 0) o.put("temp", t / 10.0);
            String tech = b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);
            if (tech != null) o.put("tech", tech);
            if (Build.VERSION.SDK_INT >= 34) o.put("cycles", b.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1));
        }
        BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
        int cur = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        if (cur != Integer.MIN_VALUE && cur != 0) o.put("ua", cur);
        int cnt = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        if (cnt != Integer.MIN_VALUE && cnt > 0) o.put("uah", cnt);
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        o.put("ps", pm.isPowerSaveMode());
        return o;
    }

    // ---------- RAM và lưu trữ ----------

    private static JSONObject memory(Context c) throws Exception {
        JSONObject o = new JSONObject();
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        o.put("total", mi.totalMem);
        o.put("avail", mi.availMem);
        o.put("low", mi.lowMemory);
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String ln;
            while ((ln = r.readLine()) != null) {
                int k = ln.indexOf(':');
                if (k < 0) continue;
                String key = ln.substring(0, k).trim();
                String[] p = ln.substring(k + 1).trim().split("\\s+");
                if (p.length == 0) continue;
                long kb;
                try {
                    kb = Long.parseLong(p[0]);
                } catch (NumberFormatException e) {
                    continue;
                }
                if (key.equals("MemAvailable")) o.put("availKb", kb);
                else if (key.equals("Cached")) o.put("cachedKb", kb);
                else if (key.equals("SwapTotal")) o.put("swapKb", kb);
                else if (key.equals("SwapFree")) o.put("swapFreeKb", kb);
            }
        } catch (Exception ignored) { }
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        o.put("stTotal", sf.getTotalBytes());
        o.put("stFree", sf.getAvailableBytes());
        return o;
    }

    // ---------- Màn hình ----------

    private static JSONObject display(Context c) throws Exception {
        JSONObject o = new JSONObject();
        DisplayManager dm = (DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE);
        Display d = dm.getDisplay(Display.DEFAULT_DISPLAY);
        if (d == null) return o;
        DisplayMetrics m = new DisplayMetrics();
        d.getRealMetrics(m);
        o.put("w", m.widthPixels);
        o.put("h", m.heightPixels);
        o.put("dpi", m.densityDpi);
        o.put("xdpi", (double) m.xdpi);
        o.put("ydpi", (double) m.ydpi);
        o.put("hz", (double) d.getRefreshRate());
        TreeSet<Integer> rates = new TreeSet<>();
        for (Display.Mode md : d.getSupportedModes()) rates.add(Math.round(md.getRefreshRate()));
        JSONArray ra = new JSONArray();
        for (Integer r : rates) ra.put((int) r);
        o.put("rates", ra);
        o.put("wide", d.isWideColorGamut());
        return o;
    }

    // ---------- Hệ thống ----------

    private static JSONObject system() throws Exception {
        JSONObject o = new JSONObject();
        o.put("release", Build.VERSION.RELEASE);
        o.put("sdk", Build.VERSION.SDK_INT);
        o.put("patch", Build.VERSION.SECURITY_PATCH);
        o.put("kernel", System.getProperty("os.version"));
        o.put("manufacturer", Build.MANUFACTURER);
        o.put("model", Build.MODEL);
        o.put("device", Build.DEVICE);
        o.put("board", Build.BOARD);
        o.put("bootloader", Build.BOOTLOADER);
        o.put("buildId", Build.DISPLAY);
        o.put("abis", new JSONArray(Arrays.asList(Build.SUPPORTED_ABIS)));
        o.put("uptimeMs", SystemClock.elapsedRealtime());
        try {
            android.content.pm.PackageInfo pi = WebView.getCurrentWebViewPackage();
            if (pi != null) o.put("webview", pi.versionName);
        } catch (Exception ignored) { }
        return o;
    }

    // ---------- Đọc tệp hệ thống ----------

    private static long readLong(String path) {
        String s = readLine(new File(path)).trim();
        if (s.isEmpty()) return -1;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String readLine(File f) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String s = r.readLine();
            return s == null ? "" : s;
        } catch (Exception e) {
            return "";
        }
    }
}
