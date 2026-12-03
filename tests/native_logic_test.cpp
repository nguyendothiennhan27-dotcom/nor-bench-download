// Kiểm logic C++ trên máy tính:  g++ -std=c++17 -I../app/src/main/cpp native_logic_test.cpp && ./a.out
#include <cassert>
#include <cstdio>
#include "norcore_logic.h"
int main() {
    auto c = nor::groupClusters({1800000, 1800000, 1800000, 1800000, 2200000, 2200000, 2850000, -1, 0});
    assert(c.size() == 3);
    assert(c[0].khz == 1800000 && c[0].n == 4);
    assert(c[1].khz == 2200000 && c[1].n == 2);
    assert(c[2].khz == 2850000 && c[2].n == 1);
    assert(nor::groupClusters({-1, -1, -1}).empty());
    assert(nor::groupClusters({}).empty());
    assert(nor::selfTest(1000) == nor::selfTest(1000));
    assert(nor::selfTest(1000) != nor::selfTest(1001));
    assert(nor::hex64(0xABCDEF0123456789ULL) == "abcdef0123456789");
    assert(nor::hex64(0) == "0000000000000000");
    std::string j = nor::toJson("0.1", "arm64-v8a", 8, c, 255, 7);
    assert(j == "{\"ok\":true,\"v\":\"0.1\",\"abi\":\"arm64-v8a\",\"cpus\":8,\"freqReadable\":true,\"clusters\":[{\"khz\":1800000,\"n\":4},{\"khz\":2200000,\"n\":2},{\"khz\":2850000,\"n\":1}],\"selfTest\":\"00000000000000ff\",\"selfMs\":7}");
    std::string e = nor::toJson("0.1", "x", 4, {}, 0, 0);
    assert(e.find("\"freqReadable\":false") != std::string::npos);
    assert(e.find("\"clusters\":[]") != std::string::npos);
    std::printf("selfTest(2000000)=%s\n", nor::hex64(nor::selfTest(2000000u)).c_str());
    std::printf("TAT CA KIEM TRA DAT\n");
    return 0;
}
