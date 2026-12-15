package com.beson.controller;

import com.beson.model.Bike;
import com.beson.result.Result;
import com.beson.service.BikeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.beson.mapper.BikeMapper;
import java.util.Map;
import java.util.LinkedHashMap;

import java.util.List;

@RestController
@RequestMapping("/bikes")
public class BikeController {

    @Autowired
    private BikeService bikeService;
    @Autowired
    private BikeMapper bikeMapper;

    @GetMapping("/nearby")
    public Result<Map<String,Object>> nearby(@RequestParam double lon, @RequestParam double lat,
                                              @RequestParam(defaultValue="500") double radius) {
        if (!Double.isFinite(lon) || !Double.isFinite(lat) || !Double.isFinite(radius)
                || lon < -180 || lon > 180 || lat < -90 || lat > 90 || radius < 1 || radius > 5000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid coordinates or radius (1-5000 metres)");
        }
        List<Bike> bikes = bikeMapper.selectNearby(lon,lat,radius);
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("truncated",bikes.size()>200);
        data.put("bikes",bikes.subList(0,Math.min(200,bikes.size())));
        data.put("radius",radius);
        return Result.success(data);
    }

    @GetMapping
    public Result<List<Bike>> getAllBikes() {
        return Result.success(bikeService.getAllBikes());
    }

}
