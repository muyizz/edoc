-- ============================================================
-- 企业文件管理系统 (eDoc) - 数据库初始化脚本
-- PostgreSQL 15+
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- 系统管理表
-- ============================================================

-- 部门表
CREATE TABLE IF NOT EXISTS sys_dept (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    parent_id   VARCHAR(36),
    name        VARCHAR(100) NOT NULL,
    sort        INT DEFAULT 0,
    leader      VARCHAR(64),
    phone       VARCHAR(20),
    status      SMALLINT DEFAULT 1,
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now()
);

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    dept_id     VARCHAR(36),
    username    VARCHAR(64) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    nickname    VARCHAR(64),
    email       VARCHAR(128),
    phone       VARCHAR(20),
    avatar      VARCHAR(255),
    status      SMALLINT DEFAULT 1,
    is_admin    BOOLEAN DEFAULT FALSE,
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now()
);

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    name        VARCHAR(64) NOT NULL,
    code        VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(255),
    status      SMALLINT DEFAULT 1,
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now()
);

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id VARCHAR(36) NOT NULL,
    role_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- 菜单权限表
CREATE TABLE IF NOT EXISTS sys_menu (
    id              VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    parent_id       VARCHAR(36),
    name            VARCHAR(64) NOT NULL,
    type            VARCHAR(10) DEFAULT 'menu',
    path            VARCHAR(255),
    component       VARCHAR(255),
    icon            VARCHAR(64),
    permission_code VARCHAR(128),
    sort            INT DEFAULT 0,
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT now(),
    updated_at      TIMESTAMP DEFAULT now()
);

-- 角色菜单关联表
CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id VARCHAR(36) NOT NULL,
    menu_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (role_id, menu_id)
);

-- 操作日志表
CREATE TABLE IF NOT EXISTS sys_oper_log (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    user_id     VARCHAR(36),
    username    VARCHAR(64),
    module      VARCHAR(64),
    action      VARCHAR(128),
    target      VARCHAR(255),
    params      TEXT,
    result      SMALLINT DEFAULT 1,
    error_msg   TEXT,
    ip          VARCHAR(64),
    user_agent  TEXT,
    duration_ms BIGINT DEFAULT 0,
    created_at  TIMESTAMP DEFAULT now()
);

-- ============================================================
-- 文件管理表
-- ============================================================

CREATE TABLE IF NOT EXISTS file_info (
    id            VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    name          VARCHAR(255) NOT NULL,
    parent_id     VARCHAR(36),
    type          SMALLINT DEFAULT 1,
    mime_type     VARCHAR(128),
    size          BIGINT DEFAULT 0,
    storage_path  VARCHAR(500),
    ext           VARCHAR(20),
    md5           VARCHAR(64),
    is_starred    BOOLEAN DEFAULT FALSE,
    space_type    VARCHAR(20) DEFAULT 'personal',
    dept_id       VARCHAR(36),
    created_by    VARCHAR(36),
    updated_by    VARCHAR(36),
    created_at    TIMESTAMP DEFAULT now(),
    updated_at    TIMESTAMP DEFAULT now(),
    last_accessed_at TIMESTAMP,
    deleted_at    TIMESTAMP
);

CREATE TABLE IF NOT EXISTS file_share (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    file_id     VARCHAR(36) NOT NULL,
    share_code  VARCHAR(32) UNIQUE NOT NULL,
    password    VARCHAR(6),
    permission  VARCHAR(10) DEFAULT 'view',
    expire_at   TIMESTAMP,
    created_by  VARCHAR(36),
    created_at  TIMESTAMP DEFAULT now()
);

-- ============================================================
-- 文档协同表
-- ============================================================

CREATE TABLE IF NOT EXISTS doc_info (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    title       VARCHAR(255) NOT NULL,
    content     TEXT,
    version     INT DEFAULT 1,
    status      SMALLINT DEFAULT 1,
    folder_id   VARCHAR(36),
    created_by  VARCHAR(36),
    updated_by  VARCHAR(36),
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now(),
    deleted_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS doc_operation (
    id            BIGSERIAL PRIMARY KEY,
    doc_id        VARCHAR(36) NOT NULL,
    user_id       VARCHAR(36) NOT NULL,
    user_name     VARCHAR(64),
    op_type       VARCHAR(20) NOT NULL,
    position      INT,
    content       TEXT,
    delete_length INT DEFAULT 0,
    version       INT NOT NULL,
    created_at    TIMESTAMP DEFAULT now()
);

CREATE TABLE IF NOT EXISTS doc_snapshot (
    id          BIGSERIAL PRIMARY KEY,
    doc_id      VARCHAR(36) NOT NULL,
    version     INT NOT NULL,
    content     TEXT NOT NULL,
    created_by  VARCHAR(36),
    created_at  TIMESTAMP DEFAULT now()
);

-- 文件协作者表
CREATE TABLE IF NOT EXISTS file_collaborator (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    file_id     VARCHAR(36) NOT NULL,
    user_id     VARCHAR(36) NOT NULL,
    permission  VARCHAR(10) NOT NULL DEFAULT 'view',
    created_by  VARCHAR(36),
    created_at  TIMESTAMP DEFAULT now(),
    UNIQUE(file_id, user_id)
);

-- 最近访问表
CREATE TABLE IF NOT EXISTS file_recent (
    id          BIGSERIAL PRIMARY KEY,
    file_id     VARCHAR(36) NOT NULL,
    user_id     VARCHAR(36) NOT NULL,
    accessed_at TIMESTAMP DEFAULT now(),
    UNIQUE(file_id, user_id)
);

-- ============================================================
-- 索引
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_file_parent ON file_info(parent_id);
CREATE INDEX IF NOT EXISTS idx_file_created_by ON file_info(created_by);
CREATE INDEX IF NOT EXISTS idx_file_deleted ON file_info(deleted_at);
CREATE INDEX IF NOT EXISTS idx_doc_operation_doc ON doc_operation(doc_id, version);
CREATE INDEX IF NOT EXISTS idx_oper_log_created ON sys_oper_log(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_oper_log_user ON sys_oper_log(username);

