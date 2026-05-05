-- ============================================================
-- 企业文件管理系统 (eDoc) - 数据库初始化脚本
-- PostgreSQL 15+
-- ============================================================

-- 启用 UUID 扩展
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- 系统管理表
-- ============================================================

-- 部门表
CREATE TABLE IF NOT EXISTS sys_dept (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id   UUID,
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
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dept_id     UUID,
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
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(64) NOT NULL,
    code        VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(255),
    status      SMALLINT DEFAULT 1,
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now()
);

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- 菜单权限表
CREATE TABLE IF NOT EXISTS sys_menu (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id       UUID,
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
    role_id UUID NOT NULL,
    menu_id UUID NOT NULL,
    PRIMARY KEY (role_id, menu_id)
);

-- 操作日志表
CREATE TABLE IF NOT EXISTS sys_oper_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID,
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
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(255) NOT NULL,
    parent_id     UUID,
    type          SMALLINT DEFAULT 1,
    mime_type     VARCHAR(128),
    size          BIGINT DEFAULT 0,
    storage_path  VARCHAR(500),
    ext           VARCHAR(20),
    md5           VARCHAR(64),
    is_starred    BOOLEAN DEFAULT FALSE,
    space_type    VARCHAR(20) DEFAULT 'personal',
    dept_id       UUID,
    created_by    UUID,
    updated_by    UUID,
    created_at    TIMESTAMP DEFAULT now(),
    updated_at    TIMESTAMP DEFAULT now(),
    deleted_at    TIMESTAMP
);

CREATE TABLE IF NOT EXISTS file_share (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id     UUID NOT NULL,
    share_code  VARCHAR(32) UNIQUE NOT NULL,
    password    VARCHAR(6),
    permission  VARCHAR(10) DEFAULT 'view',
    expire_at   TIMESTAMP,
    created_by  UUID,
    created_at  TIMESTAMP DEFAULT now()
);

-- ============================================================
-- 文档协同表
-- ============================================================

CREATE TABLE IF NOT EXISTS doc_info (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title       VARCHAR(255) NOT NULL,
    content     TEXT,
    version     INT DEFAULT 1,
    status      SMALLINT DEFAULT 1,
    folder_id   UUID,
    created_by  UUID,
    updated_by  UUID,
    created_at  TIMESTAMP DEFAULT now(),
    updated_at  TIMESTAMP DEFAULT now(),
    deleted_at  TIMESTAMP
);

CREATE TABLE IF NOT EXISTS doc_operation (
    id            BIGSERIAL PRIMARY KEY,
    doc_id        UUID NOT NULL,
    user_id       UUID NOT NULL,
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
    doc_id      UUID NOT NULL,
    version     INT NOT NULL,
    content     TEXT NOT NULL,
    created_by  UUID,
    created_at  TIMESTAMP DEFAULT now()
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

-- ============================================================
-- 初始化数据: 管理员
-- 密码: admin123 (BCrypt)
-- ============================================================

INSERT INTO sys_user (id, username, password, nickname, is_admin, status)
VALUES ('a0000000-0000-0000-0000-000000000001', 'admin',
        '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Ed', '系统管理员', TRUE, 1)
ON CONFLICT (username) DO NOTHING;

-- 初始化默认菜单
INSERT INTO sys_menu (id, parent_id, name, type, path, component, icon, permission_code, sort) VALUES
-- 系统管理
('m01', NULL, '系统管理', 'menu', '/system', NULL, 'Setting', '', 900),
('m0101', 'm01', '用户管理', 'menu', '/system/user', 'system/user/index', 'User', 'system:user:list', 1),
('m010101', 'm0101', '新增用户', 'button', NULL, NULL, NULL, 'system:user:add', 1),
('m010102', 'm0101', '编辑用户', 'button', NULL, NULL, NULL, 'system:user:edit', 2),
('m010103', 'm0101', '删除用户', 'button', NULL, NULL, NULL, 'system:user:delete', 3),
('m0102', 'm01', '角色管理', 'menu', '/system/role', 'system/role/index', 'UserFilled', 'system:role:list', 2),
('m010201', 'm0102', '新增角色', 'button', NULL, NULL, NULL, 'system:role:add', 1),
('m010202', 'm0102', '编辑角色', 'button', NULL, NULL, NULL, 'system:role:edit', 2),
('m010203', 'm0102', '删除角色', 'button', NULL, NULL, NULL, 'system:role:delete', 3),
('m010204', 'm0102', '分配权限', 'button', NULL, NULL, NULL, 'system:role:assign', 4),
('m0103', 'm01', '部门管理', 'menu', '/system/dept', 'system/dept/index', 'OfficeBuilding', 'system:dept:list', 3),
('m010301', 'm0103', '新增部门', 'button', NULL, NULL, NULL, 'system:dept:add', 1),
('m010302', 'm0103', '编辑部门', 'button', NULL, NULL, NULL, 'system:dept:edit', 2),
('m010303', 'm0103', '删除部门', 'button', NULL, NULL, NULL, 'system:dept:delete', 3),
('m0104', 'm01', '菜单管理', 'menu', '/system/menu', 'system/menu/index', 'Menu', 'system:menu:list', 4),
('m010401', 'm0104', '新增菜单', 'button', NULL, NULL, NULL, 'system:menu:add', 1),
('m010402', 'm0104', '编辑菜单', 'button', NULL, NULL, NULL, 'system:menu:edit', 2),
('m010403', 'm0104', '删除菜单', 'button', NULL, NULL, NULL, 'system:menu:delete', 3),
('m0105', 'm01', '操作日志', 'menu', '/system/log', 'system/log/index', 'Document', 'system:log:list', 5),

-- 文件管理
('m02', NULL, '文件管理', 'menu', '/file', NULL, 'Folder', '', 100),
('m0201', 'm02', '我的文件', 'menu', '/file', 'file/index', NULL, 'file:list', 1),
('m0202', 'm02', '回收站', 'menu', '/trash', 'file/trash', 'Delete', 'file:trash', 2),

-- 文档管理
('m03', NULL, '在线文档', 'menu', '/doc', NULL, 'Document', '', 200),
('m0301', 'm03', '我的文档', 'menu', '/doc', 'doc/index', NULL, 'doc:list', 1),

-- 仪表盘
('m04', NULL, '仪表盘', 'menu', '/dashboard', 'dashboard/index', 'Monitor', '', 0)
ON CONFLICT DO NOTHING;
