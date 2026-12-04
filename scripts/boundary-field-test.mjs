/**
 * 表单字段边界值测试：
 *  A. 金额字段：11 个事前审批表单 × 负数/非数字/溢出/精度/边界上限
 *  B. 各字段类型：text / textarea / select / date / number 的非法值、超长值
 *  C. 请求结构：formData 缺失/非对象、账套非法、表单不存在、表单版本不存在、未知字段
 *  D. 状态守卫：重复提交、提交后编辑/删除
 *
 * 判定标准：异常输入应返回 4xx（正确拦截）；200 表示未拦截；500 表示拦截方式不当（服务端错误）。
 * 草稿类脏数据在用例结束后自动删除；误提交进入审批流的单据由店长退回关闭。
 *
 * 用法: node scripts/boundary-field-test.mjs [baseUrl]
 */
const BASE = process.argv[2] || 'http://localhost:8080';
const ORG = '1';
const ACCOUNT_SET = 'SET-01';
const USER = 'demo.applicant';

async function call(path, { method = 'GET', user = USER, body } = {}) {
  const headers = { 'X-User-Id': user, 'X-Org-Id': ORG };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let response;
  try {
    response = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch (error) {
    return { status: 0, json: null, networkError: error.message };
  }
  const text = await response.text();
  let json = null; try { json = JSON.parse(text); } catch { /* non-JSON */ }
  return { status: response.status, json };
}

/** 请求体构造：formData 合并到基础字段。 */
function payloadFor(formId, formData, extra = {}) {
  return {
    summary: extra.summary ?? ('边界测试-' + formId + '-' + Date.now().toString().slice(-6)),
    formData: { summary: extra.summary ?? ('边界测试-' + formId + '-' + Date.now().toString().slice(-6)), amount: 1000, department: '财务部', ...formData },
    accountSetCode: extra.accountSetCode ?? ACCOUNT_SET,
    formId: extra.formId ?? formId,
    businessTypeId: extra.businessTypeId ?? formId,
    ...(extra.formVersionId === undefined ? {} : { formVersionId: extra.formVersionId }),
  };
}

const results = [];
function record(area, formId, caseName, expected, result, detail = '') {
  // 期望：拦截 = 4xx；通过 = 200
  let verdict;
  if (expected === 'reject') {
    verdict = result.status >= 400 && result.status < 500 ? 'PASS' : result.status === 200 ? 'FAIL(未拦截)' : 'FAIL(HTTP ' + result.status + ')';
  } else if (expected === 'accept') {
    verdict = result.status === 200 ? 'PASS' : 'FAIL(误拦截 HTTP ' + result.status + ')';
  } else {
    verdict = result.status === 200 ? '未拦截' : '4xx拦截';
  }
  results.push({ area, formId, caseName, expected, status: result.status, verdict, detail });
  const line = `  [${verdict.padEnd(14)}] ${formId.padEnd(28)} ${caseName.padEnd(34)} HTTP ${String(result.status).padEnd(4)} ${detail}`;
  console.log(line);
  return verdict;
}

async function deleteDraft(formId, id) {
  if (!id) return;
  await call(`/api/documents/PREAPPROVAL/${id}`, { method: 'DELETE' });
}

/** 若误入审批流，由店长退回，避免待办堆积。 */
async function closeOut(id) {
  if (!id) return;
  const todo = await call('/api/approvals/todo', { user: 'member-003' });
  const task = (todo.json?.data || []).find((row) => row.documentId === id);
  if (!task) return;
  await call(`/api/approvals/PREAPPROVAL/${id}/actions`, {
    method: 'POST', user: 'member-003', body: { taskId: task.taskId, actionCode: 'RETURN', opinion: '边界测试清理退回' },
  });
}

async function getActiveForms() {
  const catalogResponse = await call('/api/config/catalog/active');
  const all = [];
  const walk = (nodes) => nodes.forEach((node) => { all.push(node); walk(node.children || []); });
  walk(catalogResponse.json?.data || []);
  return all.filter((node) => node.kind === 'form' && node.family === 'PREAPPROVAL');
}

const REQUIRED_BASE = {
  'engineering-preapproval': { projectCode: '边界项目', projectType: '局部改造', renovationEstimate: 5000 },
  'travel-preapproval': { tripPurpose: '边界测试出行' },
};

function formDataFor(formId, overrides = {}) {
  return { ...(REQUIRED_BASE[formId] || {}), ...overrides };
}

/** A. 金额边界：11 个表单 × 关键异常。 */
async function testAmounts(forms) {
  console.log('\n===== A. 金额字段边界 =====');
  const cases = [
    { name: 'amount=-100 负数', value: -100, expect: 'reject' },
    { name: 'amount="abc" 非数字', value: 'abc', expect: 'reject' },
    { name: 'amount=1e17 溢出decimal(18,2)', value: 100000000000000000, expect: 'reject' },
  ];
  for (const form of forms) {
    for (const testCase of cases) {
      const payload = payloadFor(form.id, formDataFor(form.id, { amount: testCase.value }));
      const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payload });
      const id = created.json?.data?.documentId;
      const total = created.json?.data?.totalAmount;
      record('amount', form.id, testCase.name, testCase.expect, created, `totalAmount=${total}`);
      await deleteDraft(form.id, id);
    }
  }
}

/** A2. 其他金额边界（抽样：工程/出差表单）。 */
async function testAmountEdges(forms) {
  console.log('\n===== A2. 金额边界补充（抽样） =====');
  const samples = ['engineering-preapproval', 'travel-preapproval'];
  const cases = [
    { name: 'amount=0 零值(规则下限)', value: 0, expect: 'accept' },
    { name: 'amount=0.01 最小正数', value: 0.01, expect: 'accept' },
    { name: 'amount=123.456 超精度', value: 123.456, expect: 'reject' },
    { name: 'amount=9999999999999999.99 上限', value: '9999999999999999.99', expect: 'accept' },
    { name: 'amount=10000000000000000 上限+0.01', value: '10000000000000000', expect: 'reject' },
    { name: 'amount="1e20" 科学计数', value: '1e20', expect: 'reject' },
    { name: 'amount=" 100 " 空白包裹', value: ' 100 ', expect: 'reject' },
    { name: 'amount={"x":1} 对象', value: { x: 1 }, expect: 'reject' },
    { name: 'amount=[100] 数组', value: [100], expect: 'reject' },
  ];
  for (const formId of samples) {
    for (const testCase of cases) {
      const payload = payloadFor(formId, formDataFor(formId, { amount: testCase.value }));
      const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payload });
      const id = created.json?.data?.documentId;
      const total = created.json?.data?.totalAmount;
      record('amount-edge', formId, testCase.name, testCase.expect, created, `totalAmount=${total}`);
      await deleteDraft(formId, id);
    }
  }
}

/** A3. 非法金额能否通过提交关卡（业务影响验证）。 */
async function testAmountSubmitGate() {
  console.log('\n===== A3. 非法金额提交关卡（工程表单） =====');
  const formId = 'engineering-preapproval';
  for (const testCase of [
    { name: '负数金额提交', value: -100 },
    { name: '非数字金额提交', value: 'abc' },
  ]) {
    const payload = payloadFor(formId, formDataFor(formId, { amount: testCase.value }));
    const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payload });
    const id = created.json?.data?.documentId;
    if (!id) { record('amount-submit', formId, testCase.name, 'reject', created, '创建阶段已失败'); continue; }
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    const total = submitted.json?.data?.totalAmount ?? created.json?.data?.totalAmount;
    record('amount-submit', formId, testCase.name + '→submit', 'reject', submitted, `totalAmount=${total}`);
    if (submitted.status === 200) await closeOut(id); else await deleteDraft(formId, id);
  }
}

/** B. 各字段类型边界（工程表单）。 */
async function testFieldTypes() {
  console.log('\n===== B. 字段类型边界（engineering-preapproval） =====');
  const formId = 'engineering-preapproval';
  const base = formDataFor(formId);
  const submitCase = async (name, overrides, expect = 'reject') => {
    const payload = payloadFor(formId, { ...base, ...overrides });
    const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payload });
    const id = created.json?.data?.documentId;
    if (!id) { record('field', formId, name, expect, created, '创建失败'); return; }
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    record('field', formId, name, expect, submitted);
    if (submitted.status === 200) await closeOut(id); else await deleteDraft(formId, id);
  };

  // select：不在选项列表
  await submitCase('projectType=非法选项(不在options)', { projectType: '黑客类型' });
  // date：非法日历日期
  await submitCase('renovationStartDate=2026-13-45', { renovationStartDate: '2026-13-45' });
  // date：完全非日期文本
  await submitCase('renovationStartDate=NotADate', { renovationStartDate: 'NotADate' });
  // number：负数
  await submitCase('projectArea=-50 负数', { projectArea: -50 });
  // number：非数字字符串
  await submitCase('projectArea="abc" 非数字', { projectArea: 'abc' });
  // number：超大值
  await submitCase('projectArea=1e308 超大', { projectArea: '1e308' });
  // text：HTML/脚本文本按纯文本存储（前端 React 渲染与 Excel 导出均转义）
  await submitCase('reason=<script>alert(1)</script>', { reason: '<script>alert(1)</script>' }, 'accept');
  // textarea：超长 100000 字符
  const longText = 'x'.repeat(100000);
  await submitCase('reason=10万字符超长文本', { reason: longText });
  // 未知字段（动态表单允许附加字段，不作为异常）
  await submitCase('formData 未知字段 unknownKey', { unknownKey: 'value' }, 'accept');
  // 金额子字段为负（renovationEstimate 必填但非 totalAmount 来源）
  await submitCase('renovationEstimate=-1 子金额负数', { renovationEstimate: -1 });
}

/** C. 请求结构边界。 */
async function testPayloadStructure() {
  console.log('\n===== C. 请求结构边界 =====');
  const formId = 'engineering-preapproval';
  const base = formDataFor(formId);

  // formData 缺失
  let created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: {
    summary: '结构测试-无formData', accountSetCode: ACCOUNT_SET, formId, businessTypeId: formId,
  } });
  let id = created.json?.data?.documentId;
  if (id) {
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    record('payload', formId, 'formData 缺失→submit', 'reject', submitted);
    await deleteDraft(formId, id);
  } else record('payload', formId, 'formData 缺失→create', 'reject', created);

  // formData 为数组
  created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: {
    summary: '结构测试-formData数组', formData: [], accountSetCode: ACCOUNT_SET, formId, businessTypeId: formId,
  } });
  id = created.json?.data?.documentId;
  if (id) {
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    record('payload', formId, 'formData=[] 数组→submit', 'reject', submitted);
    await deleteDraft(formId, id);
  } else record('payload', formId, 'formData=[] 数组→create', 'reject', created);

  // formData 为字符串
  created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: {
    summary: '结构测试-formData字符串', formData: 'abc', accountSetCode: ACCOUNT_SET, formId, businessTypeId: formId,
  } });
  id = created.json?.data?.documentId;
  if (id) {
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    record('payload', formId, 'formData="abc" 字符串→submit', 'reject', submitted);
    await deleteDraft(formId, id);
  } else record('payload', formId, 'formData="abc" 字符串→create', 'reject', created);

  // 账套缺失 / 非法
  record('payload', formId, 'accountSetCode 缺失', 'reject',
    await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, base, { accountSetCode: '' }) }));
  created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, base, { accountSetCode: 'NO-SUCH-SET' }) });
  record('payload', formId, 'accountSetCode=不存在的账套', 'reject', created, `totalAmount=${created.json?.data?.totalAmount}`);
  await deleteDraft(formId, created.json?.data?.documentId);

  // 不存在的表单
  record('payload', 'N/A', 'formId=不存在的表单', 'reject',
    await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor('no-such-form', base, { formId: 'no-such-form' }) }));

  // 不存在的表单版本
  created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, base, { formVersionId: 9999 }) });
  id = created.json?.data?.documentId;
  if (id) {
    const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
    record('payload', formId, 'formVersionId=9999 不存在→submit', 'reject', submitted);
    await deleteDraft(formId, id);
  } else record('payload', formId, 'formVersionId=9999 不存在→create', 'reject', created);

  // 超长 summary（varchar(500)）
  record('payload', formId, 'summary=500字符 边界内', 'accept',
    await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, base, { summary: 's'.repeat(500) }) }));
  // 清理刚创建的 500 字符单据
  const list = await call('/api/documents?type=PREAPPROVAL');
  const overflowDraft = (list.json?.data || []).find((row) => row.summary === 's'.repeat(500) && row.status === 'DRAFT');
  if (overflowDraft) await deleteDraft(formId, overflowDraft.documentId);
  const tooLong = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, base, { summary: 's'.repeat(501) }) });
  record('payload', formId, 'summary=501字符 超长', 'reject', tooLong);
  if (tooLong.status === 200) {
    const list2 = await call('/api/documents?type=PREAPPROVAL');
    const draft = (list2.json?.data || []).find((row) => row.summary === 's'.repeat(501) && row.status === 'DRAFT');
    if (draft) await deleteDraft(formId, draft.documentId);
  }
}

/** D. 状态守卫。 */
async function testStateGuards() {
  console.log('\n===== D. 状态守卫 =====');
  const formId = 'rent-preapproval';
  const created = await call('/api/documents/PREAPPROVAL', { method: 'POST', body: payloadFor(formId, {}) });
  const id = created.json?.data?.documentId;
  if (!id) { console.log('  无法创建测试单据'); return; }
  const submitted = await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' });
  if (submitted.status !== 200) { console.log('  无法完成提交，跳过状态守卫'); return; }

  record('state', formId, '重复提交', 'reject',
    await call(`/api/documents/PREAPPROVAL/${id}/submit`, { method: 'POST' }));
  record('state', formId, '提交后编辑', 'reject',
    await call(`/api/documents/PREAPPROVAL/${id}`, { method: 'PUT', body: payloadFor(formId, { amount: 99999 }) }));
  record('state', formId, '提交后删除', 'reject',
    await call(`/api/documents/PREAPPROVAL/${id}`, { method: 'DELETE' }));
  record('state', formId, '他人审批(越权)', 'reject',
    await call(`/api/approvals/PREAPPROVAL/${id}/actions`, { method: 'POST', user: 'staff-010', body: { taskId: 'x', actionCode: 'APPROVE' } }));

  const todo = await call('/api/approvals/todo', { user: 'member-003' });
  const task = (todo.json?.data || []).find((row) => row.documentId === id);
  if (task) {
    record('state', formId, '非法审批动作 DELETE', 'reject',
      await call(`/api/approvals/PREAPPROVAL/${id}/actions`, { method: 'POST', user: 'member-003', body: { taskId: task.taskId, actionCode: 'DELETE' } }));
    record('state', formId, '退回不填意见', 'reject',
      await call(`/api/approvals/PREAPPROVAL/${id}/actions`, { method: 'POST', user: 'member-003', body: { taskId: task.taskId, actionCode: 'RETURN', opinion: '' } }));
    await call(`/api/approvals/PREAPPROVAL/${id}/actions`, { method: 'POST', user: 'member-003', body: { taskId: task.taskId, actionCode: 'RETURN', opinion: '清理' } });
  }
}

async function main() {
  console.log('边界值测试开始：' + BASE);
  const forms = await getActiveForms();
  console.log('事前审批表单数: ' + forms.length + ' → ' + forms.map((f) => f.id).join(', '));
  await testAmounts(forms);
  await testAmountEdges(forms);
  await testAmountSubmitGate();
  await testFieldTypes();
  await testPayloadStructure();
  await testStateGuards();

  console.log('\n===== 汇总 =====');
  const byVerdict = {};
  results.forEach((row) => {
    const key = row.verdict.startsWith('PASS') ? 'PASS' : row.verdict === '未拦截' ? '未拦截' : row.verdict.startsWith('FAIL') ? 'FAIL' : row.verdict;
    byVerdict[key] = (byVerdict[key] || 0) + 1;
  });
  console.log(JSON.stringify(byVerdict));
  console.log('未拦截/失败明细:');
  results.filter((row) => !row.verdict.startsWith('PASS') && row.verdict !== '4xx拦截')
    .forEach((row) => console.log(`  - ${row.formId} | ${row.caseName} | HTTP ${row.status} | ${row.verdict} | ${row.detail}`));
}

main().catch((error) => { console.error('测试脚本异常:', error); process.exitCode = 1; });
