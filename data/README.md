# 模拟骑行数据说明

rides-demo.csv 共 16 条记录，严格采用 USER_ID、COM_ID、START_TIME、START_LNG、START_LAT、END_TIME、END_LNG、END_LAT 八个字段。

所有内容均为手工编造的演示数据，不代表真实用户、企业或骑行。USER_ID 为虚构用户编号，COM_A / COM_B / COM_C 为虚构企业编号。同一用户可以有多次骑行。日期为 2026-12-14，时间按北京时间理解，经纬度按 EPSG:4326 使用，点位位于昆明主城区。

已导入数据库 ride_orders 表。原 bikes 表的 140 条记录已删除，原有区域定义保留，存量已清零。删除前数据库备份位于 logs/before-replace-with-rides.backup。

新首页展示骑行记录数、去重用户数、平均时长、平均起终点直线距离、按小时出发量、时长分布、企业占比，以及地图起终点连线和出发热力图。可以查看全部八个字段并下载 CSV。

起终点连线不是实际行驶轨迹，直线距离不等于骑行里程。当前数据没有车辆 ID、车辆状态或开关锁事件。

ride-orders-schema.sql 仅创建表结构。deploy/replace-with-rides.sql 为本次一次性替换脚本，其中会清空 bikes 表，请勿当作日常导入脚本运行。
