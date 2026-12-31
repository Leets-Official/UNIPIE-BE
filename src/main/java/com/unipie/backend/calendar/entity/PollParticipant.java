package com.unipie.backend.calendar.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "poll_participants")
public class PollParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "poll_participant_id")
    private Long id;

    private long meetingPollId;
    private long memberId;
    private LocalDateTime votedAt;

    protected PollParticipant() {}

    public PollParticipant(long pollId, long memberId) {
        meetingPollId = pollId;
        this.memberId = memberId;
    }

    public long getId() {
        return id;
    }

    public void vote(LocalDateTime now) {
        votedAt = now;
    }
}
