package com.unipie.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.unipie.backend.calendar.controller.CalendarController;
import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.CreateEventRequest;
import com.unipie.backend.calendar.service.CalendarService;
import com.unipie.backend.config.ApiSecurityConfig;
import com.unipie.backend.error.ApiExceptionHandler;
import com.unipie.backend.inquiry.controller.InquiryController;
import com.unipie.backend.inquiry.service.InquiryService;
import com.unipie.backend.member.controller.MemberProfileController;
import com.unipie.backend.member.service.MemberService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = {MemberProfileController.class, InquiryController.class, CalendarController.class})
@Import({ApiSecurityConfig.class, ApiExceptionHandler.class})
class HttpSecurityAndErrorContractTest {
    private static final String RESPONSE_CODE = "$.code";
    private static final String ME_PATH = "/api/v1/me";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private InquiryService inquiryService;

    @MockitoBean
    private CalendarService calendarService;

    @Test
    void enforcesFailClosedAuthenticationAcrossAllApiV1Paths() throws Exception {
        mvc.perform(get("/api/v1/unlisted-future-endpoint"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath(RESPONSE_CODE).value("UNAUTHENTICATED"));

        mvc.perform(get(ME_PATH).with(principal("not-a-long")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath(RESPONSE_CODE).value("UNAUTHENTICATED"));

        mvc.perform(get(ME_PATH).with(principal(0L)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath(RESPONSE_CODE).value("UNAUTHENTICATED"));

        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());

        verifyNoInteractions(memberService);
    }

    @Test
    void wrapsUnexpectedRuntimeExceptionsIntoCommonInternalErrorWithoutMaskingMvc4xx() throws Exception {
        given(memberService.profile(1L)).willThrow(new IllegalStateException("internal secret detail"));

        mvc.perform(get(ME_PATH).with(member(1L)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath(RESPONSE_CODE).value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("요청을 처리하는 중 오류가 발생했습니다."));

        mvc.perform(delete(ME_PATH).with(member(1L))).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void validatesCustomDtoDeserializationBeforeCallingServices() throws Exception {
        mvc.perform(post("/api/v1/me/inquiries")
                        .with(member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": 42, \"message\": \"문의\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(RESPONSE_CODE).value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.errors[0].field").value("title"));

        mvc.perform(patch(ME_PATH)
                        .with(member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contactPhone\": \"011-1234-5678\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(RESPONSE_CODE).value("INVALID_INPUT_VALUE"));

        mvc.perform(
                        post("/api/v1/team-rooms/10/calendar-events")
                                .with(member(1L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"title\":\"회의\",\"startAt\":\"not-a-date\",\"endAt\":\"2027-03-02T12:00:00+09:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(RESPONSE_CODE).value("INVALID_INPUT_VALUE"));

        verifyNoInteractions(inquiryService, memberService, calendarService);
    }

    @Test
    void normalizesIsoUtcDateTimeIntoKstAtCalendarHttpSeam() throws Exception {
        given(calendarService.create(eq(10L), eq(1L), any())).willReturn(new CalendarResponse.EventId(77L));

        mvc.perform(post("/api/v1/team-rooms/10/calendar-events")
                        .with(member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"회의","startAt":"2027-03-02T02:00:00Z","endAt":"2027-03-02T12:00:00+09:00"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.eventId").value(77));

        var captor = ArgumentCaptor.forClass(CreateEventRequest.class);
        verify(calendarService).create(eq(10L), eq(1L), captor.capture());
        assertThat(captor.getValue().startAt()).isEqualTo(LocalDateTime.of(2027, 3, 2, 11, 0));
        assertThat(captor.getValue().endAt()).isEqualTo(LocalDateTime.of(2027, 3, 2, 12, 0));
    }

    private RequestPostProcessor member(long memberId) {
        return principal(memberId);
    }

    private RequestPostProcessor principal(Object value) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(value, null, List.of()));
    }
}
