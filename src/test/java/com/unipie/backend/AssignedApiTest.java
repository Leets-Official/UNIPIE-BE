package com.unipie.backend;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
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
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "UNIPIE_API_TEST_DB", matches = "true")
class AssignedApiTest {
    private static final String RESPONSE_CODE = "$.code";
    private static final String MEETING_POLLS_PATH = "/api/v1/meeting-polls/";
    private static final String MY_AVAILABILITIES_PATH = "/availabilities/me";
    private static final String TIME_SLOT_ID_POINTER = "/timeSlotId";
    private static final String PUSH_SUBSCRIPTIONS = "/api/v1/me/push-subscriptions";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("DELETE FROM availabilities");
        jdbc.update("DELETE FROM poll_participants");
        jdbc.update("DELETE FROM time_slots");
        jdbc.update("DELETE FROM meeting_polls");
        jdbc.update("DELETE FROM calendar_events");
        jdbc.update("DELETE FROM inquiries");
        jdbc.update("DELETE FROM push_subscriptions");
        jdbc.update("DELETE FROM notifications");
        jdbc.update("DELETE FROM roles");
        jdbc.update("DELETE FROM room_members");
        jdbc.update("DELETE FROM rooms");
        jdbc.update("DELETE FROM member");
    }

    @Test
    void rejectsRequestsWithoutAnAuthenticatedMemberPrincipal() throws Exception {
        mvc.perform(get("/api/v1/me/notifications").header("Authorization", "Bearer 1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath(RESPONSE_CODE).value("UNAUTHENTICATED"));
    }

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
                .andExpect(jsonPath("$.data.notifications[0].createdAt").value("2027-01-01T14:00:00+09:00"))
                .andExpect(jsonPath("$.data.nextCursor").value(102))
                .andExpect(jsonPath("$.data.hasUnread").value(true));
    }

    @Test
    void onlyTheOwnerCanReadANotificationAndRepeatedReadsAreStable() throws Exception {
        jdbc.update("""
                INSERT INTO notifications (notification_id, rooms_id, member_id, type, target_id, message, created_at)
                VALUES (201, 9, 14, 'NOTICE_CREATED', 10, '새 공지', '2027-01-01 14:00:00')
                """);
        String readPath = "/api/v1/me/notifications/201/read";
        mvc.perform(patch(readPath).with(member(15))).andExpect(status().isNotFound());
        mvc.perform(patch(readPath).with(member(14)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("NOTICE_CREATED"))
                .andExpect(jsonPath("$.data.targetId").value(10));
        mvc.perform(patch(readPath).with(member(14))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/me/notifications").with(member(14)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasUnread").value(false))
                .andExpect(jsonPath("$.data.notifications[0].read").value(true));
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

        mvc.perform(post(PUSH_SUBSCRIPTIONS)
                        .with(member(21))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(subscription))
                .andExpect(status().isNoContent());
        mvc.perform(post(PUSH_SUBSCRIPTIONS)
                        .with(member(22))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(subscription))
                .andExpect(status().isNoContent());
        mvc.perform(delete(PUSH_SUBSCRIPTIONS)
                        .with(member(21))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(token))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(
                List.of(22L),
                jdbc.queryForList(
                        "SELECT member_id FROM push_subscriptions WHERE token = 'IntegrationDevice'", Long.class));
        mvc.perform(delete(PUSH_SUBSCRIPTIONS)
                        .with(member(22))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(token))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(
                List.of(),
                jdbc.queryForList(
                        "SELECT member_id FROM push_subscriptions WHERE token = 'IntegrationDevice'", Long.class));
    }

    @Test
    void showsScheduledEventsAndRoleDeadlinesOnlyToTeamMembers() throws Exception {
        String calendarPath = "/api/v1/team-rooms/31/calendar-events";
        createMember(31);
        createTeamRoom(31, 31);
        jdbc.update("""
                INSERT INTO roles (role_id, title, start_date, due_date, created_at, updated_at, rooms_id)
                VALUES (31, '발표 준비', '2027-03-01', '2027-03-02', NOW(), NOW(), 31)
                """);

        mvc.perform(post(calendarPath)
                        .with(member(31))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));

        mvc.perform(post(calendarPath)
                        .with(member(31))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"회의","startAt":"2027-03-02T02:00:00Z","endAt":"2027-03-02T12:00:00+09:00"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get(calendarPath)
                        .with(member(31))
                        .param("from", "2027-03-01")
                        .param("to", "2027-03-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events[0].title").value("회의"))
                .andExpect(jsonPath("$.data.events[0].startAt").value("2027-03-02T11:00:00+09:00"))
                .andExpect(jsonPath("$.data.roleDeadlines[0].dueDate").value("2027-03-02"));

        mvc.perform(get(calendarPath)
                        .with(member(99))
                        .param("from", "2027-03-01")
                        .param("to", "2027-03-03"))
                .andExpect(status().isNotFound());
    }

    @Test
    void letsOnlyCurrentOriginalParticipantsVoteAndConfirmsWithoutRecommendations() throws Exception {
        createMember(41);
        createMember(42);
        createMember(43);
        createTeamRoom(41, 41);
        addRoomMember(42, 41);
        long eventId = createUnscheduledEvent(41);
        long pollId = createPoll(41, eventId);
        String path = MEETING_POLLS_PATH + pollId;
        String details = mvc.perform(get(path).with(member(41)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var slots = mapper.readTree(details).path("data").path("slots");
        long first = slots.get(0).path("timeSlotId").asLong();
        long second = slots.get(1).path("timeSlotId").asLong();
        String vote = "{\"timeSlotIds\":[" + first + "," + second + "]}";
        String confirm = "{\"startTimeSlotId\":" + first + "}";

        addRoomMember(43, 41);
        mvc.perform(put(path + MY_AVAILABILITIES_PATH)
                        .with(member(43))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vote))
                .andExpect(status().isForbidden());
        mvc.perform(put(path + MY_AVAILABILITIES_PATH)
                        .with(member(42))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vote))
                .andExpect(status().isNoContent());
        mvc.perform(get(path).with(member(41)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recommendations[0].availableCount").value(1));
        jdbc.update("UPDATE room_members SET left_at = NOW() WHERE member_id = 42");
        mvc.perform(get(path).with(member(41)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots[0].availableCount").value(0))
                .andExpect(jsonPath("$.data.recommendations").isEmpty());

        mvc.perform(post(path + "/confirm")
                        .with(member(41))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(confirm))
                .andExpect(status().isConflict());
        jdbc.update("UPDATE meeting_polls SET deadline_at = '2020-01-01 00:00:00' WHERE meeting_poll_id = ?", pollId);
        mvc.perform(put(path + MY_AVAILABILITIES_PATH)
                        .with(member(41))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeSlotIds\":[]}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(path).with(member(41)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("WAITING_CONFIRM"))
                .andExpect(jsonPath("$.data.participants[0].voted").value(true))
                .andExpect(jsonPath("$.data.mySlotIds").isEmpty());

        mvc.perform(post(path + "/confirm")
                        .with(member(41))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(confirm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventId").value(eventId))
                .andExpect(jsonPath("$.data.endAt").value("2099-01-01T14:30:00+09:00"));
        mvc.perform(delete(path).with(member(41))).andExpect(status().isConflict());
    }

    @Test
    void removesThePendingEventWhenItsCreatorCancelsThePoll() throws Exception {
        createMember(51);
        createTeamRoom(51, 51);
        long eventId = createUnscheduledEvent(51);
        long pollId = createPoll(51, eventId);

        mvc.perform(delete(MEETING_POLLS_PATH + pollId).with(member(51))).andExpect(status().isNoContent());
        mvc.perform(get(MEETING_POLLS_PATH + pollId).with(member(51))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/calendar-events/" + eventId + "/meeting-poll")
                        .with(member(51))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pollRequest()))
                .andExpect(status().isNotFound());
    }

    @Test
    void excludesGapsAndCrossDayWindowsFromRecommendationAndConfirmation() throws Exception {
        createMember(71);
        createTeamRoom(71, 71);
        long eventId = createUnscheduledEvent(71);
        long pollId = createPoll(71, eventId);
        String path = MEETING_POLLS_PATH + pollId;
        String details = mvc.perform(get(path).with(member(71)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var slots = mapper.readTree(details).at("/data/slots");
        long firstSlot = slots.get(0).at(TIME_SLOT_ID_POINTER).asLong();
        long beforeGap = slots.get(1).at(TIME_SLOT_ID_POINTER).asLong();
        long gap = slots.get(2).at(TIME_SLOT_ID_POINTER).asLong();
        long afterGap = slots.get(3).at(TIME_SLOT_ID_POINTER).asLong();
        jdbc.update("DELETE FROM time_slots WHERE time_slot_id = ?", gap);
        long beforeMidnight = 100_001L;
        long afterMidnight = 100_002L;
        jdbc.update("""
                INSERT INTO time_slots (time_slot_id, meeting_poll_id, start_at)
                VALUES (?, ?, '2099-01-01 23:45:00'), (?, ?, '2099-01-02 00:00:00')
                """, beforeMidnight, pollId, afterMidnight, pollId);

        mvc.perform(put(path + MY_AVAILABILITIES_PATH)
                        .with(member(71))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeSlotIds\":[%d,%d,%d,%d]}"
                                .formatted(beforeGap, afterGap, beforeMidnight, afterMidnight)))
                .andExpect(status().isNoContent());
        mvc.perform(get(path).with(member(71)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recommendations").isEmpty());

        jdbc.update(
                "UPDATE meeting_polls SET deadline_at = ? WHERE meeting_poll_id = ?", "2020-01-01 00:00:00", pollId);
        String confirmPath = path + "/confirm";
        for (long invalidStart : List.of(beforeGap, beforeMidnight)) {
            mvc.perform(post(confirmPath)
                            .with(member(71))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"startTimeSlotId\":" + invalidStart + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath(RESPONSE_CODE).value("INVALID_INPUT_VALUE"));
        }
        mvc.perform(post(confirmPath)
                        .with(member(71))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTimeSlotId\":" + firstSlot + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.endAt").value("2099-01-01T14:30:00+09:00"));
    }

    @Test
    void rejectsMissingPollFieldsBeforeCreatingThePoll() throws Exception {
        createMember(91);
        createTeamRoom(91, 91);
        long eventId = createUnscheduledEvent(91);

        mvc.perform(post("/api/v1/calendar-events/" + eventId + "/meeting-poll")
                        .with(member(91))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateDates":[],"dayStartTime":null,"dayEndTime":"15:00",
                                 "deadlineAt":null,"durationMinutes":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(RESPONSE_CODE).value("INVALID_INPUT_VALUE"));
    }

    private long createUnscheduledEvent(long memberId) throws Exception {
        String body = mvc.perform(post("/api/v1/team-rooms/" + memberId + "/calendar-events")
                        .with(member(memberId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"회의 시간 정하기\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body).path("data").path("eventId").asLong();
    }

    private long createPoll(long memberId, long eventId) throws Exception {
        String body = mvc.perform(post("/api/v1/calendar-events/" + eventId + "/meeting-poll")
                        .with(member(memberId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pollRequest()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body).path("data").path("pollId").asLong();
    }

    private String pollRequest() {
        return """
                {"candidateDates":["2099-01-01"],"dayStartTime":"14:00","dayEndTime":"15:00",
                 "deadlineAt":"2098-12-30T12:00:00","durationMinutes":30}
                """;
    }

    private void createTeamRoom(long roomId, long memberId) {
        jdbc.update("""
                INSERT INTO rooms (rooms_id, team_name, course_name, dead_line, status, invite_code,
                                   invite_code_issued_at, storage_used_bytes)
                VALUES (?, '팀', '과목', '2099-12-31 23:59:59', 'ACTIVE', 'test', NOW(), 0)
                """, roomId);
        addRoomMember(memberId, roomId);
    }

    private void addRoomMember(long memberId, long roomId) {
        jdbc.update("""
                INSERT INTO room_members (room_members_id, rooms_id, member_id, role, status, joined_at)
                VALUES (?, ?, ?, 'MEMBER', 'ACTIVE', NOW())
                """, memberId, roomId, memberId);
    }

    @Test
    void registersAnInquiryForTheAuthenticatedMember() throws Exception {
        createMember(61);
        String path = "/api/v1/me/inquiries";
        String request = """
                {"title":"알림 문의","message":"채팅 알림이 오지 않습니다."}
                """;

        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath(RESPONSE_CODE).value("UNAUTHENTICATED"));
        mvc.perform(post(path)
                        .with(member(61))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":42,\"message\":\"문의 내용\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));
        String body = mvc.perform(post(path)
                        .with(member(61))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath(RESPONSE_CODE).value("RESOURCE_CREATED"))
                .andExpect(jsonPath("$.data.inquiryId").isNumber())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long inquiryId = mapper.readTree(body).at("/data/inquiryId").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(
                61L,
                jdbc.queryForObject("SELECT member_id FROM inquiries WHERE inquiry_id = ?", Long.class, inquiryId));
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
