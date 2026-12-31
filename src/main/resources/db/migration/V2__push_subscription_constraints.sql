ALTER TABLE push_subscriptions
    MODIFY push_subscription_id BIGINT NOT NULL AUTO_INCREMENT,
    MODIFY token VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    ADD CONSTRAINT uk_push_subscriptions_token UNIQUE (token);
