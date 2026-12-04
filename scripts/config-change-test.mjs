/**
 * 配置中心变更测试（第二阶段）：
 *  A. 修改表单：travel-preapproval 增加必填字段「出行目的」，验证新字段校验生效 + 审批链路正常
 *  B. 添加表单：新增事前审批类型「保证金事项审批」，验证新类型可创建、提交、审批
 *  C. 添加审批角色 + 修改流程：新建「法务合规」角色并插入 dorm-preapproval 审批流，验证新角色节点正常审批
 *  D. 回归：未改动的 rent-preapproval 完整审批链路不受影响
 *
 * 用法: node scripts/config-change-test.mjs [baseUrl]
 */
const BASE = process.argv[2] || 'http://localhost:8080';
const ORG = '1';
const ACCOUNT_SET = 'SET-01';

const USERS = {
  applicant: 'demo.applicant',
  store: 'member-003',        // 店长 李明
  finance: 'member-005',      // 财务复核 倪兰芳
  cashier: 'member-007',      // 出纳 李丽霞
  legal: 'staff-010',         // 新角色成员 王静（UI 分配时用 staff id 作为 userId）
};

async function call(path, { method = 'GET', user = USERS.applicant, body } = {}) {
  const headers = { 'X-User-Id': user, 'X-Org-Id': ORG };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await response.text();
  let json = null; try { json = JSON.parse(text); } catch { /* ignore */ }
  return { status: response.status, json };
}

async function must(path, options, label) {
  const result = await call(path, options);
  if (result.status !== 200 || !result.json?.success) {
    throw new Error(`${label}失败: HTTP ${result.status} ${JSON.stringify(result.json)}`);
  }
  return result.json.data;
}

function findNode(nodes, id) {
  for (const node of nodes) {
    if (node.id === id) return node;
    const found = findNode(node.children || [], id);
    if (found) return found;
  }
  return null;
}

async function getCatalog() {
  const { status, json } = await call('/api/config/catalog');
  if (status !== 200 || !json?.success) throw new Error('读取配置目录失败');
  return json.data;
}

async function activateCatalog() {
  const result = await call('/api/admin/config/catalog/publish', { method: 'POST', body: {} });
  if (result.status !== 200 || !result.json?.success) throw new Error('发布配置目录失败: ' + JSON.stringify(result.json));
}

async function publishConfig(kind, key, value) {
  const { status, json } = await call(`/api/admin/config/${kind}s/${key}/publish`, { method: 'POST', body: value });
  if (status !== 200 || !json?.success) throw new Error(`发布${kind}失败: HTTP ${status} ${JSON.stringify(json)}`);
  return json.data.versionId;
}

async function saveCatalogWith(catalog, nodeId, patch) {
  const node = findNode(catalog, nodeId);
  if (!node) throw new Error('目录中找不到节点: ' + nodeId);
  Object.assign(node, patch);
  const saved = await call('/api/config/catalog', { method: 'PUT', body: catalog });
  if (saved.status !== 200 || !saved.json?.success) throw new Error('保存配置目录失败: ' + JSON.stringify(saved.json));
  await activateCatalog();
}

async function todoOf(user, documentId) {
  const data = await must('/api/approvals/todo', { user }, `${user} 待办查询`);
  return (data || []).find((row) => row.documentId === documentId);
}

async function approve(user, type, documentId, taskId) {
  await must(`/api/approvals/${type}/${documentId}/actions`,
    { method: 'POST', user, body: { taskId, actionCode: 'APPROVE', opinion: '同意' } },
    `${user} 审批 ${documentId}`);
}

async function runChain({ formId, formData, formVersionId, approvers }) {
  const stamp = Date.now().toString().slice(-6);
  const summary = `配置变更测试-${formId}-${stamp}`;
  const payload = {
    summary,
    formData: { summary, amount: 3000, department: '财务部', businessTypeName: formId, ...formData },
    accountSetCode: ACCOUNT_SET, formId, businessTypeId: formId, formVersionId,
  };
  const created = await must('/api/documents/PREAPPROVAL', { method: 'POST', body: payload }, `创建 ${formId}`);
  const documentId = created.documentId;
  await must(`/api/documents/PREAPPROVAL/${documentId}/submit`, { method: 'POST' }, `提交 ${formId}`);
  for (const user of approvers) {
    const todo = await todoOf(user, documentId);
    if (!todo) throw new Error(`用户 ${user} 没有收到 ${documentId} 的待办`);
    await approve(user, 'PREAPPROVAL', documentId, todo.taskId);
  }
  const detail = await must(`/api/documents/PREAPPROVAL/${documentId}`, {}, `查询 ${formId} 详情`);
  const status = detail.document?.status;
  if (status !== 'EFFECTIVE') throw new Error(`${formId} 最终状态不是 EFFECTIVE: ${status}`);
  return { documentId, documentNo: detail.document?.documentNo, status };
}

const STANDARD_APPROVERS = [USERS.store, USERS.finance, USERS.cashier];

async function stepA() {
  console.log('\n== Step A: 修改表单 travel-preapproval（新增必填字段「出行目的」）==');
  const own = await must('/api/config/forms/travel-preapproval/own', {}, '读取 travel-preapproval 表单');
  const form = JSON.parse(JSON.stringify(own));
  form.schema = form.schema || { fields: [] };
  form.schema.fields.push({ key: 'tripPurpose', type: 'text', label: '出行目的', width: 24, required: true });
  const versionId = await publishConfig('form', 'travel-preapproval', form);
  console.log(`  已发布新表单版本 versionId=${versionId}`);

  const catalog = await getCatalog();
  await saveCatalogWith(catalog, 'travel-preapproval', { activeFormVersionId: versionId });
  console.log('  已更新目录并激活');

  const active = await must('/api/config/forms/travel-preapproval/active', {}, '读取生效表单');
  const hasNew = (active.schema?.fields || []).some((field) => field.key === 'tripPurpose' && field.required);
  if (!hasNew) throw new Error('生效表单未包含新增必填字段 tripPurpose');
  console.log('  生效表单已包含新字段 ✓');

  // 负向：缺少新必填字段应提交失败
  const neg = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: {
    summary: '负向测试-缺出行目的', formData: { summary: '负向测试-缺出行目的', amount: 100 },
    accountSetCode: ACCOUNT_SET, formId: 'travel-preapproval', businessTypeId: 'travel-preapproval', formVersionId: versionId,
  } });
  const negDocId = neg.json?.data?.documentId;
  const submitResult = await call(`/api/documents/PREAPPROVAL/${negDocId}/submit`, { method: 'POST' });
  if (submitResult.status === 200 && submitResult.json?.success) throw new Error('负向测试失败：缺少必填字段仍然提交成功');
  console.log(`  负向：缺少「出行目的」提交被拒绝（HTTP ${submitResult.status}）✓`);

  // 正向：带新字段走完整审批链路
  const result = await runChain({
    formId: 'travel-preapproval', formVersionId: versionId,
    formData: { tripPurpose: '参加年度行业展会' }, approvers: STANDARD_APPROVERS,
  });
  console.log(`  正向：${result.documentNo} 完整审批链路通过 → ${result.status} ✓`);
}

async function stepB() {
  console.log('\n== Step B: 添加新事前审批表单「保证金事项审批」==');
  const formId = 'security-deposit-preapproval';
  const newForm = {
    rules: { amountMin: 0 }, groups: [],
    schema: { fields: [
      { key: 'summary', type: 'text', label: '立项名称', required: true },
      { key: 'amount', type: 'amount', label: '申请金额', required: true },
      { key: 'depositType', type: 'select', label: '保证金类型', width: 8, options: ['履约保证金', '质保金'] },
      { key: 'reason', type: 'textarea', label: '申请事由', width: 24 },
    ] },
  };
  const newFlow = { nodes: [
    { id: 'submitter', name: '提单人', type: 'start' },
    { id: 'store-manager', name: '店长审批', role: '店长', type: 'approver' },
    { id: 'finance-review', name: '财务复核', role: '财务复核', type: 'approver' },
    { id: 'cashier', name: '出纳付款', role: '出纳', type: 'approver' },
    { id: 'finish', name: '完成', type: 'end' },
  ] };

  const formVersionId = await publishConfig('form', formId, newForm);
  const flowVersionId = await publishConfig('flow', formId, newFlow);
  console.log(`  已发布表单版本 formVersionId=${formVersionId}，流程版本 flowVersionId=${flowVersionId}`);

  const catalog = await getCatalog();
  const folder = findNode(catalog, 'PREAPPROVAL');
  const existing = findNode(catalog, formId);
  if (existing) {
    existing.activeFormVersionId = formVersionId;
    existing.activeFlowVersionId = flowVersionId;
  } else {
    folder.children.push({
      id: formId, kind: 'form', name: '保证金事项审批',
      other: { needDetail: false, needInvoice: false, requirePreapproval: false, projectBudgetControl: false },
      family: 'PREAPPROVAL', formId, status: '已发布', enabled: true,
      ownFlow: true, ownForm: true, accountMappings: [],
      activeFlowVersionId: flowVersionId, activeFormVersionId: formVersionId,
    });
  }
  await saveCatalogWith(catalog, formId, {});
  console.log('  已添加目录节点并激活');

  const activeForm = await must(`/api/config/forms/${formId}/active`, {}, '读取新表单');
  const activeFlow = await must(`/api/config/flows/${formId}/active`, {}, '读取新流程');
  if (!activeForm.schema?.fields?.some((f) => f.key === 'depositType')) throw new Error('新表单字段未生效');
  if ((activeFlow.nodes || []).filter((n) => n.type === 'approver').length !== 3) throw new Error('新流程节点数不对');
  console.log('  新表单/新流程解析正常 ✓');

  const result = await runChain({
    formId, formVersionId, formData: { depositType: '履约保证金', reason: '新租赁合同保证金' },
    approvers: STANDARD_APPROVERS,
  });
  console.log(`  新类型完整审批链路通过：${result.documentNo} → ${result.status} ✓`);
}

async function stepC() {
  console.log('\n== Step C: 添加审批角色「法务合规」并修改 dorm-preapproval 流程 ==');
  const roleName = '法务合规';
  let roleId = null;
  const existingRoles = await must('/api/settings/roles', {}, '读取角色列表');
  const foundRole = existingRoles.find((row) => row.name === roleName);
  if (foundRole) {
    roleId = foundRole.id;
    console.log(`  角色 ${roleName} 已存在（id=${roleId}），复用`);
    const hasMember = (foundRole.members || []).some((member) => member.userId === 'staff-010');
    if (!hasMember) {
      await must(`/api/settings/roles/${roleId}/members`, { method: 'POST', body: { userIds: ['staff-010'] } }, '分配角色成员');
      console.log('  已补分配成员 王静(staff-010)');
    }
  } else {
    const createdRole = await must('/api/settings/roles', { method: 'POST', body: { name: roleName, code: 'LEGAL_REVIEW', enabled: true } }, '创建角色');
    roleId = createdRole.id;
    console.log(`  已创建角色 ${roleName}（id=${roleId}）`);
    await must(`/api/settings/roles/${roleId}/members`, { method: 'POST', body: { userIds: ['staff-010'] } }, '分配角色成员');
    console.log('  已分配成员 王静(staff-010)');
  }

  const roles = await must('/api/settings/roles', {}, '读取角色列表');
  const role = roles.find((row) => row.name === roleName);
  if (!role || !(role.members || []).some((member) => member.userId === 'staff-010')) {
    throw new Error('新角色或成员未生效');
  }
  console.log('  角色列表已包含新角色及成员 ✓');

  const ownFlow = await must('/api/config/flows/dorm-preapproval/own', {}, '读取 dorm-preapproval 流程');
  const nodes = (ownFlow.nodes || []).filter((node) => node.id !== 'legal-review');
  const storeIndex = nodes.findIndex((node) => node.id === 'store-manager');
  nodes.splice(storeIndex + 1, 0, { id: 'legal-review', name: '法务合规审核', role: roleName, type: 'approver' });
  const flowVersionId = await publishConfig('flow', 'dorm-preapproval', { nodes });
  console.log(`  已发布新流程版本 flowVersionId=${flowVersionId}`);

  const catalog = await getCatalog();
  await saveCatalogWith(catalog, 'dorm-preapproval', { activeFlowVersionId: flowVersionId });
  console.log('  已更新目录并激活');

  const activeFlow = await must('/api/config/flows/dorm-preapproval/active', {}, '读取生效流程');
  const approverNodes = (activeFlow.nodes || []).filter((node) => node.type === 'approver');
  if (!approverNodes.some((node) => node.role === roleName)) throw new Error('生效流程未包含法务合规节点');
  console.log(`  生效流程审批节点: ${approverNodes.map((n) => n.name).join(' → ')} ✓`);

  const result = await runChain({
    formId: 'dorm-preapproval', formVersionId: 1,
    formData: { reason: '员工宿舍续租' },
    approvers: [USERS.store, USERS.legal, USERS.finance, USERS.cashier],
  });
  console.log(`  新流程完整审批链路通过：${result.documentNo} → ${result.status} ✓`);
}

async function stepD() {
  console.log('\n== Step D: 回归测试 rent-preapproval（未改动类型）==');
  const result = await runChain({
    formId: 'rent-preapproval', formVersionId: 1, formData: { reason: '办公楼续租' },
    approvers: STANDARD_APPROVERS,
  });
  console.log(`  ${result.documentNo} 完整审批链路通过 → ${result.status} ✓`);
}

async function main() {
  const started = Date.now();
  const steps = [stepA, stepB, stepC, stepD];
  let failed = 0;
  for (const step of steps) {
    try {
      await step();
    } catch (error) {
      failed += 1;
      console.log(`  [FAIL] ${error.message}`);
    }
  }
  console.log(`\n===== 配置变更测试结果: ${steps.length - failed}/${steps.length} 通过, 失败 ${failed}, 耗时 ${((Date.now() - started) / 1000).toFixed(1)}s =====`);
  process.exitCode = failed > 0 ? 1 : 0;
}

main().catch((error) => { console.error('测试脚本异常:', error); process.exitCode = 1; });
