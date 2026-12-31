CREATE TABLE `poll_participants` (
    `poll_participant_id` BIGINT NOT NULL,
    `meeting_poll_id` BIGINT NOT NULL COMMENT '어느 투표인지',
    `voted_at` DATETIME(6) NULL COMMENT 'NULL이면 미투표',
    `member_id` BIGINT NOT NULL COMMENT '투표 대상 팀원',
    PRIMARY KEY (`poll_participant_id`)
);

CREATE TABLE `room_members` (
    `room_members_id` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL,
    `member_id` BIGINT NOT NULL,
    `last_read_message_id` BIGINT NULL,
    `role` VARCHAR(20) NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `joined_at` DATETIME NOT NULL,
    `left_at` DATETIME NULL,
    PRIMARY KEY (`room_members_id`)
);

CREATE TABLE `roles` (
    `role_id` BIGINT NOT NULL,
    `title` VARCHAR(100) NOT NULL COMMENT '역할 제목',
    `description` TEXT NULL COMMENT '역할 설명',
    `start_date` DATE NOT NULL COMMENT '시작일',
    `due_date` DATE NOT NULL COMMENT '역할 마감일(날짜만). 활동 마감일을 넘을 수 없음',
    `started_at` DATETIME(6) NULL COMMENT '시작일 전에 진행 중으로 바꾼 시각',
    `result_post_id` BIGINT NULL COMMENT '현재 결과물 글. 없으면 NULL',
    `completed_at` DATETIME(6) NULL COMMENT '현재 결과물을 등록한 시각. 날짜가 마감일보다 늦으면 지각 완료',
    `created_at` DATETIME(6) NOT NULL COMMENT '등록 시각',
    `updated_at` DATETIME(6) NOT NULL COMMENT '수정 시각',
    `rooms_id` BIGINT NOT NULL COMMENT '어느 팀방의 역할인지',
    `assignee_id` BIGINT NULL COMMENT '담당자 1명. 나가면 미완료 역할만 NULL',
    PRIMARY KEY (`role_id`)
);

CREATE TABLE `rooms` (
    `rooms_id` BIGINT NOT NULL,
    `team_name` VARCHAR(50) NOT NULL,
    `course_name` VARCHAR(100) NOT NULL,
    `dead_line` DATETIME NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `invite_code` VARCHAR(10) NOT NULL,
    `invite_code_issued_at` DATETIME NOT NULL,
    `storage_used_bytes` BIGINT NOT NULL,
    PRIMARY KEY (`rooms_id`)
);

CREATE TABLE `leave_request` (
    `leave_request_id` BIGINT NOT NULL,
    `requester_id` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL,
    `reason` VARCHAR(100) NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `reminded_at` DATETIME NOT NULL,
    PRIMARY KEY (`leave_request_id`)
);

CREATE TABLE `host_transfer_request` (
    `host_transfer_request_id` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL,
    `host_id` BIGINT NOT NULL,
    `new_host_id` BIGINT NOT NULL,
    `is_leave_req` BOOLEAN NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `responded_at` DATETIME NULL,
    PRIMARY KEY (`host_transfer_request_id`)
);

CREATE TABLE `contact_view_log` (
    `contact_view_log_id` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL,
    `target_member_id` BIGINT NOT NULL,
    `viewer_id` BIGINT NOT NULL,
    PRIMARY KEY (`contact_view_log_id`)
);

CREATE TABLE `files` (
    `file_id` BIGINT NOT NULL,
    `post_id` BIGINT NULL COMMENT '첨부된 글. 글 등록 전이나 채팅 파일은 NULL',
    `source` VARCHAR(20) NOT NULL COMMENT 'BOARD / CHAT',
    `status` VARCHAR(20) NOT NULL COMMENT 'PENDING / UPLOADED / DELETING',
    `original_name` VARCHAR(255) NOT NULL COMMENT '원래 파일 이름',
    `content_type` VARCHAR(100) NOT NULL COMMENT '파일 형식 (MIME). 비어 있으면 프론트가 확장자로 채워서 보냄',
    `size_bytes` BIGINT NOT NULL COMMENT '파일 크기 (바이트)',
    `object_key` VARCHAR(255) NOT NULL COMMENT '저장소 안의 경로. 전체 주소는 저장하지 않음',
    `created_at` DATETIME(6) NOT NULL COMMENT '업로드 주소를 발급한 시각',
    `updated_at` DATETIME(6) NOT NULL COMMENT '수정 시각',
    `rooms_id` BIGINT NULL COMMENT '어느 팀방의 파일인지. 팀방을 삭제하면 NULL',
    `uploader_id` BIGINT NOT NULL COMMENT '올린 사람. 나가거나 탈퇴해도 유지',
    PRIMARY KEY (`file_id`)
);

CREATE TABLE `terms` (
    `terms_id` BIGINT NOT NULL,
    `terms` VARCHAR(30) NOT NULL,
    `version` VARCHAR(20) NOT NULL,
    `title` VARCHAR(100) NOT NULL,
    `content` TEXT NOT NULL,
    `is_required` BOOLEAN NOT NULL,
    PRIMARY KEY (`terms_id`)
);

CREATE TABLE `push_subscriptions` (
    `push_subscription_id` BIGINT NOT NULL,
    `member_id` BIGINT NOT NULL,
    `platform` VARCHAR(20) NOT NULL,
    `token` VARCHAR(512) NULL,
    `p256dh` VARCHAR(100) NULL,
    `auth` VARCHAR(50) NULL,
    PRIMARY KEY (`push_subscription_id`)
);

CREATE TABLE `member` (
    `member_id` BIGINT NOT NULL,
    `name` VARCHAR(50) NULL,
    `university` VARCHAR(100) NULL,
    `department` VARCHAR(100) NULL,
    `phone` VARCHAR(255) NULL COMMENT '010으로 시작하는 11자리, 하이픈 제거',
    `provider` VARCHAR(20) NOT NULL,
    `provider_id` VARCHAR(255) NULL,
    `deleted_at` DATETIME NULL,
    `chat_push_enabled` BOOLEAN NOT NULL COMMENT '채팅 푸시 전체 ON/OFF',
    `apple_refresh_token` VARCHAR(512) NULL COMMENT '암호화 대상',
    PRIMARY KEY (`member_id`)
);

CREATE TABLE `time_slots` (
    `time_slot_id` BIGINT NOT NULL,
    `meeting_poll_id` BIGINT NOT NULL COMMENT '어느 투표의 시간 칸인지',
    `start_at` DATETIME(6) NOT NULL COMMENT '15분 칸의 시작 시각',
    PRIMARY KEY (`time_slot_id`)
);

CREATE TABLE `meeting_polls` (
    `meeting_poll_id` BIGINT NOT NULL,
    `calendar_event_id` BIGINT NOT NULL COMMENT '어느 일정의 투표인지',
    `range_start_at` DATETIME(6) NOT NULL COMMENT '투표 대상 기간 시작',
    `range_end_at` DATETIME(6) NOT NULL COMMENT '투표 대상 기간 종료',
    `deadline_at` DATETIME(6) NOT NULL COMMENT '투표 마감 예정 시각 (명세의 확정 시각)',
    `duration_minutes` INT NOT NULL COMMENT '필요한 회의 시간(분)',
    `slot_interval_minutes` INT NOT NULL DEFAULT 15 COMMENT '투표 시간 단위(분)',
    `confirmed_at` DATETIME(6) NULL COMMENT '실제 확정 처리 시각. 확정 전에는 NULL',
    `status` VARCHAR(20) NOT NULL DEFAULT 'COLLECTING' COMMENT 'COLLECTING / WAITING_CONFIRM / CONFIRMED / CANCELLED',
    `created_at` DATETIME(6) NOT NULL COMMENT '만든 시각',
    PRIMARY KEY (`meeting_poll_id`)
);

CREATE TABLE `calendar_events` (
    `calendar_event_id` BIGINT NOT NULL,
    `title` VARCHAR(100) NOT NULL,
    `description` TEXT NULL,
    `location` VARCHAR(255) NULL,
    `start_at` DATETIME(6) NULL COMMENT '투표 확정 전에는 NULL',
    `end_at` DATETIME(6) NULL COMMENT '투표 확정 전에는 NULL',
    `created_at` DATETIME(6) NOT NULL COMMENT '등록 시각',
    `updated_at` DATETIME(6) NOT NULL COMMENT '수정 시각',
    `created_by` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL COMMENT '어느 팀방의 일정인지',
    PRIMARY KEY (`calendar_event_id`)
);

CREATE TABLE `availabilities` (
    `availability_id` BIGINT NOT NULL,
    `time_slot_id` BIGINT NOT NULL,
    `poll_participant_id` BIGINT NOT NULL COMMENT '투표한 참여자',
    `created_at` DATETIME(6) NOT NULL COMMENT '투표한 시각',
    PRIMARY KEY (`availability_id`)
);

CREATE TABLE `user_agreements` (
    `user_agreement_id` BIGINT NOT NULL,
    `is_agreed` BOOLEAN NOT NULL,
    `agreed_at` DATETIME NULL,
    `withdrawn_at` DATETIME NULL,
    `member_id` BIGINT NOT NULL,
    `terms_id` BIGINT NOT NULL,
    PRIMARY KEY (`user_agreement_id`)
);

CREATE TABLE `posts` (
    `post_id` BIGINT NOT NULL,
    `role_id` BIGINT NULL COMMENT '선택한 역할. 일반 글이거나 역할을 삭제하면 NULL',
    `title` VARCHAR(100) NOT NULL COMMENT '제목',
    `content` TEXT NULL COMMENT '본문. 비워도 됨',
    `is_pinned` BOOLEAN NOT NULL DEFAULT FALSE COMMENT '공지로 고정했는지. 팀방당 1개',
    `edited_at` DATETIME(6) NULL COMMENT '제목, 본문, 첨부를 고친 시각. NULL이면 수정됨 표시 안 함',
    `created_at` DATETIME(6) NOT NULL COMMENT '등록 시각',
    `updated_at` DATETIME(6) NOT NULL COMMENT '수정 시각',
    `rooms_id` BIGINT NOT NULL COMMENT '어느 팀방의 글인지',
    `author_id` BIGINT NOT NULL COMMENT '작성자. 나가거나 탈퇴해도 유지',
    PRIMARY KEY (`post_id`)
);

CREATE TABLE `notifications` (
    `notification_id` BIGINT NOT NULL,
    `rooms_id` BIGINT NOT NULL COMMENT '어느 팀방의 알림인지',
    `member_id` BIGINT NOT NULL COMMENT '알림 받는 사람',
    `type` VARCHAR(30) NOT NULL,
    `target_id` BIGINT NULL COMMENT '누르면 이동할 대상',
    `message` VARCHAR(255) NOT NULL,
    `read_at` DATETIME(6) NULL COMMENT '안 읽었으면 NULL',
    `created_at` DATETIME(6) NOT NULL,
    PRIMARY KEY (`notification_id`)
);

CREATE TABLE `chat_message` (
    `chat_message_id` BIGINT NOT NULL,
    `file_id` BIGINT NULL,
    `rooms_id` BIGINT NOT NULL,
    `sender_id` BIGINT NULL,
    `content` VARCHAR(1000) NOT NULL,
    `type` VARCHAR(20) NOT NULL,
    PRIMARY KEY (`chat_message_id`)
);
