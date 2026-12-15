<template>
<main class="dashboard ride-dashboard">
 <header class="dashboard-header"><div class="brand"><span class="brand-icon">◎</span><div><h1>昆明市共享单车骑行分析</h1><p>KUNMING · BIKE TRIP ANALYTICS</p></div></div><div class="header-actions"><span class="simulation"><i></i>模拟骑行记录</span><button @click="tableVisible=true">查看全部字段</button><a class="download-link" :href="csvUrl" download>↓ 下载 CSV</a><button :disabled="loading" @click="load">↻ 刷新</button></div></header>
 <div v-if="error || routeError" role="alert" class="dashboard-error">{{ error || routeError }} <button v-if="routeError" @click="loadRoutes">重新规划</button></div><div v-if="routingLoading" role="status" class="routing-status">正在计算沿道路的最短路径…</div>
 <section class="kpi-strip" aria-label="骑行指标"><article v-for="(m,i) in metrics" :key="m.label" class="kpi" :style="{'--accent':colors[i]}"><div class="kpi-label">{{ m.label }}<span>◈</span></div><div class="kpi-value">{{ loaded?m.value:'—' }}<small>{{ m.unit }}</small></div><div class="kpi-caption">{{ m.note }}</div></article></section>
 <div class="dashboard-grid">
  <aside class="left-column">
   <section class="board-panel count-panel"><div class="section-heading"><h2>按小时出发量</h2><span>DEPARTURES</span></div><p class="panel-caption">按开始时间统计 · 北京时间</p><div class="bar-list"><div v-for="h in hours" :key="h.hour" class="chart-row"><div class="row-label"><span>{{ h.hour }}:00</span><b>{{ h.count }} 次</b></div><div class="bar-track"><i :style="{width:`${h.count/maxHour*100}%`,background:colors[0]}"></i></div></div><p v-if="!hours.length" class="empty">暂无骑行数据</p></div></section>
   <section class="board-panel utilization-panel"><div class="section-heading"><h2>骑行时长分布</h2><span>DURATION</span></div><div class="utilization-list"><div v-for="b in durations" :key="b.label" class="chart-row"><div class="row-label"><span>{{ b.label }}</span><b>{{ b.count }} 次</b></div><div class="bar-track"><i :style="{width:`${rides.length?b.count/rides.length*100:0}%`,background:colors[2]}"></i></div></div></div><p class="threshold-note">时长 = 结束时间 − 开始时间</p></section>
  </aside>
  <section class="map-column"><div class="map-toolbar"><strong><i class="live-dot"></i>昆明 · 骑行起终点</strong><div class="mode-switch"><button :class="{active:mode==='od'}" @click="mode='od'">沿道路最短路</button><button :class="{active:mode==='heat'}" @click="mode='heat'">出发热力图</button></div></div><div class="map-stage"><OlMap/><div class="map-badge">{{ mode==='od'?'绿点出发 · 橙点到达':'开始位置密度' }}<small>根据路网规划的最短路径，非实际骑行轨迹</small></div><button class="map-reset" @click="fitAll">⌖ 查看全部记录</button></div><div class="map-footer"><span>数据日期 {{ rides[0]?.START_TIME.slice(0,10)||'—' }}</span><span>© OpenStreetMap contributors · 点击路线查看详情</span></div></section>
  <aside class="right-column"><section class="board-panel share-panel"><div class="section-heading"><h2>企业订单占比</h2><span>COMPANY SHARE</span></div><div class="share-content"><div class="donut"><svg viewBox="0 0 120 120" role="img" aria-label="企业订单占比"><circle cx="60" cy="60" r="46" fill="none" stroke="#17344b" stroke-width="13"/><circle v-for="s in shares" :key="s.name" cx="60" cy="60" r="46" fill="none" :stroke="s.color" stroke-width="13" pathLength="100" :stroke-dasharray="`${s.percent} ${100-s.percent}`" :stroke-dashoffset="-s.offset" transform="rotate(-90 60 60)"/></svg><div><strong>{{ rides.length }}</strong><small>骑行记录</small></div></div><div class="share-legend"><div v-for="s in shares" :key="s.name"><i :style="{background:s.color}"></i><span>{{ s.name }}</span><b>{{ s.count }} 次</b></div></div></div></section>
   <section class="board-panel explorer-panel"><div class="section-heading"><h2>{{ selected?'骑行记录详情':'选择骑行记录' }}</h2><span>TRIP DETAILS</span></div><div class="trip-scroll"><select class="trip-select" :value="selectedIndex" aria-label="选择骑行记录" @change="selectTrip(Number($event.target.value))"><option value="-1">请选择记录</option><option v-for="(r,i) in rides" :key="i" :value="i">{{ r.USER_ID }} · {{ r.START_TIME.slice(11,16) }} → {{ r.END_TIME.slice(11,16) }}</option></select><dl v-if="selected" class="trip-fields"><template v-for="field in fields" :key="field"><dt>{{ field }}</dt><dd>{{ selected[field] }}</dd></template><dt>骑行时长（计算）</dt><dd>{{ minutes(selected) }} 分钟</dd><dt>起终点直线距离（计算）</dt><dd>{{ (distance(selected)/1000).toFixed(2) }} 公里</dd><template v-if="selectedRoute?.status==='ok'"><dt>路网最短路径（规划）</dt><dd>{{ (selectedRoute.distance/1000).toFixed(2) }} 公里</dd><dt>起点 / 终点距路网节点</dt><dd>{{ Math.round(selectedRoute.startSnapDistance) }} / {{ Math.round(selectedRoute.endSnapDistance) }} 米</dd></template><template v-else><dt>路径规划</dt><dd>{{ routingLoading ? '正在计算…' : '未找到可用道路路径' }}</dd></template></dl><p v-else class="empty">选择一条记录，查看全部 8 个字段和起终点位置。</p></div></section>
  </aside>
 </div><footer class="dashboard-footer"><span>全部记录均为手工生成的模拟数据 · 用户与企业编号均为虚构</span><span>无车辆 ID 和中间 GPS 点，不能还原实际轨迹</span></footer>
 <div v-if="tableVisible" class="trip-modal" role="dialog" aria-label="全部骑行字段"><div class="trip-table"><div class="section-heading"><h2>模拟骑行数据 · {{ rides.length }} 条</h2><button @click="tableVisible=false">关闭</button></div><div class="table-scroll"><table><thead><tr><th v-for="f in fields" :key="f">{{ f }}</th></tr></thead><tbody><tr v-for="(r,i) in rides" :key="i" @click="selectTrip(i);tableVisible=false"><td v-for="f in fields" :key="f">{{ r[f] }}</td></tr></tbody></table></div></div></div>
</main>
</template>
<script setup>
import {ref,computed,watch,onMounted,onBeforeUnmount} from 'vue';
import axios from 'axios';
import OlMap from '@/components/OlMap.vue';
import {useMapStore} from '@/stores/mapStore';
import {Feature} from 'ol';
import {Point,LineString} from 'ol/geom';
import VectorSource from 'ol/source/Vector';
import VectorLayer from 'ol/layer/Vector';
import Heatmap from 'ol/layer/Heatmap';
import {Style,Stroke,Fill,Circle as CircleStyle} from 'ol/style';
import {fromLonLat} from 'ol/proj';
import {getDistance} from 'ol/sphere';
const store=useMapStore(),rides=ref([]),loaded=ref(false),loading=ref(false),error=ref(''),mode=ref('od'),selectedIndex=ref(-1),tableVisible=ref(false);
const csvUrl = `${import.meta.env.VITE_API_URL}/data/rides-demo.csv`;
const fields=['USER_ID','COM_ID','START_TIME','START_LNG','START_LAT','END_TIME','END_LNG','END_LAT'];
const colors=['#35cfee','#8395ff','#35d5a2','#efbb6b'];
const routes=ref([]),routingLoading=ref(false),routeError=ref('');
const routeKey=r=>[r.USER_ID,r.COM_ID,r.START_TIME].join('|');
const routeMap=computed(()=>new Map(routes.value.map(r=>[routeKey(r),r])));
const routeFor=r=>routeMap.value.get(routeKey(r));
const selected=computed(()=>rides.value[selectedIndex.value]);
const selectedRoute=computed(()=>selected.value?routeFor(selected.value):null);
const minutes=r=>(new Date(r.END_TIME.replace(' ','T'))-new Date(r.START_TIME.replace(' ','T')))/60000;
const distance=r=>getDistance([r.START_LNG,r.START_LAT],[r.END_LNG,r.END_LAT]);
const metrics=computed(()=>[{label:'骑行记录',value:rides.value.length,unit:'次',note:'每条记录表示一次骑行'},{label:'模拟用户',value:new Set(rides.value.map(r=>r.USER_ID)).size,unit:'个',note:'按 USER_ID 去重'},{label:'平均骑行时长',value:rides.value.length?(rides.value.reduce((n,r)=>n+minutes(r),0)/rides.value.length).toFixed(1):'0',unit:'分钟',note:'根据起止时间计算'},{label:'平均起终点距离',value:rides.value.length?(rides.value.reduce((n,r)=>n+distance(r),0)/rides.value.length/1000).toFixed(2):'0',unit:'公里',note:'直线距离，不代表实际骑行里程'}]);
const hours=computed(()=>{const counts={};rides.value.forEach(r=>{const h=r.START_TIME.slice(11,13);counts[h]=(counts[h]||0)+1});return Object.keys(counts).sort().map(hour=>({hour,count:counts[hour]}));});
const maxHour=computed(()=>Math.max(1,...hours.value.map(h=>h.count)));
const durations=computed(()=>[{label:'不足 10 分钟',min:0,max:10},{label:'10～不足 15 分钟',min:10,max:15},{label:'15～不足 20 分钟',min:15,max:20},{label:'20 分钟及以上',min:20,max:Infinity}].map(b=>({...b,count:rides.value.filter(r=>minutes(r)>=b.min&&minutes(r)<b.max).length})));
const shares=computed(()=>{const counts={};rides.value.forEach(r=>counts[r.COM_ID]=(counts[r.COM_ID]||0)+1);let offset=0;return Object.entries(counts).map(([name,count],i)=>{const percent=count/rides.value.length*100;const r={name,count,percent,offset,color:colors[i%4]};offset+=percent;return r;});});
const source=new VectorSource(),heatSource=new VectorSource();
const layer=new VectorLayer({source,zIndex:20,style:f=>new Style({stroke:new Stroke({color:f.get('index')===selectedIndex.value?'#fff3a1':'#3bc0f49a',width:f.get('index')===selectedIndex.value?4:2}),image:new CircleStyle({radius:6,fill:new Fill({color:f.get('kind')==='start'?'#35d5a2':'#f7ae59'}),stroke:new Stroke({color:'#fff',width:1})})})});
const heat=new Heatmap({source:heatSource,zIndex:20,radius:22,blur:15,visible:false});
let map;
function render(){source.clear();heatSource.clear();rides.value.forEach((r,i)=>{const start=fromLonLat([r.START_LNG,r.START_LAT]),end=fromLonLat([r.END_LNG,r.END_LAT]);const route=routeFor(r);if(route?.status==='ok'&&route.coordinates.length>=2)source.addFeature(new Feature({geometry:new LineString(route.coordinates.map(c=>fromLonLat(c))),index:i}));source.addFeatures([new Feature({geometry:new Point(start),index:i,kind:'start'}),new Feature({geometry:new Point(end),index:i,kind:'end'})]);heatSource.addFeature(new Feature({geometry:new Point(start)}));});}
function fitAll(){if(map&&!source.isEmpty())map.getView().fit(source.getExtent(),{padding:[85,70,60,70],maxZoom:14,duration:400});}
function selectTrip(index){selectedIndex.value=index;layer.changed();const r=rides.value[index];if(r&&map)map.getView().fit(new LineString([fromLonLat([r.START_LNG,r.START_LAT]),...(routeFor(r)?.coordinates||[]).map(c=>fromLonLat(c)),fromLonLat([r.END_LNG,r.END_LAT])]).getExtent(),{padding:[90,70,70,70],maxZoom:16,duration:350});}
function click(e){const f=map.forEachFeatureAtPixel(e.pixel,f=>Number.isInteger(f.get('index'))?f:undefined,{hitTolerance:7});if(f)selectTrip(f.get('index'));}
watch(()=>store.map,value=>{if(map){map.removeLayer(layer);map.removeLayer(heat);map.un('singleclick',click);}map=value;if(map){map.addLayer(layer);map.addLayer(heat);map.on('singleclick',click);render();fitAll();}},{immediate:true});
watch(mode,value=>{layer.setVisible(value==='od');heat.setVisible(value==='heat');});
async function loadRoutes(){routingLoading.value=true;routeError.value='';try{const{data}=await axios.get(`${import.meta.env.VITE_API_URL}/rides/routes`,{timeout:60000});routes.value=data.data;const missing=rides.value.filter(r=>routeFor(r)?.status!=='ok').length;if(missing)routeError.value=`${missing} 条记录在当前路网中无法规划，地图仅显示这些记录的起终点。`;render();fitAll();}catch{routes.value=[];render();routeError.value='路径计算失败，请点击重新规划。';}finally{routingLoading.value=false;}}
async function load(){loading.value=true;try{const{data}=await axios.get(`${import.meta.env.VITE_API_URL}/rides`,{timeout:15000});rides.value=data.data;loaded.value=true;error.value='';selectedIndex.value=-1;routes.value=[];render();fitAll();await loadRoutes();}catch{error.value='数据加载失败，请点击刷新重试';}finally{loading.value=false;}}
onMounted(load);onBeforeUnmount(()=>{if(map){map.removeLayer(layer);map.removeLayer(heat);map.un('singleclick',click);}});
</script>
<style src="@/styles/dashboard.css"></style>
<style scoped>
.download-link{color:#95d9f3;text-decoration:none;border:1px solid #244e68;padding:9px 12px;border-radius:4px}.trip-scroll{overflow:auto;padding-top:14px}.trip-select{background:#102b41;color:#d6e9f5;border:1px solid #28506c;padding:10px;width:100%;font-size:12px;border-radius:4px}.trip-fields{font-size:12px;line-height:1.5}.trip-fields dt{color:#7599b5;margin-top:12px;font-size:10px}.trip-fields dd{margin:3px 0;color:#d8ebf8;overflow-wrap:anywhere}.trip-modal{position:fixed;inset:0;z-index:100;background:#0009;display:flex;align-items:center;justify-content:center;padding:24px}.trip-table{background:#0d2337;border:1px solid #315772;padding:20px;max-width:96vw;width:1250px}.trip-table button{background:#19405b;border:1px solid #356882;color:#c9e4f6;padding:7px 18px;cursor:pointer}.table-scroll{overflow:auto;max-height:70vh;margin-top:14px}table{width:100%;border-collapse:collapse;font-size:12px;white-space:nowrap}th,td{text-align:left;padding:12px;border-bottom:1px solid #264056}th{color:#6ed4f3;background:#112b41}tr:hover td{background:#173c56;cursor:pointer}
</style>

