<template>
  <div id="map"></div>
  <PopupMenu />
</template>

<script setup>
import { onMounted, ref, watch } from "vue";
import { Map, View } from "ol";
import PopupMenu from "./PopupMenu.vue";
import Kunming from "@/assets/data/kunming.json";
import VectorSource from "ol/source/Vector";
import VectorLayer from "ol/layer/Vector";
import { Draw } from "ol/interaction";
import { Fill, Stroke, Style, Circle, Icon } from "ol/style";
import GeoJSON from "ol/format/GeoJSON";
import { transform } from "ol/proj";
import { Tile } from "ol/layer";
import OSM from "ol/source/OSM";
import XYZ from "ol/source/XYZ";
import { useMapStore } from "@/stores/mapStore";
import { useContentStore } from "@/stores/contentStore";
import Overlay from "ol/Overlay";
import { useMapMarkers } from "@/hooks/useMapMarkers";


const draw = ref(null);


// 地图store
const mapStore = useMapStore();
const contentStore = useContentStore();
// 弹出框
const popup = ref(null);
// 矢量图层
const vectorSource = mapStore.vectorSource;

const mapMarkers = useMapMarkers();

onMounted(() => {
  initMap();
  addPopup();
  mapMarkers.fetchMarkers();
});

// 昆明行政区图层
const cityBoundaryLayer = ref(null);

// 绘制矢量图层
const Drawvector = new VectorLayer({
  source: vectorSource,
  style: new Style({
    fill: new Fill({
      color: "rgba(255, 255, 255, 0.5)",
    }),
    stroke: new Stroke({
      color: "#ffcc33",
      width: 2,
    }),
    image: new Circle({
      radius: 7,
      fill: new Fill({
        color: "#ffcc33",
      }),
    }),
  }),
});

// 初始化地图
const initMap = () => {
  const view = new View({
    center: transform([102.7123, 25.0406], "EPSG:4326", "EPSG:3857"),
    zoom: 13,
  });
  const key = import.meta.env.VITE_TIANDITU_KEY || '';
  const streetSource = new XYZ({
    url: `https://t{1-7}.tianditu.gov.cn/DataServer?T=vec_c&x={x}&y={y}&l={z}&tk=${key}`,
    projection: 'EPSG:4326', crossOrigin: 'anonymous',
  });
  const labelSource = new XYZ({
    url: `https://t{1-7}.tianditu.gov.cn/DataServer?T=cva_c&x={x}&y={y}&l={z}&tk=${key}`,
    projection: 'EPSG:4326', crossOrigin: 'anonymous',
  });
  const streetLayer = new Tile({className:'base-map-street',source:streetSource,visible:!!key});
  const labelLayer = new Tile({className:'base-map-label',source:labelSource,visible:!!key});
  const fallbackMap = new Tile({className:'fallback-map',source:new OSM({url:`${import.meta.env.VITE_API_URL}/tiles/osm/{z}/{x}/{y}.png`}),visible:!key});
  let streetLoaded = false;
  streetSource.on('tileloadend', () => { streetLoaded = true; });
  window.setTimeout(() => {
    if (!streetLoaded) {
      streetLayer.setVisible(false);
      labelLayer.setVisible(false);
      fallbackMap.setVisible(true);
    }
  }, 8000);
  // 创建地图实例
  mapStore.map = new Map({
    target: "map",
    layers: [streetLayer, labelLayer, fallbackMap, Drawvector],
    view,
  });

  //添加矢量图层
  cityBoundaryLayer.value = new VectorLayer({
    style: new Style({stroke: new Stroke({color:'rgba(76,145,186,0.45)',width:1}),fill:new Fill({color:'rgba(18,52,70,0.04)'})}),
    source: new VectorSource({
      features: new GeoJSON().readFeatures(Kunming, {
        dataProjection: "EPSG:4326",
        featureProjection: "EPSG:3857",
      }),
    }),
  });

  mapStore.map.addLayer(cityBoundaryLayer.value);
  
};

// 添加绘制交互
const addDrawInteraction = (drawType) => {
  if (draw.value) {
    mapStore.map.removeInteraction(draw.value);
  }

  let geometryType;
  switch (drawType) {
    case "drawPoint":
      geometryType = "Point";
      break;
    case "drawLine":
      geometryType = "LineString";
      break;
    case "drawPolygon":
      geometryType = "Polygon";
      break;
    default:
      return;
  }

  draw.value = new Draw({
    source: vectorSource,
    type: geometryType,
  });

  mapStore.map.addInteraction(draw.value);

};

// 修改 watch 函数
watch(
  () => mapStore.currentDrawType,
  (newType) => {
    addDrawInteraction(newType);
  }
);


// 添加高亮样式
const highlightStyle = new Style({
  stroke: new Stroke({
    color: "red",
    width: 3,
  }),
  fill: new Fill({
    color: "rgba(255,0,0,0.1)",
  }),
});

// 在 addPopup 函数中修改点击事件处理
const addPopup = () => {
  const container = document.getElementById("popup");
  const content = document.getElementById("popup-content");
  const closer = document.getElementById("popup-closer");

  closer.onclick = () => {
    popup.value.setPosition(undefined);
  };

  popup.value = new Overlay({
    element: container,
    autoPan: true,
    autoPanAnimation: {
      duration: 250,
    },
  });

  mapStore.map.addOverlay(popup.value);

  let highlightedFeature = null;

  mapStore.map.on("click", (evt) => {
    if (contentStore.isNearbyVisible || mapStore.currentDrawType || contentStore.isRegionDialogVisible || mapStore.map.forEachFeatureAtPixel(evt.pixel, feature => feature.get('bike') || Number.isInteger(feature.get('index')), {hitTolerance:6})) {
      popup.value.setPosition(undefined);
      return;
    }
    const feature = mapStore.map.forEachFeatureAtPixel(
      evt.pixel,
      (feature, layer) => {
        // 仅响应昆明行政区图层
        if (layer === cityBoundaryLayer.value && !mapStore.currentDrawType) {
          return feature;
        }
      }
    );

    // 重置之前高亮的要素样式
    if (highlightedFeature) {
      highlightedFeature.setStyle(undefined);
      highlightedFeature = null;
    }

    if (feature) {
      const coordinates = evt.coordinate;
      feature.setStyle(highlightStyle);
      highlightedFeature = feature;

      const title = document.createElement("h3");
      title.textContent = "昆明市";
      const description = document.createElement("p");
      description.textContent = "云南省省会，别称“春城”。";
      const district = document.createElement("p");
      district.textContent = `行政区：${feature.get("name") || "昆明市"}`;
      content.replaceChildren(title, description, district);
      popup.value.setPosition(coordinates);
    } else {
      popup.value.setPosition(undefined);
    }
  });
};
</script>

<style lang="scss" scoped>
#map {
  width: 100%;
  height: 100%;
}
</style>
