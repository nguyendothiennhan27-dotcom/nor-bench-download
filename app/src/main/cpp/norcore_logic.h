// Logic thuần của lõi đo C++ (không dính JNI) để kiểm bằng g++ trên máy tính.
#pragma once
#include <algorithm>
#include <cstdint>
#include <string>
#include <vector>

namespace nor {

struct Cluster {
    long khz;   // xung tối đa của cụm (kHz)
    int n;      // số nhân trong cụm
};

// Gom các nhân có cùng xung tối đa thành cụm, xếp từ cụm chậm đến cụm nhanh.
// Giá trị <= 0 (máy không cho đọc) bị bỏ qua.
inline std::vector<Cluster> groupClusters(const std::vector<long>& maxKhz) {
    std::vector<Cluster> out;
    for (size_t i = 0; i < maxKhz.size(); i++) {
        long v = maxKhz[i];
        if (v <= 0) continue;
        bool found = false;
        for (size_t j = 0; j < out.size(); j++) {
            if (out[j].khz == v) { out[j].n++; found = true; break; }
        }
        if (!found) out.push_back(Cluster{v, 1});
    }
    std::sort(out.begin(), out.end(),
              [](const Cluster& a, const Cluster& b) { return a.khz < b.khz; });
    return out;
}

// Phép tính thử xorshift64: cùng đầu vào luôn ra cùng kết quả, dùng để chắc rằng lõi C++ chạy đúng.
inline uint64_t selfTest(uint32_t iterations) {
    uint64_t x = 88172645463325252ULL;
    uint64_t acc = 0;
    for (uint32_t i = 0; i < iterations; i++) {
        x ^= x << 13;
        x ^= x >> 7;
        x ^= x << 17;
        acc += x;
    }
    return acc;
}

inline std::string hex64(uint64_t v) {
    static const char* d = "0123456789abcdef";
    std::string s(16, '0');
    for (int i = 15; i >= 0; i--) { s[i] = d[v & 0xF]; v >>= 4; }
    return s;
}

inline std::string toJson(const char* version, const char* abi, int cpus,
                          const std::vector<Cluster>& cl, uint64_t test, long selfMs) {
    std::string j = "{\"ok\":true,\"v\":\"";
    j += version;
    j += "\",\"abi\":\"";
    j += abi;
    j += "\",\"cpus\":" + std::to_string(cpus);
    j += ",\"freqReadable\":";
    j += cl.empty() ? "false" : "true";
    j += ",\"clusters\":[";
    for (size_t i = 0; i < cl.size(); i++) {
        if (i) j += ",";
        j += "{\"khz\":" + std::to_string(cl[i].khz) + ",\"n\":" + std::to_string(cl[i].n) + "}";
    }
    j += "],\"selfTest\":\"" + hex64(test) + "\",\"selfMs\":" + std::to_string(selfMs) + "}";
    return j;
}

// ---- Đo xung thực (G1a) ----

// Số phép cộng phụ thuộc nhau chạy được trong `ns` nano giây -> xung ước lượng (kHz).
// Mỗi phép cộng phụ thuộc mất đúng 1 chu kỳ trên hầu hết lõi ARM, nên phép/ns = GHz.
inline long khzFromAdds(uint64_t adds, int64_t ns) {
    if (ns <= 0) return 0;
    return (long)((double)adds * 1.0e6 / (double)ns);
}

// Gom các giá trị xung đo được thành cụm: giá trị lệch nhau không quá `tolPct` % thì chung một cụm.
// Giá trị <= 0 (nhân không đo được) bị bỏ qua. Xung của cụm làm tròn 10 MHz. Xếp từ nhanh đến chậm.
inline std::vector<Cluster> clusterMeasured(const std::vector<long>& khz, int tolPct) {
    std::vector<long> v;
    for (size_t i = 0; i < khz.size(); i++) if (khz[i] > 0) v.push_back(khz[i]);
    std::sort(v.begin(), v.end());
    std::vector<Cluster> out;
    size_t i = 0;
    while (i < v.size()) {
        double sum = (double)v[i];
        int n = 1;
        size_t j = i + 1;
        while (j < v.size()) {
            double mean = sum / n;
            if ((double)v[j] <= mean * (100.0 + tolPct) / 100.0) { sum += (double)v[j]; n++; j++; }
            else break;
        }
        long mean = (long)(sum / n);
        mean = ((mean + 5000) / 10000) * 10000;
        out.push_back(Cluster{mean, n});
        i = j;
    }
    std::sort(out.begin(), out.end(),
              [](const Cluster& a, const Cluster& b) { return a.khz > b.khz; });
    return out;
}

inline std::string toJsonFreq(const char* version, bool pinned, bool accurate,
                              const std::vector<long>& perCpuKhz, long totalMs) {
    std::vector<Cluster> cl = clusterMeasured(perCpuKhz, 8);
    std::string j = "{\"ok\":true,\"v\":\"";
    j += version;
    j += "\",\"pinned\":";
    j += pinned ? "true" : "false";
    j += ",\"accurate\":";
    j += accurate ? "true" : "false";
    j += ",\"cores\":[";
    for (size_t i = 0; i < perCpuKhz.size(); i++) {
        if (i) j += ",";
        j += "{\"i\":" + std::to_string(i) + ",\"khz\":" + std::to_string(perCpuKhz[i]) + "}";
    }
    j += "],\"clusters\":[";
    for (size_t i = 0; i < cl.size(); i++) {
        if (i) j += ",";
        j += "{\"khz\":" + std::to_string(cl[i].khz) + ",\"n\":" + std::to_string(cl[i].n) + "}";
    }
    j += "],\"ms\":" + std::to_string(totalMs) + "}";
    return j;
}

}  // namespace nor
