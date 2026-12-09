ALTER TABLE status_notifications DROP CONSTRAINT ck_status_notification_state;
ALTER TABLE status_notifications ADD CONSTRAINT ck_status_notification_state CHECK (
    state IN ('PENDING', 'PROCESSING', 'PUBLISHING', 'PUBLISHED', 'SENT', 'FAILED')
);

ALTER TABLE status_notifications ADD COLUMN published_at TIMESTAMPTZ;
ALTER TABLE status_notifications ADD COLUMN queue_message_id VARCHAR(128);
