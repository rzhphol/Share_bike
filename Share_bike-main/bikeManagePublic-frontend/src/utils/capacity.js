export function capacityStatus(region) {
  if (!(Number(region.capacity) > 0)) return { label: '容量未设置', type: 'info', color: '#64748b' };
  const ratio = Number(region.exist) / Number(region.capacity);
  if (ratio > 1) return { label: '超载', type: 'danger', color: '#dc2626' };
  if (ratio >= .8) return { label: '接近满载', type: 'warning', color: '#d97706' };
  if (ratio <= .2) return { label: '缺车', type: 'danger', color: '#7c3aed' };
  return { label: '正常', type: 'success', color: '#16a34a' };
}
