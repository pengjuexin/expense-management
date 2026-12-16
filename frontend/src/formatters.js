/** 日期、金额和状态等显示格式化。 */
/** 转换或呈现数据；关键参数：value。 */
export function formatCnyAmount(value) {
  if (value === null || value === undefined || value === '') return '—';
  const amount = Number(typeof value === 'string' ? value.replace(/,/g, '') : value);
  return Number.isFinite(amount)
    ? '¥' + amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    : '—';
}

/** 关联立项使用中文摘要，摘要只有编号时用项目或出租方等业务信息。 */
export function formatPreapprovalDescription(document = {}) {
  const data = document.formData || {};
  const chineseText = (value) => typeof value === 'string' && /\p{Script=Han}/u.test(value) ? value.trim() : '';
  const summary = chineseText(document.summary) || chineseText(data.summary);
  const project = chineseText(document.projectName) || chineseText(data.projectName);
  if (summary || project) return summary || project;

  const type = chineseText(document.documentTypeName) || chineseText(document.preapprovalTitle) || '事前审批单';
  const subject = chineseText(data.lessor) || chineseText(document.lessor) ||
    chineseText(data.rentAddress) || chineseText(document.address);
  return subject ? type + ' · ' + subject : type;
}
