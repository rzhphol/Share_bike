import { defineStore } from 'pinia';
import axios from 'axios';
export const useDashboardStore = defineStore('dashboard', {
  state: () => ({ regions: [], totalBikes: 0, unassignedBikes: 0, loading: false, loaded: false, error: '', updatedAt: null }),
  actions: {
    async refresh() {
      if (this.loading) return;
      this.loading = true;
      try {
        const { data } = await axios.get(`${import.meta.env.VITE_API_URL}/dashboard`, { timeout: 15000 });
        if (data.code !== 1) throw new Error('Invalid response');
        this.regions = data.data.regions;
        this.totalBikes = data.data.totalBikes;
        this.unassignedBikes = data.data.unassignedBikes;
        this.updatedAt = new Date(); this.loaded = true; this.error = '';
      } catch { this.error = this.loaded ? '刷新失败，当前显示上次成功获取的数据' : '数据加载失败，请点击刷新重试'; }
      finally { this.loading = false; }
    }
  }
});
