/**
 * 业务管理配置版本与审批版本测试。
 *
 * 覆盖：
 *  1. 菜单/表单树：38 个表单节点、4 个单据大类，确认每个表单和流程都能解析。
 *  2. 为 10 个事前审批类型铺设真实数据，逐级审批至 EFFECTIVE，作为后续关联来源。
 *  3. 每个表单执行「修改前创建并提交 → 修改表单/流程 → 修改前单据继续旧版本审批
 *     → 修改后新建单据按新版本审批」。
 *  4. 边界：旧表单版本读取、非法版本、旧草稿在新表单下的校验、流程修改后提交、
 *     未关联/关联错误事前审批、非审批角色越权审批。
 *  5. 菜单重命名、启用/停用、临时目录增删，验证目录读取和恢复。
 *
 * 依赖：
 *  - 后端已启动，且处于 local / mock 发票查验环境。
 *  - 测试前会临时补齐 requirePreapproval 表单的可关联事前审批类型，结束后恢复目录。
 *  - 每个表单修改前后都会发布新版本；测试结束会发布原始内容恢复生效内容，
 *    但版本表会保留测试产生的不可变版本记录。
 *
 * 用法: node scripts/config-version-approval-test.mjs [baseUrl]
 */
const BASE = process.argv[2] || 'http://localhost:8080';
const ORG = '1';
const ACCOUNT_SET = 'SET-01';
const APPLICANT = 'demo.applicant';
const STAMP = Date.now().toString().slice(-6);
let sequence = 0;

const PREAPPROVAL_FORM_IDS = [
  'engineering-preapproval', 'rent-preapproval', 'travel-preapproval', 'dorm-preapproval',
  'advertising-preapproval', 'labour-preapproval', 'training-preapproval', 'audit-preapproval',
  'insurance-preapproval', 'software-preapproval',
];
const PREAPPROVAL_MAP = {
  travel: ['travel-preapproval'],
  advertising: ['advertising-preapproval'],
  labour: ['labour-preapproval'],
  training: ['training-preapproval'],
  audit: ['audit-preapproval'],
  insurance: ['insurance-preapproval'],
  software: ['software-preapproval'],
  'factory-renovation': ['engineering-preapproval'],
  'engineering-settlement': ['engineering-preapproval'],
  'generic-reimbursement': PREAPPROVAL_FORM_IDS,
  'rent-invoice': ['rent-preapproval'],
  'engineering-advance': ['engineering-preapproval'],
  'rent-advance': ['rent-preapproval'],
};

const stats = { structure: { pass: 0, fail: 0 }, preapproval: { pass: 0, fail: 0 },
  version: { pass: 0, fail: 0 }, boundary: { pass: 0, fail: 0 }, menu: { pass: 0, fail: 0 } };
const failures = [];
const roleMembers = new Map();

async function call(path, { method = 'GET', user = APPLICANT, body } = {}) {
  const headers = { 'X-User-Id': user, 'X-Org-Id': ORG };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await response.text();
  let json = null; try { json = JSON.parse(text); } catch { /* non-JSON */ }
  return { status: response.status, json };
}

async function must(path, options, label) {
  const result = await call(path, options);
  if (result.status !== 200 || !result.json?.success) {
    throw new Error(`${label}: HTTP ${result.status} ${result.json?.message || JSON.stringify(result.json)}`);
  }
  return result.json.data;
}

function record(area, name, ok, detail = '') {
  stats[area][ok ? 'pass' : 'fail'] += 1;
  if (!ok) failures.push(`[${area}] ${name}: ${detail}`);
  console.log(`  [${ok ? 'PASS' : 'FAIL'}] ${name}${detail ? ' | ' + detail : ''}`);
}

function flatten(nodes, result = []) {
  for (const node of nodes || []) { result.push(node); flatten(node.children, result); }
  return result;
}

function findNode(nodes, id) {
  for (const node of nodes || []) {
    if (node.id === id) return node;
    const found = findNode(node.children, id);
    if (found) return found;
  }
  return null;
}

function clone(value) { return JSON.parse(JSON.stringify(value)); }

function fieldList(config) {
  const fields = [];
  const seen = new Set();
  const push = (list) => (list || []).forEach((field) => {
    if (!field?.key || seen.has(field.key)) return;
    seen.add(field.key); fields.push(field);
  });
  push(config?.schema?.fields);
  (config?.groups || []).forEach((group) => push(group.fields));
  return fields;
}

function optionValue(option) {
  return option && typeof option === 'object' ? (option.value ?? option.label ?? '') : option;
}

function tableSampleRow(field) {
  const columns = field.columns || [];
  if (!columns.length) return [{ 名称: '测试', 金额: 100 }];
  const row = {};
  for (const column of columns) {
    const key = typeof column === 'string' ? column : (column.key || column.label || column.title || '值');
    row[key] = typeof column === 'object' && ['amount', 'number'].includes(column.type) ? 100 : '测试';
  }
  return [row];
}

function sampleValue(field, context) {
  switch (field.type || 'text') {
    case 'amount': return context.amount;
    case 'number': return 1;
    case 'select':
      if (field.key === 'sourcePreapprovalId') return context.source || '';
      return optionValue((field.options || [])[0]) ?? '自动化测试';
    case 'date': return '2026-12-15';
    case 'textarea': return '自动化测试说明';
    case 'file': return { name: 'test.pdf' };
    case 'table': return tableSampleRow(field);
    default: return '自动化测试' + (field.label || '');
  }
}

function optionalValue(field) {
  switch (field.type || 'text') {
    case 'amount': return 100;
    case 'number': return 1;
    case 'select': return optionValue((field.options || [])[0]) ?? '自动化测试';
    case 'date': return '2026-12-15';
    case 'textarea': return '自动化测试说明（非必填）';
    case 'file': return { name: 'test.pdf' };
    case 'table': return tableSampleRow(field);
    default: return '自动化测试' + (field.label || '');
  }
}

function buildPayload(node, config, context) {
  const summary = context.summary;
  const amount = context.amount;
  const fields = fieldList(config);
  const invoice = node.other?.needInvoice === true;
  const formData = { summary, amount, department: '财务部', businessTypeName: node.name };
  for (const field of fields) {
    if (field.key === 'summary' || field.key === 'amount') continue;
    if (field.key === 'sourcePreapprovalId') { formData[field.key] = context.source || ''; continue; }
    if (formData[field.key] !== undefined) continue;
    formData[field.key] = field.required ? sampleValue(field, context) : optionalValue(field);
  }
  if (context.source && node.other?.requirePreapproval === true) formData.sourcePreapprovalId = context.source;
  if (invoice && !formData.expenseItems) {
    const feeTypeField = fields.find((field) => field.key === 'feeType' && (field.options || []).length);
    formData.expenseItems = [{
      feeType: feeTypeField ? optionValue(feeTypeField.options[0]) : node.name,
      invoiceCode: '044001900111',
      invoiceNo: context.invoiceNo,
      invoiceType: '04',
      invoiceDate: '2026-11-20',
      amount,
      taxRate: '6%',
      taxAmount: 0,
      netAmount: amount,
      checkCode: '123456',
    }];
    formData.invoiceDifferenceReason = '';
  }
  if (node.family !== 'PREAPPROVAL') {
    formData.paymentDetails = [{ payeeUnit: '自动化测试收款单位', bankAccount: '6222000000000000', amount }];
    formData.payeeName = '自动化测试收款单位';
    formData.payeeUnit = '自动化测试收款单位';
    formData.bankAccount = '6222000000000000';
    formData.paymentAmount = amount;
  }
  const formId = node.formId || node.id;
  return {
    summary,
    formData,
    accountSetCode: ACCOUNT_SET,
    formId,
    businessTypeId: formId,
    formVersionId: config?.formVersionId || 1,
  };
}

async function loadRoles() {
  const roles = await must('/api/settings/roles', {}, '读取角色');
  for (const role of roles) {
    const members = (role.members || []).filter((member) => member.userId).map((member) => ({ userId: member.userId, name: member.name }));
    roleMembers.set(role.name, members);
    roleMembers.set(role.id, members);
  }
}

function roleMemberList(roleName) { return roleMembers.get(roleName) || []; }

async function findTaskHolder(step, documentId) {
  const members = roleMemberList(step.role);
  if (!members.length) throw new Error(`审批角色“${step.role}”未分配人员`);
  const holders = [];
  for (const member of members) {
    const rows = await must('/api/approvals/todo', { user: member.userId }, `${member.userId} 待办查询`);
    const task = (rows || []).find((row) => row.documentId === documentId);
    if (task) holders.push({ member, task });
  }
  if (!holders.length) throw new Error(`角色“${step.role}”没有收到节点“${step.name}”待办`);
  if (holders.length > 1) throw new Error(`节点“${step.name}”同时派发给多个审批人`);
  return holders[0];
}

async function approveFlow(type, documentId, flow) {
  const steps = (flow?.nodes || []).filter((step) => step.type === 'approver');
  if (!steps.length) throw new Error('流程没有审批节点');
  for (const step of steps) {
    const { member, task } = await findTaskHolder(step, documentId);
    await must(`/api/approvals/${type}/${documentId}/actions`, {
      method: 'POST', user: member.userId,
      body: { taskId: task.taskId, actionCode: 'APPROVE', opinion: '版本测试审批通过' },
    }, `${member.userId} 审批 ${step.name}`);
  }
}

async function verifyInvoices(type, documentId, formData) {
  const invoices = (formData?.expenseItems || []).map((row) => ({
    invoiceCode: row.invoiceCode, invoiceNo: row.invoiceNo, invoiceType: row.invoiceType, taxRate: row.taxRate,
    invoiceDate: row.invoiceDate, amount: row.amount, taxAmount: row.taxAmount,
    netAmount: row.netAmount, checkCode: row.checkCode,
  }));
  if (!invoices.length) return;
  const result = await must('/api/finance/invoices/verify', {
    method: 'POST', body: { documentType: type, documentId, invoices },
  }, '发票查验');
  if (!result.valid) throw new Error('发票查验未通过：' + JSON.stringify(result.message || result.results));
}

async function getCatalog() { return must('/api/config/catalog', {}, '读取配置目录'); }
async function saveCatalog(tree) {
  await must('/api/config/catalog', { method: 'PUT', body: tree }, '保存配置目录');
  await must('/api/admin/config/catalog/publish', { method: 'POST', body: {} }, '发布配置目录');
}
async function publishForm(key, config) {
  const data = await must(`/api/admin/config/forms/${encodeURIComponent(key)}/publish`, { method: 'POST', body: config }, `发布表单 ${key}`);
  return data.versionId;
}
async function publishFlow(key, flow) {
  const data = await must(`/api/admin/config/flows/${encodeURIComponent(key)}/publish`, { method: 'POST', body: flow }, `发布流程 ${key}`);
  return data.versionId;
}
async function activeForm(key) { return must(`/api/config/forms/${encodeURIComponent(key)}/active`, {}, `读取表单 ${key}`); }
async function activeFlow(key) { return must(`/api/config/flows/${encodeURIComponent(key)}/active`, {}, `读取流程 ${key}`); }

function sourceFor(node, sources) {
  if (node.other?.requirePreapproval !== true) return null;
  const allowed = Array.isArray(node.other.preapprovalFormIds) ? node.other.preapprovalFormIds : [];
  for (const formId of allowed) if (sources.get(formId)) return sources.get(formId);
  return null;
}

async function ensurePreapprovalMappings(catalog) {
  const tree = clone(catalog);
  let patched = 0;
  for (const node of flatten(tree)) {
    if (node.kind !== 'form' || node.other?.requirePreapproval !== true) continue;
    if (Array.isArray(node.other.preapprovalFormIds) && node.other.preapprovalFormIds.length) continue;
    node.other = { ...(node.other || {}), preapprovalFormIds: PREAPPROVAL_MAP[node.id] || PREAPPROVAL_FORM_IDS };
    patched += 1;
  }
  if (patched) {
    await saveCatalog(tree);
    console.log(`测试前临时补齐 ${patched} 个表单的事前审批关联类型`);
  }
  return patched;
}

async function seedPreapprovals(nodes, configs, flows) {
  console.log('\n===== 1. 铺设事前审批真实数据 =====');
  const sources = new Map();
  for (const node of nodes.filter((item) => item.family === 'PREAPPROVAL')) {
    const key = node.formId || node.id;
    const config = configs.get(key);
    const flow = flows.get(key);
    const summary = `VER-预审-${key}-${STAMP}`;
    const payload = buildPayload(node, config, { summary, amount: 100000, source: null });
    const created = await must(`/api/documents/PREAPPROVAL`, { method: 'POST', body: payload }, `创建 ${key}`);
    await must(`/api/documents/PREAPPROVAL/${created.documentId}/submit`, { method: 'POST' }, `提交 ${key}`);
    await approveFlow('PREAPPROVAL', created.documentId, flow);
    const detail = await must(`/api/documents/PREAPPROVAL/${created.documentId}`, {}, `查询 ${key}`);
    const ok = detail.document?.status === 'EFFECTIVE';
    record('preapproval', `${key} 完整审批到 EFFECTIVE`, ok, detail.document?.documentNo || '');
    if (ok) sources.set(key, detail.document.documentNo);
  }
  return sources;
}

function withProbeField(config) {
  const copy = clone(config);
  copy.schema = copy.schema || { fields: [] };
  const field = { key: 'versionProbe', label: '版本探针', type: 'text', required: false, width: 12 };
  if (!copy.schema.fields.some((item) => item.key === field.key)) copy.schema.fields.push(field);
  const group = (copy.groups || [])[0];
  if (group && !(group.fields || []).some((item) => item.key === field.key)) {
    group.fields = [...(group.fields || []), field];
  }
  return copy;
}

function withProbeFlow(flow) {
  const copy = clone(flow);
  const nodes = copy.nodes || [];
  if (!nodes.some((node) => node.id === 'version-probe-approver')) {
    const end = nodes.findIndex((node) => node.type === 'end');
    const probe = { id: 'version-probe-approver', name: '版本探针审批', type: 'approver', role: '店长' };
    if (end >= 0) nodes.splice(end, 0, probe); else nodes.push(probe);
  }
  return copy;
}

async function testFormVersions(node, config, flow, sources) {
  const key = node.formId || node.id;
  const type = node.family;
  const formVersionBefore = config.formVersionId;
  let oldDocId = null;
  let newDocId = null;
  try {
    const source = sourceFor(node, sources);
    if (node.other?.requirePreapproval === true && !source) throw new Error('没有可关联的已生效事前审批单');

    // 修改前创建并提交，审批实例在此刻保存旧流程快照。
    const oldPayload = buildPayload(node, config, {
      summary: `VER-旧-${type}-${key}-${STAMP}`, amount: 1000,
      source, invoiceNo: `VER-INV-${STAMP}-${++sequence}`,
    });
    const oldDoc = await must(`/api/documents/${type}`, { method: 'POST', body: oldPayload }, `创建修改前单据 ${key}`);
    oldDocId = oldDoc.documentId;
    if (Number(oldDoc.formVersionId) !== Number(formVersionBefore)) throw new Error(`旧单据版本不符：${oldDoc.formVersionId} ≠ ${formVersionBefore}`);
    if (node.other?.needInvoice) await verifyInvoices(type, oldDocId, oldDoc.formData);
    await must(`/api/documents/${type}/${oldDocId}/submit`, { method: 'POST' }, `提交修改前单据 ${key}`);

    // 修改表单和流程，发布新版本。
    const newFormVersion = await publishForm(key, withProbeField(config));
    const newFlowVersion = await publishFlow(key, withProbeFlow(flow));
    const currentForm = await activeForm(key);
    const currentFlow = await activeFlow(key);
    const oldVersion = await must(`/api/config/forms/${encodeURIComponent(key)}/versions/${formVersionBefore}`, {}, `读取旧版本 ${key}`);
    const oldKeys = fieldList(oldVersion).map((field) => field.key);
    const currentKeys = fieldList(currentForm).map((field) => field.key);
    const hasProbe = currentKeys.includes('versionProbe');
    const oldHasProbe = oldKeys.includes('versionProbe');
    record('version', `${key} 表单版本更新`, Number(currentForm.formVersionId) === Number(newFormVersion) && hasProbe && !oldHasProbe,
      `old=${formVersionBefore} new=${newFormVersion}`);
    record('version', `${key} 流程版本更新`, Number(currentFlow.flowVersionId) === Number(newFlowVersion)
      && (currentFlow.nodes || []).some((item) => item.id === 'version-probe-approver'), `newFlow=${newFlowVersion}`);

    // 修改前已提交的单据必须继续走旧流程快照。
    await approveFlow(type, oldDocId, flow);
    const oldDetail = await must(`/api/documents/${type}/${oldDocId}`, {}, `旧单据详情 ${key}`);
    const oldStatus = oldDetail.document?.status;
    const oldHistory = (oldDetail.history || []).map((item) => item.nodeCode);
    const expectedOldStatus = type === 'PREAPPROVAL' ? 'EFFECTIVE' : 'APPROVED';
    record('version', `${key} 修改前单据继续旧流程`, oldStatus === expectedOldStatus && !oldHistory.includes('版本探针审批'),
      `status=${oldStatus} history=${oldHistory.join('→')}`);

    // 修改后新建单据必须使用新表单版本和新流程版本。
    const newPayload = buildPayload(node, currentForm, {
      summary: `VER-新-${type}-${key}-${STAMP}`, amount: 1200,
      source, invoiceNo: `VER-INV-${STAMP}-${++sequence}`,
    });
    newPayload.formVersionId = newFormVersion;
    const newDoc = await must(`/api/documents/${type}`, { method: 'POST', body: newPayload }, `创建修改后单据 ${key}`);
    newDocId = newDoc.documentId;
    if (Number(newDoc.formVersionId) !== Number(newFormVersion)) throw new Error(`新单据版本不符：${newDoc.formVersionId} ≠ ${newFormVersion}`);
    if (node.other?.needInvoice) await verifyInvoices(type, newDocId, newDoc.formData);
    await must(`/api/documents/${type}/${newDocId}/submit`, { method: 'POST' }, `提交修改后单据 ${key}`);
    await approveFlow(type, newDocId, currentFlow);
    const newDetail = await must(`/api/documents/${type}/${newDocId}`, {}, `新单据详情 ${key}`);
    const newStatus = newDetail.document?.status;
    const newHistory = (newDetail.history || []).map((item) => item.nodeCode);
    const expectedNewStatus = type === 'PREAPPROVAL' ? 'EFFECTIVE' : 'APPROVED';
    record('version', `${key} 修改后单据走新流程`, newStatus === expectedNewStatus && newHistory.includes('版本探针审批'),
      `status=${newStatus} history=${newHistory.join('→')}`);
  } finally {
    // 恢复原始表单/流程内容；版本号会继续递增，但生效内容回到原样。
    try { await publishForm(key, config); } catch (error) { failures.push(`[restore] ${key} 表单恢复失败: ${error.message}`); }
    try { await publishFlow(key, flow); } catch (error) { failures.push(`[restore] ${key} 流程恢复失败: ${error.message}`); }
  }
}

async function testStructure(nodes, configs, flows) {
  console.log('\n===== 0. 菜单与表单结构覆盖 =====');
  const families = new Map();
  for (const node of nodes) families.set(node.family, (families.get(node.family) || 0) + 1);
  record('structure', '覆盖四类单据家族', ['PREAPPROVAL', 'REIMBURSEMENT', 'ADVANCE', 'LOAN'].every((family) => families.has(family)),
    [...families.entries()].map(([family, count]) => `${family}:${count}`).join(', '));

  for (const node of nodes) {
    const key = node.formId || node.id;
    const config = configs.get(key);
    const flow = flows.get(key);
    const fields = fieldList(config);
    const approvers = (flow?.nodes || []).filter((step) => step.type === 'approver');
    const rolesReady = approvers.every((step) => roleMemberList(step.role).length > 0);
    record('structure', `${key} 菜单/表单/流程可解析`,
      !!config && !!flow && fields.length > 0 && approvers.length > 0 && rolesReady,
      `fields=${fields.length} approvers=${approvers.map((step) => step.name + '/' + step.role).join('→')}`);
    // 结构阶段同时验证当前生效版本指针可读。
    record('structure', `${key} 生效版本指针`, Number(node.formConfigId) > 0 && Number(node.flowConfigId) > 0,
      `form=${node.formConfigId} flow=${node.flowConfigId}`);
  }
}

async function testBoundaries(nodes, configs, flows, sources) {
  console.log('\n===== 3. 版本与审批边界 =====');
  const node = nodes.find((item) => item.id === 'travel-preapproval');
  const key = node.formId || node.id;
  const original = configs.get(key);
  const originalFlow = flows.get(key);
  const source = sourceFor(node, sources);

  // 3.1 非法表单版本应创建失败。
  const invalid = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: {
    ...buildPayload(node, original, { summary: `VER-非法版本-${STAMP}`, amount: 1000, source }),
    formVersionId: 999999,
  } });
  record('boundary', '非法表单版本创建被拒绝', invalid.status >= 400 && invalid.status < 500, `HTTP ${invalid.status}`);

  // 3.2 旧草稿在新表单版本下仍按旧版本校验；新草稿缺少新必填字段应被拦截。
  const oldDraftPayload = buildPayload(node, original, { summary: `VER-旧草稿-${STAMP}`, amount: 1000, source });
  const oldDraft = await must('/api/documents/PREAPPROVAL', { method: 'POST', body: oldDraftPayload }, '创建旧草稿');
  const requiredConfig = clone(original);
  requiredConfig.schema = requiredConfig.schema || { fields: [] };
  requiredConfig.schema.fields.push({ key: 'versionRequired', label: '版本必填字段', type: 'text', required: true });
  const group = (requiredConfig.groups || [])[0];
  if (group) group.fields = [...(group.fields || []), { key: 'versionRequired', label: '版本必填字段', type: 'text', required: true }];
  const requiredVersion = await publishForm(key, requiredConfig);
  const oldSubmit = await call(`/api/documents/PREAPPROVAL/${oldDraft.documentId}/submit`, { method: 'POST' });
  record('boundary', '修改前草稿按旧表单版本提交', oldSubmit.status === 200, `HTTP ${oldSubmit.status}`);
  if (oldSubmit.status === 200) {
    await approveFlow('PREAPPROVAL', oldDraft.documentId, originalFlow);
    const detail = await must(`/api/documents/PREAPPROVAL/${oldDraft.documentId}`, {}, '旧草稿详情');
    record('boundary', '旧草稿最终状态 EFFECTIVE', detail.document?.status === 'EFFECTIVE', detail.document?.status);
  }

  const newMissing = buildPayload(node, await activeForm(key), { summary: `VER-缺必填-${STAMP}`, amount: 1000, source });
  newMissing.formVersionId = requiredVersion;
  delete newMissing.formData.versionRequired;
  const missingDoc = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: newMissing });
  if (missingDoc.status === 200) {
    const missingSubmit = await call(`/api/documents/PREAPPROVAL/${missingDoc.json.data.documentId}/submit`, { method: 'POST' });
    record('boundary', '新表单缺少新必填字段被拦截', missingSubmit.status >= 400 && missingSubmit.status < 500, `HTTP ${missingSubmit.status}`);
    await call(`/api/documents/PREAPPROVAL/${missingDoc.json.data.documentId}`, { method: 'DELETE' });
  } else record('boundary', '新表单缺少新必填字段被拦截', false, `创建失败 HTTP ${missingDoc.status}`);
  await publishForm(key, original);

  // 3.3 流程修改后提交的旧草稿使用新流程（流程在提交时解析）。
  const draftPayload = buildPayload(node, original, { summary: `VER-改流程草稿-${STAMP}`, amount: 1000, source });
  const draft = await must('/api/documents/PREAPPROVAL', { method: 'POST', body: draftPayload }, '创建流程边界草稿');
  const probeFlow = withProbeFlow(originalFlow);
  const probeVersion = await publishFlow(key, probeFlow);
  const draftSubmit = await call(`/api/documents/PREAPPROVAL/${draft.documentId}/submit`, { method: 'POST' });
  record('boundary', '流程修改后提交草稿使用新流程', draftSubmit.status === 200, `HTTP ${draftSubmit.status}`);
  if (draftSubmit.status === 200) {
    await approveFlow('PREAPPROVAL', draft.documentId, await activeFlow(key));
    const detail = await must(`/api/documents/PREAPPROVAL/${draft.documentId}`, {}, '流程边界详情');
    const history = (detail.history || []).map((item) => item.nodeCode);
    record('boundary', '流程边界单据经过新增审批节点',
      detail.document?.status === 'EFFECTIVE' && history.includes('版本探针审批'), history.join('→'));
  }
  await publishFlow(key, originalFlow);
  void probeVersion;

  // 3.4 未关联/错误关联事前审批。
  const noSource = await call('/api/documents/REIMBURSEMENT', { method: 'POST', body: buildPayload(nodes.find((item) => item.id === 'travel'), configs.get('travel'), {
    summary: `VER-无事前审批-${STAMP}`, amount: 1000, source: null, invoiceNo: `VER-INV-${STAMP}-${++sequence}`,
  }) });
  if (noSource.status === 200) {
    const submit = await call(`/api/documents/REIMBURSEMENT/${noSource.json.data.documentId}/submit`, { method: 'POST' });
    record('boundary', '缺少关联事前审批提交流程被拦截', submit.status >= 400 && submit.status < 500, `HTTP ${submit.status}`);
    await call(`/api/documents/REIMBURSEMENT/${noSource.json.data.documentId}`, { method: 'DELETE' });
  } else record('boundary', '缺少关联事前审批提交流程被拦截', false, `创建失败 HTTP ${noSource.status}`);

  // 3.5 非审批角色越权审批。
  const guardPayload = buildPayload(node, original, { summary: `VER-越权-${STAMP}`, amount: 1000, source });
  const guardDoc = await must('/api/documents/PREAPPROVAL', { method: 'POST', body: guardPayload }, '创建越权测试单');
  await must(`/api/documents/PREAPPROVAL/${guardDoc.documentId}/submit`, { method: 'POST' }, '提交越权测试单');
  const firstStep = (originalFlow.nodes || []).find((item) => item.type === 'approver');
  const { task } = await findTaskHolder(firstStep, guardDoc.documentId);
  const forbidden = await call(`/api/approvals/PREAPPROVAL/${guardDoc.documentId}/actions`, {
    method: 'POST', user: APPLICANT, body: { taskId: task.taskId, actionCode: 'APPROVE', opinion: '越权' },
  });
  record('boundary', '非审批角色不能审批', forbidden.status === 403 || forbidden.status === 404, `HTTP ${forbidden.status}`);
  // 用合法角色完成，避免遗留待办。
  await approveFlow('PREAPPROVAL', guardDoc.documentId, originalFlow);
}

async function testMenuUpdates() {
  console.log('\n===== 4. 菜单名称/启停/临时目录 =====');
  const catalog = await getCatalog();
  const node = findNode(catalog, 'travel-preapproval');
  const originalName = node.name;
  const originalEnabled = node.enabled;
  node.name = '出差申请-版本测试';
  await saveCatalog(catalog);
  const renamed = findNode(await getCatalog(), 'travel-preapproval');
  record('menu', '菜单重命名立即生效', renamed?.name === '出差申请-版本测试', renamed?.name || '');
  const renameRestore = await getCatalog();
  findNode(renameRestore, 'travel-preapproval').name = originalName;
  await saveCatalog(renameRestore);

  const current = await getCatalog();
  const target = findNode(current, 'travel-preapproval');
  target.enabled = false;
  await saveCatalog(current);
  const disabled = findNode(await getCatalog(), 'travel-preapproval');
  record('menu', '表单停用状态立即生效', disabled?.enabled === false, String(disabled?.enabled));
  const restoreTree = await getCatalog();
  findNode(restoreTree, 'travel-preapproval').enabled = originalEnabled !== false;
  await saveCatalog(restoreTree);

  const withTemp = await getCatalog();
  const preapprovalRoot = findNode(withTemp, 'PREAPPROVAL');
  if (preapprovalRoot && !findNode(withTemp, 'version-temp-folder')) {
    preapprovalRoot.children = preapprovalRoot.children || [];
    preapprovalRoot.children.push({ id: 'version-temp-folder', name: '版本测试临时目录', kind: 'folder', enabled: true, ownForm: true, ownFlow: true, children: [] });
    await saveCatalog(withTemp);
    record('menu', '临时目录可添加', !!findNode(await getCatalog(), 'version-temp-folder'), '');
    const cleanup = await getCatalog();
    const root = findNode(cleanup, 'PREAPPROVAL');
    root.children = (root.children || []).filter((item) => item.id !== 'version-temp-folder');
    await saveCatalog(cleanup);
    record('menu', '临时目录可删除', !findNode(await getCatalog(), 'version-temp-folder'), '');
  }
}

async function main() {
  const started = Date.now();
  console.log('配置版本与审批测试开始：' + BASE + ' stamp=' + STAMP);
  const originalCatalog = await getCatalog();
  let patched = 0;
  let nodes = [];
  const configs = new Map();
  const flows = new Map();
  try {
    patched = await ensurePreapprovalMappings(originalCatalog);
    await loadRoles();
    const catalog = await getCatalog();
    nodes = flatten(catalog).filter((node) => node.kind === 'form');
    console.log(`发现 ${nodes.length} 个表单节点`);
    for (const node of nodes) {
      const key = node.formId || node.id;
      configs.set(key, await activeForm(key));
      flows.set(key, await activeFlow(key));
    }

    await testStructure(nodes, configs, flows);
    const sources = await seedPreapprovals(nodes, configs, flows);

    console.log('\n===== 2. 全表单修改前后版本审批 =====');
    for (const node of nodes) {
      const key = node.formId || node.id;
      try {
        await testFormVersions(node, configs.get(key), flows.get(key), sources);
        console.log(`  [PASS] 版本链路 ${node.family}/${key}`);
      } catch (error) {
        record('version', `${key} 版本链路`, false, error.message);
      }
    }

    await testBoundaries(nodes, configs, flows, sources);
    await testMenuUpdates();
  } finally {
    // 恢复测试前的目录名称、启停、事前审批映射；表单/流程内容已在每个用例中单独恢复。
    try { await saveCatalog(originalCatalog); } catch (error) { failures.push('[restore] 恢复原始目录失败: ' + error.message); }
    if (patched) console.log('已恢复测试前的配置目录');
  }

  console.log('\n===== 测试汇总 =====');
  for (const [area, value] of Object.entries(stats)) console.log(`${area}: pass=${value.pass} fail=${value.fail}`);
  if (failures.length) {
    console.log('失败明细:');
    failures.forEach((failure) => console.log('  - ' + failure));
  }
  console.log(`耗时 ${((Date.now() - started) / 1000).toFixed(1)}s`);
  process.exitCode = failures.length ? 1 : 0;
}

main().catch((error) => { console.error('测试脚本异常:', error); process.exitCode = 1; });
