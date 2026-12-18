-- 用户与会话记录表结构（每次启动执行，全部为 CREATE ... IF NOT EXISTS，可重复执行）

-- 用户
CREATE TABLE IF NOT EXISTS app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(64),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 老库升级：用户表增加手机号（可为空，兼容已有账号）
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS phone VARCHAR(20);
CREATE UNIQUE INDEX IF NOT EXISTS uq_app_user_phone ON app_user (phone) WHERE phone IS NOT NULL;
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS wechat_openid VARCHAR(64);
CREATE UNIQUE INDEX IF NOT EXISTS uq_app_user_wechat_openid ON app_user (wechat_openid) WHERE wechat_openid IS NOT NULL;

-- 微信扫码登录临时票据
CREATE TABLE IF NOT EXISTS wechat_login_ticket (
    ticket     VARCHAR(64) PRIMARY KEY,
    status     VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    user_id    BIGINT,
    expires_at TIMESTAMPTZ  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_wechat_ticket_expires ON wechat_login_ticket (expires_at);

-- 短信验证码（只保存哈希，不保存明文）
CREATE TABLE IF NOT EXISTS sms_code (
    phone      VARCHAR(20) PRIMARY KEY,
    code_hash  VARCHAR(100) NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    attempts   INTEGER       NOT NULL DEFAULT 0,
    sent_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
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
