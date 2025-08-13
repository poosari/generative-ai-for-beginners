package com.example.stockpicker.util;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.util.Timeout;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class HttpClientUtil {
    private static final RequestConfig REQUEST_CONFIG = RequestConfig.custom()
            .setConnectTimeout(Timeout.ofSeconds(20))
            .setResponseTimeout(Timeout.ofSeconds(60))
            .build();

    public static String get(String url) throws IOException {
        try (CloseableHttpClient client = HttpClients.custom().setDefaultRequestConfig(REQUEST_CONFIG).build()) {
            HttpGet get = new HttpGet(url);
            get.addHeader("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36");
            get.addHeader("Accept", "application/json,text/csv,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            get.addHeader("Accept-Language", "en-US,en;q=0.9");
            try (CloseableHttpResponse resp = client.execute(get)) {
                int code = resp.getCode();
                if (code >= 200 && code < 300) {
                    HttpEntity entity = resp.getEntity();
                    if (entity == null) return "";
                    try (InputStream is = entity.getContent()) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line).append("\n");
                        }
                        return sb.toString();
                    }
                } else {
                    throw new IOException("HTTP " + code + " for " + url);
                }
            }
        }
    }
}