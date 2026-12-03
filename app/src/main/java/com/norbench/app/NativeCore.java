package com.norbench.app;

/** Lõi đo C++ (G0). Nếu không nạp được thì giao diện tự dùng bài đo JavaScript như cũ. */
final class NativeCore {

    static final boolean OK;

    static {
        boolean ok = false;
        try {
            System.loadLibrary("norcore");
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        OK = ok;
    }

    private NativeCore() {
    }

    static native String probe();

    /** Đo xung thực từng nhân (khoảng 1 giây). Chỉ gọi từ luồng nền. */
    static native String scanFreq();

    static String scanFreqSafe() {
        if (!OK) return "{\"ok\":false}";
        try {
            String s = scanFreq();
            return s == null ? "{\"ok\":false}" : s;
        } catch (Throwable t) {
            return "{\"ok\":false}";
        }
    }

    /** Luôn trả JSON hợp lệ, không bao giờ ném lỗi. */
    static String probeSafe() {
        if (!OK) return "{\"ok\":false}";
        try {
            String s = probe();
            return s == null ? "{\"ok\":false}" : s;
        } catch (Throwable t) {
            return "{\"ok\":false}";
        }
    }
}
