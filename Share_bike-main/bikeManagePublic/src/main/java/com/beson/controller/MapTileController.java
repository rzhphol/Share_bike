package com.beson.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

@RestController
public class MapTileController {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final Path cache = Path.of(".runtime", "tile-cache");

    @GetMapping("/tiles/osm/{z}/{x}/{y}.png")
    public ResponseEntity<byte[]> tile(@PathVariable int z, @PathVariable int x, @PathVariable int y) {
        long limit = 1L << z;
        if (z < 0 || z > 17 || x < 0 || y < 0 || x >= limit || y >= limit)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid tile coordinate");
        Path file = cache.resolve(String.valueOf(z)).resolve(String.valueOf(x)).resolve(y + ".png");
        try {
            if (Files.exists(file) && Files.getLastModifiedTime(file).toInstant().isAfter(Instant.now().minus(Duration.ofDays(7))))
                return png(Files.readAllBytes(file));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://tile.openstreetmap.org/"+z+"/"+x+"/"+y+".png"))
                    .timeout(Duration.ofSeconds(12)).header("User-Agent", "ShareBike-Kunming-Demo/1.0 (local educational dashboard)").GET().build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200 || response.body().length < 500)
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Map tile service unavailable");
            Files.createDirectories(file.getParent());
            Files.write(file, response.body());
            return png(response.body());
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) {
            try { if (Files.exists(file)) return png(Files.readAllBytes(file)); } catch (Exception ignored) { }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Map tile service unavailable", e);
        }
    }

    private ResponseEntity<byte[]> png(byte[] bytes) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS)).body(bytes);
    }
}
