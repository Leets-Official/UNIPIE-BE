ALTER TABLE calendar_events
    MODIFY calendar_event_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD INDEX ix_calendar_events_room_start (rooms_id, start_at);

ALTER TABLE meeting_polls
    MODIFY meeting_poll_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD CONSTRAINT uk_meeting_polls_event UNIQUE (calendar_event_id),
    ADD CONSTRAINT fk_meeting_polls_event
        FOREIGN KEY (calendar_event_id) REFERENCES calendar_events (calendar_event_id) ON DELETE CASCADE;

ALTER TABLE time_slots
    MODIFY time_slot_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD CONSTRAINT uk_time_slots_poll_start UNIQUE (meeting_poll_id, start_at),
    ADD CONSTRAINT fk_time_slots_poll
        FOREIGN KEY (meeting_poll_id) REFERENCES meeting_polls (meeting_poll_id) ON DELETE CASCADE;

ALTER TABLE poll_participants
    MODIFY poll_participant_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD CONSTRAINT uk_poll_participants_poll_member UNIQUE (meeting_poll_id, member_id),
    ADD CONSTRAINT fk_poll_participants_poll
        FOREIGN KEY (meeting_poll_id) REFERENCES meeting_polls (meeting_poll_id) ON DELETE CASCADE;

ALTER TABLE availabilities
    MODIFY availability_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD CONSTRAINT uk_availabilities_participant_slot UNIQUE (poll_participant_id, time_slot_id),
    ADD CONSTRAINT fk_availabilities_participant
        FOREIGN KEY (poll_participant_id) REFERENCES poll_participants (poll_participant_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_availabilities_slot
        FOREIGN KEY (time_slot_id) REFERENCES time_slots (time_slot_id) ON DELETE CASCADE;
