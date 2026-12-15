package com.beson.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.locationtech.jts.geom.Geometry;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bike {
    private Long id;
    private String bno;
    private Long regionid;
    private String location;
    private String regionName;
    private Double distance;
}
