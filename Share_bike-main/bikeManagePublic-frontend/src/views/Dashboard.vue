<template>
<main class="dashboard">
 <header class="dashboard-header"><div class="brand"><span class="brand-icon">◎</span><div><h1>昆明市共享单车运营大屏</h1><p>KUNMING · SHARED MOBILITY OPERATIONS</p></div></div><div class="header-actions"><span class="simulation"><i></i>模拟数据</span><span class="clock">{{ clock }}</span><button :disabled="data.loading" @click="refresh">{{ data.loading?'更新中…':'↻ 刷新数据' }}</button><button @click="content.toggleRegionTable(true)">区域管理</button><button @click="content.toggleRegionDialog(true)">＋ 新增区域</button></div></header>
 <div v-if="data.error" class="dashboard-error" role="alert">{{ data.error }} <button @click="refresh">重试</button></div>
 <section class="kpi-strip" aria-label="运营指标"><article v-for="m in metrics" :key="m.label" class="kpi" :style="{'--accent':m.color}"><div class="kpi-label">{{ m.label }}<span>{{ m.symbol }}</span></div><div class="kpi-value">{{ data.loaded?m.value:'—' }}<small>{{ m.unit }}</small></div><div class="kpi-caption">{{ m.note }}</div></article></section>
 <div class="dashboard-grid">
  <aside class="left-column">
   <section class="board-panel count-panel"><div class="section-heading"><h2>区域车辆分布</h2><span>DISTRIBUTION</span></div><p class="panel-caption">各区域当前车辆数量 · 辆</p><div class="bar-list"><button v-for="(r,i) in ranked" :key="r.id" class="chart-row" @click="locate(r)"><div class="row-label"><span>{{ cleanName(r.name) }}</span><b>{{ r.exist }}</b></div><div class="bar-track"><i :style="{width:`${maxCount?r.exist/maxCount*100:0}%`,background:palette[i%6]}"></i></div></button><p v-if="!ranked.length" class="empty">暂无投放区域</p></div></section>
   <section class="board-panel utilization-panel"><div class="section-heading"><h2>区域容量使用率</h2><span>CAPACITY</span></div><div class="utilization-list"><button v-for="r in data.regions" :key="r.id" class="chart-row" @click="locate(r)"><div class="row-label"><span>{{ cleanName(r.name) }}</span><b :style="{color:status(r).color}">{{ r.capacity>0?`${(r.exist/r.capacity*100).toFixed(0)}%`:'未设置' }}</b></div><div class="bar-track"><i :style="{width:`${r.capacity>0?Math.min(100,Math.max(0,r.exist/r.capacity*100)):0}%`,background:status(r).color}"></i></div><div class="row-meta"><span>{{ r.exist }} / {{ r.capacity }} 辆</span><span>{{ status(r).label }}</span></div></button><p v-if="!data.regions.length" class="empty">暂无容量数据</p></div></section>
   <section class="board-panel alert-panel"><div class="section-heading"><h2>区域预警</h2><span>{{ alerts.length }} 个区域</span></div><div class="alert-list"><button v-for="r in alerts" :key="r.id" class="alert-row" @click="locate(r)"><i :style="{background:status(r).color}"></i><div><strong>{{ cleanName(r.name) }}</strong><small>存量 {{ r.exist }} · 容量 {{ r.capacity }}</small></div><span :style="{color:status(r).color}">{{ status(r).label }} ↗</span></button><p v-if="!alerts.length" class="empty">当前没有容量预警</p></div><p class="threshold-note">缺车 ≤20% · 接近满载 ≥80% · 超载 &gt;100%</p></section>
  </aside>
  <section class="map-column"><div class="map-toolbar"><strong><i class="live-dot"></i>昆明 · 车辆空间分布</strong><div class="mode-switch"><button v-for="tab in tabs" :key="tab.id" :class="{active:mode===tab.id}" :disabled="switching" @click="setMode(tab.id)">{{ tab.name }}</button></div></div><div class="map-stage"><OlMap/><div class="map-badge">{{ mode==='heat'?'点密度热力图':mode==='capacity'?'区域容量分级':'点击单车查看信息' }}<small>静态模拟点位 / 非实时车辆</small></div><MapControl @visible="containerVisible=$event"/><DrawButton v-if="mapStore.currentDrawType"/><Container v-if="containerVisible" @visible="containerVisible=$event"/><button class="map-reset" @click="resetView">⌖ 返回昆明主城区</button><div v-if="mode==='capacity'" class="map-legend"><span v-for="s in legend" :key="s.label"><i :style="{background:s.color}"></i>{{ s.label }}</span></div><div v-if="mapError" class="map-error" role="alert">{{ mapError }} <button @click="setMode(mode)">重试</button></div></div><div class="map-footer"><span>● 数据快照 {{ data.updatedAt?data.updatedAt.toLocaleTimeString('zh-CN',{hour12:false}):'等待更新' }}</span><span>30 秒自动刷新 · 点击图表定位</span></div></section>
  <aside class="right-column"><section class="board-panel share-panel"><div class="section-heading"><h2>区域车辆占比</h2><span>REGIONAL SHARE</span></div><div class="share-content"><div class="donut"><svg viewBox="0 0 120 120" role="img" aria-label="区域车辆占比"><circle cx="60" cy="60" r="46" fill="none" stroke="#172e45" stroke-width="13"/><circle v-for="s in shares" :key="s.name" cx="60" cy="60" r="46" fill="none" :stroke="s.color" stroke-width="13" pathLength="100" :stroke-dasharray="`${s.percent} ${100-s.percent}`" :stroke-dashoffset="-s.offset" transform="rotate(-90 60 60)"><title>{{ s.name }}：{{ s.count }} 辆</title></circle></svg><div><strong>{{ data.loaded?data.totalBikes:'—' }}</strong><small>车辆总数</small></div></div><div class="share-legend"><div v-for="s in shares" :key="s.name"><i :style="{background:s.color}"></i><span :title="s.name">{{ s.name }}</span><b>{{ s.percent.toFixed(1) }}%</b></div><span v-if="!shares.length" class="empty">暂无车辆</span></div></div></section><section class="board-panel explorer-panel"><div class="section-heading"><h2>单车查询与详情</h2><span>BIKE EXPLORER</span></div><BikeExplorer/></section></aside>
 </div>
 <footer class="dashboard-footer"><span>昆明共享单车 · 运营演示平台</span><span>统计基于现存车辆；容量使用率为车辆数 / 区域容量</span></footer>
 <RegionTable v-if="content.isRegionTableVisible"/><RegionDialog v-if="content.isRegionDialogVisible"/>
</main>
</template>
<script setup>
import {ref,computed,watch,onMounted,onBeforeUnmount} from 'vue';
import OlMap from '@/components/OlMap.vue';
import BikeExplorer from '@/components/BikeExplorer.vue';
import MapControl from '@/components/MapControl.vue';
import DrawButton from '@/components/DrawButton.vue';
import Container from '@/components/Container.vue';
import RegionTable from '@/components/RegionTable.vue';
import RegionDialog from '@/components/RegionDialog.vue';
import {useDashboardStore} from '@/stores/dashboardStore';
import {useContentStore} from '@/stores/contentStore';
import {useMapStore} from '@/stores/mapStore';
import {useBikeGeom} from '@/hooks/useBikeGeom';
import {useRegionGeometry} from '@/hooks/useRegionGeom';
import {capacityStatus as status} from '@/utils/capacity';
import WKB from 'ol/format/WKB';
import {fromLonLat} from 'ol/proj';
const data=useDashboardStore(),content=useContentStore(),mapStore=useMapStore();
const {addBikeGeomLayer,toggleBikeHeatMap,clearLayer}=useBikeGeom(),{loadRegionGeometry}=useRegionGeometry();
const containerVisible=ref(false),mode=ref('points'),switching=ref(false),mapError=ref(''),clock=ref('');
const tabs=[{id:'points',name:'单车点位'},{id:'heat',name:'热力分布'},{id:'capacity',name:'容量预警'}];
const palette=['#32c9f0','#397cf6','#38dab4','#a78bfa','#f5b95b','#ef8199'];
const legend=[{label:'缺车',color:'#7c3aed'},{label:'正常',color:'#16a34a'},{label:'接近满载',color:'#d97706'},{label:'超载',color:'#dc2626'}];
const cleanName=name=>name.replace(/^演示区域：/,'');
const ranked=computed(()=>[...data.regions].sort((a,b)=>b.exist-a.exist));
const maxCount=computed(()=>Math.max(0,...data.regions.map(r=>r.exist)));
const alerts=computed(()=>data.regions.filter(r=>status(r).label!=='正常'));
const low=computed(()=>data.regions.filter(r=>status(r).label==='缺车').length);
const full=computed(()=>data.regions.filter(r=>['接近满载','超载'].includes(status(r).label)).length);
const metrics=computed(()=>[{label:'车辆总数',value:data.totalBikes,unit:'辆',note:'数据库当前车辆',color:'#38cfff',symbol:'◈'},{label:'投放区域',value:data.regions.length,unit:'个',note:'已配置的运营区域',color:'#8c9bff',symbol:'▧'},{label:'缺车区域',value:low.value,unit:'个',note:'容量使用率不高于 20%',color:'#b597ff',symbol:'↓'},{label:'接近满载 / 超载',value:full.value,unit:'个',note:'容量使用率达到 80%',color:'#f4bb62',symbol:'↑'}]);
const shares=computed(()=>{const list=ranked.value.filter(r=>r.exist>0).map(r=>({name:cleanName(r.name),count:r.exist}));if(data.unassignedBikes)list.push({name:'未分配区域',count:data.unassignedBikes});const top=list.slice(0,5);if(list.length>5)top.push({name:'其他区域',count:list.slice(5).reduce((n,r)=>n+r.count,0)});let offset=0;return top.map((s,i)=>{const percent=data.totalBikes?s.count/data.totalBikes*100:0;const item={...s,percent,offset,color:palette[i]};offset+=percent;return item});});
async function setMode(next){if(!mapStore.map||switching.value)return;switching.value=true;mapError.value='';mode.value=next;try{mapStore.regionGeomLayer?.setVisible(next==='capacity');if(next==='capacity')clearLayer();else if(next==='heat')await toggleBikeHeatMap();else await addBikeGeomLayer();}catch{mapError.value='地图数据加载失败，请重试';}finally{switching.value=false;}}
function locate(r){if(!mapStore.map)return;const g=new WKB().readGeometry(r.geometry,{dataProjection:'EPSG:4326',featureProjection:'EPSG:3857'});mapStore.map.getView().fit(g.getExtent(),{padding:[70,70,70,70],maxZoom:16,duration:500});}
function resetView(){mapStore.map?.getView().animate({center:fromLonLat([102.7123,25.0406]),zoom:13,duration:400});}
async function refresh(){await data.refresh();if(mapStore.map&&!data.error)await setMode(mode.value);}
watch(()=>mapStore.map,map=>{if(map)setMode(mode.value);});
watch([()=>data.regions,()=>mapStore.map],async([regions,map])=>{if(!map)return;await loadRegionGeometry(regions);mapStore.regionGeomLayer?.setVisible(mode.value==='capacity');},{immediate:true});
let refreshTimer,clockTimer;
onMounted(()=>{data.refresh();refreshTimer=setInterval(()=>{if(!document.hidden)refresh()},30000);const tick=()=>clock.value=new Date().toLocaleString('zh-CN',{hour12:false});tick();clockTimer=setInterval(tick,1000);});
onBeforeUnmount(()=>{clearInterval(refreshTimer);clearInterval(clockTimer);});
</script>
<style src="@/styles/dashboard.css"></style>
