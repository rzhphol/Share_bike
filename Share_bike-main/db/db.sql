-- 启用PostGIS扩展
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 区域表
CREATE TABLE regions (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,           -- 区域名称
    rno VARCHAR(50) UNIQUE NOT NULL,      -- 区域编号
    capacity INTEGER NOT NULL,            -- 区域单车容量
    exist INTEGER DEFAULT 0,              -- 当前存量
    geometry GEOMETRY(Polygon, 4326) NOT NULL  -- 地理边界
);

-- 单车表
CREATE TABLE bikes (
    id BIGSERIAL PRIMARY KEY,
    bno VARCHAR(50) UNIQUE NOT NULL,      -- 单车编号
    regionid BIGINT,                      -- 区域ID（逻辑外键）
    location GEOMETRY(Point, 4326) NOT NULL -- 当前位置
);

-- 区域空间索引
CREATE INDEX idx_regions_geometry ON regions USING GIST(geometry);

-- 单车位置索引
CREATE INDEX idx_bikes_location ON bikes USING GIST(location);
CREATE INDEX IF NOT EXISTS idx_bikes_location_geography ON bikes USING GIST((location::geography));

-- 单车区域索引
CREATE INDEX idx_bikes_regionid ON bikes(regionid);

-- 地点标识表
CREATE TABLE locations (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(255) NOT NULL,
    lon DOUBLE PRECISION NOT NULL,
    lat DOUBLE PRECISION NOT NULL
);

CREATE TABLE IF NOT EXISTS ride_orders (
 user_id VARCHAR(64) NOT NULL, com_id VARCHAR(64) NOT NULL,
 start_time TIMESTAMP NOT NULL,start_lng DOUBLE PRECISION NOT NULL,start_lat DOUBLE PRECISION NOT NULL,
 end_time TIMESTAMP NOT NULL,end_lng DOUBLE PRECISION NOT NULL,end_lat DOUBLE PRECISION NOT NULL,
 PRIMARY KEY(user_id,com_id,start_time),CHECK(end_time>start_time),
 CHECK(start_lng BETWEEN -180 AND 180 AND end_lng BETWEEN -180 AND 180),
 CHECK(start_lat BETWEEN -90 AND 90 AND end_lat BETWEEN -90 AND 90)
);
