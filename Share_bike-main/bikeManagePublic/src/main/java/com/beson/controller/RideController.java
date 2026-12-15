package com.beson.controller;

import com.beson.result.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import com.beson.service.ShortestPathService;

@RestController
public class RideController {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ShortestPathService routing;
    @GetMapping("/rides/routes")
    public Result<List<Map<String,Object>>> routes() {
        List<Map<String,Object>> results = new ArrayList<>();
        for(Map<String,Object> ride : jdbc.queryForList("SELECT user_id,com_id,to_char(start_time,'YYYY-MM-DD HH24:MI:SS') AS start_time,start_lng,start_lat,end_lng,end_lat FROM ride_orders ORDER BY start_time,user_id,com_id")) {
            Map<String,Object> route=new LinkedHashMap<>(routing.route(((Number)ride.get("start_lng")).doubleValue(),((Number)ride.get("start_lat")).doubleValue(),((Number)ride.get("end_lng")).doubleValue(),((Number)ride.get("end_lat")).doubleValue()));
            route.put("USER_ID",ride.get("user_id"));route.put("COM_ID",ride.get("com_id"));route.put("START_TIME",ride.get("start_time"));results.add(route);
        }
        return Result.success(results);
    }
    @GetMapping("/rides")
    public Result<List<Map<String,Object>>> rides() {
        return Result.success(jdbc.queryForList("SELECT user_id AS \"USER_ID\",com_id AS \"COM_ID\", " +
          "to_char(start_time,'YYYY-MM-DD HH24:MI:SS') AS \"START_TIME\",start_lng AS \"START_LNG\",start_lat AS \"START_LAT\", " +
          "to_char(end_time,'YYYY-MM-DD HH24:MI:SS') AS \"END_TIME\",end_lng AS \"END_LNG\",end_lat AS \"END_LAT\" " +
          "FROM ride_orders ORDER BY start_time,user_id,com_id"));
    }
}
