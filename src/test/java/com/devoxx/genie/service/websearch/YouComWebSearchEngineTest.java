package com.devoxx.genie.service.websearch;

import com.sun.net.httpserver.HttpServer;
import dev.langchain4j.web.search.WebSearchOrganicResult;
import dev.langchain4j.web.search.WebSearchRequest;
import dev.langchain4j.web.search.WebSearchResults;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YouComWebSearchEngineTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void keylessSearchUsesGetAndIdentifiesTheIntegration() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> query = new AtomicReference<>();
        AtomicReference<String> userAgent = new AtomicReference<>();
        AtomicReference<String> apiKey = new AtomicReference<>();
        start(exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            query.set(exchange.getRequestURI().getRawQuery());
            userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            apiKey.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
            write(exchange, 200, """
                    {"results":{"web":[
                      {"title":"Example","url":"https://example.test","description":"A result","snippets":["A result"]},
                      {"title":"Dropped","url":"","description":"no url"}
                    ]}}
                    """);
        });

        WebSearchResults results = keylessEngine().search(WebSearchRequest.builder()
                .searchTerms("open web search")
                .maxResults(51)
                .build());

        assertThat(method.get()).isEqualTo("GET");
        assertThat(path.get()).isEqualTo("/v1/agents/search");
        assertThat(query.get()).isEqualTo("query=open+web+search&count=50");
        assertThat(userAgent.get()).isEqualTo("youdotcom-integration/devoxx-DevoxxGenieIDEAPlugin");
        assertThat(apiKey.get()).isNull();
        List<WebSearchOrganicResult> hits = results.results();
        assertThat(hits).hasSize(1);
        assertThat(hits.get(0).title()).isEqualTo("Example");
        assertThat(hits.get(0).url().toString()).isEqualTo("https://example.test");
        assertThat(hits.get(0).snippet()).isEqualTo("A result");
    }

    @Test
    void keyedSearchUsesPostAndApiKey() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> apiKey = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        start(exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            apiKey.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            write(exchange, 200, "{\"results\":[{\"title\":\"Keyed\",\"url\":\"https://example.test/keyed\",\"snippet\":\"ok\"}]}");
        });

        WebSearchResults results = keyedEngine("secret-key").search(WebSearchRequest.from("query"));
        assertThat(method.get()).isEqualTo("POST");
        assertThat(path.get()).isEqualTo("/v1/search");
        assertThat(apiKey.get()).isEqualTo("secret-key");
        com.google.gson.JsonObject sent = com.google.gson.JsonParser.parseString(body.get()).getAsJsonObject();
        assertThat(sent.get("query").getAsString()).isEqualTo("query");
        assertThat(results.results().get(0).url().toString()).isEqualTo("https://example.test/keyed");
    }

    @Test
    void doesNotForwardApiKeyOnCrossHostRedirect() throws Exception {
        HttpServer other = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> forwardedKey = new AtomicReference<>("unset");
        other.createContext("/v1/search", exchange -> {
            forwardedKey.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
            write(exchange, 200, "{\"results\":[]}");
        });
        other.start();
        try {
            start(exchange -> {
                String location = "http://127.0.0.1:" + other.getAddress().getPort() + "/v1/search";
                exchange.getResponseHeaders().add("Location", location);
                write(exchange, 302, "");
            });
            keyedEngine("secret-key").search(WebSearchRequest.from("query"));
            assertThat(forwardedKey.get()).isNull();
        } finally {
            other.stop(0);
        }
    }

    @Test
    void keyIsKeptOnSameOriginRedirect() throws Exception {
        AtomicReference<String> keyOnTarget = new AtomicReference<>("unset");
        start(exchange -> {
            if (exchange.getRequestURI().getPath().equals("/v1/search")) {
                exchange.getResponseHeaders().add("Location", "/v2/search");
                write(exchange, 307, "");
            } else {
                keyOnTarget.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
                write(exchange, 200, "{\"results\":[]}");
            }
        });

        keyedEngine("secret-key").search(WebSearchRequest.from("q"));

        assertThat(keyOnTarget.get()).isEqualTo("secret-key");
    }

    @Test
    void keyedSearchFollows303WithGetAndNoBody() throws Exception {
        AtomicReference<String> firstMethod = new AtomicReference<>();
        AtomicReference<String> secondMethod = new AtomicReference<>();
        AtomicReference<String> secondBody = new AtomicReference<>();
        AtomicReference<String> keyOnTarget = new AtomicReference<>("unset");
        start(exchange -> {
            if (exchange.getRequestURI().getPath().equals("/v1/search")) {
                firstMethod.set(exchange.getRequestMethod());
                exchange.getResponseHeaders().add("Location", "/v2/search");
                write(exchange, 303, "");
            } else {
                secondMethod.set(exchange.getRequestMethod());
                secondBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                keyOnTarget.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
                write(exchange, 200, "{\"results\":[]}");
            }
        });

        keyedEngine("secret-key").search(WebSearchRequest.from("query"));

        assertThat(firstMethod.get()).isEqualTo("POST");
        assertThat(secondMethod.get()).isEqualTo("GET");
        assertThat(secondBody.get()).isEmpty();
        assertThat(keyOnTarget.get()).isEqualTo("secret-key");
    }

    @Test
    void crossOriginRedirect401_isNotReportedAsABadApiKey() throws Exception {
        HttpServer other = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        other.createContext("/v1/search", exchange -> write(exchange, 401, "{\"error\":\"unauthorized\"}"));
        other.start();
        try {
            start(exchange -> {
                String location = "http://localhost:" + other.getAddress().getPort() + "/v1/search";
                exchange.getResponseHeaders().add("Location", location);
                write(exchange, 302, "");
            });

            assertThatThrownBy(() -> keyedEngine("secret-key").search(WebSearchRequest.from("query")))
                    .isInstanceOfSatisfying(WebSearchProviderException.class, e -> {
                        assertThat(e.kind()).isEqualTo(WebSearchProviderException.Kind.FAILED);
                        assertThat(e.getMessage())
                                .contains("redirected to another host")
                                .contains("HTTP 401")
                                .doesNotContain("rejected the API key")
                                .doesNotContain("secret-key");
                    });
        } finally {
            other.stop(0);
        }
    }

    @Test
    void queryWithQuotesBackslashesAndControlCharacters_isSentAsValidJson() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        start(exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            write(exchange, 200, "{\"results\":[]}");
        });
        String query = "say \"hi\" C:\\path\ttab\u0001ctrl\u2028sep";

        keyedEngine("k").search(WebSearchRequest.builder().searchTerms(query).maxResults(3).build());

        com.google.gson.JsonObject sent = com.google.gson.JsonParser.parseString(body.get()).getAsJsonObject();
        assertThat(sent.get("query").getAsString()).isEqualTo(query);
        assertThat(sent.get("count").getAsInt()).isEqualTo(3);
    }

    @Test
    void sameOrigin_comparesSchemeHostAndEffectivePort() {
        assertThat(YouComWebSearchEngine.sameOrigin(URI.create("https://ydc-index.io/a"),
                URI.create("https://YDC-INDEX.IO:443/b"))).isTrue();
        assertThat(YouComWebSearchEngine.sameOrigin(URI.create("https://ydc-index.io/a"),
                URI.create("http://ydc-index.io/a"))).isFalse();
        assertThat(YouComWebSearchEngine.sameOrigin(URI.create("https://ydc-index.io/a"),
                URI.create("https://api.you.com/a"))).isFalse();
    }

    @Test
    void keylessRateLimit_explainsTheFreeQuotaAndSuggestsAKey() throws Exception {
        start(exchange -> write(exchange, 429, "{\"detail\":\"too many requests\"}"));

        assertThatThrownBy(() -> keylessEngine().search(WebSearchRequest.from("q")))
                .isInstanceOfSatisfying(WebSearchProviderException.class, e -> {
                    assertThat(e.kind()).isEqualTo(WebSearchProviderException.Kind.RATE_LIMITED);
                    assertThat(e.getMessage()).contains("free search quota").contains("API key")
                            .contains("Settings → DevoxxGenie → Web search");
                });
    }

    @Test
    void keyedRateLimit_saysTheKeysLimitWasReached() throws Exception {
        start(exchange -> write(exchange, 429, ""));

        assertThatThrownBy(() -> keyedEngine("k").search(WebSearchRequest.from("q")))
                .isInstanceOfSatisfying(WebSearchProviderException.class, e ->
                        assertThat(e.getMessage()).contains("rate limit for your API key"));
    }

    @Test
    void rejectedKey_401and403_sayTheKeyWasRejected_withoutEchoingIt() throws Exception {
        for (int status : new int[]{401, 403}) {
            start(exchange -> write(exchange, status, "{\"detail\":\"bad key secret-key\"}"));

            assertThatThrownBy(() -> keyedEngine("secret-key").search(WebSearchRequest.from("q")))
                    .isInstanceOfSatisfying(WebSearchProviderException.class, e -> {
                        assertThat(e.kind()).isEqualTo(WebSearchProviderException.Kind.UNAUTHORIZED);
                        assertThat(e.getMessage()).contains("rejected the API key").contains("HTTP " + status)
                                .doesNotContain("secret-key");
                    });
            server.stop(0);
        }
    }

    @Test
    void serverError_isAGenericFailureWithTheStatus() throws Exception {
        start(exchange -> write(exchange, 503, "upstream down"));

        assertThatThrownBy(() -> keylessEngine().search(WebSearchRequest.from("q")))
                .isInstanceOfSatisfying(WebSearchProviderException.class, e -> {
                    assertThat(e.kind()).isEqualTo(WebSearchProviderException.Kind.FAILED);
                    assertThat(e.getMessage()).contains("HTTP 503").doesNotContain("upstream down");
                });
    }

    @Test
    void unreadableResponse_isReportedClearly() throws Exception {
        start(exchange -> write(exchange, 200, "<html>not json</html>"));

        assertThatThrownBy(() -> keylessEngine().search(WebSearchRequest.from("q")))
                .isInstanceOf(WebSearchProviderException.class)
                .hasMessageContaining("could not read");
    }

    @Test
    void unreachableServer_isReportedWithoutStackTraceDetails() {
        YouComWebSearchEngine unreachable = new YouComWebSearchEngine(
                "k",
                "http://127.0.0.1:1/v1/agents/search",
                "http://127.0.0.1:1/v1/search",
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());

        assertThatThrownBy(() -> unreachable.search(WebSearchRequest.from("q")))
                .isInstanceOf(WebSearchProviderException.class)
                .hasMessageStartingWith("Could not reach You.com");
    }

    @Test
    void parse_mapsWebResults_skipsBadUrls_respectsLimit_andFallsBackToHostForMissingTitles() {
        WebSearchResults results = YouComWebSearchEngine.parse("""
                {"results":{"web":[
                  {"title":"","url":"https://docs.example.com/a","description":"no title"},
                  {"title":"Bad","url":"http://bad host/x","snippet":"bad url"},
                  {"title":"Null url","url":null},
                  "not an object",
                  {"title":"Second","url":"https://example.com/b","snippets":["ok"]},
                  {"title":"Over limit","url":"https://example.com/c"}
                ]}}""", 2);

        assertThat(results.results()).extracting(WebSearchOrganicResult::title)
                .containsExactly("docs.example.com", "Second");
        assertThat(results.results().get(1).snippet()).isEqualTo("ok");
        assertThat(results.searchInformation().totalResults()).isEqualTo(2L);
    }

    @Test
    void parse_emptyOrMissingResults_isEmpty() {
        assertThat(YouComWebSearchEngine.parse("{\"results\":[]}", 5).results()).isEmpty();
        assertThat(YouComWebSearchEngine.parse("{}", 5).results()).isEmpty();
    }

    private YouComWebSearchEngine keylessEngine() {
        return engine(null);
    }

    private YouComWebSearchEngine keyedEngine(String apiKey) {
        return engine(apiKey);
    }

    private YouComWebSearchEngine engine(String apiKey) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        int port = server.getAddress().getPort();
        return new YouComWebSearchEngine(
                apiKey,
                "http://127.0.0.1:" + port + "/v1/agents/search",
                "http://127.0.0.1:" + port + "/v1/search",
                client);
    }

    private void start(Handler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try {
                handler.handle(exchange);
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    private static void write(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @FunctionalInterface
    private interface Handler {
        void handle(com.sun.net.httpserver.HttpExchange exchange) throws IOException;
    }
}
