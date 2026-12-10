/** 配置中心默认数据结构。 */
export const documentFamilies = [
  { value: 'REIMBURSEMENT', label: '报销单', color: '#3d7eff', icon: '¥' },
  { value: 'PREAPPROVAL', label: '事前审批单', color: '#722ed1', icon: '▤' },
  { value: 'ADVANCE', label: '预付款单', color: '#f5222d', icon: '⇄' },
  { value: 'LOAN', label: '借支单', color: '#52c41a', icon: '¥' },
];

/** 实现此模块的界面或数据处理逻辑；关键参数：nodes、id、ancestors。 */
export function findConfigNode(nodes, id, ancestors = []) {
  for (const node of nodes || []) {
    const next = [...ancestors, node];
    if (String(node.id) === String(id) || String(node.formId) === String(id)) return { node, ancestors: next };
    const nested = findConfigNode(node.children, id, next);
    if (nested) return nested;
  }
  return null;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：nodes。 */
export function flattenConfigForms(nodes) {
  return (nodes || []).flatMap((node) => node.kind === 'form'
    ? [node] : flattenConfigForms(node.children));
}
