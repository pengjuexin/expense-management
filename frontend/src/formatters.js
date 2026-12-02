/** 日期、金额和状态等显示格式化。 */
/** 转换或呈现数据；关键参数：value。 */
export function formatCnyAmount(value) {
  if (value === null || value === undefined || value === '') return '—';
  const amount = Number(typeof value === 'string' ? value.replace(/,/g, '') : value);
  return Number.isFinite(amount)
    ? '¥' + amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    : '—';
}
