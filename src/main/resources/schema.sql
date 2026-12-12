-- 用户与会话记录表结构（每次启动执行，全部为 CREATE ... IF NOT EXISTS，可重复执行）

-- 用户
CREATE TABLE IF NOT EXISTS app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(64),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 会话：归属某个用户，agent_type 区分知识顾问 / 超级智能体
CREATE TABLE IF NOT EXISTS chat_conversation (
    id          VARCHAR(64) PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    agent_type  VARCHAR(32)  NOT NULL,
    mode        VARCHAR(32)  NOT NULL DEFAULT 'chat',
    title       VARCHAR(64),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_chat_conversation_user ON chat_conversation (user_id, updated_at DESC);

-- 会话消息
CREATE TABLE IF NOT EXISTS chat_message (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id VARCHAR(64) NOT NULL,
    role            VARCHAR(16) NOT NULL,
    content         TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_chat_message_conversation ON chat_message (conversation_id, id);
