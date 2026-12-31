package com.unipie.backend.error;

import static com.unipie.backend.config.HttpRequestLoggingFilter.REQUEST_ID_HEADER;
import static com.unipie.backend.config.HttpRequestLoggingFilter.REQUEST_ID_MDC_KEY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.unipie.backend.config.HttpRequestLoggingFilter;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerLoggingTest {

    private MockMvc mockMvc;
    private Logger handlerLogger;
    private ListAppender<ILoggingEvent> handlerAppender;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProbeController())
                .setControllerAdvice(new ApiExceptionHandler())
                .addFilters(new HttpRequestLoggingFilter())
                .build();

        handlerLogger = (Logger) LoggerFactory.getLogger(ApiExceptionHandler.class);
        handlerAppender = new ListAppender<>();
        handlerAppender.start();
        handlerLogger.addAppender(handlerAppender);
    }

    @AfterEach
    void tearDown() {
        handlerLogger.detachAppender(handlerAppender);
        handlerAppender.stop();
    }

    @Test
    void logsWarnWithErrorCodeAndRequestIdForBusinessExceptions() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/probe/business-error").header(REQUEST_ID_HEADER, "req-biz-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POLL_NOT_FOUND"))
                .andReturn();

        assertThat(result.getResponse().getHeader(REQUEST_ID_HEADER)).isEqualTo("req-biz-1");
        assertThat(handlerAppender.list).hasSize(1);
        ILoggingEvent event = handlerAppender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.WARN);
        assertThat(event.getThrowableProxy()).isNull();
        assertThat(event.getMDCPropertyMap()).containsEntry(REQUEST_ID_MDC_KEY, "req-biz-1");
        assertThat(event.getFormattedMessage()).contains("POLL_NOT_FOUND").contains("404");
    }

    @Test
    void logsErrorWithStackTraceAndMasksInternalMessageForUnexpectedExceptions() throws Exception {
        assertInternalServerErrorLogged("/api/v1/probe/unexpected-runtime", "req-err-1", "secret-db-password");
        assertInternalServerErrorLogged("/api/v1/probe/unexpected-checked", "req-io-1", "internal-file-path");
        assertInternalServerErrorLogged("/api/v1/probe/db-error", "req-db-1", "mysql-socket-down");
    }

    @Test
    void preservesRuntimeAndMvcSpringErrorResponsesWithoutLoggingInternalServerError() throws Exception {
        mockMvc.perform(get("/api/v1/probe/response-status").header(REQUEST_ID_HEADER, "req-404-1"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/probe/business-error").header(REQUEST_ID_HEADER, "req-405-1"))
                .andExpect(status().isMethodNotAllowed());

        assertThat(handlerAppender.list).isEmpty();
    }

    private void assertInternalServerErrorLogged(String path, String requestId, String secretMessage) throws Exception {
        handlerAppender.list.clear();
        MvcResult result = mockMvc.perform(get(path).header(REQUEST_ID_HEADER, requestId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain(secretMessage);
        assertThat(handlerAppender.list).hasSize(1);
        ILoggingEvent event = handlerAppender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.ERROR);
        assertThat(event.getThrowableProxy()).isNotNull();
        assertThat(event.getMDCPropertyMap()).containsEntry(REQUEST_ID_MDC_KEY, requestId);
    }

    @RestController
    @RequestMapping("/api/v1/probe")
    class ProbeController {
        @GetMapping("/business-error")
        public void businessError() {
            throw ApiError.POLL_NOT_FOUND.exception();
        }

        @GetMapping("/unexpected-runtime")
        public void unexpectedRuntime() {
            throw new IllegalStateException("secret-db-password");
        }

        @GetMapping("/unexpected-checked")
        public void unexpectedChecked() throws IOException {
            throw new IOException("internal-file-path");
        }

        @GetMapping("/db-error")
        public void dbError() {
            throw new DataAccessResourceFailureException("mysql-socket-down");
        }

        @GetMapping("/response-status")
        public void responseStatus() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "missing");
        }
    }
}
