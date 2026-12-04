/**
 * 事前审批单全类型审批链路测试：
 * 每个类型走「创建 → 提交 → 店长审批 → 财务复核 → 出纳付款 → 生效」完整链路。
 *
 * 用法: node scripts/approval-flow-test.mjs [baseUrl]
 * 默认 baseUrl = http://localhost:8080
 */
const BASE = process.argv[2] || 'http://localhost:8080';

// 演示身份（与 seed 数据一致）
const USERS = {
  applicant: 'demo.applicant',   // 提单人
  store: 'member-003',           // 店长 李明
  finance: 'member-005',         // 财务复核 倪兰芳
  cashier: 'member-007',         // 出纳 李丽霞
};

const ORG = '1';
const ACCOUNT_SET = 'SET-01';

const PREAPPROVAL_TYPES = [
  { formId: 'engineering-preapproval', name: '工程项目审批', extra: { projectCode: '测试项目A', projectType: '局部改造', renovationEstimate: 5000 } },
  { formId: 'rent-preapproval', name: '租房事项审批', extra: {} },
  { formId: 'travel-preapproval', name: '出差申请', extra: {} },
  // dorm-preapproval 流程已配置为 4 级：店长 → 法务合规(staff-010) → 财务复核 → 出纳
  { formId: 'dorm-preapproval', name: '宿舍租金', extra: {}, approvers: ['member-003', 'staff-010', 'member-005', 'member-007'] },
  { formId: 'advertising-preapproval', name: '广告宣传费', extra: {} },
  { formId: 'labour-preapproval', name: '劳务费', extra: {} },
  { formId: 'training-preapproval', name: '培训费', extra: {} },
  { formId: 'audit-preapproval', name: '审计咨询服务费', extra: {} },
  { formId: 'insurance-preapproval', name: '财产及相关的商业险', extra: {} },
  { formId: 'software-preapproval', name: '软件使用权报销', extra: {} },
];

async function call(path, { method = 'GET', user = USERS.applicant, body } = {}) {
  const headers = { 'X-User-Id': user, 'X-Org-Id': ORG };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(BASE + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let json = null;
  try { json = JSON.parse(text); } catch { /* non-JSON */ }
  return { status: response.status, json, text };
}

function fail(name, detail) {
  const error = new Error(name + ': ' + detail);
  error.isAssertion = true;
  throw error;
}

async function todoOf(user, documentId) {
  const { status, json } = await call('/api/approvals/todo', { user });
  if (status !== 200 || !json?.success) throw new Error(`待办查询失败 ${user}: HTTP ${status}`);
  return (json.data || []).find((row) => row.documentId === documentId);
}

async function approve(user, type, documentId, taskId, opinion = '同意') {
  const { status, json } = await call(`/api/approvals/${type}/${documentId}/actions`, {
    method: 'POST', user, body: { taskId, actionCode: 'APPROVE', opinion },
  });
  if (status !== 200 || !json?.success) fail(`${user} 审批 ${documentId}`, `HTTP ${status} ${JSON.stringify(json)}`);
  return json.data;
}

async function testType({ formId, name, extra, approvers }) {
  const steps = [];
  const stamp = Date.now().toString().slice(-6);
  const summary = `审批链路测试-${name}-${stamp}`;
  const formData = {
    summary,
    amount: 5000,
    department: '财务部',
    businessTypeName: name,
    ...extra,
  };
  const payload = {
    summary, formData, accountSetCode: ACCOUNT_SET,
    formId, businessTypeId: formId, formVersionId: 1,
  };

  // 1. 创建
  const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payload });
  if (created.status !== 200 || !created.json?.success) throw new Error(`创建失败: HTTP ${created.status} ${JSON.stringify(created.json)}`);
  const documentId = created.json.data?.documentId;
  steps.push('创建OK');

  // 2. 提交
  const submitted = await call(`/api/documents/PREAPPROVAL/${documentId}/submit`, { method: 'POST' });
  if (submitted.status !== 200 || !submitted.json?.success) throw new Error(`提交失败: HTTP ${submitted.status} ${JSON.stringify(submitted.json)}`);
  steps.push('提交OK');

  // 3. 按配置的审批链逐级通过
  const chain = approvers || [USERS.store, USERS.finance, USERS.cashier];
  for (const user of chain) {
    const todo = await todoOf(user, documentId);
    if (!todo) throw new Error(`${user} 待办未生成`);
    await approve(user, 'PREAPPROVAL', documentId, todo.taskId);
    steps.push(`${user}通过`);
  }

  // 6. 验证最终状态
  const finalDoc = await call(`/api/documents/PREAPPROVAL/${documentId}`);
  const status = finalDoc.json?.data?.document?.status || finalDoc.json?.data?.status;
  if (status !== 'EFFECTIVE') throw new Error(`最终状态不是 EFFECTIVE: ${status}`);
  steps.push('状态=EFFECTIVE');

  return { formId, name, documentId, documentNo: finalDoc.json?.data?.document?.documentNo, ok: true, steps };
}

async function main() {
  const results = [];
  let failed = 0;
  for (const type of PREAPPROVAL_TYPES) {
    try {
      const result = await testType(type);
      results.push(result);
      console.log(`[PASS] ${type.formId.padEnd(28)} ${result.documentNo || ''} ${result.steps.join(' → ')}`);
    } catch (error) {
      failed += 1;
      results.push({ formId: type.formId, name: type.name, ok: false, error: error.message });
      console.log(`[FAIL] ${type.formId.padEnd(28)} ${error.message}`);
    }
  }
  console.log(`\n===== 结果: ${results.length - failed}/${results.length} 通过, ${failed} 失败 =====`);
  process.exitCode = failed > 0 ? 1 : 0;
}

main().catch((error) => { console.error('测试脚本异常:', error); process.exitCode = 1; });
