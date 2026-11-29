package com.linkshortener;

import com.linkshortener.infra.config.AppConfig;

public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        System.out.println("Link Shortener — skeleton OK");
        System.out.println("Конфигурация: " + config);
    }
}
