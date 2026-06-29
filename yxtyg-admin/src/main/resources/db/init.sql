CREATE TABLE IF NOT EXISTS user_account (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户主键',
  username VARCHAR(64) NOT NULL COMMENT '登录用户名',
  password VARCHAR(128) NOT NULL COMMENT '登录密码，培训作业环境明文存储',
  display_name VARCHAR(64) NOT NULL COMMENT '用户展示姓名',
  role VARCHAR(32) NOT NULL COMMENT '用户角色：PRODUCT_MANAGER/DEV_ADMIN/SYS_ADMIN',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '账号是否启用：1启用，0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_user_account_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE IF NOT EXISTS workload_demand (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '需求主键',
  requirement_name VARCHAR(128) NOT NULL COMMENT '需求名称',
  requirement_description TEXT COMMENT '需求描述',
  product_manager_id BIGINT NOT NULL COMMENT '产品经理用户ID',
  product_manager_name VARCHAR(64) NOT NULL COMMENT '产品经理姓名',
  business_system VARCHAR(64) NOT NULL COMMENT '归属系统',
  initial_workload DECIMAL(10,2) NOT NULL COMMENT '初核工作量，人天',
  initial_amount DECIMAL(12,2) NOT NULL COMMENT '初核金额，元',
  final_workload DECIMAL(10,2) DEFAULT NULL COMMENT '最终核定工作量，人天',
  reduction_workload DECIMAL(10,2) DEFAULT NULL COMMENT '核减工作量，人天，初核工作量减最终核定工作量',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '需求状态：PENDING待填写/FILLED已填写/APPROVED已核定',
  reminder_count INT NOT NULL DEFAULT 0 COMMENT '催办次数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_workload_demand_status (status),
  KEY idx_workload_demand_pm (product_manager_id),
  KEY idx_workload_demand_system (business_system)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作量核定需求表';

CREATE TABLE IF NOT EXISTS reminder_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '催办记录主键',
  demand_id BIGINT NOT NULL COMMENT '被催办需求ID',
  product_manager_id BIGINT NOT NULL COMMENT '被催办产品经理ID',
  product_manager_name VARCHAR(64) NOT NULL COMMENT '被催办产品经理姓名',
  operator_name VARCHAR(64) NOT NULL COMMENT '催办操作人姓名',
  message VARCHAR(255) NOT NULL COMMENT '催办消息内容',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '催办时间',
  KEY idx_reminder_record_demand (demand_id),
  KEY idx_reminder_record_pm (product_manager_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='催办记录表';

INSERT IGNORE INTO user_account (id, username, password, display_name, role, enabled) VALUES
  (1, 'admin', 'admin123', '系统管理员', 'SYS_ADMIN', 1),
  (2, 'dev', 'dev123', '开发管理员', 'DEV_ADMIN', 1),
  (3, 'pm_zhang', '123456', '张产品', 'PRODUCT_MANAGER', 1),
  (4, 'pm_li', '123456', '李产品', 'PRODUCT_MANAGER', 1);

INSERT IGNORE INTO workload_demand (
  id, requirement_name, requirement_description, product_manager_id, product_manager_name,
  business_system, initial_workload, initial_amount, final_workload, reduction_workload, status, reminder_count
) VALUES
  (1, '移动端审批链路优化', '减少一线体验官审批页跳转次数，补充异常态提示。', 3, '张产品', '移动办公', 8.00, 8000.00, NULL, NULL, 'PENDING', 0),
  (2, '工单统计口径统一', '统一研发、测试、产品三方统计口径，输出核定报表。', 4, '李产品', '工单平台', 12.50, 12500.00, 10.00, 2.50, 'FILLED', 1),
  (3, '体验官数据看板', '展示各系统需求数量、核减工作量和待填写趋势。', 3, '张产品', '数据中台', 15.00, 15000.00, 13.50, 1.50, 'APPROVED', 0);
