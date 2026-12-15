<template>
  <div class="explorer-content">
  <button class="explorer-toggle" @click="content.isNearbyVisible = !content.isNearbyVisible">{{ content.isNearbyVisible ? '退出附近查询' : '⌖ 附近单车查询' }}</button>
  <section v-if="content.isNearbyVisible" class="nearby-panel" aria-label="附近单车查询">
    <div class="panel-title"><strong>附近单车查询</strong></div>
    <p>在地图上点击一个位置，按距离查找周边单车。</p>
    <label>搜索范围 <el-select v-model="radius" style="width: 150px" aria-label="搜索范围">
      <el-option v-for="r in [500,1000,2000,5000]" :key="r" :label="r < 1000 ? `${r} 米` : `${r/1000} 公里`" :value="r" />
    </el-select></label>
    <p v-if="center" class="coordinates">查询中心：{{ center[0].toFixed(5) }}，{{ center[1].toFixed(5) }}</p>
    <p v-if="loading" role="status">正在查找…</p>
    <p v-else-if="error" role="alert" class="error">{{ error }}</p>
    <p v-else-if="searched" role="status">{{ truncated ? '显示最近的 200 辆，缩小范围可查看更多' : `范围内找到 ${bikes.length} 辆单车` }}</p>
    <div class="bike-results">
      <button v-for="bike in bikes" :key="bike.id" class="bike-result" @click="locate(bike)">
        <strong>单车 #{{ bike.id }} · {{ Math.round(bike.distance) }} 米</strong>
        <span>{{ bike.regionName || '未分配区域' }}</span>
      </button>
    </div>
    <small>当前为模拟车辆数据；距离为直线距离。</small>
  </section>
  <section v-if="selected" class="bike-details" aria-label="单车信息">
    <div class="panel-title"><strong>单车信息 #{{ selected.id }}</strong><el-button text @click="selected = null">关闭</el-button></div>
    <dl><dt>编号</dt><dd>{{ selected.bno }}</dd><dt>所属区域</dt><dd>{{ selected.regionName || '未分配区域' }}</dd>
      <dt>经纬度</dt><dd>{{ coordinates(selected).map(n => n.toFixed(6)).join('，') }}</dd>
      <template v-if="selected.distance != null"><dt>距查询中心</dt><dd>{{ Math.round(selected.distance) }} 米</dd></template>
      <dt>数据类型</dt><dd>模拟静态点位</dd>
    </dl>
  </section>
  <div v-else class="details-empty"><span>◎</span><strong>等待选择单车</strong><p>点击地图上的单车点位，或查询附近单车，查看车辆详细信息。</p></div>
  </div>
</template>

<script setup>
import { ref, watch, onBeforeUnmount } from 'vue';
import axios from 'axios';
import { Feature } from 'ol';
import { Point } from 'ol/geom';
import { circular } from 'ol/geom/Polygon';
import VectorLayer from 'ol/layer/Vector';
import VectorSource from 'ol/source/Vector';
import { fromLonLat, toLonLat } from 'ol/proj';
import { Style, Fill, Stroke, Circle as CircleStyle } from 'ol/style';
import { useMapStore } from '@/stores/mapStore';
import { useContentStore } from '@/stores/contentStore';

const store = useMapStore(), content = useContentStore();
const radius = ref(500), center = ref(null), bikes = ref([]), selected = ref(null);
const loading = ref(false), searched = ref(false), error = ref(''), truncated = ref(false);
const source = new VectorSource();
const layer = new VectorLayer({ source, zIndex: 30, style: feature => new Style({
  fill: new Fill({color:'rgba(37,99,235,0.08)'}), stroke: new Stroke({color:'#2563eb',width:2,lineDash:feature.get('bike') ? undefined : [6,6]}),
  image: new CircleStyle({radius:7,fill:new Fill({color:feature.get('bike') ? '#2563eb' : '#f97316'}),stroke:new Stroke({color:'#fff',width:2})})
}) });
let map, controller, requestId = 0;
const coordinates = bike => JSON.parse(bike.location).coordinates;
function drawResults() {
  source.clear();
  if (!center.value) return;
  source.addFeature(new Feature({geometry:circular(center.value,radius.value,96).transform('EPSG:4326','EPSG:3857')}));
  source.addFeature(new Feature({geometry:new Point(fromLonLat(center.value))}));
  source.addFeatures(bikes.value.map(bike => new Feature({geometry:new Point(fromLonLat(coordinates(bike))),bike})));
}
async function search() {
  if (!center.value || !content.isNearbyVisible) return;
  controller?.abort(); controller = new AbortController();
  const id = ++requestId;
  loading.value = true; searched.value = false; error.value = ''; bikes.value = []; selected.value = null;
  drawResults();
  try {
    const {data} = await axios.get(`${import.meta.env.VITE_API_URL}/bikes/nearby`,{params:{lon:center.value[0],lat:center.value[1],radius:radius.value},signal:controller.signal});
    if (id !== requestId) return;
    bikes.value = data.data.bikes; truncated.value = data.data.truncated; searched.value = true;
    drawResults();
  } catch (e) { if (id === requestId && !axios.isCancel(e)) error.value = '查询失败，请检查服务后重新点击地图。'; }
  finally { if (id === requestId) loading.value = false; }
}
function locate(bike) {
  selected.value = bike;
  map.getView().animate({center:fromLonLat(coordinates(bike)),zoom:16,duration:350});
}
function click(event) {
  const bike = map.forEachFeatureAtPixel(event.pixel, feature => feature.get('bike'), {hitTolerance:6});
  if (bike) { selected.value = bike; return; }
  selected.value = null;
  if (!content.isNearbyVisible || store.currentDrawType || content.isRegionDialogVisible) return;
  center.value = toLonLat(event.coordinate); search();
}
watch(() => store.map, value => {
  if (map) { map.un('singleclick',click); map.removeLayer(layer); }
  map = value;
  if (map) { map.addLayer(layer); map.on('singleclick',click); }
}, {immediate:true});
watch(radius, search);
watch(() => content.isNearbyVisible, visible => {
  if (!visible) {
    ++requestId; controller?.abort(); source.clear(); bikes.value = []; center.value = null;
    searched.value = false; loading.value = false; error.value = '';
  }
});
onBeforeUnmount(() => { ++requestId; controller?.abort(); if(map) { map.un('singleclick',click); map.removeLayer(layer); } });
</script>

<style scoped>
.explorer-content{overflow:auto;min-height:0;padding-top:14px}.explorer-toggle{width:100%;padding:11px;border:1px solid #23557a;background:#12344e;color:#71d8f8;border-radius:5px;cursor:pointer;text-align:center}.nearby-panel,.bike-details{position:relative;padding:14px 0;border-bottom:1px solid #1c344c;color:#c4d8e9}.panel-title{display:flex;align-items:center;justify-content:space-between;font-size:13px}p{font-size:12px;line-height:1.7;color:#8ea7bf}.coordinates,small{font-size:11px;color:#8ea7bf}.error{color:#fc9292}.bike-results{max-height:170px;overflow-y:auto;margin:12px 0}.bike-result{display:flex;flex-direction:column;gap:6px;width:100%;text-align:left;border:1px solid #23435c;border-radius:5px;padding:9px;margin-bottom:6px;background:#10293e;color:#d3e6f5;cursor:pointer;font-size:12px}.bike-result:hover{background:#163c55}.bike-result span{color:#8ea7bf}dl{font-size:12px}dt{color:#829db4;margin-top:10px}dd{margin:4px 0;overflow-wrap:anywhere;line-height:1.6}.details-empty{display:flex;flex-direction:column;align-items:center;text-align:center;padding:24px 14px;color:#7994ad}.details-empty>span{font-size:46px;color:#305c78;margin-bottom:10px}.details-empty strong{font-size:13px;color:#9bb6ca}.details-empty p{max-width:240px}
</style>
