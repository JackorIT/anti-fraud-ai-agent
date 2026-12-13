-- 用户与会话记录表结构（每次启动执行，全部为 CREATE ... IF NOT EXISTS，可重复执行）

-- 用户
CREATE TABLE IF NOT EXISTS app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(64),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 系统内置管理员账号：用户名 admin（数据库只保存密码的 BCrypt 哈希，不在仓库记录明文）
-- 注意：公网部署后请立即修改该密码，否则任何人都可以登录管理后台
INSERT INTO app_user (username, password_hash, nickname)
VALUES ('admin', '$2a$10$fVMpleE34stiVhV2TvO6VOEcb10dtIAt9H.YjD22.fvlSM6F9afe.', '管理员')
ON CONFLICT (username) DO NOTHING;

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

-- 页面访问记录：只保存访客指纹（IP + User-Agent 的哈希），不保存原始 IP
CREATE TABLE IF NOT EXISTS site_visit (
    id           BIGSERIAL PRIMARY KEY,
    visitor_key  VARCHAR(64)  NOT NULL,
    user_id      BIGINT,
    page_path    VARCHAR(128) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_site_visit_created_at ON site_visit (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_site_visit_visitor ON site_visit (visitor_key);
CREATE INDEX IF NOT EXISTS idx_site_visit_user ON site_visit (user_id, created_at DESC);
