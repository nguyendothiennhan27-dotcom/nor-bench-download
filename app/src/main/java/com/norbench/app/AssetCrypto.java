package com.norbench.app;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Giải mã giao diện (ui.bin) trong bộ nhớ, ngay trước khi đưa vào WebView.
 *
 * THẬT THÀ VỀ GIỚI HẠN: đây KHÔNG phải mã hóa không thể phá. App phải tự giải mã được
 * để chạy, nên khóa luôn nằm trong APK (ở các hằng số A/B dưới đây). Mục đích chỉ là
 * ngăn cách lục đơn giản nhất — giải nén APK rồi đọc thẳng assets/index.html — buộc
 * người muốn sao chép phải dịch ngược app để lấy khóa và logic ghép khóa. Tốn công hơn,
 * không phải không thể làm được.
 */
final class AssetCrypto {

    private static final int[] A = {243,142,204,206,168,123,40,174,45,188,215,194,106,134,143,98,79,24,120,115,202,46,217,157,5,130,118,68,83,133,58,98};
    private static final int[] B = {241,153,237,47,72,196,107,123,198,147,20,208,95,165,181,240,11,98,127,199,154,41,214,206,114,108,44,100,230,88,120,75};

    private AssetCrypto() {
    }

    private static byte[] key() {
        try {
            byte[] x = new byte[A.length];
            for (int i = 0; i < A.length; i++) x[i] = (byte) (A[i] ^ B[i]);
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            d.update(x);
            d.update("nor-bench-ui-v1".getBytes(StandardCharsets.UTF_8));
            return d.digest();
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    /** Đọc app/src/main/assets/ui.bin, giải mã, trả về chuỗi HTML. Ném lỗi nếu hỏng. */
    static String loadHtml(Context ctx) throws Exception {
        InputStream in = ctx.getAssets().open("ui.bin");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        byte[] all = bos.toByteArray();
        if (all.length < 13) throw new IllegalStateException("ui.bin qua ngan");
        byte[] iv = new byte[12];
        System.arraycopy(all, 0, iv, 0, 12);
        byte[] ct = new byte[all.length - 12];
        System.arraycopy(all, 12, ct, 0, ct.length);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key(), "AES"), new GCMParameterSpec(128, iv));
        byte[] pt = c.doFinal(ct);
        return new String(pt, StandardCharsets.UTF_8);
    }
}
