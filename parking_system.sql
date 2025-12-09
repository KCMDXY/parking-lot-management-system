-- 1. 先创建数据库（已存在时忽略）
CREATE DATABASE IF NOT EXISTS parking_system;
-- 使用parking_system数据库
USE parking_system;

-- 2. 先创建无外键依赖的基础表（顺序：先创建被引用表，再创建引用表）
-- ① 停车区域表（无外键）
CREATE TABLE IF NOT EXISTS parking_zones (
                                             zone_id INT PRIMARY KEY AUTO_INCREMENT,
                                             zone_name VARCHAR(50) NOT NULL,
                                             zone_type ENUM('地面', '地下', '立体') DEFAULT '地面',
                                             total_spaces INT NOT NULL,
                                             available_spaces INT NOT NULL,
                                             created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ② 车辆信息表（无外键，被parking_records引用）
CREATE TABLE IF NOT EXISTS vehicle_info (
                                            vehicle_id INT PRIMARY KEY AUTO_INCREMENT,
                                            plate_number VARCHAR(15) NOT NULL UNIQUE,
                                            vehicle_type ENUM('小型车', '中型车', '大型车') DEFAULT '小型车',
                                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ③ 停车位表（引用parking_zones，需在parking_zones后创建）
CREATE TABLE IF NOT EXISTS parking_spaces (
                                              space_id INT PRIMARY KEY AUTO_INCREMENT,
                                              zone_id INT NOT NULL,
                                              space_number VARCHAR(10) NOT NULL,
                                              space_type ENUM('小型车', '中型车', '大型车', '无障碍', '电动汽车') DEFAULT '小型车',
                                              STATUS ENUM('空闲', '占用', '预定', '维修') DEFAULT '空闲',
                                              current_vehicle_plate VARCHAR(15) DEFAULT NULL, -- 当前停放车辆车牌
                                              last_status_change TIMESTAMP DEFAULT CURRENT_TIMESTAMP, -- 最后状态变更时间
                                              created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                              FOREIGN KEY (zone_id) REFERENCES parking_zones(zone_id)
);

/*-- ④ 停车记录表（引用vehicle_info，需在vehicle_info后创建）
CREATE TABLE IF NOT EXISTS parking_records (
                                               record_id INT PRIMARY KEY AUTO_INCREMENT,
                                               vehicle_id INT NOT NULL,
                                               entry_time DATETIME NOT NULL,
                                               exit_time DATETIME,
                                               parking_duration INT, -- 停车时长（单位：分钟）
                                               fee_amount DECIMAL(10, 2), -- 费用金额
                                               payment_status ENUM('未支付', '已支付') DEFAULT '未支付',
                                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                               FOREIGN KEY (vehicle_id) REFERENCES vehicle_info(vehicle_id)
);*/

-- ⑤ 支付记录表（引用parking_records，需在parking_records后创建）
CREATE TABLE IF NOT EXISTS payment_records (
                                               payment_id INT PRIMARY KEY AUTO_INCREMENT,
                                               record_id INT NOT NULL,
                                               payment_method ENUM('现金', '微信', '支付宝', '银行卡') DEFAULT '现金',
                                               payment_amount DECIMAL(10, 2) NOT NULL,
                                               payment_time DATETIME NOT NULL,
                                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                                  /*         ,
                                                FOREIGN KEY (record_id) REFERENCES parking_records(record_id)*/
);

-- ⑥ 车辆入场记录表（引用parking_zones和parking_spaces，需在两者后创建）
CREATE TABLE IF NOT EXISTS vehicle_entries (
                                               entry_id INT PRIMARY KEY AUTO_INCREMENT,
                                               plate_number VARCHAR(15) NOT NULL,
                                               vehicle_type ENUM('小型车', '中型车', '大型车') DEFAULT '小型车',
                                               zone_id INT NOT NULL,
                                               space_id INT NOT NULL,
                                               entry_time DATETIME NOT NULL,
                                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                               FOREIGN KEY (zone_id) REFERENCES parking_zones(zone_id),
                                               FOREIGN KEY (space_id) REFERENCES parking_spaces(space_id)
);

-- ⑦ 费率设置表（无外键）
CREATE TABLE IF NOT EXISTS fee_settings (
                                            setting_id INT PRIMARY KEY AUTO_INCREMENT,
                                            vehicle_type ENUM('小型车', '中型车', '大型车') NOT NULL,
                                            base_fee DECIMAL(10, 2) NOT NULL, -- 基础费用
                                            hourly_rate DECIMAL(10, 2) NOT NULL, -- 每小时费率
                                            effective_date DATE NOT NULL, -- 生效日期
                                            is_active BOOLEAN DEFAULT TRUE, -- 是否启用
                                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ⑧ 用户表（无外键）
CREATE TABLE IF NOT EXISTS users (
                                     user_id INT PRIMARY KEY AUTO_INCREMENT,
                                     username VARCHAR(50) NOT NULL UNIQUE,
                                     PASSWORD VARCHAR(255) NOT NULL, -- 密码（建议后续用加密存储，如MD5）
                                     role ENUM('管理员', '操作员', '财务') DEFAULT '操作员',
                                     is_active BOOLEAN DEFAULT TRUE, -- 是否激活
                                     created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                     phone VARCHAR(50),-- 手机号
                                     chepai VARCHAR(15) -- 车牌
);

-- 修改users表的role列：先改为VARCHAR，再改为新的ENUM（避免直接修改ENUM值报错）
ALTER TABLE parking_system.users MODIFY COLUMN role VARCHAR(50) DEFAULT '用户';
ALTER TABLE parking_system.users MODIFY COLUMN role ENUM('用户', '管理员') DEFAULT '用户';

-- ⑨ 停车位状态历史表（引用parking_spaces，需在其之后创建）
CREATE TABLE IF NOT EXISTS space_status_history (
                                                    history_id INT PRIMARY KEY AUTO_INCREMENT,
                                                    space_id INT NOT NULL,
                                                    old_status ENUM('空闲', '占用', '维修'), -- 旧状态
                                                    new_status ENUM('空闲', '占用', '维修'), -- 新状态
                                                    change_time DATETIME NOT NULL, -- 变更时间
                                                    changed_by VARCHAR(50), -- 变更操作者
                                                    vehicle_plate VARCHAR(15), -- 关联车辆车牌
                                                    notes VARCHAR(255), -- 备注信息
                                                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                                    FOREIGN KEY (space_id) REFERENCES parking_spaces(space_id)
);

-- ⑩ 预定记录表（引用parking_spaces，需在其之后创建）
CREATE TABLE IF NOT EXISTS reservations (
                                            reservation_id INT PRIMARY KEY AUTO_INCREMENT,
                                            space_id INT NOT NULL,
                                            customer_name VARCHAR(100), -- 客户姓名
                                            contact_phone VARCHAR(20), -- 联系电话
                                            vehicle_plate VARCHAR(15), -- 预定车辆车牌
                                            reserved_from DATETIME NOT NULL, -- 预定开始时间
                                            reserved_to DATETIME NOT NULL, -- 预定结束时间
                                            STATUS ENUM('已确认', '已取消', '已完成') DEFAULT '已确认',
                                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                            FOREIGN KEY (space_id) REFERENCES parking_spaces(space_id)
);

-- ⑪ 维修记录表（引用parking_spaces，需在其之后创建）
CREATE TABLE IF NOT EXISTS maintenance_records (
                                                   maintenance_id INT PRIMARY KEY AUTO_INCREMENT,
                                                   space_id INT NOT NULL,
                                                   maintenance_type ENUM('日常维护', '设备维修', '清洁', '其他') DEFAULT '日常维护',
                                                   start_time DATETIME NOT NULL, -- 维修开始时间
                                                   expected_end_time DATETIME, -- 预计结束时间
                                                   actual_end_time DATETIME, -- 实际结束时间
                                                   maintenance_staff VARCHAR(100), -- 维修人员
                                                   description TEXT, -- 维修描述
                                                   STATUS ENUM('进行中', '已完成', '已取消') DEFAULT '进行中',
                                                   created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                                   FOREIGN KEY (space_id) REFERENCES parking_spaces(space_id)
);

-- ⑫ 系统日志表（引用users，需在users之后创建）
CREATE TABLE IF NOT EXISTS system_logs (
                                           log_id INT PRIMARY KEY AUTO_INCREMENT,
                                           log_type ENUM('信息', '警告', '错误') DEFAULT '信息',
                                           module VARCHAR(50), -- 模块名称（如"入场登记"、"出场缴费"）
                                           message TEXT NOT NULL, -- 日志内容
                                           user_id INT, -- 操作人员ID（关联users表）
                                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                           FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- 3. 插入基础数据（顺序与表创建逻辑一致，避免依赖问题）
-- ① 插入停车区域数据
INSERT IGNORE INTO parking_zones (zone_name, zone_type, total_spaces, available_spaces) VALUES
                                                                                            ('A区-地面', '地面', 50, 50),
                                                                                            ('B区-地下', '地下', 80, 80),
                                                                                            ('C区-立体', '立体', 100, 100);

-- ② 插入A区-地面停车位数据（10个小型车车位）
INSERT IGNORE INTO parking_spaces (zone_id, space_number, space_type, STATUS)
SELECT zone_id, CONCAT('A', LPAD(seq, 3, '0')), '小型车', '空闲'
FROM parking_zones,
     (SELECT 1 AS seq UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
      UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10) numbers
WHERE zone_name = 'A区-地面';

-- ③ 插入B区-地下停车位数据（20个车位：含小型车、中型车、大型车）
INSERT IGNORE INTO parking_spaces (zone_id, space_number, space_type, STATUS)
SELECT zone_id, CONCAT('B', LPAD(seq, 3, '0')),
       CASE
           WHEN seq % 10 = 0 THEN '大型车'  -- 每10个车位1个大型车
           WHEN seq % 5 = 0 THEN '中型车'  -- 每5个车位1个中型车
           ELSE '小型车'                   -- 其余为小型车
           END,
       '空闲'
FROM parking_zones,
     (SELECT 1 AS seq UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
      UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10
      UNION SELECT 11 UNION SELECT 12 UNION SELECT 13 UNION SELECT 14 UNION SELECT 15
      UNION SELECT 16 UNION SELECT 17 UNION SELECT 18 UNION SELECT 19 UNION SELECT 20) numbers
WHERE zone_name = 'B区-地下';

-- ④ 插入费率设置数据
INSERT IGNORE INTO fee_settings (vehicle_type, base_fee, hourly_rate, effective_date) VALUES
                                                                                          ('小型车', 5.00, 2.00, '2023-01-01'),  -- 小型车：基础5元，每小时2元
                                                                                          ('中型车', 8.00, 3.00, '2023-01-01'),  -- 中型车：基础8元，每小时3元
                                                                                          ('大型车', 12.00, 5.00, '2023-01-01'); -- 大型车：基础12元，每小时5元

-- ⑤ 插入默认用户数据（含管理员、操作员、财务、普通用户）
INSERT IGNORE INTO users (username, PASSWORD, role, phone, chepai) VALUES
                                                                       ('admin', MD5('admin123'), '管理员', NULL, NULL),
                                                                       ('operator', MD5('operator123'), '管理员', NULL, NULL),
                                                                       ('cashier', MD5('cashier123'), '管理员', NULL, NULL),
                                                                       ('张三', MD5('123'), '用户', NULL, NULL),
                                                                       ('李四', MD5('123'), '用户', NULL, NULL),
                                                                       ('王五', MD5('123'), '用户', NULL, NULL);