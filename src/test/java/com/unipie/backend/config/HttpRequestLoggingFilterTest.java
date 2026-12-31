package com.unipie.backend.config;

import static com.unipie.backend.config.HttpRequestLoggingFilter.REQUEST_ID_HEADER;
import static com.unipie.backend.config.HttpRequestLoggingFilter.REQUEST_ID_MDC_KEY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.FilterChain;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class HttpRequestLoggingFilterTest {

    private static final String HTTP_GET = "GET";
    private static final String SAFE_REQUEST_ID_REGEX = "^[A-Za-z0-9._-]{1,64}$";

    private HttpRequestLoggingFilter filter;
    private Logger filterLogger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        filter = new HttpRequestLoggingFilter();
        filterLogger = (Logger) LoggerFactory.getLogger(HttpRequestLoggingFilter.class);
        appender = new ListAppender<>();
        appender.start();
        filterLogger.addAppender(appender);
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        filterLogger.detachAppender(appender);
        appender.stop();
        MDC.clear();
    }

    @Test
    void populatesRequestIdLogsInfoWithoutSensitiveDataAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(HTTP_GET, "/api/v1/me");
        request.setQueryString("token=secret-token&phone=01012345678");
        request.addHeader("Authorization", "Bearer top-secret-jwt");
        request.setContent("{\"password\":\"secret-request-body\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> {
            mdcInsideChain.set(MDC.get(REQUEST_ID_MDC_KEY));
            response.setStatus(200);
            response.getWriter().write("{\"contactPhone\":\"01099998888\"}");
        };

        filter.doFilter(request, response, chain);

        String responseRequestId = response.getHeader(REQUEST_ID_HEADER);
        assertThat(responseRequestId).isNotBlank().matches(SAFE_REQUEST_ID_REGEX);
        assertThat(mdcInsideChain.get()).isEqualTo(responseRequestId);
        assertThat(MDC.get(REQUEST_ID_MDC_KEY)).isNull();

        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.INFO);
        assertThat(event.getMDCPropertyMap()).containsEntry(REQUEST_ID_MDC_KEY, responseRequestId);
        assertThat(event.getFormattedMessage())
                .contains(HTTP_GET)
                .contains("/api/v1/me")
                .contains("200")
                .containsPattern("\\(\\d+ms\\)")
                .doesNotContain("secret-token")
                .doesNotContain("01012345678")
                .doesNotContain("top-secret-jwt")
                .doesNotContain("secret-request-body")
                .doesNotContain("01099998888");
    }

    @Test
    void preservesValidIncomingRequestIdHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/me/push-subscriptions");
        request.addHeader(REQUEST_ID_HEADER, "req-abc_123.4");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> {
            mdcInsideChain.set(MDC.get(REQUEST_ID_MDC_KEY));
            response.setStatus(204);
        });

        assertThat(response.getHeader(REQUEST_ID_HEADER)).isEqualTo("req-abc_123.4");
        assertThat(mdcInsideChain.get()).isEqualTo("req-abc_123.4");
        assertThat(MDC.get(REQUEST_ID_MDC_KEY)).isNull();
    }

    @Test
    void replacesUnsafeOrOverlongIncomingRequestIdHeader() throws Exception {
        String[] invalidHeaders = {"bad\nrequest-id", "has space", "a".repeat(65), "   "};

        for (String invalidHeader : invalidHeaders) {
            MockHttpServletRequest request = new MockHttpServletRequest(HTTP_GET, "/api/v1/me");
            request.addHeader(REQUEST_ID_HEADER, invalidHeader);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (req, res) -> response.setStatus(200));

            String assigned = response.getHeader(REQUEST_ID_HEADER);
            assertThat(assigned).isNotEqualTo(invalidHeader).matches(SAFE_REQUEST_ID_REGEX);
            assertThat(MDC.get(REQUEST_ID_MDC_KEY)).isNull();
        }
    }

    @Test
    void selectsLogLevelByHttpStatusClass() throws Exception {
        assertStatusLoggedAtLevel(304, Level.INFO);
        assertStatusLoggedAtLevel(401, Level.WARN);
        assertStatusLoggedAtLevel(503, Level.ERROR);
    }

    @Test
    void logsErrorAndClearsMdcWhenUnhandledExceptionPropagatesEvenAfter4xxStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/meeting-polls/1/confirm");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(request, response, (req, res) -> {
                    response.setStatus(401);
                    throw new IllegalStateException("sensitive internal state");
                }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(MDC.get(REQUEST_ID_MDC_KEY)).isNull();
        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.ERROR);
        assertThat(event.getFormattedMessage()).contains("500").doesNotContain("sensitive internal state");
    }

    @Test
    void skipsSwaggerAndFaviconPaths() throws Exception {
        String[] skippedPaths = {
            "/swagger-ui",
            "/swagger-ui/index.html",
            "/swagger-ui.html",
            "/v3/api-docs",
            "/v3/api-docs.yaml",
            "/v3/api-docs/swagger-config",
            "/favicon.ico"
        };

        for (String path : skippedPaths) {
            MockHttpServletRequest request = new MockHttpServletRequest(HTTP_GET, path);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (req, res) -> response.setStatus(200));
        }

        assertThat(appender.list).isEmpty();
    }

    private void assertStatusLoggedAtLevel(int status, Level expectedLevel) throws Exception {
        appender.list.clear();
        MockHttpServletRequest request = new MockHttpServletRequest(HTTP_GET, "/api/v1/me/notifications");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> response.setStatus(status));

        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getLevel()).isEqualTo(expectedLevel);
        assertThat(appender.list.getFirst().getFormattedMessage()).contains(String.valueOf(status));
    }
}
