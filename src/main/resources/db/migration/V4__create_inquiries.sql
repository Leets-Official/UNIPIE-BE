CREATE TABLE inquiries (
    inquiry_id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (inquiry_id),
    CONSTRAINT fk_inquiries_member FOREIGN KEY (member_id) REFERENCES member (member_id)
);
