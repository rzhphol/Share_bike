package com.beson.controller;

import com.beson.result.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class DashboardController {
    @Autowired private JdbcTemplate jdbc;

    @GetMapping("/dashboard")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Result<Map<String,Object>> dashboard() {
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("totalBikes", jdbc.queryForObject("SELECT count(*) FROM bikes", Long.class));
        data.put("unassignedBikes", jdbc.queryForObject("SELECT count(*) FROM bikes b LEFT JOIN regions r ON r.id=b.regionid WHERE r.id IS NULL", Long.class));
        data.put("regions", jdbc.queryForList("SELECT r.id,r.rno,r.name,r.capacity,count(b.id) AS exist," +
                "encode(ST_AsEWKB(r.geometry),'hex') AS geometry FROM regions r LEFT JOIN bikes b ON b.regionid=r.id " +
                "GROUP BY r.id ORDER BY r.id"));
        return Result.success(data);
    }
}
