// g++ -std=c++17 -O2 -I../app/src/main/cpp native_measure_test.cpp -o m && ./m
#include <cassert>
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <string>
#include "norcore_measure.h"
int main() {
    // logic thuần
    assert(nor::khzFromAdds(3000000000ULL, 1000000000LL) == 3000000);   // 3 phép/ns = 3 GHz
    assert(nor::khzFromAdds(100, 0) == 0);
    auto c = nor::clusterMeasured({1790000, 1820000, 1805000, 1801000, 2210000, 2190000, 2850000, 0, -1}, 8);
    assert(c.size() == 3);
    assert(c[0].khz == 2850000 && c[0].n == 1);
    assert(c[1].khz == 2200000 && c[1].n == 2);
    assert(c[2].khz == 1800000 && c[2].n == 4);
    assert(nor::clusterMeasured({0, 0}, 8).empty());
    std::string j = nor::toJsonFreq("0.1", true, true, {1800000, 2200000, 0}, 12);
    assert(j == "{\"ok\":true,\"v\":\"0.1\",\"pinned\":true,\"accurate\":true,\"cores\":[{\"i\":0,\"khz\":1800000},{\"i\":1,\"khz\":2200000},{\"i\":2,\"khz\":0}],\"clusters\":[{\"khz\":2200000,\"n\":1},{\"khz\":1800000,\"n\":1}],\"ms\":12}");
    // đo thật trên máy tính này, so với /proc/cpuinfo
    bool pinned = true;
    long k = nor::measureCpuKhz(0, &pinned);
    double mhzRef = 0; { std::ifstream f("/proc/cpuinfo"); std::string l; while (std::getline(f, l)) if (l.rfind("cpu MHz", 0) == 0) { mhzRef = atof(l.substr(l.find(':') + 1).c_str()); break; } }
    std::printf("đo được: %ld kHz (ghim: %s) | /proc/cpuinfo báo: %.0f MHz\n", k, pinned ? "được" : "không", mhzRef);
    assert(k > 500000 && k < 6000000);
    std::printf("TAT CA KIEM TRA DAT\n");
    return 0;
}
