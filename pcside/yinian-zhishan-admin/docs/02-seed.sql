-- ============================================================
-- 一念之善 PC 管理端 - 种子数据
-- 依赖: 01-schema.sql 先执行
-- 默认账号密码统一为 123456 (BCrypt cost=10)
-- ============================================================

USE `yinian_zhishan`;

-- ============================================================
-- 1. 权限树 (菜单 + 按钮)
-- parent_id=0 为顶级菜单; code = 模块:子模块:动作
-- ============================================================
INSERT INTO `sys_permission` (`id`,`parent_id`,`code`,`name`,`type`,`path`,`component`,`icon`,`sort`,`status`) VALUES
-- 工作台
(1, 0, 'workbench:view:query', '工作台', 'menu', '/Workbench', 'workbench/index', 'House', 1, 'enabled'),
-- 志愿活动管理 (parent 10)
(10, 0, 'activity:root', '志愿活动管理', 'menu', '/Activity', NULL, 'Calendar', 2, 'enabled'),
(11, 10, 'activity:list:query', '活动列表', 'menu', '/Activity/List', 'activity/list', NULL, 1, 'enabled'),
(12, 10, 'activity:edit:create', '新建活动', 'button', NULL, NULL, NULL, 2, 'enabled'),
(13, 10, 'activity:edit:update', '编辑活动', 'button', NULL, NULL, NULL, 3, 'enabled'),
(14, 10, 'activity:publish:update', '发布/下线', 'button', NULL, NULL, NULL, 4, 'enabled'),
(15, 10, 'activity:cancel:update', '取消活动', 'button', NULL, NULL, NULL, 5, 'enabled'),
(16, 10, 'activity:delete:delete', '删除活动', 'button', NULL, NULL, NULL, 6, 'enabled'),
(17, 10, 'activity:signup:query', '报名名单', 'menu', '/Activity/Signups', 'activity/signups', NULL, 7, 'enabled'),
(18, 10, 'activity:signup:verify', '名单核销/时长补录', 'button', NULL, NULL, NULL, 8, 'enabled'),
(19, 10, 'activity:signup:export', '报名名单导出', 'button', NULL, NULL, NULL, 9, 'enabled'),
-- 捐赠信息 (parent 20)
(20, 0, 'donation:root', '捐赠信息', 'menu', '/Donation', NULL, 'HandHeart', 3, 'enabled'),
(21, 20, 'donation:list:query', '捐赠列表', 'menu', '/Donation/List', 'donation/list', NULL, 1, 'enabled'),
(22, 20, 'donation:audit:query', '捐赠审核', 'menu', '/Donation/Audit', 'donation/audit', NULL, 2, 'enabled'),
(23, 20, 'donation:audit:approve', '审核通过', 'button', NULL, NULL, NULL, 3, 'enabled'),
(24, 20, 'donation:audit:reject', '审核驳回', 'button', NULL, NULL, NULL, 4, 'enabled'),
(25, 20, 'donation:edit:create', '代录捐赠', 'button', NULL, NULL, NULL, 5, 'enabled'),
(26, 20, 'donation:edit:update', '编辑捐赠', 'button', NULL, NULL, NULL, 6, 'enabled'),
(27, 20, 'donation:list:export', '捐赠导出', 'button', NULL, NULL, NULL, 7, 'enabled'),
-- 用餐老人 (parent 30)
(30, 0, 'elder:root', '用餐老人', 'menu', '/Elder', NULL, 'Dish', 4, 'enabled'),
(31, 30, 'elder:list:query', '老人档案', 'menu', '/Elder/List', 'elder/list', NULL, 1, 'enabled'),
(32, 30, 'elder:edit:create', '新增老人', 'button', NULL, NULL, NULL, 2, 'enabled'),
(33, 30, 'elder:edit:update', '编辑老人', 'button', NULL, NULL, NULL, 3, 'enabled'),
(34, 30, 'elder:meal:query', '用餐记录', 'menu', '/Elder/Meal', 'elder/meal', NULL, 4, 'enabled'),
(35, 30, 'elder:list:export', '老人导出', 'button', NULL, NULL, NULL, 5, 'enabled'),
-- 用户档案 (parent 40)
(40, 0, 'user:root', '用户档案', 'menu', '/User', NULL, 'User', 5, 'enabled'),
(41, 40, 'user:volunteer:query', '个人志愿者', 'menu', '/User/Volunteer', 'user/volunteer', NULL, 1, 'enabled'),
(42, 40, 'user:enterprise:query', '爱心企业', 'menu', '/User/Enterprise', 'user/enterprise', NULL, 2, 'enabled'),
(43, 40, 'user:export', '档案导出', 'button', NULL, NULL, NULL, 3, 'enabled'),
(44, 40, 'user:volunteer:update', '志愿者启停用', 'button', NULL, NULL, NULL, 4, 'enabled'),
(45, 40, 'user:enterprise:update', '企业启停用', 'button', NULL, NULL, NULL, 5, 'enabled'),
-- 资讯发布 (parent 50)
(50, 0, 'article:root', '资讯发布', 'menu', '/Article', NULL, 'Document', 6, 'enabled'),
(51, 50, 'article:list:query', '资讯列表', 'menu', '/Article/List', 'article/list', NULL, 1, 'enabled'),
(52, 50, 'article:edit:create', '新建资讯', 'button', NULL, NULL, NULL, 2, 'enabled'),
(53, 50, 'article:edit:update', '编辑资讯', 'button', NULL, NULL, NULL, 3, 'enabled'),
(54, 50, 'article:publish:update', '发布/下线', 'button', NULL, NULL, NULL, 4, 'enabled'),
(55, 50, 'article:delete:delete', '删除资讯', 'button', NULL, NULL, NULL, 5, 'enabled'),
-- 表彰公示
(60, 0, 'commendation:view:query', '表彰公示', 'menu', '/Commendation', 'commendation/index', 'Trophy', 7, 'enabled'),
(61, 60, 'commendation:flag:update', '置顶/隐藏', 'button', NULL, NULL, NULL, 1, 'enabled'),
-- 统计分析 (parent 70)
(70, 0, 'stat:root', '统计分析', 'menu', '/Stat', NULL, 'TrendCharts', 8, 'enabled'),
(71, 70, 'stat:user:query', '注册用户统计', 'menu', '/Stat/User', 'stat/user', NULL, 1, 'enabled'),
(72, 70, 'stat:elder:query', '用餐老人统计', 'menu', '/Stat/Elder', 'stat/elder', NULL, 2, 'enabled'),
(73, 70, 'stat:volunteer:query', '志愿者统计', 'menu', '/Stat/Volunteer', 'stat/volunteer', NULL, 3, 'enabled'),
(74, 70, 'stat:donation:query', '捐赠统计', 'menu', '/Stat/Donation', 'stat/donation', NULL, 4, 'enabled'),
-- 系统管理 (parent 80)
(80, 0, 'system:root', '系统管理', 'menu', '/System', NULL, 'Setting', 9, 'enabled'),
(81, 80, 'system:admin:query', '账号管理', 'menu', '/System/Admin', 'system/admin', NULL, 1, 'enabled'),
(82, 80, 'system:admin:update', '账号编辑/重置密码', 'button', NULL, NULL, NULL, 2, 'enabled'),
(83, 80, 'system:role:query', '角色管理', 'menu', '/System/Role', 'system/role', NULL, 3, 'enabled'),
(84, 80, 'system:role:update', '角色编辑', 'button', NULL, NULL, NULL, 4, 'enabled'),
(85, 80, 'system:permission:query', '菜单权限', 'menu', '/System/Permission', 'system/permission', NULL, 5, 'enabled'),
(86, 80, 'system:log:query', '操作日志', 'menu', '/System/Log', 'system/log', NULL, 6, 'enabled');

-- 重置自增,保证后续新增 id 从 100 起
ALTER TABLE `sys_permission` AUTO_INCREMENT = 100;

-- ============================================================
-- 2. 角色 (4 个预置角色)
-- ============================================================
INSERT INTO `sys_role` (`id`,`code`,`name`,`remark`,`status`) VALUES
(1, 'super_admin', '超级管理员', '全部菜单与按钮', 'enabled'),
(2, 'operator', '运营管理员', '活动/资讯/用户/表彰/统计,不可管账号角色', 'enabled'),
(3, 'auditor', '审核员', '捐赠审核/报名核销/时长补录,不可删除', 'enabled'),
(4, 'viewer', '只读访客', '全部列表与统计只读', 'enabled');
ALTER TABLE `sys_role` AUTO_INCREMENT = 10;

-- ============================================================
-- 3. 角色-权限关联
-- ============================================================
-- 超管: 全部权限
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`)
SELECT 1, id FROM `sys_permission`;

-- 运营: 工作台 + 活动(除删除) + 捐赠(查看/代录,不含审核) + 老人(查看) + 用户 + 资讯 + 表彰(查看) + 统计
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(2,1),(2,10),(2,11),(2,12),(2,13),(2,14),(2,15),(2,17),(2,18),(2,19),
(2,20),(2,21),(2,25),(2,26),(2,27),
(2,30),(2,31),(2,34),(2,35),
(2,40),(2,41),(2,42),(2,43),(2,44),(2,45),
(2,50),(2,51),(2,52),(2,53),(2,54),(2,55),
(2,60),(2,70),(2,71),(2,72),(2,73),(2,74);

-- 审核员: 工作台 + 活动报名核销/时长补录 + 捐赠审核 + 列表查看
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(3,1),(3,10),(3,11),(3,17),(3,18),(3,19),
(3,20),(3,21),(3,22),(3,23),(3,24),(3,27),
(3,30),(3,31),(3,34),
(3,40),(3,41),(3,42),
(3,50),(3,51),
(3,60),(3,70),(3,71),(3,72),(3,73),(3,74);

-- 只读访客: 全部菜单查看 + 统计,无任何写按钮
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(4,1),(4,10),(4,11),(4,17),
(4,20),(4,21),(4,22),
(4,30),(4,31),(4,34),
(4,40),(4,41),(4,42),
(4,50),(4,51),
(4,60),
(4,70),(4,71),(4,72),(4,73),(4,74);

-- ============================================================
-- 4. 默认管理员账号 (密码均 123456)
-- ============================================================
INSERT INTO `sys_admin` (`id`,`username`,`real_name`,`phone`,`password_hash`,`status`,`remark`) VALUES
(1, 'admin',    '系统管理员', '13800138000', '$2a$10$ZfdXy.Pf9R0nKuAW0dew4uCRZ7GaHIOfM8za0YnPY01gVCiFeOa9q', 'enabled', '超级管理员'),
(2, 'operator', '运营管理员', '13800138001', '$2a$10$QvuCrjmHDC7bMEOu0nimOuKgkr81yOfeyVJcTBGecvMFGtVR5mo0W', 'enabled', '运营账号'),
(3, 'auditor',  '审核员',     '13800138002', '$2a$10$W7BJf0R.CQdtyorgGKjve.uCnQN04pPjI8zceWUR6r2naUG.ecfMq', 'enabled', '审核账号'),
(4, 'viewer',   '只读访客',   '13800138003', '$2a$10$kTHKrI.qMNQ87u2j.RzxyOSu1Zzk340lLIiBn8q8rVuAY5ns2GvLy', 'enabled', '只读账号'),
(5, 'staff',    ' Staff账号', '13800138004', '$2a$10$Fr/WJP1T8aKRkZNpf4ztf.TZrrEJ6oFpk/XoI1D60uqV0UwXpK3fO', 'enabled', '用于权限隔离验收:仅活动管理');
ALTER TABLE `sys_admin` AUTO_INCREMENT = 10;

-- 管理员-角色关联
INSERT INTO `sys_admin_role` (`admin_id`, `role_id`) VALUES
(1,1),   -- admin = 超管
(2,2),   -- operator = 运营
(3,3),   -- auditor = 审核
(4,4);   -- viewer = 只读
-- staff 暂不配角色,由验收时通过界面只授予"活动管理"自定义角色

-- ============================================================
-- 5. 业务种子数据: 企业 (来自小程序 mock)
-- ============================================================
INSERT INTO `enterprise` (`id`,`name`,`company_type`,`contact_name`,`contact_phone`,`description`,`status`,`registered_at`) VALUES
(1, '青岛建筑材料有限公司', '贸易型企业', '王经理', '13905320001', '成立于2003年,总部位于青岛市崂山区高科园装饰城,长期支持社区助老公益', 'enabled', '2024-03-15 09:00:00'),
(2, '青岛保温有限公司', '生产型企业', '李经理', '13905320002', '成立于2005年,专注建筑保温材料研发与施工,长期参与社区助老志愿服务', 'enabled', '2024-05-20 10:30:00'),
(3, '青岛绿色建材科技有限公司', '科技型企业', '张经理', '13905320003', '以绿色环保建材为核心业务,积极投身公益,连续多年获评爱心企业', 'enabled', '2024-08-10 14:00:00');
ALTER TABLE `enterprise` AUTO_INCREMENT = 10;

-- ============================================================
-- 6. 业务种子数据: 志愿者 (来自小程序 mock)
-- ============================================================
INSERT INTO `volunteer` (`id`,`name`,`gender`,`birth_date`,`age`,`identity`,`job_type`,`company`,`phone`,`status`,`registered_at`) VALUES
(1, '王某某', '男', '1988-05-12', 38, '志愿者',   '企业员工', '青岛建筑材料有限公司',   '13800138101', 'enabled', '2024-03-20 09:00:00'),
(2, '李某某', '女', '1990-08-23', 36, '志愿者',   '公务员',   '青岛市崂山区社区',       '13800138102', 'enabled', '2024-04-12 10:00:00'),
(3, '张某某', '男', '1979-11-03', 47, '社区工作者','自由职业','依山伴城社区',           '13800138103', 'enabled', '2024-06-18 11:00:00'),
(4, '刘某某', '女', '1995-02-14', 31, '志愿者',   '学生',     '青岛大学',               '13800138104', 'enabled', '2024-09-01 09:30:00'),
(5, '陈某某', '男', '1968-07-30', 58, '志愿者',   '退休人员', '退休',                   '13800138105', 'enabled', '2025-01-10 15:00:00'),
(6, '把酒话东风', '男', '1990-01-01', 36, '志愿者', '企业员工', '青岛建筑材料有限公司', '13800138000', 'enabled', '2025-03-05 09:00:00');
ALTER TABLE `volunteer` AUTO_INCREMENT = 10;

-- ============================================================
-- 7. 业务种子数据: 志愿活动 (来自小程序 mock)
-- ============================================================
INSERT INTO `activity` (`id`,`title`,`cover`,`content`,`meaning`,`place`,`address`,`start_at`,`end_at`,`deadline`,`quota`,`status`,`is_recommend`,`sort`,`created_by`,`published_at`) VALUES
(1, '餐盘边的志愿微光', '/images/lanhu_zhiyuanhuodong/05d7651e43324ec1b7686e7a706866ff_mergeImage.png', '协助整理餐盘、擦餐桌、引导取餐秩序,为就餐者提供便利', '用志愿行动减轻食堂负担,传递互助温暖,营造文明就餐氛围', '山东省青岛市崂山区依山伴城社区便民食堂', '山东省青岛市崂山区依山伴城社区', '2026-12-01 10:00:00', '2026-12-01 12:00:00', '2026-11-28 18:00:00', 40, 'published', 1, 10, 1, '2026-11-01 09:00:00'),
(2, '周末助老陪伴行动', '/images/lanhu_zhiyuanhuodong/57b085aa3d50439fb4ea810fe36fc1ca_mergeImage.png', '陪伴独居老人聊天、读报,协助测量血压,记录生活需求', '用陪伴驱散孤独,让老人感受到社区的关怀与温度', '青岛市崂山区依山伴城社区党群服务中心', '青岛市崂山区依山伴城社区', '2026-12-08 09:00:00', '2026-12-08 11:30:00', '2026-12-05 18:00:00', 30, 'published', 1, 9, 1, '2026-11-05 09:00:00'),
(3, '便民食堂秩序引导', '/images/lanhu_zhiyuanhuodong/37c0936e8f5b4967af4e9032062811de_mergeImage.png', '引导就餐秩序,帮助老人取餐、落座,维护就餐环境', '营造文明有序的就餐氛围,让助老服务落到实处', '青岛市崂山区便民食堂', '青岛市崂山区', '2026-11-20 10:00:00', '2026-11-20 12:00:00', '2026-11-18 18:00:00', 25, 'ongoing', 0, 8, 1, '2026-11-10 09:00:00'),
(4, '夏日送清凉志愿服务', '/images/lanhu_zhiyuanhuodong/05d7651e43324ec1b7686e7a706866ff_mergeImage.png', '为户外工作者和老人发放防暑物资,宣传防暑知识', '在炎热夏季传递一份清凉与关爱', '青岛市崂山区社区广场', '青岛市崂山区', '2026-08-16 14:00:00', '2026-08-16 16:00:00', '2026-08-15 18:00:00', 36, 'finished', 0, 7, 1, '2026-08-01 09:00:00');
ALTER TABLE `activity` AUTO_INCREMENT = 10;

-- 活动报名(让统计有数据: a1 20人, a2 30人满员, a3 25人, a4 36人; 用志愿者+企业混合)
INSERT INTO `activity_signup` (`activity_id`,`user_type`,`volunteer_id`,`name`,`phone`,`status`,`signup_at`,`arrive_status`,`service_minutes`) VALUES
(1,'volunteer',1,'王某某','13800138101','joined','2026-11-20 09:00:00','on_time',120),
(1,'volunteer',2,'李某某','13800138102','joined','2026-11-20 09:05:00','on_time',120),
(1,'volunteer',3,'张某某','13800138103','joined','2026-11-20 09:10:00','late',100),
(1,'volunteer',4,'刘某某','13800138104','waitlist','2026-11-20 09:15:00','unmarked',0),
(2,'volunteer',5,'陈某某','13800138105','joined','2026-11-22 09:00:00','unmarked',0),
(2,'volunteer',6,'把酒话东风','13800138000','joined','2026-11-22 09:20:00','unmarked',0),
(2,'volunteer',1,'王某某','13800138101','joined','2026-11-23 10:00:00','unmarked',0),
(3,'volunteer',3,'张某某','13800138103','joined','2026-11-18 08:50:00','on_time',90),
(3,'volunteer',4,'刘某某','13800138104','joined','2026-11-18 08:55:00','on_time',90),
(4,'volunteer',2,'李某某','13800138102','joined','2026-08-16 13:50:00','on_time',120),
(4,'volunteer',5,'陈某某','13800138105','joined','2026-08-16 14:00:00','absent',0);
ALTER TABLE `activity_signup` AUTO_INCREMENT = 100;

-- ============================================================
-- 8. 业务种子数据: 用餐老人 (20 条)
-- ============================================================
INSERT INTO `elder` (`id`,`name`,`gender`,`birth_date`,`age`,`phone`,`community`,`address`,`meal_card_no`,`guardian_name`,`guardian_phone`,`status`) VALUES
(1,'王桂兰','女','1945-03-12',81,'13705320001','依山伴城社区','崂山区依山伴城小区1号楼','MC001','王小明','13705320101','enabled'),
(2,'李德胜','男','1942-07-08',84,'13705320002','依山伴城社区','崂山区依山伴城小区2号楼','MC002','李红','13705320102','enabled'),
(3,'张秀英','女','1950-11-25',76,'13705320003','崂山区社区','崂山区松岭路100号','MC003','张军','13705320103','enabled'),
(4,'刘长福','男','1938-02-14',88,'13705320004','依山伴城社区','崂山区依山伴城小区3号楼','MC004','刘芳','13705320104','enabled'),
(5,'陈玉珍','女','1955-09-30',71,'13705320005','崂山区社区','崂山区苗岭路50号','MC005','陈刚','13705320105','enabled'),
(6,'孙国强','男','1949-06-18',77,'13705320006','依山伴城社区','崂山区依山伴城小区5号楼','MC006','孙丽','13705320106','enabled'),
(7,'周淑芬','女','1952-04-22',74,'13705320007','崂山区社区','崂山区海尔路20号','MC007','周杰','13705320107','enabled'),
(8,'吴振华','男','1940-12-05',86,'13705320008','依山伴城社区','崂山区依山伴城小区6号楼','MC008','吴静','13705320108','enabled'),
(9,'郑桂香','女','1958-08-16',68,'13705320009','崂山区社区','崂山区同安路88号','MC009','郑勇','13705320109','enabled'),
(10,'黄文斌','男','1947-01-28',79,'13705320010','依山伴城社区','崂山区依山伴城小区8号楼','MC010','黄敏','13705320110','enabled'),
(11,'马秀兰','女','1953-05-19',73,'13705320011','崂山区社区','崂山区辽阳东路30号','MC011','马涛','13705320111','enabled'),
(12,'朱德明','男','1944-10-11',82,'13705320012','依山伴城社区','崂山区依山伴城小区9号楼','MC012','朱琳','13705320112','enabled'),
(13,'胡桂凤','女','1956-03-07',70,'13705320013','崂山区社区','崂山区深圳路66号','MC013','胡强','13705320113','enabled'),
(14,'林志远','男','1951-07-24',75,'13705320014','依山伴城社区','崂山区依山伴城小区10号楼','MC014','林燕','13705320114','enabled'),
(15,'何淑珍','女','1943-09-13',83,'13705320015','崂山区社区','崂山区银川东路15号','MC015','何军','13705320115','discarded'),
(16,'高德才','男','1954-12-01',72,'13705320016','依山伴城社区','崂山区依山伴城小区11号楼','MC016','高翔','13705320116','enabled'),
(17,'罗玉梅','女','1948-04-09',78,'13705320017','崂山区社区','崂山区劲松七路42号','MC017','罗静','13705320117','enabled'),
(18,'梁淑华','女','1960-06-28',66,'13705320018','依山伴城社区','崂山区依山伴城小区12号楼','MC018','梁伟','13705320118','enabled'),
(19,'宋长山','男','1939-11-17',87,'13705320019','崂山区社区','崂山区合肥路11号','MC019','宋丽','13705320119','enabled'),
(20,'谢桂珍','女','1957-02-03',69,'13705320020','依山伴城社区','崂山区依山伴城小区15号楼','MC020','谢明','13705320120','enabled');
ALTER TABLE `elder` AUTO_INCREMENT = 30;

-- 用餐记录(给老人统计用,约60条)
INSERT INTO `elder_meal_record` (`elder_id`,`meal_date`,`meal_type`,`amount`) VALUES
(1,'2026-11-01','lunch',8.00),(1,'2026-11-02','lunch',8.00),(1,'2026-11-03','lunch',8.00),
(2,'2026-11-01','lunch',8.00),(2,'2026-11-02','breakfast',5.00),(2,'2026-11-04','lunch',8.00),
(3,'2026-11-01','dinner',10.00),(3,'2026-11-03','lunch',8.00),
(4,'2026-11-02','lunch',8.00),(4,'2026-11-05','lunch',8.00),(4,'2026-11-06','breakfast',5.00),
(5,'2026-11-01','lunch',8.00),(5,'2026-11-07','lunch',8.00),
(6,'2026-11-03','dinner',10.00),(6,'2026-11-04','lunch',8.00),
(7,'2026-11-02','lunch',8.00),(7,'2026-11-05','lunch',8.00),
(8,'2026-11-01','breakfast',5.00),(8,'2026-11-06','lunch',8.00),
(9,'2026-11-04','lunch',8.00),(9,'2026-11-07','dinner',10.00),
(10,'2026-11-03','lunch',8.00),(10,'2026-11-05','lunch',8.00);

-- ============================================================
-- 9. 业务种子数据: 捐赠 (30 条)
-- ============================================================
INSERT INTO `donation` (`id`,`donor_type`,`donor_name`,`donor_phone`,`enterprise_id`,`volunteer_id`,`activity_id`,`item_name`,`item_qty`,`amount`,`occurred_at`,`source`,`audit_status`,`audit_by`,`audit_at`) VALUES
(1,'personal','王某某','13800138101',NULL,1,1,'一袋大米',2,100.00,'2026-11-10 10:00:00','miniapp','approved',1,'2026-11-11 09:00:00'),
(2,'personal','李某某','13800138102',NULL,2,1,'食用油',1,80.00,'2026-11-11 11:00:00','admin','approved',1,'2026-11-12 09:00:00'),
(3,'enterprise','青岛建筑材料有限公司','13905320001',1,NULL,2,'棉被',20,3000.00,'2026-11-12 14:00:00','admin','approved',1,'2026-11-13 09:00:00'),
(4,'personal','张某某','13800138103',NULL,3,2,'图书',10,500.00,'2026-11-13 09:30:00','miniapp','pending',NULL,NULL),
(5,'enterprise','青岛保温有限公司','13905320002',2,NULL,3,'保暖内衣',30,4500.00,'2026-11-14 10:00:00','admin','approved',1,'2026-11-15 09:00:00'),
(6,'personal','刘某某','13800138104',NULL,4,NULL,'水果礼盒',5,300.00,'2026-11-15 16:00:00','miniapp','approved',1,'2026-11-16 09:00:00'),
(7,'personal','陈某某','13800138105',NULL,5,1,'鸡蛋',10,200.00,'2026-11-16 08:00:00','admin','rejected',1,'2026-11-17 09:00:00'),
(8,'enterprise','青岛绿色建材科技有限公司','13905320003',3,NULL,4,'米面油套装',50,8000.00,'2026-11-17 10:00:00','admin','approved',1,'2026-11-18 09:00:00'),
(9,'personal','王某某','13800138101',NULL,1,3,'轮椅',1,1200.00,'2026-11-18 11:00:00','miniapp','pending',NULL,NULL),
(10,'personal','把酒话东风','13800138000',NULL,6,1,'一袋大米',1,100.00,'2026-11-18 12:00:00','miniapp','pending',NULL,NULL),
(11,'personal','李某某','13800138102',NULL,2,2,'牛奶',5,150.00,'2026-11-05 10:00:00','admin','approved',1,'2026-11-06 09:00:00'),
(12,'enterprise','青岛建筑材料有限公司','13905320001',1,NULL,1,'体检设备',2,5000.00,'2026-11-04 14:00:00','admin','approved',1,'2026-11-05 09:00:00'),
(13,'personal','张某某','13800138103',NULL,3,NULL,'保暖用品',8,400.00,'2026-11-03 09:00:00','miniapp','approved',1,'2026-11-04 09:00:00'),
(14,'public','社会爱心人士','13700000001',NULL,NULL,2,'图书',100,2000.00,'2026-11-02 10:00:00','admin','approved',1,'2026-11-03 09:00:00'),
(15,'personal','刘某某','13800138104',NULL,4,3,'大米',3,150.00,'2026-10-30 11:00:00','miniapp','pending',NULL,NULL),
(16,'enterprise','青岛保温有限公司','13905320002',2,NULL,NULL,'爱心款',1,10000.00,'2026-10-28 15:00:00','admin','approved',1,'2026-10-29 09:00:00'),
(17,'personal','陈某某','13800138105',NULL,5,4,'棉鞋',12,600.00,'2026-10-25 09:00:00','admin','approved',1,'2026-10-26 09:00:00'),
(18,'personal','王某某','13800138101',NULL,1,1,'被子',5,500.00,'2026-10-20 10:00:00','miniapp','rejected',1,'2026-10-21 09:00:00'),
(19,'personal','李某某','13800138102',NULL,2,2,'水果',8,240.00,'2026-10-18 16:00:00','admin','approved',1,'2026-10-19 09:00:00'),
(20,'enterprise','青岛绿色建材科技有限公司','13905320003',3,NULL,3,'助老金',1,6000.00,'2026-10-15 10:00:00','admin','approved',1,'2026-10-16 09:00:00'),
(21,'personal','张某某','13800138103',NULL,3,NULL,'鸡蛋',20,400.00,'2026-10-12 09:00:00','miniapp','pending',NULL,NULL),
(22,'personal','把酒话东风','13800138000',NULL,6,1,'大米',2,200.00,'2026-10-10 11:00:00','miniapp','approved',1,'2026-10-11 09:00:00'),
(23,'public','社会爱心人士','13700000002',NULL,NULL,4,'御寒衣物',50,3000.00,'2026-10-08 14:00:00','admin','approved',1,'2026-10-09 09:00:00'),
(24,'personal','刘某某','13800138104',NULL,4,2,'食用油',6,300.00,'2026-10-05 10:00:00','admin','approved',1,'2026-10-06 09:00:00'),
(25,'enterprise','青岛建筑材料有限公司','13905320001',1,NULL,NULL,'爱心捐款',1,20000.00,'2026-10-01 09:00:00','admin','approved',1,'2026-10-02 09:00:00'),
(26,'personal','陈某某','13800138105',NULL,5,3,'图书',30,900.00,'2026-09-28 11:00:00','miniapp','pending',NULL,NULL),
(27,'personal','王某某','13800138101',NULL,1,1,'米面油',4,320.00,'2026-09-25 09:00:00','admin','approved',1,'2026-09-26 09:00:00'),
(28,'personal','李某某','13800138102',NULL,2,4,'棉被',3,450.00,'2026-09-20 15:00:00','miniapp','approved',1,'2026-09-21 09:00:00'),
(29,'enterprise','青岛保温有限公司','13905320002',2,NULL,2,'保温用品',40,5600.00,'2026-09-15 10:00:00','admin','approved',1,'2026-09-16 09:00:00'),
(30,'personal','张某某','13800138103',NULL,3,1,'水果礼盒',10,500.00,'2026-09-10 12:00:00','admin','approved',1,'2026-09-11 09:00:00');
ALTER TABLE `donation` AUTO_INCREMENT = 100;

-- 资讯种子数据
INSERT INTO `article` (`id`,`title`,`cover`,`summary`,`content`,`author`,`source_type`,`mp_url`,`status`,`publish_at`,`is_top`,`view_count`) VALUES
(1,'一念之善助老项目暖心启航',NULL,'青岛社区助老公益项目正式启动，志愿者与爱心企业携手为独居老人送去温暖。','<p>一念之善公益助老项目日前在青岛市南区正式启动。本项目聚焦独居、空巢老人的日常生活需求，通过志愿活动、助餐服务、爱心捐赠等多种形式，让每一位老人都能感受到社会的关爱。</p><p>启动仪式上，多家爱心企业代表与志愿者共同见证了这一温暖时刻。</p>','一念之善运营','original',NULL,'published','2026-11-10 09:00:00',1,1280),
(2,'冬日送温暖：志愿者为老人送去御寒物资',NULL,'寒潮来袭，志愿者们走访多个社区，为老人送去棉被、保暖衣物等物资。','<p>近日气温骤降，一念之善组织志愿者开展"冬日送温暖"专项行动，走访了市南区、市北区多个社区，为20余位独居老人送去棉被、保暖内衣等御寒物资。</p>','李志愿者','original',NULL,'published','2026-11-12 14:30:00',0,856),
(3,'爱心企业携手一念之善共建助餐点',NULL,'三家爱心企业联合捐资，社区助餐点正式投入运营。','<p>在爱心企业的大力支持下，一念之善社区助餐点正式投入运营。助餐点为社区老人提供经济实惠、营养均衡的午餐，切实解决老人"吃饭难"问题。</p>','运营部','wechat_mp','https://mp.weixin.qq.com/s/example-article-001','published','2026-11-15 10:00:00',0,642),
(4,'志愿者服务时长评定标准说明',NULL,'明确志愿服务时长与星级评定标准，让每一份善意都有据可查。','<p>为规范志愿服务管理，一念之善建立了完整的服务时长记录与星级评定体系。志愿者参与活动后，由管理员核销到场情况并补录服务时长，系统据此实时计算星级。</p>','一念之善运营','original',NULL,'published','2026-11-08 16:00:00',0,2103),
(5,'感恩有你：11月优秀志愿者名单公示',NULL,'11月共有15位志愿者表现突出，特此公示表彰。','<p>11月，一念之善平台涌现出一大批优秀志愿者。他们积极参与社区清洁、陪伴老人、物资配送等各类公益活动，用实际行动诠释了奉献精神。</p>','运营部','original',NULL,'draft',NULL,0,0);
ALTER TABLE `article` AUTO_INCREMENT = 100;

-- ============================================================
-- 种子数据完成
-- 默认账号: admin / operator / auditor / viewer / staff  密码均 123456
-- ============================================================
