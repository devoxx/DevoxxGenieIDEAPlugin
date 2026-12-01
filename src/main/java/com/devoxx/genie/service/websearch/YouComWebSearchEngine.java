package com.devoxx.genie.service.websearch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.langchain4j.web.search.WebSearchEngine;
import dev.langchain4j.web.search.WebSearchInformationResult;
import dev.langchain4j.web.search.WebSearchOrganicResult;
import dev.langchain4j.web.search.WebSearchRequest;
import dev.langchain4j.web.search.WebSearchResults;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * In-repo {@link WebSearchEngine} for You.com. Works without an API key against
 * {@code GET https://api.you.com/v1/agents/search}; a key switches to
 * {@code POST https://ydc-index.io/v1/search} with {@code X-API-Key}.
 *
 * <p>The API key is never sent to a different origin (scheme, host or port) after a redirect.
 * The You.com User-Agent is sent only on these requests. Failures are reported as
 * {@link WebSearchProviderException} with messages that are safe to show to the user.
 */
public class YouComWebSearchEngine implements WebSearchEngine {

    static final String DEFAULT_KEYLESS_URL = "https://api.you.com/v1/agents/search";
    static final String DEFAULT_KEYED_URL = "https://ydc-index.io/v1/search";
    /** Identifies this integration to You.com. Other engines send {@link WebSearchHttp#USER_AGENT}. */
    static final String USER_AGENT = "youdotcom-integration/devoxx-DevoxxGenieIDEAPlugin";
    private static final int MAX_RESULTS = 50;
    private static final String SETTINGS = WebSearchReadiness.SETTINGS_PATH;

    private final HttpClient httpClient;
    private final String keylessUrl;
    private final String keyedUrl;
    private final String apiKey;

    public YouComWebSearchEngine(@Nullable String apiKey) {
        this(apiKey, DEFAULT_KEYLESS_URL, DEFAULT_KEYED_URL, defaultHttpClient());
    }

    YouComWebSearchEngine(@Nullable String apiKey,
                          @NotNull String keylessUrl,
                          @NotNull String keyedUrl,
                          @NotNull HttpClient httpClient) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.keylessUrl = keylessUrl;
        this.keyedUrl = keyedUrl;
        this.httpClient = httpClient;
    }

    static @NotNull HttpClient defaultHttpClient() {
        return WebSearchHttp.defaultHttpClient();
    }

    boolean usesApiKey() {
        return !apiKey.isEmpty();
    }

    @Override
    public WebSearchResults search(WebSearchRequest webSearchRequest) {
        int limit = webSearchRequest.maxResults() == null ? 10 : webSearchRequest.maxResults();
        limit = Math.max(1, Math.min(MAX_RESULTS, limit));
        boolean keyed = usesApiKey();
        URI start = URI.create(keyed ? keyedUrl : keylessRequestUrl(webSearchRequest.searchTerms(), limit));

        WebSearchHttp.FollowResult followed;
        try {
            followed = send(start, keyed ? keyedBody(webSearchRequest.searchTerms(), limit) : null, keyed);
        } catch (IOException e) {
            throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                    "Could not reach You.com (" + e.getClass().getSimpleName()
                            + "). Check your network and the IDE's proxy settings.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                    "You.com search was interrupted.", e);
        }
        checkStatus(followed.response().statusCode(), keyed, followed.keyDropped());
        return parse(followed.response().body(), limit);
    }

    private String keylessRequestUrl(String query, int limit) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String separator = keylessUrl.contains("?") ? "&" : "?";
        return keylessUrl + separator + "query=" + encoded + "&count=" + limit;
    }

    private static String keyedBody(String query, int limit) {
        JsonObject body = new JsonObject();
        body.addProperty("query", query);
        body.addProperty("count", limit);
        return body.toString();
    }

    private static void checkStatus(int status, boolean keyed, boolean keyDropped) {
        if (status >= 200 && status < 300) {
            return;
        }
        if (status == 429) {
            throw new WebSearchProviderException(WebSearchProviderException.Kind.RATE_LIMITED, keyed
                    ? "You.com's rate limit for your API key was reached. Try again in a moment."
                    : "You.com's free search quota was reached (about 100 requests per day). Try again later, or add a "
                      + "You.com API key in " + SETTINGS + " for a higher limit.", null);
        }
        if (status == 401 || status == 403) {
            if (keyDropped) {
                throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                        "You.com search was redirected to another host and the request was refused (HTTP "
                                + status + "). The API key was not sent to that host.", null);
            }
            throw new WebSearchProviderException(WebSearchProviderException.Kind.UNAUTHORIZED, keyed
                    ? "You.com rejected the API key (HTTP " + status + "). Check it in " + SETTINGS
                      + ", or clear it to use free keyless search."
                    : "You.com refused the keyless search (HTTP " + status + "). Add a You.com API key in "
                      + SETTINGS + ".", null);
        }
        throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                "You.com search failed (HTTP " + status + "). Try again later.", null);
    }

    private WebSearchHttp.FollowResult send(URI uri, @Nullable String body, boolean sendKey)
            throws IOException, InterruptedException {
        return WebSearchHttp.followRedirects(
                httpClient,
                uri,
                sendKey,
                body == null,
                (current, includeKey, useGet) -> {
                    HttpRequest.Builder builder = HttpRequest.newBuilder(current)
                            .timeout(Duration.ofSeconds(30))
                            .header("Accept", "application/json")
                            .header("User-Agent", USER_AGENT);
                    if (!useGet && body != null) {
                        builder.header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body));
                    } else {
                        builder.GET();
                    }
                    if (includeKey) {
                        builder.header("X-API-Key", apiKey);
                    }
                    return builder;
                },
                "You.com search was redirected too many times.");
    }

    static boolean sameOrigin(@NotNull URI left, @NotNull URI right) {
        return WebSearchHttp.sameOrigin(left, right);
    }

    static WebSearchResults parse(String json, int limit) {
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new WebSearchProviderException(WebSearchProviderException.Kind.FAILED,
                    "You.com returned a response DevoxxGenie could not read.", e);
        }
        JsonArray results = resultsArray(root);
        List<WebSearchOrganicResult> hits = new ArrayList<>();
        for (JsonElement element : results) {
            if (hits.size() >= limit || !element.isJsonObject()) {
                continue;
            }
            JsonObject item = element.getAsJsonObject();
            String url = text(item, "url", "link");
            if (url.isBlank()) {
                continue;
            }
            URI uri;
            try {
                uri = URI.create(url);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            String title = text(item, "title", "name");
            if (title.isBlank()) {
                title = uri.getHost() != null ? uri.getHost() : url;
            }
            String snippet = text(item, "description", "snippet", "content", "text");
            if (snippet.isBlank()) {
                snippet = joinSnippets(item);
            }
            hits.add(new WebSearchOrganicResult(title, uri, snippet, null));
        }
        return WebSearchResults.from(WebSearchInformationResult.from((long) hits.size()), hits);
    }

    private static JsonArray resultsArray(JsonObject root) {
        if (root.has("results") && root.get("results").isJsonObject()) {
            JsonObject results = root.getAsJsonObject("results");
            if (results.has("web") && results.get("web").isJsonArray()) {
                return results.getAsJsonArray("web");
            }
        }
        if (root.has("results") && root.get("results").isJsonArray()) {
            return root.getAsJsonArray("results");
        }
        if (root.has("web") && root.get("web").isJsonArray()) {
            return root.getAsJsonArray("web");
        }
        return new JsonArray();
    }

    private static String joinSnippets(JsonObject item) {
        if (!item.has("snippets") || !item.get("snippets").isJsonArray()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (JsonElement element : item.getAsJsonArray("snippets")) {
            if (element.isJsonPrimitive()) {
                String value = element.getAsString();
                if (!value.isBlank()) {
                    if (!out.isEmpty()) {
                        out.append(' ');
                    }
                    out.append(value);
                }
            }
        }
        return out.toString();
    }

    private static String text(JsonObject object, String... keys) {
        for (String key : keys) {
            if (!object.has(key) || object.get(key).isJsonNull()) {
                continue;
            }
            JsonElement value = object.get(key);
            if (value.isJsonPrimitive()) {
                String text = value.getAsString();
                if (!text.isBlank()) {
                    return text;
                }
            }
        }
        return "";
    }
}
