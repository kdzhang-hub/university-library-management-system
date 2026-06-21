-- 为管理员重置密码增加首次登录强制改密标记。
ALTER TABLE `user`
  ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE
  COMMENT '是否必须在下次登录时修改密码'
  AFTER locked_until;