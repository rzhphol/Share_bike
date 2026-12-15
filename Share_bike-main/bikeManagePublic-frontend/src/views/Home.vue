<template>
  <div class="home">
    <OlMap />
    <BikeExplorer />
    <div v-if="mapStore.regionGeomLayer" class="capacity-legend">
      区域容量（当前页） · <span style="color:#7c3aed">● 缺车 ≤20%</span> ·
      <span style="color:#16a34a">● 正常</span> · <span style="color:#d97706">● 接近满载 ≥80%</span> ·
      <span style="color:#dc2626">● 超载 &gt;100%</span>
    </div>
    <MapControl @visible="containerVisible = $event" />
    <DrawButton v-if="mapStore.currentDrawType" />
    <Container v-if="containerVisible" @visible="containerVisible = $event" />
    <RegionTable v-if="contentStore.isRegionTableVisible"/>
    <RegionDialog v-if="contentStore.isRegionDialogVisible"/>
    <div class="clear-layer" @click="clear" v-if="contentStore.isButtonVisible">
      <el-icon>
        <RefreshRight />
      </el-icon>
      清除图层
    </div>
  </div>
</template>

<script setup>
import OlMap from "@/components/OlMap.vue";
import BikeExplorer from "@/components/BikeExplorer.vue";
import MapControl from "@/components/MapControl.vue";
import DrawButton from "@/components/DrawButton.vue";
import Container from "@/components/Container.vue";
import RegionTable from "@/components/RegionTable.vue";
import RegionDialog from "@/components/RegionDialog.vue";
import { ref } from "vue";
import { useContentStore } from "@/stores/contentStore";
import { useMapStore } from "@/stores/mapStore";
import { RefreshRight } from "@element-plus/icons-vue";
import { useBikeGeom } from "@/hooks/useBikeGeom";

const containerVisible = ref(false);
const mapStore = useMapStore();
const contentStore = useContentStore();
const { clearLayer } = useBikeGeom();

const clear = () => {
  clearLayer();
  contentStore.toggleButton(false);
};

</script>

<style scoped lang="scss">
.capacity-legend {position:absolute;bottom:12px;left:12px;padding:10px;background:#fff;border-radius:8px;z-index:35;font-size:12px;max-width:calc(100% - 48px)}
.home {
  width: 100%;
  height: 100%;
  position: relative;
  overflow: hidden;
  flex: 1;
}
.clear-layer {
  position: absolute;
  top: 10px;
  left: 50%;
  z-index: 1000;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  background-color: #93c8eb;
  padding: 5px 10px;
  border-radius: 5px;
}
</style>
