package com.beson.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ShortestPathService {
    static class Node {
        long id; double lon,lat;
        List<Edge> edges=new ArrayList<>();
        Set<Long> neighbors=new HashSet<>();
        Node(long id,double lon,double lat){this.id=id;this.lon=lon;this.lat=lat;}
    }
    static class Edge {long to;double meters;Edge(long to,double meters){this.to=to;this.meters=meters;}}
    static class Entry {long id;double meters;Entry(long id,double meters){this.id=id;this.meters=meters;}}
    private final Map<Long,Node> nodes=new HashMap<>();
    private Set<Long> connected=Collections.emptySet();
    private final Map<String,Map<String,Object>> cache=new ConcurrentHashMap<>();
    private static final Set<String> ROADS=new HashSet<>(Arrays.asList("primary","primary_link","secondary","secondary_link","tertiary","tertiary_link","unclassified","residential","living_street","service","cycleway","track","path","road"));
    static boolean allowed(JsonNode tags){
        String bicycle=tags.path("bicycle").asText();
        if(Arrays.asList("no","private","dismount","use_sidepath").contains(bicycle))return false;
        if(tags.path("motorroad").asText().equals("yes"))return false;
        boolean explicit=Arrays.asList("yes","designated","permissive","official").contains(bicycle);
        String highway=tags.path("highway").asText();
        if(!ROADS.contains(highway)&&!(explicit&&Arrays.asList("footway","pedestrian").contains(highway)))return false;
        for(String key:Arrays.asList("access","vehicle"))if(Arrays.asList("no","private").contains(tags.path(key).asText())&&!explicit)return false;
        return true;
    }
    @PostConstruct
    public void initialize() throws Exception {
        JsonNode elements=new ObjectMapper().readTree(Path.of("data/routing/kunming-roads.json").toFile()).path("elements");
        for(JsonNode e:elements)if(e.path("type").asText().equals("node"))nodes.put(e.path("id").asLong(),new Node(e.path("id").asLong(),e.path("lon").asDouble(),e.path("lat").asDouble()));
        for(JsonNode way:elements){
            if(!way.path("type").asText().equals("way")||!allowed(way.path("tags")))continue;
            JsonNode tags=way.path("tags"),refs=way.path("nodes");
            String direction=tags.path("oneway:bicycle").asText(tags.path("oneway").asText());
            if(direction.isEmpty()&&tags.path("junction").asText().equals("roundabout"))direction="yes";
            boolean forward=!direction.equals("-1"),reverse=!Arrays.asList("yes","1","true").contains(direction);
            for(String key:Arrays.asList("cycleway","cycleway:left","cycleway:right"))if(tags.path(key).asText().startsWith("opposite"))reverse=true;
            for(int i=1;i<refs.size();i++){
                Node a=nodes.get(refs.get(i-1).asLong()),b=nodes.get(refs.get(i).asLong());if(a==null||b==null)continue;
                double d=meters(a.lon,a.lat,b.lon,b.lat);if(d<=0)continue;
                if(forward)a.edges.add(new Edge(b.id,d));if(reverse)b.edges.add(new Edge(a.id,d));
                a.neighbors.add(b.id);b.neighbors.add(a.id);
            }
        }
        Set<Long> seen=new HashSet<>();
        for(Node node:nodes.values()){
            if(node.neighbors.isEmpty()||seen.contains(node.id))continue;
            Set<Long> component=new HashSet<>();ArrayDeque<Long> queue=new ArrayDeque<>();queue.add(node.id);seen.add(node.id);
            while(!queue.isEmpty()){long id=queue.remove();component.add(id);for(long to:nodes.get(id).neighbors)if(seen.add(to))queue.add(to);}
            if(component.size()>connected.size())connected=component;
        }
        if(connected.size()<100)throw new IllegalStateException("Road network is empty");
    }
    public Map<String,Object> route(double sx,double sy,double ex,double ey){
        String key=sx+","+sy+","+ex+","+ey;
        return cache.computeIfAbsent(key,k->calculate(sx,sy,ex,ey));
    }
    private Map<String,Object> calculate(double sx,double sy,double ex,double ey){
        Map<String,Object> result=new LinkedHashMap<>();
        Node start=nearest(sx,sy),end=nearest(ex,ey);
        if(start==null||end==null){result.put("status","outside_network");return result;}
        PriorityQueue<Entry> queue=new PriorityQueue<>(Comparator.comparingDouble(e->e.meters));
        Map<Long,Double> distance=new HashMap<>();Map<Long,Long> previous=new HashMap<>();
        distance.put(start.id,0d);queue.add(new Entry(start.id,0));
        while(!queue.isEmpty()){
            Entry entry=queue.remove();if(entry.meters>distance.getOrDefault(entry.id,Double.POSITIVE_INFINITY))continue;
            if(entry.id==end.id)break;
            for(Edge edge:nodes.get(entry.id).edges){double candidate=entry.meters+edge.meters;if(candidate<distance.getOrDefault(edge.to,Double.POSITIVE_INFINITY)){distance.put(edge.to,candidate);previous.put(edge.to,entry.id);queue.add(new Entry(edge.to,candidate));}}
        }
        if(!distance.containsKey(end.id)){result.put("status","unreachable");return result;}
        List<double[]> coordinates=new ArrayList<>();long id=end.id;
        while(true){Node n=nodes.get(id);coordinates.add(new double[]{n.lon,n.lat});if(id==start.id)break;id=previous.get(id);}
        Collections.reverse(coordinates);
        result.put("status","ok");result.put("coordinates",coordinates);result.put("distance",distance.get(end.id));
        result.put("startSnapDistance",meters(sx,sy,start.lon,start.lat));result.put("endSnapDistance",meters(ex,ey,end.lon,end.lat));
        result.put("algorithm","Dijkstra / distance");result.put("networkNodes",connected.size());
        return result;
    }
    private Node nearest(double lon,double lat){
        if(!Double.isFinite(lon)||!Double.isFinite(lat))return null;
        double best=300;Node nearest=null;
        for(long id:connected){Node n=nodes.get(id);double d=meters(lon,lat,n.lon,n.lat);if(d<best){best=d;nearest=n;}}
        return nearest;
    }
    static double meters(double x1,double y1,double x2,double y2){double a=Math.pow(Math.sin(Math.toRadians(y2-y1)/2),2)+Math.cos(Math.toRadians(y1))*Math.cos(Math.toRadians(y2))*Math.pow(Math.sin(Math.toRadians(x2-x1)/2),2);return 6371008.8*2*Math.atan2(Math.sqrt(a),Math.sqrt(Math.max(0,1-a)));}
}
