package com.devoxx.genie.service.websearch;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * HTTP defaults and redirect following shared by the in-repo web search engines (Keenable, Parallel
 * and You.com).
 *
 * <p>Keenable and Parallel send {@link #USER_AGENT}. You.com sends
 * {@code youdotcom-integration/devoxx-DevoxxGenieIDEAPlugin} so You.com can identify that
 * integration. Redirects are followed here so an API key is never forwarded to a different origin.
 */
final class WebSearchHttp {

    /** Sent by every in-repo engine except You.com, which uses a You.com-specific User-Agent. */
    static final String USER_AGENT = "DevoxxGenie";

    static final int MAX_REDIRECTS = 5;

    private WebSearchHttp() {
    }

    /**
     * A client that never follows redirects on its own (engines decide what may follow a redirect, so an API
     * key never leaks to another origin) and uses the JVM proxy selector, which is the IDE's proxy setup.
     * java.net.http.HttpClient uses no proxy unless told to.
     */
    static @NotNull HttpClient defaultHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NEVER);
        ProxySelector proxySelector = ProxySelector.getDefault();
        if (proxySelector != null) {
            builder.proxy(proxySelector);
        }
        return builder.build();
    }

    /** Same scheme, host and (effective) port: the only case where the API key may follow a redirect. */
    static boolean sameOrigin(@NotNull URI left, @NotNull URI right) {
        return Objects.equals(lower(left.getScheme()), lower(right.getScheme()))
                && Objects.equals(lower(left.getHost()), lower(right.getHost()))
                && effectivePort(left) == effectivePort(right);
    }

    static int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "http".equalsIgnoreCase(uri.getScheme()) ? 80 : 443;
    }

    static @Nullable String lower(@Nullable String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    static Optional<URI> redirectUri(URI current, HttpResponse<?> response) {
        int status = response.statusCode();
        if (status < 300 || status >= 400) {
            return Optional.empty();
        }
        String location = response.headers().firstValue("Location").orElse("");
        if (location.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(current.resolve(location));
    }

    /**
     * Whether this redirect should drop a request body and switch the next request to GET.
     * 303 always does. 301 and 302 also do when the original request had a body, so a POST is not
     * replayed onto the new location.
     */
    static boolean switchToGet(int status, boolean hadBody) {
        if (status == 303) {
            return true;
        }
        return hadBody && (status == 301 || status == 302);
    }

    record FollowResult(@NotNull HttpResponse<String> response, boolean keyDropped) {
    }

    @FunctionalInterface
    interface RequestFactory {
        HttpRequest.Builder request(@NotNull URI uri, boolean includeKey, boolean useGet);
    }

    /**
     * Follow redirects by hand. Drops the API key once the next hop leaves the original origin,
     * and switches POST to GET on 303 (and on 301/302 when the original request had a body).
     */
    static @NotNull FollowResult followRedirects(@NotNull HttpClient client,
                                                 @NotNull URI start,
                                                 boolean sendKey,
                                                 boolean startWithGet,
                                                 @NotNull RequestFactory requests,
                                                 @NotNull String tooManyRedirectsMessage)
            throws IOException, InterruptedException {
        URI current = start;
        boolean includeKey = sendKey;
        boolean useGet = startWithGet;
        boolean keyDropped = false;
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            HttpResponse<String> response = client.send(
                    requests.request(current, includeKey, useGet).build(),
                    HttpResponse.BodyHandlers.ofString());
            Optional<URI> redirected = redirectUri(current, response);
            if (redirected.isEmpty()) {
                return new FollowResult(response, keyDropped);
            }
            URI next = redirected.get();
            if (includeKey && !sameOrigin(current, next)) {
                includeKey = false;
                keyDropped = true;
            }
            // useGet is false while we are still sending the original method/body.
            if (switchToGet(response.statusCode(), !useGet)) {
                useGet = true;
            }
            current = next;
        }
        throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                tooManyRedirectsMessage, null);
    }
}
