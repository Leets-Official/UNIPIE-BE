ALTER TABLE `member`
    MODIFY member_id BIGINT NOT NULL AUTO_INCREMENT,
    ADD CONSTRAINT uk_member_provider UNIQUE (provider, provider_id);

CREATE TABLE `refresh_tokens` (
    `refresh_token_id` BIGINT NOT NULL AUTO_INCREMENT,
    `member_id` BIGINT NOT NULL COMMENT '토큰 주인. 기기마다 한 행',
    `token_hash` VARCHAR(64) NOT NULL COMMENT '토큰 원문 대신 SHA-256 해시',
    `expires_at` DATETIME(6) NOT NULL COMMENT '발급 후 30일',
    PRIMARY KEY (`refresh_token_id`),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_member
        FOREIGN KEY (member_id) REFERENCES `member` (member_id) ON DELETE CASCADE
);
