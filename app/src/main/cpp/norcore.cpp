// Lõi đo nor-Bench (G0): chứng minh build NDK chạy được và đọc cấu trúc nhân CPU.
#include <jni.h>
#include <unistd.h>
#include <cstdio>
#include <chrono>
#include "norcore_logic.h"
#include "norcore_measure.h"

#define NOR_CORE_VERSION "0.1"

#if defined(__aarch64__)
#define NOR_ABI "arm64-v8a"
#elif defined(__arm__)
#define NOR_ABI "armeabi-v7a"
#elif defined(__x86_64__)
#define NOR_ABI "x86_64"
#else
#define NOR_ABI "other"
#endif

static long readLongFile(const char* path) {
    FILE* f = fopen(path, "r");
    if (!f) return -1;
    long v = -1;
    if (fscanf(f, "%ld", &v) != 1) v = -1;
    fclose(f);
    return v;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_norbench_app_NativeCore_probe(JNIEnv* env, jclass) {
    int cpus = (int)sysconf(_SC_NPROCESSORS_CONF);
    if (cpus < 1) cpus = 1;
    if (cpus > 64) cpus = 64;
    std::vector<long> freqs;
    for (int i = 0; i < cpus; i++) {
        char p[96];
        snprintf(p, sizeof(p), "/sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_max_freq", i);
        freqs.push_back(readLongFile(p));
    }
    auto t0 = std::chrono::steady_clock::now();
    uint64_t test = nor::selfTest(2000000u);
    auto t1 = std::chrono::steady_clock::now();
    long ms = (long)std::chrono::duration_cast<std::chrono::milliseconds>(t1 - t0).count();
    std::string j = nor::toJson(NOR_CORE_VERSION, NOR_ABI, cpus, nor::groupClusters(freqs), test, ms);
    return env->NewStringUTF(j.c_str());
}

// Đo xung thực từng nhân (mất khoảng 1 giây trên máy 8 nhân). Gọi từ luồng nền, không gọi từ luồng giao diện.
extern "C" JNIEXPORT jstring JNICALL
Java_com_norbench_app_NativeCore_scanFreq(JNIEnv* env, jclass) {
    int cpus = (int)sysconf(_SC_NPROCESSORS_CONF);
    if (cpus < 1) cpus = 1;
    if (cpus > 16) cpus = 16;
    auto t0 = std::chrono::steady_clock::now();
    std::vector<long> khz;
    bool allPinned = true;
    for (int i = 0; i < cpus; i++) {
        bool ok = true;
        long k = nor::measureCpuKhz(i, &ok);
        if (!ok) allPinned = false;
        khz.push_back(k);
    }
    long ms = (long)std::chrono::duration_cast<std::chrono::milliseconds>(
                  std::chrono::steady_clock::now() - t0).count();
    std::string j = nor::toJsonFreq(NOR_CORE_VERSION, allPinned, nor::measureAccurate(), khz, ms);
    return env->NewStringUTF(j.c_str());
}
