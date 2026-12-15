# 昆明演示路网

来源：OpenStreetMap contributors，ODbL。通过 https://overpass.private.coffee/api/interpreter 获取。

查询：`[out:json][timeout:60];way[highway](24.995,102.655,25.095,102.78);(._;>;);out body;`

文件 `kunming-roads.json` 包含道路 way 及对应 node。Java 后端启动时读取此文件，之后路径计算不依赖外部服务。请保留该文件；扩展到其他区域时需要重新获取范围更大的路网。

计算方法：以道路相邻节点之间的球面距离（米）作为边权，按 bicycle/access/vehicle/oneway 等标签过滤和建立有向图，Dijkstra 求最短路。去掉机动车专用道路、禁骑道路和不适用的步行道路，支持自行车单行例外；只使用最大连通路网。

模拟起终点不一定恰好在道路上，先匹配 300 米内最近的路网节点。返回的路线连接这些节点，详情显示原坐标与匹配节点的偏移。没有可用路径时只显示起终点，不回退为直线。

最短的含义为：当前下载范围、上述骑行通行规则及匹配节点之间的道路长度最小。没有纳入实时封路、节点障碍、完整转向限制关系、坡度和信号灯。规划路线用于演示，不能视为真实骑行轨迹或完整导航服务。

API：`GET /rides/routes`，按 USER_ID、COM_ID、START_TIME 对应原始八字段记录。新增的路线坐标、长度及偏移距离为规划结果，不改变 CSV 原始字段。
