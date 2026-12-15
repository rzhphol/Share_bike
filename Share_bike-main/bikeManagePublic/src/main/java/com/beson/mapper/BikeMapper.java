package com.beson.mapper;

import com.beson.model.Bike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BikeMapper {

    void insertBatch(List<Bike> bikes);

    @Select("SELECT b.id,b.bno,b.regionid,ST_AsGeoJSON(b.location) AS location,r.name AS regionName FROM bikes b LEFT JOIN regions r ON r.id=b.regionid ORDER BY b.id")
    List<Bike> selectAll();

    @Select("SELECT b.id,b.bno,b.regionid,ST_AsGeoJSON(b.location) AS location,r.name AS regionName, " +
            "ST_Distance(b.location::geography,ST_SetSRID(ST_MakePoint(#{lon},#{lat}),4326)::geography) AS distance " +
            "FROM bikes b LEFT JOIN regions r ON r.id=b.regionid " +
            "WHERE ST_DWithin(b.location::geography,ST_SetSRID(ST_MakePoint(#{lon},#{lat}),4326)::geography,#{radius}) " +
            "ORDER BY distance,b.id LIMIT 201")
    List<Bike> selectNearby(@Param("lon") double lon,@Param("lat") double lat,@Param("radius") double radius);
}
