package com.unipie.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "UNIPIE_API_TEST_DB", matches = "true")
class AssignedApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void showsOnlyOwnNotificationsAndTracksUnreadAcrossPages() throws Exception {
        jdbc.update("""
                INSERT INTO notifications (notification_id, rooms_id, member_id, type, message, created_at, read_at)
                VALUES (101, 1, 1, 'NOTICE_CREATED', '첫 알림', '2027-01-01 13:00:00', NULL),
                       (102, 1, 1, 'NOTICE_CREATED', '두 번째 알림', '2027-01-01 14:00:00', '2027-01-01 14:01:00'),
                       (103, 1, 2, 'NOTICE_CREATED', '다른 회원 알림', '2027-01-01 15:00:00', NULL)
                """);

        mvc.perform(get("/api/v1/me/notifications").param("size", "1").with(member(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.notifications.length()").value(1))
                .andExpect(jsonPath("$.data.notifications[0].notificationId").value(102))
                .andExpect(jsonPath("$.data.nextCursor").value(102))
                .andExpect(jsonPath("$.data.hasUnread").value(true));
    }

    @Test
    void updatesOwnProfileAndRejectsInvalidPartialUpdates() throws Exception {
        createMember(11);

        mvc.perform(patch("/api/v1/me")
                        .with(member(11))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contactPhone":"010-1234-5678","chatPushEnabled":false}
                                """))
                .andExpect(status().isNoContent());

        mvc.perform(patch("/api/v1/me")
                        .with(member(11))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contactPhone":null,"chatPushEnabled":true}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/me").with(member(11)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contactPhone").value("01012345678"))
                .andExpect(jsonPath("$.data.chatPushEnabled").value(false));
    }

    @Test
    void transfersADeviceSubscriptionAndOnlyLetsItsOwnerRemoveIt() throws Exception {
        createMember(21);
        createMember(22);
        String subscription = """
                {"platform":"ANDROID","token":"IntegrationDevice"}
                """;
        String token = """
                {"token":"IntegrationDevice"}
                """;

        mvc.perform(post("/api/v1/me/push-subscriptions")
                        .with(member(21))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(subscription))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/me/push-subscriptions")
                        .with(member(22))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(subscription))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/me/push-subscriptions")
                        .with(member(21))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(token))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(
                List.of(22L),
                jdbc.queryForList(
                        "SELECT member_id FROM push_subscriptions WHERE token = 'IntegrationDevice'", Long.class));
        mvc.perform(delete("/api/v1/me/push-subscriptions")
                        .with(member(22))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(token))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(
                List.of(),
                jdbc.queryForList(
                        "SELECT member_id FROM push_subscriptions WHERE token = 'IntegrationDevice'", Long.class));
    }

    private void createMember(long memberId) {
        jdbc.update(
                "INSERT INTO member (member_id, name, provider, chat_push_enabled) VALUES (?, '팀원', 'KAKAO', TRUE)",
                memberId);
    }

    private RequestPostProcessor member(long memberId) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of()));
    }
}
