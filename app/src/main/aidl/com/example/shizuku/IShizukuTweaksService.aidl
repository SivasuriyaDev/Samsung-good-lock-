package com.example.shizuku;

interface IShizukuTweaksService {
    void destroy() = 16777114;
    String getSetting(String namespace, String key) = 1;
    boolean putSetting(String namespace, String key, String value) = 2;
    boolean deleteSetting(String namespace, String key) = 3;
    int getUid() = 4;
}
