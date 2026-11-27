package com.dnestr.base.api;

import com.sun.net.httpserver.HttpServer;
import io.restassured.filter.Filter;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BaseApiSpecTest {

    static class FakeApiSpec extends BaseApiSpec {
        @Override
        protected String getUrl() {
            return "https://api.example.com";
        }

        @Override
        protected String getPath() {
            return "/v1";
        }

        RequestSpecification bearer(String jwt) {
            return withBearer(jwt);
        }

        RequestSpecification basic(String user, String pass) {
            return withBasic(user, pass);
        }

        RequestSpecification apiKeyHeader(String name, String key) {
            return withApiKeyHeader(name, key);
        }

        RequestSpecification apiKeyQuery(String name, String key) {
            return withApiKeyQuery(name, key);
        }

        RequestSpecification oauth2(String token) {
            return withOAuth2(token);
        }

        RequestSpecification headers(Map<String, String> headers) {
            return withHeaders(headers);
        }
    }

    private final FakeApiSpec spec = new FakeApiSpec();

    @Test
    void baseSpec_isNotNull() {
        assertThat(spec.baseSpec()).isNotNull();
    }

    @Test
    void baseSpec_logsRequestAndResponseOnlyIfValidationFails() {
        FilterableRequestSpecification built = (FilterableRequestSpecification) spec.baseSpec();

        assertThat(built.getConfig().getLogConfig().isLoggingOfRequestAndResponseIfValidationFailsEnabled()).isTrue();
    }

    @Test
    void baseSpec_hasNoExtraFiltersByDefault() {
        FilterableRequestSpecification built = (FilterableRequestSpecification) spec.baseSpec();

        assertThat(built.getDefinedFilters()).isEmpty();
    }

    @Test
    void baseSpec_attachesOverriddenFiltersInOrder() {
        Filter first = mock(Filter.class);
        Filter second = mock(Filter.class);
        FakeApiSpec withFilters = new FakeApiSpec() {
            @Override
            protected List<Filter> filters() {
                return List.of(first, second);
            }
        };

        FilterableRequestSpecification built = (FilterableRequestSpecification) withFilters.baseSpec();

        assertThat(built.getDefinedFilters()).containsExactly(first, second);
    }

    @Test
    void authHelpers_keepOverriddenFilters() {
        Filter filter = mock(Filter.class);
        FakeApiSpec withFilters = new FakeApiSpec() {
            @Override
            protected List<Filter> filters() {
                return List.of(filter);
            }
        };

        FilterableRequestSpecification built = (FilterableRequestSpecification) withFilters.bearer("token-123");

        assertThat(built.getDefinedFilters()).containsExactly(filter);
    }

    @Test
    void failedCall_logHidesDefaultSensitiveRequestHeaders() throws IOException {
        String log = logOfFailedCall(new LocalApiSpec(), spec -> spec.bearer("secret-jwt").header("Cookie", "session=secret-cookie"));

        assertThat(log).contains("Authorization=[ BLACKLISTED ]", "Cookie=[ BLACKLISTED ]")
                .doesNotContain("secret-jwt", "secret-cookie");
    }

    @Test
    void failedCall_logHidesApiKeyHeaderWhateverItsCase() throws IOException {
        String log = logOfFailedCall(new LocalApiSpec(),
                spec -> spec.apiKeyHeader("api-key", "secret-key").header("X-API-KEY", "secret-upper-key"));

        assertThat(log).contains("api-key=[ BLACKLISTED ]", "X-API-KEY=[ BLACKLISTED ]")
                .doesNotContain("secret-key", "secret-upper-key");
    }

    @Test
    void failedCall_logKeepsOtherHeadersReadable() throws IOException {
        String log = logOfFailedCall(new LocalApiSpec(), spec -> spec.headers(Map.of("X-Trace", "trace-123")));

        assertThat(log).contains("X-Trace=trace-123");
    }

    @Test
    void failedCall_logHidesAHeaderASubclassAddsAndStillTheDefaults() throws IOException {
        LocalApiSpec withSignature = new LocalApiSpec() {
            @Override
            protected List<String> blacklistedHeaders() {
                return Stream.concat(super.blacklistedHeaders().stream(), Stream.of("X-Signature")).toList();
            }
        };

        String log = logOfFailedCall(withSignature,
                spec -> spec.bearer("secret-jwt").header("X-Signature", "secret-signature").header("X-Api-Key", "secret-key"));

        assertThat(log).contains("X-Signature=[ BLACKLISTED ]", "Authorization=[ BLACKLISTED ]", "X-Api-Key=[ BLACKLISTED ]")
                .doesNotContain("secret-signature", "secret-jwt", "secret-key");
    }

    @Test
    void successfulCall_logsNothing() throws IOException {
        String log = captureLog(server -> new LocalApiSpec().at(server).bearer("secret-jwt")
                .get("/ok").then().statusCode(200));

        assertThat(log).isEmpty();
    }

    /** Points the spec at a local server whose /fail answers 500 and /ok answers 200. */
    static class LocalApiSpec extends FakeApiSpec {
        private String url = "http://127.0.0.1";

        LocalApiSpec at(HttpServer server) {
            url = "http://127.0.0.1:" + server.getAddress().getPort();
            return this;
        }

        @Override
        protected String getUrl() {
            return url;
        }

        @Override
        protected String getPath() {
            return "";
        }
    }

    private static String logOfFailedCall(LocalApiSpec apiSpec, Function<LocalApiSpec, RequestSpecification> request) throws IOException {
        return captureLog(server -> assertThatThrownBy(() -> request.apply(apiSpec.at(server)).get("/fail").then().statusCode(200))
                .isInstanceOf(AssertionError.class));
    }

    /** REST-assured's LogConfig writes to the System.out it saw when the spec was built, so the swap comes first. */
    private static String captureLog(Consumer<HttpServer> call) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            boolean ok = exchange.getRequestURI().getPath().equals("/ok");
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(ok ? 200 : 500, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();

        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            call.accept(server);
        } finally {
            System.setOut(original);
            server.stop(0);
        }
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    void withBearer_buildsSpecWithoutError() {
        assertThat(spec.bearer("token-123")).isNotNull();
    }

    @Test
    void withBasic_buildsSpecWithoutError() {
        assertThat(spec.basic("user", "pass")).isNotNull();
    }

    @Test
    void withApiKeyHeader_buildsSpecWithoutError() {
        assertThat(spec.apiKeyHeader("X-API-Key", "key-123")).isNotNull();
    }

    @Test
    void withApiKeyQuery_buildsSpecWithoutError() {
        assertThat(spec.apiKeyQuery("apiKey", "key-123")).isNotNull();
    }

    @Test
    void withOAuth2_buildsSpecWithoutError() {
        assertThat(spec.oauth2("token-123")).isNotNull();
    }

    @Test
    void withHeaders_buildsSpecWithoutError() {
        assertThat(spec.headers(Map.of("X-Trace", "abc"))).isNotNull();
    }
}
