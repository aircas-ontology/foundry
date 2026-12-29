-- 预置“无”角色：保留空间用户绑定，但不授予任何权限。
INSERT INTO ontology.sys_role (role_code, role_name, role_type, is_builtin)
VALUES ('NO_PERMISSION', '无', 'USER', true)
ON CONFLICT (role_code) DO NOTHING;
