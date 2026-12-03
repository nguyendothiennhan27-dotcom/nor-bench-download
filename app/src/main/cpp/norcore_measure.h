// Đo xung thực của từng nhân bằng chuỗi phép cộng phụ thuộc nhau, ghim luồng vào đúng nhân đó.
// Dùng được khi máy chặn đọc xung qua sysfs. Kết quả là ƯỚC LƯỢNG, không phải số hệ thống báo.
#pragma once
#include <sched.h>
#include <cstdint>
#include <chrono>
#include <vector>
#include "norcore_logic.h"

namespace nor {

#define NOR_ADD16(i) i i i i i i i i i i i i i i i i

// 64 phép cộng phụ thuộc nhau, cộng với một THANH GHI (không phải số tức thời).
// Lý do: nhiều lõi mới gộp được chuỗi "cộng số tức thời" ngay lúc đổi tên thanh ghi nên chạy nhanh hơn
// 1 phép/chu kỳ (đã gặp trên Xeon: đo ra gấp 10 lần xung thật). Cộng thanh ghi luôn mất đúng 1 chu kỳ.
static inline uint64_t addChain64(uint64_t x, uint64_t one) {
#if defined(__aarch64__)
    asm volatile(NOR_ADD16("add %0, %0, %1\n") NOR_ADD16("add %0, %0, %1\n")
                 NOR_ADD16("add %0, %0, %1\n") NOR_ADD16("add %0, %0, %1\n") : "+r"(x) : "r"(one));
#elif defined(__arm__)
    asm volatile(NOR_ADD16("add %0, %0, %1\n") NOR_ADD16("add %0, %0, %1\n")
                 NOR_ADD16("add %0, %0, %1\n") NOR_ADD16("add %0, %0, %1\n") : "+r"(x) : "r"(one));
#elif defined(__x86_64__)
    asm volatile(NOR_ADD16("addq %1, %0\n") NOR_ADD16("addq %1, %0\n")
                 NOR_ADD16("addq %1, %0\n") NOR_ADD16("addq %1, %0\n") : "+r"(x) : "r"(one));
#else
    for (int i = 0; i < 64; i++) { x += one; asm volatile("" : "+r"(x)); }
#endif
    return x;
}

static inline bool measureAccurate() {
#if defined(__aarch64__) || defined(__arm__) || defined(__x86_64__)
    return true;
#else
    return false;
#endif
}

// Chạy chuỗi cộng trong `windowMs` mili giây trên luồng hiện tại, trả số phép cộng đã chạy.
static inline uint64_t runWindow(int windowMs, int64_t* nsOut, uint64_t* sink) {
    using clk = std::chrono::steady_clock;
    uint64_t x = *sink, blocks = 0;
    uint64_t one = 1 + (uint64_t)(*sink == 0);   // giá trị 1 mà trình biên dịch không biết trước
    auto t0 = clk::now();
    auto limit = t0 + std::chrono::milliseconds(windowMs);
    for (;;) {
        for (int k = 0; k < 256; k++) x = addChain64(x, one);   // 256 khối x 64 phép mỗi lần kiểm đồng hồ
        blocks += 256;
        if (clk::now() >= limit) break;
    }
    *nsOut = std::chrono::duration_cast<std::chrono::nanoseconds>(clk::now() - t0).count();
    *sink = x;
    return blocks * 64ULL;
}

// Đo xung (kHz) của nhân `cpu`. Trả 0 nếu nhân tắt hoặc không ghim được.
// pinnedOk = false nếu hệ thống không cho ghim (khi đó giá trị không đáng tin).
static inline long measureCpuKhz(int cpu, bool* pinnedOk) {
    cpu_set_t orig, one;
    CPU_ZERO(&orig); CPU_ZERO(&one);
    bool haveOrig = sched_getaffinity(0, sizeof(orig), &orig) == 0;
    CPU_SET(cpu, &one);
    if (sched_setaffinity(0, sizeof(one), &one) != 0) { *pinnedOk = false; return 0; }
    uint64_t sink = 1;
    int64_t ns = 0;
    runWindow(60, &ns, &sink);                      // chạy nóng cho bộ điều khiển nâng xung
    long best = 0;
    for (int w = 0; w < 3; w++) {                   // lấy cửa sổ cao nhất = xung đỉnh
        uint64_t adds = runWindow(25, &ns, &sink);
        long k = khzFromAdds(adds, ns);
        if (k > best) best = k;
    }
    if (haveOrig) sched_setaffinity(0, sizeof(orig), &orig);
    if (sink == 0) best = 0;                        // chỉ để `sink` không bị tối ưu bỏ
    return best;
}

}  // namespace nor
