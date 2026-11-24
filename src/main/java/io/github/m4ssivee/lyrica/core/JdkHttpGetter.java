package io.github.m4ssivee.lyrica.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

public final class JdkHttpGetter implements LrcLibClient.HttpGetter {
    private static final String USER_AGENT = "Lyrica Minecraft mod (https://github.com/m4ssivee/lyrica)";
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NORMAL).build();

    @Override
    public LrcLibClient.HttpResult get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(10L))
            .header("User-Agent", "Lyrica Minecraft mod (https://github.com/m4ssivee/lyrica)")
            .header("Accept", "application/json")
            .GET()
            .build();
        HttpResponse<String> response = this.client.send(request, BodyHandlers.ofString());
        return new LrcLibClient.HttpResult(response.statusCode(), response.body());
    }
}
