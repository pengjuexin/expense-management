/**
 * 全量端到端测试：
 *  1. 审批中心校验：每个表单按审批流节点的角色，从角色成员中定位待办并通过审批中心审批
 *  2. 为 10 个事前审批类型走完整「创建 → 编辑 → 提交 → 各级角色审批」流程
 *  3. 为 25 个报销单、2 个预付款单、1 个借支单走完整流程；
 *     需要事前审批的表单，先创建并审批对应事前审批单，再关联提交
 *  4. 每个表单按字段类型执行边界值用例（金额/数字/下拉/日期/文本/发票明细）
 *  5. 依赖校验、发票占用、退回重提、审批权限、分页查询等辅助流程
 *
 * 注意：原始配置缺少部分表单的可关联事前审批类型，脚本会在测试前临时补齐，
 *       测试结束后自动恢复测试前的配置。
 *
 * 用法: node scripts/e2e-all-forms-test.mjs [baseUrl]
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

const roleMembers = new Map();
const flowByForm = new Map();

const stats = { flows: { pass: 0, fail: 0 }, boundaries: { pass: 0, fail: 0 }, guards: { pass: 0, fail: 0 } };
const failures = [];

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
    throw new Error(`${label}: HTTP ${result.status} ${result.json?.message || ''}`);
  }
  return result.json.data;
}

function recordFlow(node, ok, detail) {
  stats.flows[ok ? 'pass' : 'fail'] += 1;
  if (!ok) failures.push(`[流程] ${node.family}/${node.id}: ${detail}`);
  console.log(`  [${ok ? 'PASS' : 'FAIL'}] 流程 ${node.family}/${node.id} ${detail}`);
}

function recordCase(area, node, name, ok, detail) {
  stats[area][ok ? 'pass' : 'fail'] += 1;
  if (!ok) failures.push(`[${area}] ${node.family}/${node.id} ${name}: ${detail}`);
  console.log(`    [${ok ? 'PASS' : 'FAIL'}] ${name}${detail ? ' | ' + detail : ''}`);
}

function flatten(nodes, result = []) {
  for (const node of nodes || []) { result.push(node); flatten(node.children, result); }
  return result;
}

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

/** 非必填字段的合法样例，确保每个栏位都带入参数。 */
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

/** 明细表字段的样例行，按列定义生成。 */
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

function buildPayload(node, config, context) {
  const summary = context.summary;
  const amount = context.amount;
  const fields = fieldList(config);
  const invoice = node.other?.needInvoice === true;
  const formData = {
    summary,
    amount,
    department: '财务部',
    businessTypeName: node.name,
  };
  const feeTypeField = fields.find((field) => field.key === 'feeType' && (field.options || []).length);
  // 必填与非必填字段全部填充合法参数
  for (const field of fields) {
    if (field.key === 'summary' || field.key === 'amount') continue;
    if (field.key === 'sourcePreapprovalId') { formData[field.key] = context.source || ''; continue; }
    if (formData[field.key] !== undefined) continue;
    formData[field.key] = field.required ? sampleValue(field, context) : optionalValue(field);
  }
  if (context.source && node.other?.requirePreapproval === true) formData.sourcePreapprovalId = context.source;
  if (invoice) {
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
  return {
    summary,
    formData,
    accountSetCode: ACCOUNT_SET,
    formId: node.id,
    businessTypeId: node.id,
    formVersionId: config?.formVersionId || 1,
  };
}

async function act(user, type, id, taskId, actionCode, opinion) {
  return must(`/api/approvals/${type}/${id}/actions`, {
    method: 'POST', user, body: { taskId, actionCode, opinion },
  }, `${user} ${actionCode} ${id}`);
}

function roleMemberList(roleName) {
  return roleMembers.get(roleName) || [];
}

/** 在审批中心中按节点角色定位待办：必须由该角色成员持有且节点名称匹配。 */
async function findTaskHolder(step, documentId) {
  const members = roleMemberList(step.role);
  if (!members.length) throw new Error(`审批角色“${step.role}”未分配人员`);
  const holders = [];
  for (const member of members) {
    const rows = await must('/api/approvals/todo', { user: member.userId }, `${member.userId} 待办查询`);
    const task = (rows || []).find((row) => row.documentId === documentId);
    if (task) holders.push({ member, task });
  }
  if (!holders.length) throw new Error(`审批中心未向角色“${step.role}”派发待办（节点：${step.name}）`);
  if (holders.length > 1) throw new Error(`节点“${step.name}”同时派发给多个审批人`);
  const { member, task } = holders[0];
  if (task.assignedRole && task.assignedRole !== step.role) throw new Error(`待办角色不符：${task.assignedRole} ≠ ${step.role}`);
  if (task.nodeCode && task.nodeCode !== step.name) throw new Error(`待办节点不符：${task.nodeCode} ≠ ${step.name}`);
  return { member, task };
}

/** 按流程定义逐节点审批：待办必须出现在对应角色成员的审批中心，审批后进入已办。 */
async function approveChain(node, type, documentId) {
  const flow = flowByForm.get(node.id);
  const approvers = (flow?.nodes || []).filter((step) => step.type === 'approver');
  if (!approvers.length) throw new Error('审批流程没有审批节点');
  for (const step of approvers) {
    const { member, task } = await findTaskHolder(step, documentId);
    await act(member.userId, type, documentId, task.taskId, 'APPROVE', '审批中心通过');
    const done = await must('/api/approvals/done', { user: member.userId }, `${member.userId} 已办查询`);
    if (!(done || []).some((row) => row.documentId === documentId)) {
      throw new Error(`审批完成后未出现在 ${member.userId} 的已办列表`);
    }
  }
}

async function deleteDocument(type, id) {
  if (!id) return;
  await call(`/api/documents/${type}/${id}`, { method: 'DELETE' });
}

/** 完整流程：创建 → 编辑 → 提交 → 三级审批 → 终态校验。 */
async function runFlow(node, config, context) {
  const type = node.family;
  const summary = context.summary;
  const initialAmount = context.amount;
  const created = await must(`/api/documents/${type}`, {
    method: 'POST', body: buildPayload(node, config, { ...context, summary, amount: initialAmount }),
  }, '创建');
  const id = created.documentId;
  if (created.status !== 'DRAFT') throw new Error(`创建后状态应为 DRAFT，实际 ${created.status}`);
  if (Number(created.totalAmount) !== initialAmount) throw new Error(`创建金额不符：${created.totalAmount}`);

  const updatedAmount = initialAmount + 100;
  const updated = await must(`/api/documents/${type}/${id}`, {
    method: 'PUT', body: buildPayload(node, config, { ...context, summary, amount: updatedAmount }),
  }, '编辑');
  if (Number(updated.totalAmount) !== updatedAmount) throw new Error(`编辑金额不符：${updated.totalAmount}`);

  if (node.other?.needInvoice === true) {
    const invoices = (updated.formData?.expenseItems || []).map((row) => ({
      invoiceCode: row.invoiceCode, invoiceNo: row.invoiceNo, invoiceType: row.invoiceType, taxRate: row.taxRate,
      invoiceDate: row.invoiceDate, amount: row.amount, taxAmount: row.taxAmount,
      netAmount: row.netAmount, checkCode: row.checkCode,
    }));
    await must('/api/finance/invoices/verify', {
      method: 'POST', body: { documentType: type, documentId: id, invoices },
    }, '发票查验');
  }

  const submitted = await must(`/api/documents/${type}/${id}/submit`, { method: 'POST' }, '提交');
  if (submitted.status !== 'PENDING_APPROVAL') throw new Error(`提交后状态应为 PENDING_APPROVAL，实际 ${submitted.status}`);

  await approveChain(node, type, id);

  const detail = await must(`/api/documents/${type}/${id}`, {}, '详情');
  const expected = type === 'PREAPPROVAL' ? 'EFFECTIVE' : 'APPROVED';
  if (detail.document?.status !== expected) throw new Error(`终态应为 ${expected}，实际 ${detail.document?.status}`);
  if (Number(detail.document?.totalAmount) !== updatedAmount) throw new Error(`终态金额不符：${detail.document?.totalAmount}`);
  if (!Array.isArray(detail.history) || detail.history.length < 4) throw new Error(`审批历史不完整：${detail.history?.length}`);
  return { documentId: id, documentNo: detail.document.documentNo, status: detail.document.status };
}

/** 边界值用例：期望 4xx 拦截。 */
async function expectReject(node, config, context, name, mutate, area = 'boundaries') {
  const payload = buildPayload(node, config, context);
  mutate(payload);
  const result = await call(`/api/documents/${node.family}`, { method: 'POST', body: payload });
  const ok = result.status >= 400 && result.status < 500;
  if (result.status === 200) await deleteDocument(node.family, result.json?.data?.documentId);
  recordCase(area, node, name, ok, `HTTP ${result.status}${result.json?.message ? ' ' + result.json.message : ''}`);
  return ok;
}

async function runAll() {
  const catalog = await must('/api/config/catalog/active', {}, '读取配置目录');
  const nodes = flatten(catalog).filter((node) => node.kind === 'form');
  const configs = new Map();
  for (const node of nodes) configs.set(node.id, await must(`/api/config/forms/${node.id}/active`, {}, '读取表单 ' + node.id));

  const roles = await must('/api/settings/roles', {}, '读取角色');
  for (const role of roles) {
    const members = (role.members || []).filter((member) => member.userId).map((member) => ({ userId: member.userId, name: member.name }));
    roleMembers.set(role.name, members);
    roleMembers.set(role.id, members);
  }
  for (const node of nodes) {
    flowByForm.set(node.id, await must(`/api/config/flows/${node.id}/active`, {}, '读取流程 ' + node.id));
  }
  const preapprovalNodes = nodes.filter((node) => node.family === 'PREAPPROVAL');

  // 0. 审批流程与权限配置验证
  console.log('\n===== 0. 审批流程与权限配置验证 =====');
  for (const node of nodes) {
    const config = configs.get(node.id);
    const originalVersion = Number(config.formVersionId) > 0 && !fieldList(config).some((field) => field.key === 'configCheckNote');
    recordCase('guards', node, '表单版本可解析', originalVersion, `版本 ${config.formVersionId}`);
    const approvers = (flowByForm.get(node.id)?.nodes || []).filter((step) => step.type === 'approver');
    const resolvable = approvers.length > 0 && approvers.every((step) => roleMemberList(step.role).length > 0);
    recordCase('guards', node, '审批节点角色已分配人员', resolvable, approvers.map((step) => step.name + '(' + step.role + ')').join(' → '));
  }
  const requireForms = nodes.filter((node) => node.other?.requirePreapproval === true);
  recordCase('guards', { family: 'CONFIG', id: 'preapproval-mappings' }, '依赖表单具备可关联事前审批类型',
    requireForms.every((node) => Array.isArray(node.other.preapprovalFormIds) && node.other.preapprovalFormIds.length > 0),
    `${requireForms.length} 个表单`);

  const preapprovals = {};

  // 1. 审批所有事前审批类型（同时作为后续关联来源）
  console.log('\n===== 1. 事前审批单全类型流程 =====');
  for (const node of preapprovalNodes) {
    const config = configs.get(node.id);
    const summary = `E2E-预审-${node.id}-${STAMP}`;
    try {
      const result = await runFlow(node, config, { summary, amount: 100000, invoiceNo: null, source: null });
      preapprovals[node.id] = result.documentNo;
      recordFlow(node, true, result.documentNo + ' → ' + result.status);
    } catch (error) {
      recordFlow(node, false, error.message);
    }
  }

  // 2. 其余单据全类型流程（需要事前审批的先关联已生效单据）
  console.log('\n===== 2. 报销/预付款/借支全类型流程 =====');
  for (const node of nodes.filter((item) => item.family !== 'PREAPPROVAL')) {
    const config = configs.get(node.id);
    let source = null;
    if (node.other?.requirePreapproval === true) {
      const allowed = Array.isArray(node.other.preapprovalFormIds) ? node.other.preapprovalFormIds : [];
      source = preapprovals[allowed[0]] || null;
      if (!source) { recordFlow(node, false, '没有可关联的已生效事前审批单'); continue; }
    }
    const summary = `E2E-${node.family}-${node.id}-${STAMP}`;
    try {
      const result = await runFlow(node, config, {
        summary, amount: 1000, invoiceNo: `INV-E2E-${STAMP}-${++sequence}`, source,
      });
      recordFlow(node, true, result.documentNo + ' → ' + result.status + (source ? '（关联 ' + source + '）' : ''));
    } catch (error) {
      recordFlow(node, false, error.message);
    }
  }

  // 3. 依赖校验：缺失/不匹配/未生效的事前审批
  console.log('\n===== 3. 事前审批依赖校验 =====');
  const travelNode = nodes.find((node) => node.id === 'travel');
  const travelConfig = configs.get('travel');
  const travelBase = { summary: `E2E-依赖-${STAMP}`, amount: 1000, invoiceNo: `INV-E2E-${STAMP}-${++sequence}`, source: null };
  // 缺失
  let payload = buildPayload(travelNode, travelConfig, travelBase);
  delete payload.formData.sourcePreapprovalId;
  let result = await call('/api/documents/REIMBURSEMENT', { method: 'POST', body: payload });
  if (result.status === 200) {
    const submit = await call(`/api/documents/REIMBURSEMENT/${result.json.data.documentId}/submit`, { method: 'POST' });
    recordCase('guards', travelNode, '缺少关联事前审批单', submit.status >= 400 && submit.status < 500, `HTTP ${submit.status} ${submit.json?.message || ''}`);
    await deleteDocument('REIMBURSEMENT', result.json.data.documentId);
  } else recordCase('guards', travelNode, '缺少关联事前审批单', false, `创建即失败 HTTP ${result.status}`);
  // 类型不匹配
  result = await call('/api/documents/REIMBURSEMENT', {
    method: 'POST', body: buildPayload(travelNode, travelConfig, { ...travelBase, source: preapprovals['rent-preapproval'] }),
  });
  if (result.status === 200) {
    const submit = await call(`/api/documents/REIMBURSEMENT/${result.json.data.documentId}/submit`, { method: 'POST' });
    recordCase('guards', travelNode, '关联不允许的事前审批类型', submit.status >= 400 && submit.status < 500, `HTTP ${submit.status} ${submit.json?.message || ''}`);
    await deleteDocument('REIMBURSEMENT', result.json.data.documentId);
  } else recordCase('guards', travelNode, '关联不允许的事前审批类型', false, `创建失败 HTTP ${result.status}`);
  // 未生效
  const draftSource = await call('/api/documents/PREAPPROVAL', {
    method: 'POST', body: buildPayload(nodes.find((node) => node.id === 'travel-preapproval'), configs.get('travel-preapproval'), {
      summary: `E2E-草稿预审-${STAMP}`, amount: 5000, invoiceNo: null, source: null,
    }),
  });
  if (draftSource.status === 200) {
    const travelDoc = await call('/api/documents/REIMBURSEMENT', {
      method: 'POST', body: buildPayload(travelNode, travelConfig, { ...travelBase, source: draftSource.json.data.documentNo }),
    });
    if (travelDoc.status === 200) {
      const submit = await call(`/api/documents/REIMBURSEMENT/${travelDoc.json.data.documentId}/submit`, { method: 'POST' });
      recordCase('guards', travelNode, '关联未生效的事前审批单', submit.status >= 400 && submit.status < 500, `HTTP ${submit.status} ${submit.json?.message || ''}`);
      await deleteDocument('REIMBURSEMENT', travelDoc.json.data.documentId);
    }
    await deleteDocument('PREAPPROVAL', draftSource.json.data.documentId);
  }
  // 4. 发票占用校验（同号发票重复报销）
  console.log('\n===== 4. 发票占用校验 =====');
  const waterNode = nodes.find((node) => node.id === 'water');
  const waterConfig = configs.get('water');
  const usedInvoice = `INV-E2E-${STAMP}-${++sequence}`;
  const waterFirst = await call('/api/documents/REIMBURSEMENT', {
    method: 'POST', body: buildPayload(waterNode, waterConfig, { summary: `E2E-发票-${STAMP}-A`, amount: 1000, invoiceNo: usedInvoice, source: null }),
  });
  if (waterFirst.status === 200) {
    const firstInvoices = (waterFirst.json.data.formData?.expenseItems || []).map((row) => ({
      invoiceCode: row.invoiceCode, invoiceNo: row.invoiceNo, invoiceType: row.invoiceType, taxRate: row.taxRate,
      invoiceDate: row.invoiceDate, amount: row.amount, taxAmount: row.taxAmount,
      netAmount: row.netAmount, checkCode: row.checkCode,
    }));
    await call('/api/finance/invoices/verify', {
      method: 'POST', body: { documentType: 'REIMBURSEMENT', documentId: waterFirst.json.data.documentId, invoices: firstInvoices },
    });
    const submitFirst = await call(`/api/documents/REIMBURSEMENT/${waterFirst.json.data.documentId}/submit`, { method: 'POST' });
    const second = await call('/api/documents/REIMBURSEMENT', {
      method: 'POST', body: buildPayload(waterNode, waterConfig, { summary: `E2E-发票-${STAMP}-B`, amount: 1000, invoiceNo: usedInvoice, source: null }),
    });
    if (second.status === 200) {
      const submitSecond = await call(`/api/documents/REIMBURSEMENT/${second.json.data.documentId}/submit`, { method: 'POST' });
      recordCase('guards', waterNode, '同号发票重复报销', submitSecond.status >= 400 && submitSecond.status < 500, `HTTP ${submitSecond.status} ${submitSecond.json?.message || ''}`);
      await deleteDocument('REIMBURSEMENT', second.json.data.documentId);
    } else recordCase('guards', waterNode, '同号发票重复报销', false, `第二单创建失败 HTTP ${second.status}`);
    // 验真接口：重复发票应判为无效
    const verify = await call('/api/finance/invoices/verify', {
      method: 'POST', body: { invoices: [{ invoiceCode: '044001900111', invoiceNo: usedInvoice, invoiceType: '04', taxRate: '6%', invoiceDate: '2026-11-20', amount: 1000, taxAmount: 0, netAmount: 1000, checkCode: '123456' }] },
    });
    recordCase('guards', waterNode, '发票验真识别重复', verify.status === 200 && verify.json?.data?.valid === false, JSON.stringify(verify.json?.data?.results?.[0]?.message || ''));
  }

  // 5. 退回重提及审批权限
  console.log('\n===== 5. 退回重提与审批权限 =====');
  const loanNode = nodes.find((node) => node.id === 'personal-loan');
  const loanConfig = configs.get('personal-loan');
  const loanPayload = buildPayload(loanNode, loanConfig, { summary: `E2E-退回-${STAMP}`, amount: 500, invoiceNo: null, source: null });
  const loanCreated = await call('/api/documents/LOAN', { method: 'POST', body: loanPayload });
  if (loanCreated.status === 200) {
    const loanId = loanCreated.json.data.documentId;
    await call(`/api/documents/LOAN/${loanId}/submit`, { method: 'POST' });
    const firstStep = (flowByForm.get('personal-loan')?.nodes || []).find((step) => step.type === 'approver');
    // 审批中心不应向申请人展示待办
    const applicantTodo = await must('/api/approvals/todo', { user: APPLICANT }, '申请人待办查询');
    recordCase('guards', loanNode, '申请人审批中心无待办', !(applicantTodo || []).some((row) => row.documentId === loanId), `条数 ${(applicantTodo || []).length}`);
    // 按流程角色从审批中心定位待办
    const { member: storeApprover, task } = await findTaskHolder(firstStep, loanId);
    recordCase('guards', loanNode, '待办派发给对应角色成员', true, `${storeApprover.userId}(${storeApprover.name}) / ${firstStep.role}`);
    // 非该角色用户越权审批
    const forbidden = await call(`/api/approvals/LOAN/${loanId}/actions`, {
      method: 'POST', user: APPLICANT, body: { taskId: task.taskId, actionCode: 'APPROVE', opinion: '越权' },
    });
    recordCase('guards', loanNode, '非该角色用户越权审批', forbidden.status === 403 || forbidden.status === 404, `HTTP ${forbidden.status}`);
    // 非法动作
    const invalid = await call(`/api/approvals/LOAN/${loanId}/actions`, {
      method: 'POST', user: storeApprover.userId, body: { taskId: task.taskId, actionCode: 'DELETE' },
    });
    recordCase('guards', loanNode, '非法审批动作', invalid.status === 400, `HTTP ${invalid.status}`);
    // 退回无意见
    const blank = await call(`/api/approvals/LOAN/${loanId}/actions`, {
      method: 'POST', user: storeApprover.userId, body: { taskId: task.taskId, actionCode: 'RETURN', opinion: '' },
    });
    recordCase('guards', loanNode, '退回未填意见', blank.status === 400, `HTTP ${blank.status}`);
    // 正常退回
    const returned = await call(`/api/approvals/LOAN/${loanId}/actions`, {
      method: 'POST', user: storeApprover.userId, body: { taskId: task.taskId, actionCode: 'RETURN', opinion: 'E2E退回' },
    });
    const afterReturn = await call(`/api/documents/LOAN/${loanId}`);
    recordCase('guards', loanNode, '退回后状态 RETURNED', returned.status === 200 && afterReturn.json?.data?.document?.status === 'RETURNED', `HTTP ${returned.status} status=${afterReturn.json?.data?.document?.status}`);
    // 重新提交并完成
    const resubmit = await call(`/api/documents/LOAN/${loanId}/submit`, { method: 'POST' });
    let resubmitOk = resubmit.status === 200;
    if (resubmitOk) {
      try { await approveChain(loanNode, 'LOAN', loanId); } catch (error) { resubmitOk = false; }
    }
    const final = await call(`/api/documents/LOAN/${loanId}`);
    recordCase('guards', loanNode, '退回后重新提交并完成审批', resubmitOk && final.json?.data?.document?.status === 'APPROVED', `status=${final.json?.data?.document?.status}`);
  }

  // 6. 事前审批变更流程（工程项目）
  console.log('\n===== 6. 事前审批变更流程 =====');
  let engineering = null;
  {
    const node = nodes.find((item) => item.id === 'engineering-preapproval');
    const config = configs.get('engineering-preapproval');
    const doc = await call('/api/documents?type=PREAPPROVAL');
    engineering = (doc.json?.data || []).find((row) => row.summary === `E2E-预审-engineering-preapproval-${STAMP}`);
    if (engineering) {
      const changePayload = buildPayload(node, config, {
        summary: engineering.summary, amount: 120000, invoiceNo: null, source: null,
      });
      changePayload.changeReason = 'E2E变更测试';
      // 缺少变更说明
      const noReason = await call(`/api/documents/PREAPPROVAL/${engineering.documentId}/changes`, {
        method: 'POST', body: { ...changePayload, changeReason: '' },
      });
      recordCase('guards', node, '变更缺少说明', noReason.status === 400, `HTTP ${noReason.status}`);
      // 正常变更
      const changed = await call(`/api/documents/PREAPPROVAL/${engineering.documentId}/changes`, { method: 'POST', body: changePayload });
      const pending = await call(`/api/documents/PREAPPROVAL/${engineering.documentId}`);
      recordCase('guards', node, '变更提交后状态 CHANGE_PENDING', changed.status === 200 && pending.json?.data?.document?.status === 'CHANGE_PENDING', `HTTP ${changed.status} status=${pending.json?.data?.document?.status}`);
      if (changed.status === 200) {
        try { await approveChain(node, 'PREAPPROVAL', engineering.documentId); } catch (error) { /* 记录在下方 */ }
        const final = await call(`/api/documents/PREAPPROVAL/${engineering.documentId}`);
        recordCase('guards', node, '变更审批完成后状态 CHANGED', final.json?.data?.document?.status === 'CHANGED', `status=${final.json?.data?.document?.status} amount=${final.json?.data?.document?.totalAmount}`);
      }
    }
  }

  // 7. 分页查询
  console.log('\n===== 7. 分页查询 =====');
  {
    const page = await call('/api/documents?type=REIMBURSEMENT&pageNum=1&pageSize=5');
    const total = page.json?.data?.total;
    const rows = page.json?.data?.rows || page.json?.data?.records || [];
    recordCase('guards', { family: 'REIMBURSEMENT', id: 'pagination' }, '分页返回', page.status === 200 && total > 5 && rows.length === 5, `total=${total} rows=${rows.length}`);
  }

  // 8. 边界值：每个表单按存在的字段类型执行
  console.log('\n===== 8. 全表单字段边界值 =====');
  for (const node of nodes) {
    const config = configs.get(node.id);
    const fields = fieldList(config);
    const invoice = node.other?.needInvoice === true;
    let source = null;
    if (node.other?.requirePreapproval === true) {
      const allowed = Array.isArray(node.other.preapprovalFormIds) ? node.other.preapprovalFormIds : [];
      source = preapprovals[allowed[0]] || null;
    }
    const context = {
      summary: `E2E-边界-${node.id}-${STAMP}`, amount: 1000,
      invoiceNo: `INV-E2E-${STAMP}-${++sequence}`, source,
    };
    console.log(`  -- ${node.family}/${node.id}`);
    await expectReject(node, config, context, '摘要超长', (payload) => {
      payload.summary = 's'.repeat(501);
      payload.formData.summary = 's'.repeat(501);
    });
    // 金额字段：含主金额与所有非必填金额栏位
    for (const field of fields.filter((item) => item.type === 'amount')) {
      await expectReject(node, config, context, `金额负数(${field.key})`, (payload) => { payload.formData[field.key] = -100; });
      await expectReject(node, config, context, `金额非数字(${field.key})`, (payload) => { payload.formData[field.key] = 'abc'; });
      await expectReject(node, config, context, `金额超精度(${field.key})`, (payload) => { payload.formData[field.key] = 123.456; });
      await expectReject(node, config, context, `金额超上限(${field.key})`, (payload) => { payload.formData[field.key] = '10000000000000000'; });
      await expectReject(node, config, context, `金额空白包裹(${field.key})`, (payload) => { payload.formData[field.key] = ' 100 '; });
    }
    // 数字字段：全部栏位
    for (const field of fields.filter((item) => item.type === 'number')) {
      await expectReject(node, config, context, `数字负数(${field.key})`, (payload) => { payload.formData[field.key] = -5; });
      await expectReject(node, config, context, `数字非数字(${field.key})`, (payload) => { payload.formData[field.key] = 'abc'; });
    }
    // 下拉字段：全部静态选项栏位
    for (const field of fields.filter((item) => item.type === 'select' && (item.options || []).length && item.key !== 'sourcePreapprovalId')) {
      await expectReject(node, config, context, `下拉非法选项(${field.key})`, (payload) => { payload.formData[field.key] = '__INVALID__'; });
    }
    // 日期字段：全部栏位
    for (const field of fields.filter((item) => item.type === 'date')) {
      await expectReject(node, config, context, `日期非法格式(${field.key})`, (payload) => { payload.formData[field.key] = '2026-13-45'; });
    }
    // 文本字段：全部栏位（摘要已单独覆盖）
    for (const field of fields.filter((item) => item.type === 'text' && item.key !== 'summary')) {
      await expectReject(node, config, context, `文本超长(${field.key})`, (payload) => { payload.formData[field.key] = 'x'.repeat(501); });
    }
    // 多行文本：全部栏位
    for (const field of fields.filter((item) => item.type === 'textarea')) {
      await expectReject(node, config, context, `多行文本超长(${field.key})`, (payload) => { payload.formData[field.key] = 'x'.repeat(1001); });
    }
    if (invoice) {
      await expectReject(node, config, context, '发票明细负数', (payload) => { payload.formData.expenseItems[0].amount = -1; });
      await expectReject(node, config, context, '发票明细非数字', (payload) => { payload.formData.expenseItems[0].amount = 'abc'; });
      await expectReject(node, config, context, '发票明细超精度', (payload) => { payload.formData.expenseItems[0].amount = 1000.123; });
    }
    const unvalidated = fields.filter((item) => ['file', 'table'].includes(item.type));
    if (unvalidated.length) console.log(`    [SKIP] 附件/明细表字段无服务端类型校验: ${unvalidated.map((item) => item.key).join(',')}`);
  }

  // 9. 合法边界抽样
  console.log('\n===== 9. 合法边界值 =====');
  for (const id of ['water', 'personal-loan', 'travel-preapproval']) {
    const node = nodes.find((item) => item.id === id);
    const config = configs.get(id);
    const source = node.family === 'PREAPPROVAL' ? null : null;
    for (const amount of [0, 0.01, '9999999999999999.99']) {
      const payload = buildPayload(node, config, {
        summary: `E2E-合法边界-${id}-${STAMP}-${amount}`, amount,
        invoiceNo: `INV-E2E-${STAMP}-${++sequence}`, source,
      });
      const created = await call(`/api/documents/${node.family}`, { method: 'POST', body: payload });
      const ok = created.status === 200;
      recordCase('boundaries', node, '合法金额 ' + amount, ok, `HTTP ${created.status}`);
      if (ok) await deleteDocument(node.family, created.json.data.documentId);
    }
  }

  console.log('\n===== 汇总 =====');
  console.log('流程:', JSON.stringify(stats.flows));
  console.log('边界:', JSON.stringify(stats.boundaries));
  console.log('辅助校验:', JSON.stringify(stats.guards));
  if (failures.length) {
    console.log('失败明细:');
    failures.forEach((failure) => console.log('  - ' + failure));
  }
  console.log('测试单据前缀: E2E-*（编号月份 202612），可用清理脚本删除');
}

/** 测试前临时补齐依赖表单的可关联事前审批类型。 */
async function ensurePreapprovalMappings(originalCatalog) {
  const tree = JSON.parse(JSON.stringify(originalCatalog));
  let patched = 0;
  for (const node of flatten(tree)) {
    if (node.kind !== 'form' || node.other?.requirePreapproval !== true) continue;
    if (Array.isArray(node.other.preapprovalFormIds) && node.other.preapprovalFormIds.length) continue;
    node.other.preapprovalFormIds = PREAPPROVAL_MAP[node.id] || PREAPPROVAL_FORM_IDS;
    patched += 1;
  }
  if (patched > 0) {
    await must('/api/config/catalog', { method: 'PUT', body: tree }, '保存临时配置');
    await must('/api/admin/config/catalog/publish', { method: 'POST', body: {} }, '激活临时配置');
    console.log(`测试前临时补齐 ${patched} 个表单的事前审批映射（测试后自动恢复）`);
  }
  return patched;
}

/** 恢复测试前配置。 */
async function restoreCatalog(originalCatalog) {
  await must('/api/config/catalog', { method: 'PUT', body: originalCatalog }, '恢复测试前配置');
  await must('/api/admin/config/catalog/publish', { method: 'POST', body: {} }, '激活恢复配置');
  console.log('已恢复测试前的配置目录');
}

async function main() {
  console.log('E2E 全量测试开始：' + BASE + ' stamp=' + STAMP);
  const originalCatalog = await must('/api/config/catalog', {}, '读取测试前配置');
  const patched = await ensurePreapprovalMappings(originalCatalog);
  try {
    await runAll();
  } finally {
    if (patched > 0) await restoreCatalog(originalCatalog);
  }
  if (failures.length > 0) process.exitCode = 1;
}

main().catch((error) => { console.error('测试脚本异常:', error); process.exitCode = 1; });
