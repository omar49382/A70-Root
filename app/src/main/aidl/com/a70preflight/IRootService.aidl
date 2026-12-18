package com.a70preflight;

interface IRootService {
    int getUid() = 2;
    String preflight() = 4;
    void exit() = 1;
    void destroy() = 16777114;
}
