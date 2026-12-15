# 昆明市共享单车骑行分析

Vue 3、OpenLayers、Spring Boot 和 PostGIS 实现的 WebGIS 演示项目。包含 16 条虚构的昆明骑行订单，支持起终点查看、道路最短路径、出发热力图、骑行时长及企业订单统计。

## 功能

- 展示 USER_ID、COM_ID、START_TIME、START_LNG、START_LAT、END_TIME、END_LNG、END_LAT 八个原始字段，可下载 CSV。
- 使用本地 OpenStreetMap 路网和 Dijkstra 按道路长度求最短路径，处理部分骑行通行及单行标签。
- 展示骑行时长、按小时出发量、企业占比和选中记录详情。
- 天地图底图与中文标注；未配置 Key 或连接失败时使用 OpenStreetMap。
- 保留原项目的区域管理、单车查询等源码。

全部订单均为模拟数据。规划路线是附近路网节点之间的推算路线，不能视为真实 GPS 轨迹；路网范围、节点匹配与限制见 [路网说明](data/routing/README.md)。

## 目录

```text
Share_bike-main/bikeManagePublic-frontend/  Vue 前端
Share_bike-main/bikeManagePublic/           Java 后端
Share_bike-main/db/db.sql                  数据库结构
data/rides-demo.csv                       16 条八字段模拟订单
data/seed-rides.sql                       安全的演示订单初始化脚本
data/routing/kunming-roads.json            本地最短路径所用路网
```

## 本地运行

需要 Java 11、Maven、Node.js（建议 20.19+ 或 22.12+）、PostgreSQL 和 PostGIS。运行环境和数据库文件不随仓库上传。

1. 创建数据库 `bike`，执行 `Share_bike-main/db/db.sql`，再执行 `data/seed-rides.sql`。数据库用户需要创建 PostGIS 扩展的权限。
2. 在仓库根目录的 PowerShell 中设置后端配置：

   ```powershell
   $env:DB_URL='jdbc:postgresql://localhost:5432/bike'
   $env:DB_USERNAME='postgres'
   $env:DB_PASSWORD='你的数据库密码'
   mvn -f Share_bike-main/bikeManagePublic/pom.xml package -DskipTests
   java -jar Share_bike-main/bikeManagePublic/target/bikeManagePublic-0.0.1-SNAPSHOT.jar
   ```

   Java 必须在仓库根目录启动，以读取 `data/routing/kunming-roads.json`。

3. 在另一个终端运行前端：

   ```powershell
   cd Share_bike-main/bikeManagePublic-frontend
   npm ci
   Copy-Item .env.example .env.local
   # 若使用天地图，在 .env.local 中填写自己的 VITE_TIANDITU_KEY。
   npm run dev
   ```

4. 打开 http://localhost:5173 。未配置天地图 Key 时，备用地图仍需要网络。

前端生产构建命令为 `npm run build`。合并部署时，将 dist 内容及 `data/rides-demo.csv` 分别复制到后端 `src/main/resources/static/` 和 `static/data/`，再重新打包后端。

根目录的 `start.cmd`、`stop.cmd`、`build.ps1` 是原 Windows 本地便携部署的辅助脚本，依赖未上传的 `.runtime/`；全新下载请按上面的步骤配置。历史本机部署记录见 [部署说明](部署说明.md)。

## 数据与来源

- 原项目：[songguo1/Share_bike](https://github.com/songguo1/Share_bike)，原许可证为 MIT；保留原作者版权声明。
- 昆明行政区边界：阿里云 DataV GeoJSON，见数据说明。
- 道路数据及备用底图：© OpenStreetMap contributors，遵循 ODbL；详见 [路网说明](data/routing/README.md)。代码许可证不改变第三方数据的许可。
- 模拟 CSV：[数据说明](data/README.md)。不包含真实用户或真实企业记录。

数据库密码、天地图 Key、本地数据库、日志、备份及构建产物均不纳入 Git。
