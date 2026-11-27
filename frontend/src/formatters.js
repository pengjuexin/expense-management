export function formatCnyAmount(value) {
  if (value === null || value === undefined || value === '') return '—';
  const amount = Number(typeof value === 'string' ? value.replace(/,/g, '') : value);
  return Number.isFinite(amount)
    ? '¥' + amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    : '—';
}
