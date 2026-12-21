/** 报销申请步骤和事前审批选择。 */
import React, { forwardRef, useEffect, useImperativeHandle, useMemo, useRef, useState } from 'react';
import { Alert, AutoComplete, Button, Checkbox, Form, Input, InputNumber, message, Modal, Select, Spin, Tag, Tooltip, TreeSelect, Upload } from 'antd';
import moment from 'moment';
import { api, reportRequestError } from '../services/api';
import { documentFamilies, findConfigNode, flattenConfigForms } from '../services/configSeed';
import { compareEngineeringSpecialties, engineeringSpecialtyTitle } from '../services/engineeringSpecialties';
import { formatCnyAmount } from '../formatters';
import ApprovalFlowTrackingModal from './ApprovalFlowTrackingModal';
import BudgetSupplementRecords from './BudgetSupplementRecords';
import DateField from './DateField';

const { TextArea } = Input;
/** 与后端 MAX_BATCH_SIZE 对齐：单次轮询最多查询 50 张发票。 */
const OCR_POLL_BATCH_SIZE = 50;
/** 批量发票并发查验的最大并发数。 */
const INVOICE_VERIFY_CONCURRENCY = 6;

const TYPE_NAMES = {
  PREAPPROVAL: '事前审批单', ADVANCE: '预付款单', LOAN: '借支单', REIMBURSEMENT: '报销单',
};
/** 已占用立项额度的报销单状态（待审批或已审批完成）。 */
const BUDGET_DOCUMENT_STATUS = {
  PENDING_APPROVAL: '审批中', APPROVED: '已通过', PAID: '已付款', COMPLETED: '已完成', ACCOUNTED: '已记账',
};
const budgetDocumentStatus = (status) => BUDGET_DOCUMENT_STATUS[String(status || '').toUpperCase()] || status || '—';

/** 单据类型允许选择的部门费用分类；未配置科目映射的事前审批沿用现有部门选择范围。 */
function departmentCategoriesFor(selection) {
  if (!selection) return null;
  const categories = new Set((selection.accountMappings || [])
    .map((mapping) => String(mapping.departmentFeeCategory || mapping.departmentCategory || '').trim())
    .filter(Boolean));
  return selection.key === 'PREAPPROVAL' && categories.size === 0 ? null : categories;
}

function departmentMatchesCategories(department, categories) {
  return !categories || categories.has(String(department?.category || '').trim());
}

/** 当前员工在人员管理中所属末级部门的费用分类；无法确定时返回空字符串。 */
function staffLeafDepartmentCategory(staff, departments) {
  if (!staff) return '';
  const orgId = String(staff.orgId || '').trim();
  const list = departments || [];
  if (orgId) {
    const parentIds = new Set(list.map((item) => String(item.parentId || '')).filter(Boolean));
    if (parentIds.has(orgId)) return '';
    const department = list.find((item) => String(item.id) === orgId);
    if (department) return String(department.category || '').trim();
  }
  return String(staff.departmentCategory || '').trim();
}

/** 当前员工所属末级部门所在的账套编码；无员工档案时返回 null（如默认开发申请人，不限制账套）。 */
function staffAccountSetCode(staff, departments, books) {
  if (!staff) return null;
  const department = (departments || []).find((item) => String(item.id) === String(staff.orgId || ''));
  if (department?.accountSetCode) return department.accountSetCode;
  const book = (books || []).find((account) => account.id === staff.compId);
  return book?.code || null;
}

/** 按员工末级部门费用分类筛选申请单目录：未配置科目映射的表单对所有人可见；已配置的仅保留存在对应部门费用分类的表单，并裁掉空目录。 */
function filterCatalogByDepartmentCategory(catalog, category) {
  const target = String(category || '').trim();
  const filterNode = (node) => {
    if (!node || node.enabled === false) return null;
    if (node.kind === 'form') {
      const mappings = node.accountMappings || [];
      if (!mappings.length) return node;
      const matched = !!target && mappings.some((mapping) =>
        String(mapping.departmentFeeCategory || mapping.departmentCategory || '').trim() === target);
      return matched ? node : null;
    }
    const children = (node.children || []).map(filterNode).filter(Boolean);
    return children.length ? { ...node, children } : null;
  };
  return (catalog || []).map(filterNode).filter(Boolean);
}

/** 部门/门店是否在管理范围限定内；allowedIds 为空表示不按管理范围限制。 */
function departmentInScope(department, allowedIds) {
  return !allowedIds || allowedIds.has(String(department?.id));
}

/** 所属部门只允许选择当前账套下符合单据科目映射费用分类且在人员管理范围内的叶子节点。 */
function leafDepartments(departments, accountSetCode, categories = null, allowedIds = null) {
  const scoped = (departments || []).filter((item) => item.name && item.accountSetCode === accountSetCode);
  const parentIds = new Set(scoped.map((item) => String(item.parentId || '')).filter(Boolean));
  return scoped.filter((item) => !parentIds.has(String(item.id))
    && departmentMatchesCategories(item, categories) && departmentInScope(item, allowedIds));
}

/** 把扁平部门列表按 parentId 组装为账套根节点下的树。 */
function departmentTreeData(departments, account, categories = null, allowedIds = null) {
  if (!account) return [];
  const scoped = (departments || []).filter((item) => item.name && item.accountSetCode === account.code);
  const parentIds = new Set(scoped.map((item) => String(item.parentId || '')).filter(Boolean));
  const allowedLeafIds = new Set(scoped
    .filter((item) => !parentIds.has(String(item.id))
      && departmentMatchesCategories(item, categories) && departmentInScope(item, allowedIds))
    .map((item) => String(item.id)));
  const includedIds = new Set();
  allowedLeafIds.forEach((leafId) => {
    let item = scoped.find((department) => String(department.id) === leafId);
    while (item && !includedIds.has(String(item.id))) {
      includedIds.add(String(item.id));
      item = scoped.find((department) => String(department.id) === String(item.parentId || ''));
    }
  });
  const filtered = scoped.filter((item) => includedIds.has(String(item.id)));
  const nodes = new Map(filtered.map((item) => [String(item.id), {
    key: String(item.id), value: String(item.id), title: item.name, selectable: false, children: [],
  }]));
  const roots = [];
  filtered.forEach((item) => {
    const node = nodes.get(String(item.id));
    const parent = nodes.get(String(item.parentId || ''));
    if (parent) parent.children.push(node);
    else roots.push(node);
  });
  const setLeafSelectability = (node) => {
    node.selectable = node.children.length === 0 && allowedLeafIds.has(node.value);
    node.children.forEach(setLeafSelectability);
  };
  roots.forEach(setLeafSelectability);
  return [{
    key: 'account:' + account.code,
    value: 'account:' + account.code,
    title: account.name,
    selectable: false,
    children: roots,
  }];
}

function isLeafDepartment(departments, departmentId, accountSetCode, categories = null, allowedIds = null) {
  return !!departmentId && leafDepartments(departments, accountSetCode, categories, allowedIds)
    .some((item) => String(item.id) === String(departmentId));
}

/** 把接口返回的管理范围转为可选组织标识集合；null 表示不限制。 */
function scopeDepartmentIds(scope) {
  if (!scope || scope.all !== false) return null;
  return new Set((scope.departmentIds || []).map((id) => String(id)));
}

/** 发票类型编码以税局口径为准，页面仅展示中文名称；编码随查验请求上送。 */
const INVOICE_TYPE_OPTIONS = [
  { value: '01', label: '增值税专用发票' },
  { value: '02', label: '货运发票' },
  { value: '03', label: '机动车销售统一发票/电子发票（机动车销售统一发票）' },
  { value: '04', label: '增值税普通发票' },
  { value: '11', label: '增值税普通发票（卷票）' },
  { value: '14', label: '增值税电子普通发票（通行费）' },
  { value: '15', label: '二手车销售统一发票' },
  { value: '61', label: '电子发票（航空运输电子客票行程单）' },
  { value: '72', label: '电子发票（普通发票）（通行费）' },
  { value: '83', label: '电子发票（铁路电子客票）' },
];
/** 这些发票类型必须填写金额(含税)和不含税金额。 */
const NET_AMOUNT_REQUIRED_INVOICE_TYPES = new Set(['01', '03', '15']);
/** 这些发票类型必须填写校验码后六位。 */
const CHECK_CODE_REQUIRED_INVOICE_TYPES = new Set(['04', '11', '14']);

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function toMomentDate(value) {
  if (!value) return null;
  const date = moment(value);
  return date.isValid() ? date : null;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：values、fields。 */
function hydrateDateFields(values, fields) {
  const result = { ...(values || {}) };
  (fields || []).filter((field) => field.type === 'date').forEach((field) => {
    if (Object.prototype.hasOwnProperty.call(result, field.key)) result[field.key] = toMomentDate(result[field.key]);
  });
  return result;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：values、fields。 */
function serializeDateFields(values, fields) {
  const result = { ...(values || {}) };
  (fields || []).filter((field) => field.type === 'date').forEach((field) => {
    const value = result[field.key];
    if (moment.isMoment(value)) result[field.key] = value.format('YYYY-MM-DD');
  });
  return result;
}

/** 生成发票明细行的稳定标识，用于列表勾选和 React key。 */
const newInvoiceRowId = () => (window.crypto?.randomUUID?.()
  || 'invoice-' + Date.now() + '-' + Math.random().toString(16).slice(2));

/** 实现此模块的界面或数据处理逻辑；无输入参数。 */
const emptyInvoiceRow = () => ({
  id: newInvoiceRowId(),
  feeType: '', invoiceType: '', invoiceCode: '', invoiceNo: '', taxRate: '', invoiceDate: '', amount: '', taxAmount: '', netAmount: '',
  checkCode: '', quantity: 1, verifyStatus: '', verifyMessage: '', ocrStatus: '', invoiceFileName: '',
});
/** 实现此模块的界面或数据处理逻辑；无输入参数。 */
const emptyPaymentRow = () => ({ payeeUnit: '', bankAccount: '', amount: '' });
function isLinkedPayeeField(field) {
  const key = String(field?.key || '');
  const label = String(field?.label || '');
  return /(lessor|payee(name|bank)|landlord.*(bank|account)|bank.*(account|card))/i.test(key)
    || /出租方名称|收款单位|银行账号|银行卡号|单位[\/／]姓名/.test(label);
}
function isLinkedPayeeNameField(field) {
  const key = String(field?.key || '');
  const label = String(field?.label || '');
  return /(lessor|payeeName|counterpartyName)/i.test(key)
    || /出租方名称|收款单位|房东.*(单位|姓名)|单位[\/／]姓名/.test(label);
}
function isLinkedPayeeBankField(field) {
  const key = String(field?.key || '');
  const label = String(field?.label || '');
  return /(landlord.*(bank|account)|payeeBank|bank.*(account|card))/i.test(key)
    || /银行账号|银行卡号/.test(label);
}
function normalizedFieldLabel(value) {
  return String(value || '').replace(/[\s:：/／_-]/g, '').toLowerCase();
}
function leaseRenewalPrefillValues(lease, currentForm, previousForm, templates) {
  const source = lease?.preapprovalFormData && typeof lease.preapprovalFormData === 'object'
    ? lease.preapprovalFormData : {};
  const collectFields = (form) => [
    ...(form?.schema?.fields || []),
    ...(form?.groups || []).flatMap((group) => group.fields || []),
  ];
  const previousFields = [
    ...collectFields(previousForm),
    ...(Array.isArray(source.selectedFormGroups) ? source.selectedFormGroups : [])
      .flatMap((group) => group.fields || []),
  ];
  const valuesByLabel = new Map();
  previousFields.forEach((field) => {
    const value = source[field.key];
    const label = normalizedFieldLabel(field.label);
    if (label && value !== undefined && value !== null && value !== '' && !valuesByLabel.has(label)) {
      valuesByLabel.set(label, value);
    }
  });
  const currentFields = collectFields(currentForm);
  (templates || []).forEach((template) => {
    const templateFields = template.savedFields?.length ? template.savedFields : template.fields || [];
    templateFields.forEach((field) => currentFields.push({ ...field, key: specialtyFieldKey(template.id, field.key) }));
  });
  const sourceText = (...keys) => keys.map((key) => source[key]).find((value) => value !== undefined && value !== null && value !== '') || '';
  const sourceByKeyPattern = (pattern) => Object.entries(source)
    .find(([key, value]) => pattern.test(key) && value !== undefined && value !== null && value !== '')?.[1] || '';
  const values = {};
  currentFields.forEach((field) => {
    const key = String(field.key || '');
    const label = String(field.label || '');
    const labelKey = normalizedFieldLabel(label);
    const semantic = `${key} ${label}`.toLowerCase();
    if (!key || key === 'sourcePreapprovalId' || key === 'summary'
        || /amount|totalamount|申请金额|预算金额|预估含税金额|合同编号|contractno|startdate|enddate|日期|起租|到期|续租/.test(semantic)
        || ['upload', 'file', 'attachment'].includes(String(field.type || '').toLowerCase())) return;
    let value = source[key];
    if (value === undefined || value === null || value === '') value = valuesByLabel.get(labelKey);
    if (value === undefined || value === null || value === '') {
      if (/(lessor|payee(name|unit)|出租方|收款单位|房东)/i.test(semantic)) {
        value = lease?.lessor || sourceByKeyPattern(/lessor|payeeName/i)
          || sourceText('lessor', 'lessor1', 'payeeName1', 'payeeName2');
      } else if (/(landlord.*(bank|account)|payeeBank|bankAccount|银行账号|银行卡号)/i.test(semantic)) {
        value = lease?.bankAccount || sourceByKeyPattern(/bank|account/i)
          || sourceText('landlordBankAccount', 'landlordBankAccount1', 'landlordBankAccount2', 'payeeBank1', 'payeeBank2');
      } else if (/(storeName|门店)/i.test(semantic)) value = lease?.storeName || '';
      else if (/(address|租赁地址|房屋地址)/i.test(semantic)) value = lease?.address || '';
      else if (/(monthlyRent|月租金)/i.test(semantic)) value = lease?.monthlyRent ?? '';
      else if (/(deposit|押金)/i.test(semantic)) value = lease?.deposit ?? '';
      else if (/(paymentMethod|paymentCycle|付款周期|支付周期)/i.test(semantic)) value = lease?.paymentMethod || '';
      else if (/(invoiceUnit|开票单位)/i.test(semantic)) value = lease?.invoiceUnit || '';
      else if (/(invoiceMethod|开票方式)/i.test(semantic)) value = lease?.invoiceMethod || '';
      else if (/(taxRate|约定税率|税率)/i.test(semantic)) value = lease?.taxRate || '';
      else if (/(rentNature|租赁性质)/i.test(semantic)) value = lease?.rentNature || '';
      else if (/(meterPower|电表功率)/i.test(semantic)) value = lease?.meterPower || '';
    }
    if (value !== undefined && value !== null && value !== '') values[key] = value;
  });
  const store = String(lease?.storeName || source.storeName || '租房');
  values.summary = `${store}续签申请`;
  return values;
}
/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
const numericValue = (value) => Number(String(value ?? '').replace(/,/g, '').replace(/%/g, '')) || 0;

/** 发票日期统一为 YYYY-MM-DD；同时兼容 YYYYMMDD。 */
function normalizeInvoiceDate(value) {
  if (!value) return '';
  if (moment.isMoment(value)) return value.format('YYYY-MM-DD');
  const text = String(value).trim();
  const parsed = moment(text, ['YYYY-MM-DD', 'YYYYMMDD', 'YYYY/MM/DD'], true);
  return parsed.isValid() ? parsed.format('YYYY-MM-DD') : text;
}

/** 发票日期控件值。 */
function invoiceDateMoment(value) {
  if (!value) return null;
  const parsed = moment.isMoment(value) ? value : moment(String(value).trim(), ['YYYY-MM-DD', 'YYYYMMDD', 'YYYY/MM/DD'], true);
  return parsed.isValid() ? parsed : null;
}

/** 写入单据 formData 的发票行：行标识和查验结果仅用于界面/明细表，不重复写入表单 JSON。 */
function invoiceFormRows(rows, budgetForRow) {
  return (rows || []).map(({ id, verifyStatus, verifyMessage, ...row }) =>
    budgetForRow ? { ...row, projectName: budgetForRow(row) } : row);
}

/** 发票查验请求参数。 */
function buildInvoicePayload(rows) {
  return (rows || []).map((row) => ({
    invoiceType: String(row.invoiceType || '').trim(),
    invoiceCode: String(row.invoiceCode || '').trim(),
    invoiceNo: String(row.invoiceNo || '').trim(),
    taxRate: String(row.taxRate || '').trim(),
    invoiceDate: normalizeInvoiceDate(row.invoiceDate),
    amount: numericValue(row.amount),
    taxAmount: numericValue(row.taxAmount),
    netAmount: numericValue(row.netAmount),
    checkCode: String(row.checkCode || '').trim(),
    attachmentId: row.attachmentId || '',
  }));
}

/** 手工填写/上传发票的必要字段校验，返回错误提示或 null。 */
function invoiceRowsError(rows) {
  if (!rows.length) return '请添加发票明细';
  for (const row of rows) {
    const invoiceNo = String(row.invoiceNo || '').trim();
    const suffix = invoiceNo ? '（发票号码 ' + invoiceNo + '）' : '';
    const invoiceType = String(row.invoiceType || '').trim();
    const ocrStatus = String(row.ocrStatus || '').toUpperCase();
    const fileName = String(row.invoiceFileName || '').trim();
    const ocrSuffix = fileName ? '（' + fileName + '）' : suffix;
    if (ocrStatus === 'PENDING') return '发票 OCR 识别中，请等待识别完成后再查验' + ocrSuffix;
    if (ocrStatus === 'FAILED') return '发票 OCR 识别失败，请删除后重新上传' + ocrSuffix;
    if (!invoiceType) return '请选择发票类型' + suffix;
    if (!String(row.invoiceCode || '').trim()) return '请填写发票代码' + suffix;
    if (!invoiceNo) return '请填写发票号码';
    if (!String(row.taxRate || '').trim()) return '请填写税率' + suffix;
    if (!normalizeInvoiceDate(row.invoiceDate)) return '请选择开票日期' + suffix;
    if (numericValue(row.amount) <= 0) return '请填写金额(含税)' + suffix;
    if (row.taxAmount === '' || row.taxAmount === null || row.taxAmount === undefined) return '请填写税额' + suffix;
    if (NET_AMOUNT_REQUIRED_INVOICE_TYPES.has(invoiceType) && numericValue(row.netAmount) <= 0) {
      return '请填写不含税金额' + suffix;
    }
    if (CHECK_CODE_REQUIRED_INVOICE_TYPES.has(invoiceType)) {
      const checkCode = String(row.checkCode || '').trim();
      if (!checkCode) return '请填写校验码' + suffix;
      if (checkCode.length < 6) return '校验码不足 6 位，请重新填写' + suffix;
      if (!/^\d{6}$/.test(checkCode)) return '校验码应为 6 位数字' + suffix;
    }
  }
  return null;
}

/** 把查验接口返回结果合并回发票明细行。 */
function mergeInvoiceResults(rows, verification) {
  const resultMap = new Map((verification?.results || [])
    .map((item) => [String(item.invoiceNo || '').toUpperCase(), item]));
  return (rows || []).map((row) => {
    const result = resultMap.get(String(row.invoiceNo || '').toUpperCase());
    return result ? {
      ...row,
      verifyStatus: result.verifyStatus || (result.valid ? 'PASSED' : 'FAILED'),
      verifyMessage: result.message || '',
    } : row;
  });
}

/** OCR 识别成功时，把识别结果写回发票行；未识别完成则保持原样。 */
function applyOcrResult(row, ocrResult) {
  const status = String(ocrResult?.status || '').toUpperCase();
  if (status === 'FAILED') {
    return { ...row, ocrStatus: 'FAILED', verifyMessage: ocrResult.message || 'OCR 识别失败' };
  }
  if (status !== 'PASSED') return row;
  const item = (ocrResult.items || [])[0] || {};
  const value = (key) => (item[key] === undefined || item[key] === null || item[key] === '' ? row[key] : item[key]);
  return {
    ...row,
    invoiceType: value('invoiceType'),
    invoiceCode: value('invoiceCode'),
    invoiceNo: value('invoiceNo'),
    taxRate: value('taxRate'),
    invoiceDate: normalizeInvoiceDate(value('invoiceDate')),
    amount: value('amount'),
    taxAmount: value('taxAmount'),
    netAmount: value('netAmount'),
    checkCode: value('checkCode'),
    ocrStatus: 'PASSED',
    verifyStatus: '',
    verifyMessage: '',
  };
}

/** 汇总查验失败提示。 */
function invoiceVerificationMessage(verification) {
  const invalid = (verification?.results || []).find((item) => item.valid === false);
  if (invalid) return (invalid.invoiceNo ? invalid.invoiceNo + '：' : '') + (invalid.message || '查验未通过');
  return verification?.message || '发票查验未通过';
}

/** 以固定并发度执行异步任务；批量发票逐张查验时避免一次发起过多请求。 */
async function mapWithConcurrency(items, limit, worker) {
  const results = new Array(items.length);
  let next = 0;
  const runners = Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (true) {
      const index = next;
      next += 1;
      if (index >= items.length) return;
      results[index] = await worker(items[index], index);
    }
  });
  await Promise.all(runners);
  return results;
}

/** 发票查验结果标签。 */
function invoiceVerifyTag(row) {
  const ocrStatus = String(row.ocrStatus || '').toUpperCase();
  if (ocrStatus === 'PENDING') return <Tag color="processing">OCR识别中</Tag>;
  if (ocrStatus === 'FAILED') return <Tag color="red" title={row.verifyMessage}>OCR识别失败</Tag>;
  const status = String(row.verifyStatus || '').toUpperCase();
  if (status === 'PASSED') return <Tag color="green">查验通过</Tag>;
  if (status === 'FAILED') return <Tag color="red" title={row.verifyMessage}>查验未通过</Tag>;
  return <Tag>未查验</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function calculateInvoiceTax(row) {
  const amount = numericValue(row.amount);
  const rate = numericValue(row.taxRate);
  if (!amount || !rate) return row;
  const taxAmount = Math.round((amount * rate / (100 + rate)) * 100) / 100;
  return { ...row, taxAmount, netAmount: Math.round((amount - taxAmount) * 100) / 100 };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：rows。 */
function normalizeInvoiceRows(rows) {
  const normalized = (Array.isArray(rows) ? rows : []).map((row) => {
    const normalizedRow = calculateInvoiceTax({
      ...emptyInvoiceRow(), ...row,
      id: row.id || newInvoiceRowId(),
      feeType: row.feeType || '',
      invoiceType: row.invoiceType ?? row.invoice_type ?? '',
      invoiceCode: row.invoiceCode ?? row.invoice_code ?? row.fpdm ?? '',
      invoiceNo: row.invoiceNo ?? row.invoice_no ?? row.fphm ?? '',
      taxRate: row.taxRate ?? row.rate ?? '',
      invoiceDate: normalizeInvoiceDate(row.invoiceDate ?? row.invoice_date ?? row.kprq ?? ''),
      amount: row.amount ?? row.grossAmount ?? '',
      taxAmount: row.taxAmount ?? row.tax_amount ?? row.tax ?? '',
      netAmount: row.netAmount ?? row.net_amount ?? row.amountExcludingTax ?? '',
      checkCode: row.checkCode ?? row.check_code ?? row.jym ?? '',
      verifyStatus: row.verifyStatus ?? row.verify_status ?? '',
      verifyMessage: row.verifyMessage ?? row.verify_message ?? '',
      ocrStatus: row.ocrStatus ?? row.ocr_status ?? '',
      invoiceFileName: row.invoiceFileName ?? row.invoice_file_name ?? '',
      quantity: row.quantity ?? row.count ?? 1,
    });
    delete normalizedRow.projectName;
    return normalizedRow;
  });
  return normalized;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：formData。 */
function normalizePaymentRows(formData = {}) {
  const rows = formData.paymentDetails || formData.paymentRows;
  if (Array.isArray(rows) && rows.length) return rows.map((row) => ({ ...emptyPaymentRow(), ...row }));
  return [{
    payeeUnit: formData.payeeUnit || formData.payeeName || '',
    bankAccount: formData.bankAccount || '',
    amount: formData.paymentAmount ?? formData.amount ?? '',
  }];
}

/** 转换或呈现数据；关键参数：value。 */
function formatAmountInput(value) {
  if (value === '' || value === null || value === undefined) return '';
  const amount = numericValue(value);
  return Number.isFinite(amount) ? amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : '';
}

/** 转换或呈现数据；关键参数：value。 */
function formatCurrencyAmountInput(value) {
  const formatted = formatAmountInput(value);
  return formatted ? '¥' + formatted : '';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function parseAmountInput(value) {
  return String(value || '').replace(/[¥,]/g, '');
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function roundedAmount(value) {
  return Math.round((numericValue(value) + Number.EPSILON) * 100) / 100;
}

/** 与后端 decimal(18,2) 上限保持一致。 */
const AMOUNT_UPPER_LIMIT = 9999999999999999.99;

/** 校验数字类字段（兼容数字和带千分位的字符串），返回错误信息或 null。 */
function numericFieldError(field, value) {
  if (value === undefined || value === null || value === '') return null;
  const number = Number(String(value).replace(/,/g, ''));
  if (!Number.isFinite(number)) return (field.label || '数值') + '必须是数字';
  if (number < 0) return (field.label || '数值') + '不能为负数';
  if (number > AMOUNT_UPPER_LIMIT) return (field.label || '数值') + '超出允许范围';
  return null;
}

/** 生成数字类字段的校验规则。 */
function numericFieldRule(field) {
  return {
    validator: (_, value) => {
      const error = numericFieldError(field, value);
      return error ? Promise.reject(new Error(error)) : Promise.resolve();
    },
  };
}

/** 文本类字段的最大长度，优先使用表单配置。 */
function textMaxLength(field, fallback) {
  const configured = Number(field.maxLength);
  return Number.isFinite(configured) && configured > 0 ? configured : fallback;
}

/** 转换或呈现数据；关键参数：field、disabled、dynamicOptions。 */
function renderControl(field, disabled, dynamicOptions = {}) {
  const common = { disabled, placeholder: field.placeholder || ('请输入' + field.label), maxLength: textMaxLength(field, 500) };
  if (field.type === 'amount') {
    return <InputNumber {...common} min={0} max={AMOUNT_UPPER_LIMIT} precision={2} style={{ width: '100%' }}
      formatter={disabled ? formatCurrencyAmountInput : undefined} parser={disabled ? parseAmountInput : undefined} />;
  }
  if (field.type === 'number') {
    return <InputNumber {...common} min={0} max={AMOUNT_UPPER_LIMIT} precision={2} style={{ width: '100%' }} />;
  }
  if (field.type === 'textarea') return <TextArea {...common} rows={3} maxLength={textMaxLength(field, 1000)} />;
  if (field.type === 'select') {
    const options = field.dataSource === 'dictionary'
      ? dynamicOptions[field.dictionary] || []
      : (field.options || []).map((item) => ({ value: item.value ?? item, label: item.label || item }));
    return <Select {...common} allowClear showSearch optionFilterProp="label" options={options} />;
  }
  if (field.type === 'date') return <DateField disabled={disabled} placeholder={field.placeholder || ('请选择' + field.label)} style={{ width: '100%' }} />;
  if (field.type === 'file') return <Input {...common} type="file" />;
  return <Input {...common} />;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ value、onChange、disabled、placeholder }。 */
function FileNameField({ value, onChange, disabled, placeholder }) {
  const name = typeof value === 'object' ? value.name : value;
  const fileList = value ? [{ uid: String(value.attachmentId || name), name: name || '附件', status: 'done' }] : [];
  return <Upload accept=".pdf,.ofd,.jpg,.jpeg,.png,.doc,.docx,.xls,.xlsx" disabled={disabled} fileList={fileList}
    customRequest={({ file, onSuccess, onError }) => api.uploadAttachment(file).then((attachment) => {
      onChange?.(attachment); onSuccess?.(attachment);
    }).catch((error) => { reportRequestError(error, '附件上传失败'); onError?.(error); })}
    onRemove={() => { onChange?.(''); return true; }}>
    <Button disabled={disabled}>{name || placeholder || '选择附件'}</Button>
  </Upload>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function normalizeTypeName(row) {
  return row?.documentTypeName || TYPE_NAMES[row?.documentType] || row?.documentType || '费用申请';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：document。 */
function preapprovalAmount(document) {
  const data = document?.formData || {};
  return numericValue(document?.budgetAmount) || numericValue(document?.totalAmount) ||
    numericValue(data.budgetAmount) || numericValue(data.amount) || numericValue(data.totalAmount);
}

/** 读取或请求数据；无输入参数。 */
async function loadPreapprovalOptions(formIds = []) {
  const sources = await api.listEffectivePreapprovals(formIds);
  return (sources || []).map((source) => {
    return {
      ...source,
      value: source.documentNo,
      label: source.documentNo + ' · ' + source.summary + ' · ' + source.accountSetCode,
      documentId: source.documentId,
      budgetAmount: preapprovalAmount(source),
      status: source.status,
    };
  });
}

function isRenovationGroup(group) {
  return ['renovation-project', 'tpl-renovation'].includes(group.id)
    || engineeringSpecialtyTitle(group.name?.trim()) === '硬装专项';
}

function specialtyFieldKey(templateId, fieldKey) {
  return fieldKey === 'amount' || fieldKey === 'totalAmount'
    ? `specialtyBudget_${templateId}_${fieldKey}`
    : fieldKey;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：options、other。 */
function filterPreapprovalOptions(options, other) {
  const allowedFormIds = Array.isArray(other?.preapprovalFormIds)
    ? other.preapprovalFormIds.filter(Boolean)
    : [];
  // 收款明细是当前申请单的设置，不要求来源事前审批也启用收款明细。
  // 未配置允许类型时按业务管理页面说明不限制类型；配置后才按来源表单筛选。
  if (!allowedFormIds.length) return options;
  const allowed = new Set(allowedFormIds);
  return options.filter((option) => allowed.has(option.formId || option.businessTypeId));
}

/** 实现此模块的界面或数据处理逻辑；关键参数：options、documentNo。 */
async function preserveSelectedPreapproval(options, documentNo, effectiveOptions) {
  if (!documentNo || options.some((item) => item.value === documentNo || item.documentNo === documentNo)) return options;
  const existing = effectiveOptions.find((item) => item.documentNo === documentNo);
  if (existing) return [...options, existing];
  const result = await api.listDocuments({ type: 'PREAPPROVAL', documentNo, pageNum: 1, pageSize: 1 }).catch(() => null);
  const documents = result?.records || [];
  const document = (documents || []).find((item) => item.documentNo === documentNo);
  if (!document) return options;
  const detail = document.documentId ? await api.getDocument('PREAPPROVAL', document.documentId).catch(() => null) : null;
  return [...options, {
    value: document.documentNo,
    documentNo: document.documentNo,
    label: document.documentNo + ' · ' + document.summary + ' · ' + document.accountSetCode,
    documentId: document.documentId,
    budgetAmount: preapprovalAmount(detail ? { ...detail.document, formData: detail.formData } : document),
    budgetCommittedAmount: numericValue(detail?.budgetCommittedAmount),
    budgetCommittedDocuments: detail?.budgetCommittedDocuments || [],
    status: detail?.document?.status || document.status,
  }];
}

/** 实现此模块的界面或数据处理逻辑；关键参数：documentNo、options、refresh。 */
async function resolvePreapprovalBudget(documentNo, options = [], refresh = false) {
  const option = options.find((item) => item.value === documentNo || item.documentNo === documentNo);
  let documentId = option?.documentId;
  let budgetAmount = numericValue(option?.budgetAmount) || preapprovalAmount(option);
  let budgetCommittedAmount = numericValue(option?.budgetCommittedAmount);
  let budgetCommittedDocuments = option?.budgetCommittedDocuments || [];
  let pendingBudgetSupplement = null;
  let document = null;
  let formData = null;
  if (!documentId) {
    const result = await api.listDocuments({ type: 'PREAPPROVAL', documentNo, pageNum: 1, pageSize: 1 }).catch(() => null);
    const documents = result?.records || [];
    document = (documents || []).find((item) => item.documentNo === documentNo) || null;
    documentId = documentId || document?.documentId;
    budgetAmount = preapprovalAmount(document) || budgetAmount;
  }
  if (documentId && (refresh || !budgetAmount || !document)) {
    const detail = await api.getDocument('PREAPPROVAL', documentId);
    document = detail?.document || document;
    formData = detail?.formData || null;
    budgetAmount = preapprovalAmount({ ...detail?.document, formData: detail?.formData }) || budgetAmount;
    if (detail?.budgetCommittedAmount !== undefined && detail?.budgetCommittedAmount !== null) {
      budgetCommittedAmount = numericValue(detail.budgetCommittedAmount);
    }
    if (Array.isArray(detail?.budgetCommittedDocuments)) budgetCommittedDocuments = detail.budgetCommittedDocuments;
    if (detail?.pendingBudgetSupplement) pendingBudgetSupplement = detail.pendingBudgetSupplement;
  }
  return {
    documentId, budgetAmount, document, formData: formData || document?.formData || {},
    status: document?.status || option?.status,
    advanceLimitAmount: option?.advanceLimitAmount,
    advanceAmount: option?.advanceAmount,
    advanceDocuments: option?.advanceDocuments || [],
    budgetCommittedAmount,
    budgetCommittedDocuments,
    pendingBudgetSupplement,
  };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：field、value。 */
function linkedFieldValue(field, value) {
  if (value === null || value === undefined || value === '') return '—';
  if (field.type === 'amount') return formatCnyAmount(value);
  if (field.type === 'date' && moment(value).isValid()) return moment(value).format('YYYY-MM-DD');
  if (Array.isArray(value)) {
    return value.map((item) => typeof item === 'object' ? item.label || item.name || '已填写' : item).join('、');
  }
  if (typeof value === 'object') return value.label || value.name || value.fileName || '已填写';
  return String(value);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：config、options、force。 */
function withPreapprovalOptions(config, options, force = false) {
  if (!config?.schema?.fields?.some((field) => field.key === 'sourcePreapprovalId') && !force) return config;
  const hasSource = config?.schema?.fields?.some((field) => field.key === 'sourcePreapprovalId');
  const fields = hasSource ? config.schema.fields : [{ key: 'sourcePreapprovalId', label: '关联事前审批单', type: 'select', required: true }, ...(config?.schema?.fields || [])];
  return {
    ...config,
    schema: {
      ...config.schema,
      fields: fields.map((field) => field.key === 'sourcePreapprovalId'
        ? { ...field, type: 'select', options, required: force ? true : field.required,
          placeholder: options.length ? field.placeholder : '请先在业务管理中选择可关联的事前审批类型' } : field),
    },
  };
}

/** 把单据目录整理为分级树和按顺序展开的表单列表，结构同业务管理中的目录树。 */
function categorySelection(catalog, family, prefix = [], parentEnabled = true) {
  const root = (catalog || []).find((item) => item.id === family || item.family === family);
  if (!root) return { types: [], tree: [] };
  const types = [];
  /** 关键参数：node、path、enabled；返回带叶节点序号的目录节点。 */
  const visit = (node, path, enabled) => {
    const active = enabled && node.enabled !== false;
    if (!active) return null;
    if (node.kind === 'form') {
      types.push({
        id: node.id, formId: node.formId || node.id, key: family, label: node.name,
        family, businessTypeId: node.id, path: path.join(' / '),
        other: node.other || {}, accountMappings: node.accountMappings || [],
      });
      return { kind: 'form', id: node.id, name: node.name, index: types.length - 1 };
    }
    const children = (node.children || [])
      .map((child) => visit(child, [...path, node.name], active))
      .filter(Boolean);
    return children.length ? { kind: 'folder', id: node.id, name: node.name, children } : null;
  };
  const rootNode = visit(root, prefix, parentEnabled);
  const tree = rootNode?.kind === 'folder' ? rootNode.children : [rootNode].filter(Boolean);
  return { types, tree };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：catalog。 */
function categoryOptions(catalog) {
  return documentFamilies.map((family) => {
    const { types, tree } = categorySelection(catalog, family.value);
    return { ...family, key: family.value, label: family.label, types, tree };
  }).filter((item) => item.types.length);
}

const ApplicationFlow = forwardRef(function ApplicationFlow({ onComplete, onPageChange, preapprovalOnly = false }, ref) {
  const [form] = Form.useForm();
  const [root, setRoot] = useState(null);
  const [selection, setSelection] = useState(null);
  const [categoryOpen, setCategoryOpen] = useState(false);
  const [typeOpen, setTypeOpen] = useState(false);
  const [pageOpen, setPageOpen] = useState(false);
  const [typeIndex, setTypeIndex] = useState(0);
  const [collapsedTypeFolders, setCollapsedTypeFolders] = useState([]);
  const [config, setConfig] = useState(null);
  const [catalog, setCatalog] = useState([]);
  /** 当前员工所属末级部门的费用分类；null 表示无员工档案（默认开发申请人），不限制申请单选项。 */
  const [optionDepartmentCategory, setOptionDepartmentCategory] = useState(null);
  /** 申请单账套类别限定为当前员工所属部门所在账套；null 表示不限制账套。 */
  const [userAccountSetCode, setUserAccountSetCode] = useState(null);
  const [accountSets, setAccountSets] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [projectOptions, setProjectOptions] = useState([]);
  const [supplierOptions, setSupplierOptions] = useState([]);
  const [staffOptions, setStaffOptions] = useState([]);
  const [currentStaff, setCurrentStaff] = useState(null);
  const [roleOptions, setRoleOptions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const submitInFlight = useRef(false);
  const [readOnly, setReadOnly] = useState(false);
  const [changeMode, setChangeMode] = useState(false);
  const [changeReason, setChangeReason] = useState('');
  const [editDocument, setEditDocument] = useState(null);
  const [accountSetCode, setAccountSetCode] = useState('');
  const [department, setDepartment] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  /** 当前人员管理范围覆盖的组织标识集合；null 表示不按管理范围限制。 */
  const [allowedDepartmentIds, setAllowedDepartmentIds] = useState(null);
  const [feeRows, setFeeRows] = useState([]);
  const feeRowsRef = useRef([]);
  const ocrQueryRef = useRef(false);
  const flowRequest = useRef(0);
  const linkedPrefillRequest = useRef(null);
  const catalogInFlight = useRef(null);
  const setupCache = useRef(null);
  const loadedOptions = useRef(new Set());
  const [selectedInvoiceIds, setSelectedInvoiceIds] = useState([]);
  const [paymentRows, setPaymentRows] = useState([emptyPaymentRow()]);
  const [invoiceDiffReason, setInvoiceDiffReason] = useState('');
  const [applicationAmount, setApplicationAmount] = useState(0);
  const [selectedPreapprovalId, setSelectedPreapprovalId] = useState('');
  const [selectedFormGroupIds, setSelectedFormGroupIds] = useState([]);
  const [formTemplates, setFormTemplates] = useState([]);
  const [linkedPreapprovalInfo, setLinkedPreapprovalInfo] = useState(null);
  const [linkedPreapprovalLoading, setLinkedPreapprovalLoading] = useState(false);
  const [budgetSupplementOpen, setBudgetSupplementOpen] = useState(false);
  const [budgetSupplementAmount, setBudgetSupplementAmount] = useState(0);
  const [budgetSupplementReason, setBudgetSupplementReason] = useState('');
  const [budgetSupplementBusy, setBudgetSupplementBusy] = useState(false);
  const [budgetSupplementPending, setBudgetSupplementPending] = useState(false);
  const [budgetSupplements, setBudgetSupplements] = useState([]);
  const [flowTrackingVisible, setFlowTrackingVisible] = useState(false);
  const [flowTrackingLoading, setFlowTrackingLoading] = useState(false);
  const [flowTrackingData, setFlowTrackingData] = useState(null);

  const activeFields = useMemo(() => config?.schema?.fields || [], [config]);
  const availableCategoryOptions = useMemo(() => categoryOptions(
    preapprovalOnly || optionDepartmentCategory === null
      ? catalog
      : filterCatalogByDepartmentCategory(catalog, optionDepartmentCategory),
  ), [catalog, optionDepartmentCategory, preapprovalOnly]);
  useEffect(() => { feeRowsRef.current = feeRows; }, [feeRows]);

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const resetDraftInputs = () => {
    setFeeRows([]);
    setSelectedInvoiceIds([]);
    setPaymentRows([emptyPaymentRow()]);
    setInvoiceDiffReason('');
    setApplicationAmount(0);
    setSelectedPreapprovalId('');
    setSelectedFormGroupIds([]);
    linkedPrefillRequest.current = null;
  };

  const resetFlow = () => {
    flowRequest.current += 1;
    loadedOptions.current.clear();
    setLoading(false);
    setProjectOptions([]);
    setSupplierOptions([]);
    setStaffOptions([]);
    setCategoryOpen(false);
    setTypeOpen(false);
    setPageOpen(false);
    setCollapsedTypeFolders([]);
    setRoot(null);
    setSelection(null);
    setConfig(null);
    setOptionDepartmentCategory(null);
    setUserAccountSetCode(null);
    setEditDocument(null);
    setAccountSetCode('');
    setDepartment('');
    setDepartmentId('');
    setAllowedDepartmentIds(null);
    setReadOnly(false);
    setChangeMode(false);
    setChangeReason('');
    resetDraftInputs();
    setLinkedPreapprovalInfo(null);
    setLinkedPreapprovalLoading(false);
    setBudgetSupplementOpen(false);
    setBudgetSupplementAmount(0);
    setBudgetSupplementReason('');
    setBudgetSupplementBusy(false);
    setBudgetSupplementPending(false);
    setBudgetSupplements([]);
    setFlowTrackingVisible(false);
    setFlowTrackingLoading(false);
    setFlowTrackingData(null);
    form.resetFields();
    onPageChange?.(false);
  };

  /** 把配置目录和基础选项写入页面状态。 */
  const applySetup = (setup) => {
    setCatalog(setup.tree); setAccountSets(setup.books); setDepartments(setup.departments); setRoleOptions(setup.roles);
    setCurrentStaff(setup.currentStaff);
    setAllowedDepartmentIds(scopeDepartmentIds(setup.manageableScope));
  };

  /** 读取或请求数据；同一页面会话内复用已加载的配置目录与基础选项。 */
  const loadSetup = async (requestId) => {
    if (setupCache.current) {
      applySetup(setupCache.current);
      return setupCache.current;
    }
    let incomplete = false;
    const fallback = (promise, value) => promise.catch(() => { incomplete = true; return value; });
    const [tree, directory, roleList, currentStaffRow, manageableScope] = await Promise.all([
      api.getPublishedConfigCatalog().catch(() => api.getConfigCatalog()),
      fallback(api.getApplicationDirectory(), { accounts: [], departments: [] }),
      fallback(api.listRoleOptions(), []),
      fallback(api.getCurrentStaff(), null),
      fallback(api.getManageableDepartments(), { all: true, departmentIds: [] }),
    ]);
    const setup = {
      tree: tree || [],
      books: directory.accounts || [],
      departments: directory.departments || [],
      roles: roleList || [],
      currentStaff: currentStaffRow || null,
      manageableScope: manageableScope || { all: true, departmentIds: [] },
    };
    if (!incomplete) setupCache.current = setup;
    if (requestId === flowRequest.current) applySetup(setup);
    return setup;
  };

  /** 读取当前员工所属末级部门的费用分类；无员工档案（如默认开发申请人）时返回 null，表示不限制申请单选项。 */
  const loadOptionDepartmentCategory = async () => {
    const [staff, directory] = await Promise.all([
      api.getCurrentStaff().catch(() => null),
      api.getApplicationDirectory().catch(() => ({ accounts: [], departments: [] })),
    ]);
    if (!staff) return null;
    return staffLeafDepartmentCategory(staff, directory?.departments || []);
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const open = async () => {
    resetFlow();
    const requestId = flowRequest.current;
    let tree;
    let departmentCategory = null;
    try {
      if (!catalogInFlight.current) {
        catalogInFlight.current = api.getApplicationCatalog().finally(() => { catalogInFlight.current = null; });
      }
      const [loadedTree, category] = await Promise.all([
        catalogInFlight.current,
        preapprovalOnly ? Promise.resolve(null) : loadOptionDepartmentCategory(),
      ]);
      tree = loadedTree;
      departmentCategory = category;
    } catch (error) {
      if (requestId === flowRequest.current) reportRequestError(error, '读取单据配置失败');
      return;
    }
    if (requestId !== flowRequest.current) return;
    setCatalog(tree || []);
    setOptionDepartmentCategory(departmentCategory);
    const categories = categoryOptions(preapprovalOnly || departmentCategory === null
      ? tree
      : filterCatalogByDepartmentCategory(tree, departmentCategory));
    if (preapprovalOnly) {
      const only = categories.find((item) => item.key === 'PREAPPROVAL');
      if (!only) { message.info('当前没有可发起的事前审批表单'); return; }
      setRoot(only);
      setTypeIndex(0);
      setCollapsedTypeFolders([]);
      setTypeOpen(true);
    } else if (!categories.length) {
      message.info(departmentCategory
        ? `当前所属部门费用分类“${departmentCategory}”没有可创建的申请单`
        : '当前所属末级部门未配置费用分类，暂无可创建的申请单');
    } else {
      setCategoryOpen(true);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row、viewOnly、forChange。 */
  const openDocument = async (row, viewOnly = false, forChange = false) => {
    resetFlow();
    const requestId = flowRequest.current;
    setReadOnly(viewOnly);
    setChangeMode(forChange);
    setChangeReason('');
    setLoading(true);
    setPageOpen(true);
    onPageChange?.(true);
    try {
      const [setup, detail] = await Promise.all([
        loadSetup(requestId),
        api.getDocument(row.documentType, row.documentId),
      ]);
      if (requestId !== flowRequest.current) return;
      const doc = detail.document;
      const match = findConfigNode(setup.tree, doc.businessTypeId || doc.formId)?.node ||
        flattenConfigForms(setup.tree).find((item) => item.name === (detail.formData?.businessTypeName || doc.documentTypeName));
      const formId = doc.formId || match?.formId || row.documentType;
      const data = detail.formData || {};
      const other = match?.other || {};
      const needsPreapproval = row.documentType !== 'PREAPPROVAL' && other.requirePreapproval === true;
      const preapprovalPromise = needsPreapproval ? loadPreapprovalOptions(other.preapprovalFormIds).catch(() => []) : null;
      const [formConfig, templates] = await Promise.all([
        api.getFormVersion(formId, doc.formVersionId),
        row.documentType === 'PREAPPROVAL' ? api.listConfigTemplates().catch(() => []) : Promise.resolve([]),
      ]);
      if (requestId !== flowRequest.current) return;
      const applicableTemplates = (templates || []).filter((template) => template.formId === formId);
      const savedTemplateSnapshots = Array.isArray(data.selectedFormGroups) ? data.selectedFormGroups : [];
      for (const snapshot of savedTemplateSnapshots) {
        const index = applicableTemplates.findIndex((template) => String(template.id) === String(snapshot.id));
        if (index === -1) applicableTemplates.push({ ...snapshot, formId });
        else applicableTemplates[index] = { ...applicableTemplates[index], savedFields: snapshot.fields };
      }
      setFormTemplates(applicableTemplates);
      let preOptions = [];
      const needsPreapprovalOptions = formConfig.schema?.fields?.some((field) => field.key === 'sourcePreapprovalId') || needsPreapproval;
      if (needsPreapprovalOptions) {
        try {
          const sources = await (preapprovalPromise || loadPreapprovalOptions(other.preapprovalFormIds));
          preOptions = filterPreapprovalOptions(sources, other);
          preOptions = await preserveSelectedPreapproval(preOptions, data.sourcePreapprovalId, sources);
        } catch (_) { preOptions = []; }
      }
      if (requestId !== flowRequest.current) return;
      setProjectOptions(data.auxiliaryProjectCode
        ? [{ code: data.auxiliaryProjectCode, name: data.auxiliaryProjectName || '' }] : []);
      setSupplierOptions(data.auxiliarySupplierCode
        ? [{ code: data.auxiliarySupplierCode, name: data.auxiliarySupplierName || '' }] : []);
      setStaffOptions(data.auxiliaryBusinessPersonId
        ? [{ id: data.auxiliaryBusinessPersonId, staffId: data.auxiliaryBusinessPersonStaffId,
          name: data.auxiliaryBusinessPersonName || '' }] : []);
      const label = detail.formData?.businessTypeName || normalizeTypeName(row);
      setSelection({ key: row.documentType, label, formId, businessTypeId: doc.businessTypeId || match?.id, other, accountMappings: match?.accountMappings || [] });
      setRoot(categoryOptions(setup.tree).find((item) => item.key === row.documentType) || null);
      const resolvedFormConfig = withPreapprovalOptions(formConfig, preOptions, needsPreapproval);
      setConfig(resolvedFormConfig);
      setEditDocument({ ...detail.document, documentId: row.documentId, documentType: row.documentType });
      setAccountSetCode(detail.document.accountSetCode || '');
      setUserAccountSetCode(staffAccountSetCode(setup.currentStaff, setup.departments, setup.books));
      const existingDepartment = setup.departments.find((item) => String(item.id) === String(data.departmentId)
        && item.accountSetCode === detail.document.accountSetCode)
        || setup.departments.find((item) => item.accountSetCode === detail.document.accountSetCode
          && item.name === data.department);
      const departmentCategories = departmentCategoriesFor({
        key: row.documentType, accountMappings: match?.accountMappings || [],
      });
      const allowedIds = scopeDepartmentIds(setup.manageableScope);
      const fallbackDepartment = leafDepartments(setup.departments, detail.document.accountSetCode, departmentCategories, allowedIds)[0];
      setDepartment(data.department || fallbackDepartment?.name || '');
      setDepartmentId(existingDepartment?.id || (!data.department ? fallbackDepartment?.id : '') || '');
      linkedPrefillRequest.current = null;
      setSelectedPreapprovalId(data.sourcePreapprovalId || '');
      {
        const approvedSupplements = Array.isArray(data.budgetSupplements) ? data.budgetSupplements : [];
        // 补充审批中时补充记录尚未写入表单，查看时把待审批的补充申请一并展示（金额与申请原因）。
        setBudgetSupplements(detail.pendingBudgetSupplement ? [...approvedSupplements, detail.pendingBudgetSupplement] : approvedSupplements);
      }
      const matchingTemplates = applicableTemplates;
      const savedIds = Array.isArray(data.selectedFormGroupIds) ? data.selectedFormGroupIds.map(String) : null;
      const savedNames = Array.isArray(data.selectedFormGroupNames) ? data.selectedFormGroupNames.map(String) : [];
      const legacyGroups = resolvedFormConfig.groups || [];
      const selectedTemplates = savedIds
        ? matchingTemplates.filter((template) => savedIds.includes(String(template.id))
          || savedNames.includes(String(template.name))
          || legacyGroups.some((group, index) => (savedIds.includes(String(group.id || 'group-' + index))) && group.name === template.name))
        : matchingTemplates;
      setSelectedFormGroupIds(selectedTemplates.map((template) => String(template.id)));
      setBudgetSupplementPending(preOptions.some((option) => option.value === data.sourcePreapprovalId && option.status === 'CHANGE_PENDING'));
      const invoiceDetailMap = new Map((detail.invoiceDetails || [])
        .map((item) => [String(item.invoiceNo || '').toUpperCase(), item]));
      const linkedBudget = preOptions.find((option) => option.value === data.sourcePreapprovalId);
      const savedInvoiceRows = data.expenseItems || data.invoiceItems || [];
      const loadedInvoiceRows = normalizeInvoiceRows(savedInvoiceRows).map((invoiceRow) => {
        if (!data.sourcePreapprovalId && !invoiceRow.feeType) invoiceRow.feeType = invoiceRow.projectName || '';
        const name = (invoiceRow.projectName || invoiceRow.feeType || '').trim();
        const specialty = linkedBudget?.formId === 'engineering-preapproval' ? engineeringSpecialtyTitle(name) : name;
        if (linkedBudget?.specialtyBudgets?.some((item) => item.name === specialty)) {
          invoiceRow.projectName = specialty;
        }
        const verifyResult = invoiceDetailMap.get(String(invoiceRow.invoiceNo || '').toUpperCase());
        return verifyResult
          ? { ...invoiceRow, verifyStatus: verifyResult.verifyStatus || '', verifyMessage: verifyResult.verifyMessage || '' }
          : invoiceRow;
      });
      const loadedPaymentRows = normalizePaymentRows(data);
      if (['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(row.documentType) && other.needInvoice === true && loadedPaymentRows.length === 1) {
        loadedPaymentRows[0].amount = loadedInvoiceRows.reduce((sum, item) => sum + numericValue(item.amount), 0);
      }
      setFeeRows(loadedInvoiceRows);
      setPaymentRows(loadedPaymentRows);
      setInvoiceDiffReason(data.invoiceDifferenceReason || '');
      const amountField = formConfig.schema?.fields?.find((field) => ['amount', 'totalAmount'].includes(field.key));
      setApplicationAmount(numericValue(data[amountField?.key]));
      form.setFieldsValue(hydrateDateFields(data, resolvedFormConfig.schema?.fields));
    } catch (error) {
      if (requestId === flowRequest.current) reportRequestError(error, '读取单据失败');
    } finally {
      if (requestId === flowRequest.current) setLoading(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openChangeDocument = (row) => {
    if (row.documentType !== 'PREAPPROVAL' || !['EFFECTIVE', 'CHANGED', 'APPROVED'].includes(row.status)) {
      message.warning('只有已生效的事前审批单可以发起变更');
      return;
    }
    return openDocument(row, false, true);
  };

  useImperativeHandle(ref, () => ({ open, openDocument, openChangeDocument, openFlowTracking, openLeaseResign }), [preapprovalOnly]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：item。 */
  const chooseRoot = (item) => {
    setRoot(item);
    setTypeIndex(0);
    setCollapsedTypeFolders([]);
    setCategoryOpen(false);
    setTypeOpen(true);
  };

  /** 读取或请求数据；关键参数：item、existing。 */
  const loadForm = async (item) => {
    const requestId = flowRequest.current;
    setSelection(item);
    setPageOpen(true);
    onPageChange?.(true);
    setLoading(true);
    try {
      // 复用同一会话已加载过的目录/角色/当前人员，避免重复请求。
      const cached = setupCache.current;
      const [{ node, form: activeForm }, directory, manageableScope] = await Promise.all([
        api.getApplicationForm(item.formId || item.id),
        cached ? Promise.resolve({ accounts: cached.books, departments: cached.departments }) : api.getApplicationDirectory(),
        cached ? Promise.resolve(cached.manageableScope) : api.getManageableDepartments().catch(() => ({ all: true, departmentIds: [] })),
      ]);
      if (requestId !== flowRequest.current) return;
      const selected = { ...item, label: node.name, other: node.other, accountMappings: node.accountMappings };
      const needsRoles = (activeForm.schema?.fields || []).some((field) =>
        field.type === 'select' && field.dataSource === 'dictionary' && field.dictionary === '角色');
      const requiresPreapproval = selected.key !== 'PREAPPROVAL' && selected.other?.requirePreapproval === true;
      const [roles, current, preapprovals, templates] = await Promise.all([
        needsRoles ? (cached ? cached.roles : api.listRoleOptions()) : [],
        cached ? cached.currentStaff : api.getCurrentStaff().catch(() => null),
        requiresPreapproval ? loadPreapprovalOptions(selected.other?.preapprovalFormIds).catch(() => []) : [],
        selected.key === 'PREAPPROVAL' ? api.listConfigTemplates().catch(() => []) : Promise.resolve([]),
      ]);
      if (requestId !== flowRequest.current) return;
      const formConfig = requiresPreapproval
        ? withPreapprovalOptions(activeForm, filterPreapprovalOptions(preapprovals, selected.other), true)
        : activeForm;
      const books = directory.accounts || [];
      const formDepartments = directory.departments || [];
      const categories = departmentCategoriesFor(selected);
      const allowedIds = scopeDepartmentIds(manageableScope);
      // 默认带入当前登录人员所属的门店/部门及其账套，保证店长等按管辖范围解析的审批人正确匹配。
      const staffDepartment = current?.orgId
        ? formDepartments.find((item) => String(item.id) === String(current.orgId))
        : null;
      const staffAccount = staffDepartment
        ? books.find((account) => account.code === staffDepartment.accountSetCode
          || account.id === staffDepartment.accountSetId)
        : null;
      const staffDepartmentUsable = !!staffDepartment && staffAccount?.enabled !== false
        && Boolean(staffAccount?.code)
        && leafDepartments(formDepartments, staffAccount.code, categories, allowedIds)
          .some((item) => String(item.id) === String(staffDepartment.id));
      // 申请单账套类别仅允许选择当前员工所属部门所在的账套。
      const staffAccountSet = staffAccountSetCode(current, formDepartments, books);
      const restrictedBook = staffAccountSet ? books.find((account) => account.code === staffAccountSet) : null;
      const fallbackBook = books.find((account) => account.enabled !== false
        && leafDepartments(formDepartments, account.code, categories, allowedIds).length);
      const code = (staffDepartmentUsable ? staffAccount.code : (restrictedBook || fallbackBook || books.find((account) => account.enabled !== false))?.code)
        || (process.env.NODE_ENV === 'development' ? 'SET-01' : '');
      const defaultDepartment = staffDepartmentUsable
        ? staffDepartment : leafDepartments(formDepartments, code, categories, allowedIds)[0];
      setAccountSets(books);
      setDepartments(formDepartments);
      setAllowedDepartmentIds(allowedIds);
      setUserAccountSetCode(staffAccountSet);
      setAccountSetCode(code);
      setDepartment(defaultDepartment?.name || '');
      setDepartmentId(defaultDepartment?.id || '');
      setRoleOptions(roles || []);
      setCurrentStaff(current);
      if (['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(selected.key) && selected.other?.needInvoice === true) {
        setPaymentRows([{ ...emptyPaymentRow(), amount: 0 }]);
      }
      setSelection(selected);
      setConfig(formConfig);
      const applicableTemplates = (templates || []).filter((template) => template.formId === selected.formId);
      setFormTemplates(applicableTemplates);
      setSelectedFormGroupIds(applicableTemplates.map((template) => String(template.id)));
      return { formConfig, applicableTemplates };
    } catch (error) {
      if (requestId === flowRequest.current) {
        setPageOpen(false);
        setTypeOpen(true);
        onPageChange?.(false);
        reportRequestError(error, '读取表单失败');
      }
    } finally {
      if (requestId === flowRequest.current) setLoading(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openLeaseResign = async (lease) => {
    resetFlow();
    const requestId = flowRequest.current;
    setLoading(true);
    try {
      const tree = await api.getApplicationCatalog();
      if (requestId !== flowRequest.current) return;
      setCatalog(tree || []);
      const preapprovalRoot = categoryOptions(tree || []).find((item) => item.key === 'PREAPPROVAL');
      const item = (preapprovalRoot?.types || []).find((candidate) =>
        candidate.formId === 'rent-preapproval' || candidate.id === 'rent-preapproval');
      if (!item) throw new Error('当前业务管理中未启用租房事前审批表单');
      const selected = { ...item, key: 'PREAPPROVAL', label: item.label || item.name };
      setRoot(preapprovalRoot);
      setTypeIndex(preapprovalRoot.types.indexOf(item));
      setTypeOpen(false);
      setReadOnly(false);
      setChangeMode(false);
      form.resetFields();
      const [loaded, previousForm] = await Promise.all([
        loadForm(selected),
        lease?.preapprovalFormId && lease?.preapprovalFormVersionId
          ? api.getFormVersion(lease.preapprovalFormId, lease.preapprovalFormVersionId).catch(() => null)
          : null,
      ]);
      if (!loaded || requestId !== flowRequest.current) return;
      const { formConfig, applicableTemplates: templates } = loaded;
      const prefill = leaseRenewalPrefillValues(lease, formConfig, previousForm, templates);
      form.setFieldsValue(prefill);
      const oldNames = new Set(lease?.preapprovalFormData?.selectedFormGroupNames || []);
      const oldIds = new Set((lease?.preapprovalFormData?.selectedFormGroupIds || []).map(String));
      const matchingTemplateIds = templates
        .filter((template) => oldNames.has(template.name) || oldIds.has(String(template.id)))
        .map((template) => String(template.id));
      if (matchingTemplateIds.length) setSelectedFormGroupIds(matchingTemplateIds);
    } catch (error) {
      if (requestId !== flowRequest.current) return;
      setPageOpen(false);
      onPageChange?.(false);
      reportRequestError(error, '无法创建租房续签事前审批草稿');
    } finally {
      if (requestId === flowRequest.current) setLoading(false);
    }
  };

  const loadDropdownOptions = async (key, load, setOptions, errorMessage) => {
    if (loadedOptions.current.has(key)) return;
    loadedOptions.current.add(key);
    const requestId = flowRequest.current;
    try {
      const result = await load();
      if (requestId !== flowRequest.current) return;
      const rows = result?.records || result || [];
      const optionId = (item) => key === 'staff' ? item.id || item.staffId : item.code;
      const ids = new Set(rows.map((item) => String(optionId(item))));
      setOptions((current) => [...rows, ...current.filter((item) => !ids.has(String(optionId(item))))]);
    } catch (error) {
      if (requestId !== flowRequest.current) return;
      loadedOptions.current.delete(key);
      reportRequestError(error, errorMessage);
    }
  };

  const confirmType = () => {
    if (!root || !root.types[typeIndex]) return;
    const item = root.types[typeIndex];
    setTypeOpen(false);
    setReadOnly(false);
    setEditDocument(null);
    form.resetFields();
    setDepartment('');
    setDepartmentId('');
    resetDraftInputs();
    setBudgetSupplementPending(false);
    loadForm({ ...item, key: root.key, label: item.label });
  };

  /** 提交或保存数据；关键参数：submitForApproval。 */
  const save = async (submitForApproval) => {
    if (changeMode && !changeReason.trim()) {
      message.error('请填写变更说明');
      return;
    }
    if (!accountSetCode.trim()) {
      message.error('请填写账套编码');
      return;
    }
    const departmentCategories = departmentCategoriesFor(selection);
    if (allowedDepartmentIds && !allowedDepartmentIds.has(String(departmentId))) {
      message.error('请选择当前人员管理范围内的部门或门店');
      return;
    }
    if (!isLeafDepartment(departments, departmentId, accountSetCode, departmentCategories, allowedDepartmentIds)) {
      message.error(!departmentCategories
        ? '请选择当前账套下的末级部门'
        : '请选择费用分类与当前单据科目映射一致的末级部门');
      return;
    }
    const populatedInvoiceRows = feeRows.filter((row) => row.invoiceNo || row.feeType || row.invoiceType || row.amount !== '' || row.attachmentId);
    const invoiceTotal = populatedInvoiceRows.reduce((sum, row) => sum + numericValue(row.amount), 0);
    if (submitForApproval && invoiceCheckEnabled) {
      if (invoiceSpecialtyOptions.length > 1 && populatedInvoiceRows.some((row) => !budgetForInvoice(row))) {
        message.error('请选择每张发票的预算归属');
        return;
      }
      const invoiceError = invoiceRowsError(populatedInvoiceRows);
      if (invoiceError) { message.error(invoiceError); return; }
    }
    if (invoiceCheckEnabled && populatedInvoiceRows.length) {
      const invoiceNumbers = populatedInvoiceRows
        .map((row) => String(row.invoiceNo || '').trim().toUpperCase()).filter(Boolean);
      if (new Set(invoiceNumbers).size !== invoiceNumbers.length) { message.error('发票号码重复，请检查发票明细'); return; }
    }
    if (submitForApproval && showPaymentSection) {
      if (!paymentRows.length || paymentRows.some((row) => !String(row.payeeUnit || '').trim() || !String(row.bankAccount || '').trim())) {
        message.error('请补全收款单位和银行账号'); return;
      }
      const paymentTotal = paymentRows.reduce((sum, row) => sum + numericValue(row.amount), 0);
      if (Math.abs(paymentTotal - effectiveApplicationAmount) > 0.01) { message.error('付款金额合计需等于申请金额'); return; }
    }
    if (selection?.key !== 'PREAPPROVAL' && selection?.other?.requirePreapproval === true
      && !form.getFieldValue('sourcePreapprovalId')) {
      message.error('已开启关联事前审批，请至少选择一项关联事前审批单');
      return;
    }
    setSubmitting(true);
    try {
      if (submitForApproval && selection?.other?.requirePreapproval === true) {
        const sourcePreapprovalId = form.getFieldValue('sourcePreapprovalId');
        const budgetControlEnabled = selection?.other?.projectBudgetControl === true;
        if (sourcePreapprovalId) {
          let budget;
          try {
            const options = sourceField?.options || [];
            budget = budgetControlEnabled
              ? await resolvePreapprovalBudget(sourcePreapprovalId, options, true)
              : options.find((item) => item.value === sourcePreapprovalId || item.documentNo === sourcePreapprovalId);
          } catch (error) {
            if (budgetControlEnabled) {
              reportRequestError(error, '无法读取关联立项额度，请稍后重试');
              return;
            }
          }
          if (budgetControlEnabled && budget?.status === 'CHANGE_PENDING') {
            setBudgetSupplementPending(true);
            message.error('关联立项的补充审批处理中，请待审批通过后再提交本单');
            return;
          }
          if (budget?.status && budget.status !== 'CHANGE_PENDING') setBudgetSupplementPending(false);
          const amountField = activeFields.find((field) => ['amount', 'totalAmount'].includes(field.key));
          const rawAmount = amountField ? form.getFieldValue(amountField.key) : undefined;
          const actualAmount = invoiceCheckEnabled ? invoiceTotal : rawAmount === undefined ? applicationAmount : numericValue(rawAmount);
          const budgetAmount = isAdvance
            ? (isEngineeringAdvance ? numericValue(budget?.advanceLimitAmount) : numericValue(budget?.advanceLimitAmount) || numericValue(budget?.budgetAmount))
            : numericValue(budget?.budgetAmount);
          if (isEngineeringAdvance && budgetAmount <= 0) {
            message.error('关联事前审批未选择硬装专项或未配置硬装预算，不能发起工程预付款');
            return;
          }
          // 额度占用：预付款取已占用预付款，报销取同一事前审批单下所有待审批或已审批完成的报销单合计。
          const priorCommitted = isAdvance ? numericValue(budget?.advanceAmount) : numericValue(budget?.budgetCommittedAmount);
          if (isAdvance && budgetAmount > 0 && priorCommitted + actualAmount - budgetAmount > 0.01) {
            message.error(`关联立项预付款已占用 ${formatCnyAmount(priorCommitted)}，本次 ${formatCnyAmount(actualAmount)}，超过预算上限 ${formatCnyAmount(budgetAmount)}，不能提交`);
            return;
          }
          if (budgetControlEnabled && !budgetAmount) {
            message.error('未读取到关联事前审批的立项金额，无法完成预算校验');
            return;
          }
          const budgetOverageInSubmit = priorCommitted + actualAmount - budgetAmount;
          if (budgetAmount > 0 && budgetOverageInSubmit > 0.01) {
            if (budgetControlEnabled) {
              setBudgetSupplementAmount(Number(budgetOverageInSubmit.toFixed(2)));
              setBudgetSupplementReason('');
              setBudgetSupplementOpen(true);
              return;
            }
            message.warning('申请金额（含其他待审批/已审批报销占用）超出立项额度（未启用立项预算控制，仅提醒，可继续提交）');
          }
        }
      }
      const values = serializeDateFields(form.getFieldsValue(true), activeFields);
      const currentEmployeeStaffId = currentStaff?.id || currentStaff?.staffId || '';
      const businessPerson = staffOptions.find((item) => String(item.id || item.staffId) === String(values.auxiliaryBusinessPersonId || ''));
      if (submitForApproval && needsEmployee && !currentEmployeeStaffId) {
        message.error('当前用户未关联员工档案，无法获取 staff_id');
        return;
      }
      if (submitForApproval && needsBusinessPerson && !(businessPerson?.id || businessPerson?.staffId)) {
        message.error('请选择员工列表中的有效业务员');
        return;
      }
      if (['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(selection?.key) && !invoiceCheckEnabled) {
        delete values.expenseItems;
        delete values.invoiceItems;
        delete values.invoiceDifferenceReason;
      }
      if (!showPaymentSection) {
        delete values.paymentDetails;
        delete values.paymentRows;
        delete values.paymentAmount;
        delete values.payeeName;
        delete values.payeeUnit;
        delete values.bankAccount;
      }
      const firstPayment = paymentRows[0] || emptyPaymentRow();
      const formData = {
        ...values,
        ...(specialtySelectionEnabled ? {
          selectedFormGroupIds: selectedSpecialtyIds,
          selectedFormGroupNames: selectedSpecialtyGroups.map((group) => group.name),
          selectedFormGroups: selectedSpecialtyGroups.map(({ id, name, fields }) => ({ id, name, fields })),
        } : {}),
        department,
        departmentId,
        businessTypeName: selection?.label,
        ...(needsEmployee ? { auxiliaryEmployeeStaffId: currentEmployeeStaffId } : {}),
        ...(needsBusinessPerson ? {
          auxiliaryBusinessPersonId: businessPerson?.id || businessPerson?.staffId || '',
          auxiliaryBusinessPersonStaffId: businessPerson?.id || businessPerson?.staffId || '',
          auxiliaryBusinessPersonName: businessPerson?.name || businessPerson?.staffName || '',
        } : {}),
        ...(needsProjectCode ? {
          auxiliaryProjectName: projectOptions.find((item) => String(item.code) === String(values.auxiliaryProjectCode))?.name || '',
        } : {}),
        ...(needsSupplierCode ? {
          auxiliarySupplierName: supplierOptions.find((item) => String(item.code) === String(values.auxiliarySupplierCode))?.name || '',
        } : {}),
        ...(showPaymentSection ? {
          paymentDetails: paymentRows.map((row) => ({ ...row, amount: numericValue(row.amount) })),
          payeeName: firstPayment.payeeUnit,
          payeeUnit: firstPayment.payeeUnit,
          bankAccount: firstPayment.bankAccount,
          paymentAmount: numericValue(firstPayment.amount),
        } : {}),
        ...(invoiceCheckEnabled ? {
          expenseItems: invoiceFormRows(populatedInvoiceRows, isReimbursement ? budgetForInvoice : null),
          invoiceDifferenceReason: invoiceDiffReason.trim(),
        } : {}),
      };
      if (schemaAmount && invoiceCheckEnabled) formData[schemaAmount.key] = invoiceTotal;
      const summary = String(formData.summary || selection?.label || '').trim();
      formData.summary = summary;
      const payload = { summary, formData, accountSetCode: accountSetCode.trim(), formId: selection.formId || selection.key,
        businessTypeId: selection.businessTypeId || '', formVersionId: config?.formVersionId || 1 };
      const type = editDocument?.documentType || selection.key;
      if (changeMode) {
        await api.requestPreapprovalChange(type, editDocument.documentId, { ...payload, changeReason: changeReason.trim() });
      } else if (submitForApproval && !invoiceCheckEnabled) {
        await api.saveAndSubmitDocument(type, editDocument?.documentId, payload);
      } else {
        // 发票查验结果需要关联到具体申请单：先保存草稿拿到 documentId，再查验，通过后才提交审批。
        const saved = editDocument
          ? await api.updateDocument(type, editDocument.documentId, payload)
          : await api.createDocument(type, payload);
        if (!editDocument) setEditDocument({ ...saved, documentType: type });
        if (submitForApproval && invoiceCheckEnabled) {
          const invoices = buildInvoicePayload(populatedInvoiceRows);
          const verificationResults = [];
          for (let index = 0; index < invoices.length; index += 20) {
            const batch = await api.verifyInvoiceBatch({
              documentType: type,
              documentId: saved.documentId,
              invoices: invoices.slice(index, index + 20),
            });
            verificationResults.push(...batch.results);
          }
          updateInvoiceRows(mergeInvoiceResults(feeRowsRef.current || [], { results: verificationResults }));
          if (!verificationResults.every((result) => result.valid !== false)) {
            message.error(invoiceVerificationMessage({ results: verificationResults }));
            return;
          }
        }
        if (submitForApproval) await api.submitDocument(type, saved.documentId);
      }
      message.success(changeMode ? '立项变更已提交审批' : submitForApproval ? '单据已提交审核' : '草稿已保存');
      onComplete?.();
      resetFlow();
    } catch (error) {
      reportRequestError(error, '保存失败');
    } finally {
      setSubmitting(false);
    }
  };

  /** 读取或请求数据；无输入参数。 */
  const requestSubmit = async () => {
    if (submitInFlight.current) return;
    if (specialtySelectionEnabled && !selectedSpecialtyIds.length) {
      message.warning('请至少选择一个专项分组');
      return;
    }
    submitInFlight.current = true;
    try {
      await form.validateFields();
      await save(true);
    } catch (error) {
      if (error?.errorFields) message.warning('请完善标有 * 的必填项');
    } finally {
      submitInFlight.current = false;
    }
  };

  /** 打开审批流程跟踪弹窗，读取当前单据的流程步骤、待审批人员和历史记录。 */
  const openFlowTracking = async (row) => {
    if (!row) return;
    setFlowTrackingVisible(true);
    setFlowTrackingLoading(true);
    setFlowTrackingData(null);
    try {
      const data = await api.getDocumentFlowTracking(row.documentType, row.documentId);
      setFlowTrackingData(data || null);
    } catch (error) {
      reportRequestError(error, '读取流程跟踪失败');
    } finally {
      setFlowTrackingLoading(false);
    }
  };

  /** 删除已退回的申请单；删除后返回列表并刷新数据。 */
  const deleteApplication = () => {
    if (!editDocument || editDocument.status !== 'RETURNED' || submitting) return;
    const documentType = editDocument.documentType || selection?.key;
    Modal.confirm({
      title: '删除申请单',
      content: '确定删除申请单「' + (form.getFieldValue('summary') || editDocument.summary || editDocument.documentNo || '') + '」吗？删除后无法恢复。',
      okText: '删除',
      cancelText: '取消',
      okButtonProps: { danger: true },
      onOk: async () => {
        setSubmitting(true);
        try {
          await api.deleteDocument(documentType, editDocument.documentId);
          message.success('申请单已删除');
          onComplete?.();
          resetFlow();
        } catch (error) {
          reportRequestError(error, '删除失败');
          throw error;
        } finally {
          setSubmitting(false);
        }
      },
    });
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：nextRows。 */
  const updateInvoiceRows = (nextRows) => {
    // 批量上传时多个请求可能同时完成，使用 ref 保证每次合并都基于最新明细。
    feeRowsRef.current = nextRows;
    setFeeRows(nextRows);
    setSelectedInvoiceIds((ids) => ids.filter((id) => nextRows.some((row) => row.id === id)));
    if (invoiceCheckEnabled) {
      const invoiceAmount = nextRows.reduce((sum, row) => sum + numericValue(row.amount), 0);
      setPaymentRows((rows) => rows.length === 1 ? [{ ...rows[0], amount: invoiceAmount }] : rows);
    }
  };

  /** 逐张并发查验发票；结果合并回明细行并返回每张发票的查验结果。 */
  const verifyInvoiceRows = async (rows, documentId) => {
    const type = editDocument?.documentType || selection?.key;
    if (!type || !rows.length) return [];
    const invoiceNoCounts = new Map();
    (feeRowsRef.current || feeRows).forEach((row) => {
      const invoiceNo = String(row.invoiceNo || '').trim().toUpperCase();
      if (invoiceNo) invoiceNoCounts.set(invoiceNo, (invoiceNoCounts.get(invoiceNo) || 0) + 1);
    });
    const results = await mapWithConcurrency(rows, INVOICE_VERIFY_CONCURRENCY, async (row) => {
      const invoiceNo = String(row.invoiceNo || '').trim().toUpperCase();
      const invoiceError = invoiceRowsError([row]);
      if (invoiceError) {
        return { invoiceCode: row.invoiceCode || '', invoiceNo, valid: false, verifyStatus: 'FAILED', message: invoiceError };
      }
      if (invoiceNoCounts.get(invoiceNo) > 1) {
        return { invoiceCode: row.invoiceCode || '', invoiceNo, valid: false, verifyStatus: 'FAILED',
          message: '本次提交中发票号码重复：' + invoiceNo };
      }
      try {
        return await api.verifyInvoice({
          documentType: type,
          documentId: documentId || '',
          invoice: buildInvoicePayload([row])[0],
        });
      } catch (error) {
        return { invoiceCode: row.invoiceCode || '', invoiceNo, valid: false, verifyStatus: 'FAILED',
          message: error?.message || '发票查验失败' };
      }
    });
    updateInvoiceRows(mergeInvoiceResults(feeRowsRef.current || [], { results }));
    return results;
  };

  /** 前端轮询待识别发票：OCR 成功后自动并发发起单张发票查验并回填查验状态。 */
  const queryPendingOcr = async (sourceRows) => {
    const rows = sourceRows || feeRowsRef.current || feeRows;
    const pending = rows.filter((row) => String(row.ocrStatus || '').toUpperCase() === 'PENDING' && row.attachmentId);
    if (!pending.length || ocrQueryRef.current) return rows;
    const attachmentIds = [...new Set(pending.map((row) => row.attachmentId))].slice(0, OCR_POLL_BATCH_SIZE);
    ocrQueryRef.current = true;
    try {
      const result = await api.refreshInvoiceOcrTasks(attachmentIds);
      const resultMap = new Map((result?.results || []).map((item) => [item.attachmentId, item]));
      let changed = false;
      const recognizedRows = [];
      const nextRows = rows.map((row) => {
        if (String(row.ocrStatus || '').toUpperCase() !== 'PENDING') return row;
        const ocrResult = resultMap.get(row.attachmentId);
        if (!ocrResult) return row;
        const nextRow = applyOcrResult(row, ocrResult);
        if (nextRow !== row) {
          changed = true;
          if (String(ocrResult.status || '').toUpperCase() === 'PASSED') recognizedRows.push(nextRow);
        }
        return nextRow;
      });
      if (changed) updateInvoiceRows(nextRows);
      if (recognizedRows.length) {
        try {
          await verifyInvoiceRows(recognizedRows, editDocument?.documentId);
        } catch (error) {
          // 自动查验失败不阻断 OCR 轮询，用户仍可手动点“校验选中”重试。
        }
      }
      return nextRows;
    } finally {
      ocrQueryRef.current = false;
    }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：index、key、value。 */
  const editFeeRow = (index, key, value) => {
    const nextRows = (feeRowsRef.current || feeRows).map((row, rowIndex) => {
      if (rowIndex !== index) return row;
      const next = { ...row, [key]: value };
      if (key === 'amount' || key === 'taxRate') {
        const gross = numericValue(next.amount);
        const rate = numericValue(next.taxRate);
        const tax = rate > 0 ? roundedAmount(gross * rate / (100 + rate)) : 0;
        next.taxAmount = gross ? tax : '';
        next.netAmount = gross ? roundedAmount(gross - tax) : '';
      } else if (key === 'taxAmount') {
        next.netAmount = next.amount === '' ? '' : roundedAmount(numericValue(next.amount) - numericValue(value));
      }
      // 任一发票关键要素变化后，原查验结果失效。
      if (['invoiceType', 'invoiceCode', 'invoiceNo', 'taxRate', 'invoiceDate', 'amount', 'taxAmount', 'netAmount', 'checkCode'].includes(key)) {
        next.verifyStatus = '';
        next.verifyMessage = '';
      }
      return next;
    });
    updateInvoiceRows(nextRows);
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：index、key、value。 */
  const editPaymentRow = (index, key, value) => {
    setPaymentRows((rows) => rows.map((row, rowIndex) => rowIndex === index ? { ...row, [key]: value } : row));
  };
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const addPaymentRow = () => setPaymentRows((rows) => {
    if (rows.length === 1 && !rows[0].amount) {
      return [{ ...rows[0], amount: applicationAmount }, emptyPaymentRow()];
    }
    return [...rows, emptyPaymentRow()];
  });
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const newInvoiceRow = () => emptyInvoiceRow();
  /** 上传发票：先登记 OCR 识别中的占位行，再调用 OCR 接口回填识别结果。 */
  const uploadAndRecognizeInvoice = ({ file, onSuccess, onError }) => api.uploadAttachment(file)
    .then(async (attachment) => {
      const fileName = attachment?.name || file?.name || '';
      const rowId = newInvoiceRowId();
      const latestRows = (feeRowsRef.current || feeRows)
        .filter((row) => row.invoiceNo || row.feeType || row.invoiceType || row.amount !== '' || row.attachmentId);
      updateInvoiceRows([
        ...latestRows,
        {
          ...emptyInvoiceRow(), id: rowId,
          feeType: fileName,
          invoiceFileName: fileName,
          attachmentId: attachment?.attachmentId,
          ocrStatus: 'PENDING',
        },
      ]);
      try {
        const result = await api.recognizeInvoice(attachment.attachmentId);
        const items = result?.items || result?.invoices || [];
        if (items.length) {
          const recognized = items.map((item) => ({
            ...emptyInvoiceRow(), ...item,
            feeType: item.projectName || item.feeType || fileName,
            projectName: '',
            invoiceFileName: item.invoiceFileName || fileName,
            attachmentId: item.attachmentId || attachment?.attachmentId,
            ocrStatus: item.ocrStatus || 'PASSED',
          }));
          updateInvoiceRows((feeRowsRef.current || []).flatMap((row) =>
            row.id === rowId ? normalizeInvoiceRows(recognized) : [row]));
          if (recognized.some((row) => String(row.ocrStatus || '').toUpperCase() === 'PENDING')) {
            message.info('发票已上传，OCR 识别中');
          } else {
            message.success('发票已完成 OCR 识读');
          }
        } else {
          message.info('发票已上传，OCR 识别中');
        }
      } catch (error) {
        updateInvoiceRows((feeRowsRef.current || []).map((row) => row.id === rowId
          ? { ...row, ocrStatus: 'FAILED', verifyMessage: error?.message || 'OCR 识别失败' }
          : row));
        message.warning('发票 OCR 识别失败，请删除后重新上传');
      }
      onSuccess?.(attachment);
    })
    .catch((error) => { reportRequestError(error, '发票上传失败'); onError?.(error); });

  const schemaAmount = activeFields.find((field) => ['amount', 'totalAmount'].includes(field.key));
  // 只有当前单据类型在业务管理中开启“关联事前审批”时，报销表单才显示该字段。
  const sourceField = selection?.other?.requirePreapproval === true
    ? activeFields.find((field) => field.key === 'sourcePreapprovalId')
    : null;
  const isEngineeringAdvance = selection?.key === 'ADVANCE' && selection?.formId === 'engineering-advance';
  useEffect(() => {
    let cancelled = false;
    /** 读取或请求数据；无输入参数。 */
    const loadLinkedPreapprovalInfo = async () => {
      if (!selectedPreapprovalId || !sourceField || selection?.key === 'PREAPPROVAL') {
        setLinkedPreapprovalInfo(null);
        setLinkedPreapprovalLoading(false);
        return;
      }
      setLinkedPreapprovalInfo(null);
      setLinkedPreapprovalLoading(true);
      try {
        const source = await resolvePreapprovalBudget(selectedPreapprovalId, sourceField.options || [], true);
        if (!source.documentId || !source.document) throw new Error('未找到关联事前审批单');
        const [sourceForm, sourceTemplates] = await Promise.all([
          api.getFormVersion(source.document.formId || source.document.businessTypeId || 'PREAPPROVAL', source.document.formVersionId || 1),
          api.listConfigTemplates().catch(() => []),
        ]);
        const sourceConfig = findConfigNode(catalog, source.document.businessTypeId || source.document.formId)?.node;
        const markedFields = new Map((sourceForm?.schema?.fields || [])
          .filter((field) => field.showWhenLinked === true)
          .map((field) => [field.key, field]));
        const showAllEngineeringFields = source.document.formId === 'engineering-preapproval' && !isAdvance;
        const selectedIds = Array.isArray(source.formData?.selectedFormGroupIds)
          ? new Set(source.formData.selectedFormGroupIds.map(String)) : null;
        const selectedNames = Array.isArray(source.formData?.selectedFormGroupNames)
          ? new Set(source.formData.selectedFormGroupNames.map(String)) : new Set();
        const templateNames = new Set((sourceTemplates || [])
          .filter((template) => template.formId === source.document.formId && selectedIds?.has(String(template.id)))
          .map((template) => template.name));
        selectedNames.forEach((name) => templateNames.add(name));
        const configuredGroups = (sourceForm?.groups || []).map((group, index) => ({
          ...group, id: group.id || 'group-' + index,
        }));
        for (const snapshot of (source.formData?.selectedFormGroups || [])) {
          const index = configuredGroups.findIndex((group) => group.name === snapshot.name);
          if (index === -1) configuredGroups.push(snapshot);
          else configuredGroups[index] = snapshot;
        }
        if (source.document.formId === 'engineering-preapproval') configuredGroups.sort(compareEngineeringSpecialties);
        const groupedFieldKeys = new Set(configuredGroups.flatMap((group) =>
          (group.fields || []).map((field) => field.key)));
        const groups = configuredGroups.filter((group) => {
          if (selectedIds && selectedIds.size && !selectedIds.has(String(group.id)) && !templateNames.has(group.name)) return false;
          return !isEngineeringAdvance || isRenovationGroup(group);
        }).map((group) => ({
          id: group.id,
          name: group.name || '立项信息',
          fields: (group.fields || [])
            .filter((field) => showAllEngineeringFields || field.showWhenLinked === true
              || markedFields.has(field.key) || isLinkedPayeeField(field))
            .map((field) => markedFields.get(field.key) || field),
        })).filter((group) => group.fields.length);
        const ungroupedFields = [...markedFields.values()].filter((field) => !groupedFieldKeys.has(field.key));
        if (ungroupedFields.length) groups.push({ id: 'linked-basic-fields', name: '立项信息', fields: ungroupedFields });
        if (!cancelled) {
          const approvedSupplements = Array.isArray(source.formData?.budgetSupplements) ? source.formData.budgetSupplements : [];
          setLinkedPreapprovalInfo({
            documentNo: source.document.documentNo || selectedPreapprovalId,
            formId: source.document.formId || source.document.businessTypeId || '',
            selectionId: selectedPreapprovalId,
            groups,
            formData: source.formData || {},
            supplements: source.pendingBudgetSupplement
              ? [...approvedSupplements, source.pendingBudgetSupplement] : approvedSupplements,
            other: sourceConfig?.other || {},
          });
        }
      } catch (error) {
        if (!cancelled) {
          setLinkedPreapprovalInfo(null);
          reportRequestError(error, '读取关联事前审批内容失败');
        }
      } finally {
        if (!cancelled) setLinkedPreapprovalLoading(false);
      }
    };
    loadLinkedPreapprovalInfo();
    return () => { cancelled = true; };
  }, [selectedPreapprovalId, sourceField, selection?.key, isEngineeringAdvance, catalog]);
  const summaryField = activeFields.find((field) => field.key === 'summary');
  const isReimbursement = selection?.key === 'REIMBURSEMENT';
  const isAdvanceOrLoan = ['ADVANCE', 'LOAN'].includes(selection?.key);
  const isAdvance = selection?.key === 'ADVANCE';
  const isPreapproval = selection?.key === 'PREAPPROVAL';
  const allowedDepartmentCategories = useMemo(() => departmentCategoriesFor(selection), [selection]);
  const mappingAuxTypes = [...new Set((selection?.accountMappings || []).flatMap((mapping) => mapping.auxiliaryAccounting || mapping.auxiliary || []))];
  const needsProjectCode = !isPreapproval && mappingAuxTypes.includes('项目');
  const needsSupplierCode = !isPreapproval && mappingAuxTypes.includes('供应商');
  const needsEmployee = !isPreapproval && mappingAuxTypes.includes('员工');
  const needsBusinessPerson = !isPreapproval && mappingAuxTypes.includes('业务员');
  const currentEmployeeStaffId = currentStaff?.id || currentStaff?.staffId || '';
  const invoiceCheckEnabled = ['REIMBURSEMENT', 'ADVANCE', 'LOAN'].includes(selection?.key) && selection?.other?.needInvoice === true;
  // OCR 结果由前端轮询触发；后端按 next_poll_at 节流，避免重复调用外部识别服务。
  const pendingOcrKey = [...new Set(feeRows
    .filter((row) => String(row.ocrStatus || '').toUpperCase() === 'PENDING' && row.attachmentId)
    .map((row) => row.attachmentId))].sort().join(',');
  useEffect(() => {
    if (!invoiceCheckEnabled || readOnly || !pendingOcrKey) return undefined;
    let cancelled = false;
    let attempts = 0;
    let timer = null;
    const startedAt = Date.now();
    const hasPending = (rows) => (rows || []).some((row) =>
      String(row.ocrStatus || '').toUpperCase() === 'PENDING' && row.attachmentId);
    const schedule = (delay) => {
      if (!cancelled) timer = window.setTimeout(poll, delay);
    };
    const poll = async () => {
      if (cancelled) return;
      let rows = feeRowsRef.current || [];
      if (!hasPending(rows)) return;
      try {
        rows = await queryPendingOcr(rows);
      } catch (error) {
        // 轮询失败继续按退避重试，不打断用户填写。
      }
      if (cancelled || !hasPending(rows) || Date.now() - startedAt >= 90000) return;
      schedule(Math.min(8000, 1500 * (2 ** Math.min(attempts, 3))));
      attempts += 1;
    };
    schedule(700);
    const onVisibilityChange = () => {
      if (document.hidden || cancelled) return;
      if (timer) window.clearTimeout(timer);
      poll();
    };
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => {
      cancelled = true;
      if (timer) window.clearTimeout(timer);
      document.removeEventListener('visibilitychange', onVisibilityChange);
    };
  }, [pendingOcrKey, invoiceCheckEnabled, readOnly]);
  const paymentDetailsEnabled = selection?.other?.needDetail === true;
  const showPaymentSection = paymentDetailsEnabled && (isReimbursement || isPreapproval || isAdvanceOrLoan);
  useEffect(() => {
    const requestedId = linkedPrefillRequest.current;
    if (!requestedId || requestedId !== selectedPreapprovalId
        || linkedPreapprovalInfo?.selectionId !== requestedId) return;
    linkedPrefillRequest.current = null;

    const sourceData = linkedPreapprovalInfo.formData || {};
    const linkedKeys = new Set((linkedPreapprovalInfo.groups || []).flatMap((group) =>
      (group.fields || []).map((field) => field.key)));
    // 房租立项的出租方与银行卡字段用于预填付款信息，预填后仍允许申请人修改。
    ['lessor', 'landlordBankAccount', 'propertyLessor', 'payeeName1', 'payeeBank1'].forEach((key) => {
      if (sourceData[key] !== undefined && sourceData[key] !== null && sourceData[key] !== '') linkedKeys.add(key);
    });
    const values = {};
    activeFields.forEach((field) => {
      if (field.key !== 'sourcePreapprovalId' && linkedKeys.has(field.key)
          && sourceData[field.key] !== undefined && sourceData[field.key] !== null) {
        values[field.key] = sourceData[field.key];
      }
    });
    if (Object.keys(values).length) form.setFieldsValue(hydrateDateFields(values, activeFields));

    // 房东立项的收款信息：房租专项（出租方 + 房东银行卡号，兼容房东收款信息字段）与
    // 物业费专项（物业出租方 + 物业费卡号）分别生成收款行；只回显收款单位和银行账号，不回显付款金额。
    const firstText = (...values) => values
      .map((value) => String(value || '').trim()).find(Boolean) || '';
    let payeeEntries = linkedPreapprovalInfo.formId === 'rent-preapproval'
      ? (linkedPreapprovalInfo.groups || []).map((group) => {
      const fields = group.fields || [];
      const nameField = fields.find(isLinkedPayeeNameField);
      const bankField = fields.find(isLinkedPayeeBankField);
      return {
        payeeUnit: nameField ? firstText(sourceData[nameField.key]) : '',
        bankAccount: bankField ? firstText(sourceData[bankField.key]) : '',
      };
      }).filter((entry) => entry.payeeUnit || entry.bankAccount) : [];
    if (payeeEntries.some((entry) => !entry.payeeUnit || !entry.bankAccount)) {
      const units = payeeEntries.map((entry) => entry.payeeUnit).filter(Boolean);
      const accounts = payeeEntries.map((entry) => entry.bankAccount).filter(Boolean);
      if (units.length && accounts.length) {
        payeeEntries = Array.from({ length: Math.max(units.length, accounts.length) }, (_, index) => ({
          payeeUnit: units[index] || '', bankAccount: accounts[index] || '',
        }));
      }
    }
    if (linkedPreapprovalInfo.formId === 'rent-preapproval' && !payeeEntries.length) {
      const name = firstText(sourceData.lessor, sourceData.lessor1, sourceData.payeeName1, sourceData.payeeName2,
        ...Object.entries(sourceData).filter(([key]) => /^(lessor\d*|payeeName\d*)$/i.test(key)).map(([, value]) => value));
      const bank = firstText(sourceData.landlordBankAccount, sourceData.landlordBankAccount2, sourceData.payeeBank1,
        sourceData.payeeBank2, ...Object.entries(sourceData)
          .filter(([key]) => /^(landlordBankAccount\d*|payeeBank\d*|bankAccount\d*)$/i.test(key)).map(([, value]) => value));
      if (name || bank) payeeEntries.push({ payeeUnit: name, bankAccount: bank });
    }
    const distinctPayees = payeeEntries.filter((entry, index) => payeeEntries.findIndex((item) =>
      item.payeeUnit === entry.payeeUnit && item.bankAccount === entry.bankAccount) === index);
    if (showPaymentSection && distinctPayees.length) {
      setPaymentRows((rows) => {
        const current = rows.length ? rows : [emptyPaymentRow()];
        const next = distinctPayees.map((entry, index) => {
          const base = current[index] || emptyPaymentRow();
          return {
            ...base,
            ...(entry.payeeUnit ? { payeeUnit: entry.payeeUnit } : {}),
            ...(entry.bankAccount ? { bankAccount: entry.bankAccount } : {}),
          };
        });
        if (current.length > distinctPayees.length) next.push(...current.slice(distinctPayees.length));
        return next;
      });
    }
  }, [activeFields, form, linkedPreapprovalInfo, selectedPreapprovalId, showPaymentSection]);
  // 未启用发票校验时，金额在基础信息填写，不再单独显示一栏申请金额。
  const reimbursementAmountInBasicInfo = !!schemaAmount && isReimbursement && !invoiceCheckEnabled;
  const amountInBasicInfo = !!schemaAmount && (isPreapproval || reimbursementAmountInBasicInfo || (isAdvanceOrLoan && !invoiceCheckEnabled));
  const invoiceTotal = feeRows.reduce((sum, row) => sum + numericValue(row.amount), 0);
  const selectedInvoiceCount = feeRows.filter((row) => selectedInvoiceIds.includes(row.id)).length;
  const allInvoicesSelected = feeRows.length > 0 && selectedInvoiceCount === feeRows.length;
  const someInvoicesSelected = selectedInvoiceCount > 0 && !allInvoicesSelected;
  /** 勾选/取消勾选一张发票。 */
  const toggleInvoiceSelection = (id, checked) => {
    setSelectedInvoiceIds((ids) => (checked
      ? (ids.includes(id) ? ids : [...ids, id])
      : ids.filter((value) => value !== id)));
  };
  /** 全选/取消全选当前发票明细。 */
  const toggleAllInvoiceSelection = (checked) => {
    setSelectedInvoiceIds(checked ? (feeRowsRef.current || feeRows).map((row) => row.id) : []);
  };
  const effectiveApplicationAmount = invoiceCheckEnabled ? invoiceTotal : applicationAmount;
  const paymentTotal = paymentRows.reduce((sum, row) => sum + numericValue(row.amount), 0);
  const budgetControlEnabled = selection?.other?.requirePreapproval === true && selection?.other?.projectBudgetControl === true;
  const budgetOption = sourceField?.options?.find((option) => option.value === selectedPreapprovalId || option.documentNo === selectedPreapprovalId);
  const budgetLimit = numericValue(budgetOption?.budgetAmount) || preapprovalAmount(budgetOption);
  const advanceLimit = isEngineeringAdvance
    ? numericValue(budgetOption?.advanceLimitAmount)
    : numericValue(budgetOption?.advanceLimitAmount) || budgetLimit;
  const committedAdvanceAmount = numericValue(budgetOption?.advanceAmount);
  // 报销额度占用=同一事前审批单下所有待审批或已审批完成的报销单合计，再次申请需叠加本次金额后与立项额度比较。
  const committedBudgetAmount = isAdvance ? committedAdvanceAmount : numericValue(budgetOption?.budgetCommittedAmount);
  const specialtyBudgets = Array.isArray(budgetOption?.specialtyBudgets) ? budgetOption.specialtyBudgets : [];
  const invoiceSpecialtyOptions = isReimbursement
    ? specialtyBudgets.map(({ name }) => ({ value: name, label: name })) : [];
  const showInvoiceBudget = isReimbursement && Boolean(selectedPreapprovalId);
  const budgetForInvoice = (row) => {
    if (invoiceSpecialtyOptions.length === 1) return invoiceSpecialtyOptions[0].value;
    const name = (row.projectName || '').trim();
    return invoiceSpecialtyOptions.some((option) => option.value === name) ? name : '';
  };
  const expenseProjectOptions = selection?.formId === 'travel'
    ? ['动车车票', '机票', '酒店费', '市内交通', '餐费'].map((value) => ({ value })) : [];
  const invoiceSpecialtyOverages = specialtyBudgets.flatMap((specialty) => {
    if (!isReimbursement || readOnly || specialty.remainingAmount == null) return [];
    const requested = feeRows
      .filter((row) => budgetForInvoice(row) === specialty.name)
      .reduce((sum, row) => sum + numericValue(row.amount), 0);
    const available = numericValue(specialty.remainingAmount);
    const overage = roundedAmount(requested - available);
    return requested > 0 && overage > 0 ? [{ name: specialty.name, requested, available, overage }] : [];
  });
  const projectPaidAmount = numericValue(budgetOption?.projectPaidAmount);
  const projectOccupiedAmount = numericValue(budgetOption?.projectCommittedAmount);
  const paidAdvanceAmount = numericValue(budgetOption?.paidAdvanceAmount);
  const displayedPaidAmount = isEngineeringAdvance ? paidAdvanceAmount : projectPaidAmount;
  const displayedOccupiedAmount = isEngineeringAdvance ? committedAdvanceAmount : projectOccupiedAmount;
  const projectAvailableAmount = (isEngineeringAdvance ? advanceLimit : budgetLimit) - displayedOccupiedAmount;
  const showPaymentInfo = Boolean(selectedPreapprovalId && budgetOption
    && (isAdvance || (isReimbursement && (specialtyBudgets.length > 0 || projectOccupiedAmount > 0))));
  const renovationBudget = specialtyBudgets.find((item) => item.renovation);
  const paymentInfoRows = isAdvance ? (isEngineeringAdvance
    ? (renovationBudget ? [renovationBudget] : [])
    : [{
    name: '预付款',
    budgetAmount: advanceLimit,
    paidAmount: paidAdvanceAmount,
    committedAmount: committedAdvanceAmount,
    remainingAmount: advanceLimit - committedAdvanceAmount,
  }]) : specialtyBudgets;
  const budgetOverage = Math.max(0, isAdvance
    ? committedAdvanceAmount + effectiveApplicationAmount - advanceLimit
    : committedBudgetAmount + effectiveApplicationAmount - budgetLimit);
  const displayedBudgetLimit = isAdvance ? advanceLimit : budgetLimit;
  const budgetExceeded = !readOnly && !isAdvance && selection?.other?.requirePreapproval === true && budgetLimit > 0 && budgetOverage > 0.01;
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openBudgetSupplement = () => {
    setBudgetSupplementAmount(Number(budgetOverage.toFixed(2)));
    setBudgetSupplementReason('');
    setBudgetSupplementOpen(true);
  };
  /** 提交或保存数据；无输入参数。 */
  const submitBudgetSupplement = async () => {
    const sourcePreapprovalId = form.getFieldValue('sourcePreapprovalId');
    const addAmount = numericValue(budgetSupplementAmount);
    if (!sourcePreapprovalId) { message.error('请先选择关联事前审批单'); return; }
    if (addAmount <= 0) { message.error('请输入申请追加金额'); return; }
    if (!budgetSupplementReason.trim()) { message.error('请填写补充事由'); return; }
    setBudgetSupplementBusy(true);
    try {
      const source = await resolvePreapprovalBudget(sourcePreapprovalId, sourceField?.options || [], true);
      if (source.status === 'CHANGE_PENDING') throw new Error('关联立项已有变更或补充审批正在处理，请审批完成后再试');
      if (!source.documentId) throw new Error('未找到关联事前审批单，请刷新后重试');
      const detail = await api.getDocument('PREAPPROVAL', source.documentId);
      const original = detail?.document || {};
      const formData = detail?.formData || {};
      const currentLimit = numericValue(original.totalAmount) || preapprovalAmount({ ...original, formData });
      if (currentLimit <= 0) throw new Error('未读取到关联事前审批的立项金额');
      const updatedLimit = currentLimit + addAmount;
      const preapprovalConfig = await api.getFormVersion(original.formId || 'PREAPPROVAL', original.formVersionId || 1).catch(() => null);
      const amountField = (preapprovalConfig?.schema?.fields || []).find((field) => ['amount', 'totalAmount'].includes(field.key)) ||
        (preapprovalConfig?.schema?.fields || []).find((field) => /(?:立项|预估|预算|申请).*金额/.test(field.label || ''));
      // 补充申请的金额改为补充后额度；审批通过后由后端把本次补充申请信息依次追加到原事前审批单表单信息中。
      const updatedFormData = { ...formData, amount: updatedLimit, totalAmount: updatedLimit,
        ...(amountField?.key ? { [amountField.key]: updatedLimit } : {}) };
      await api.requestPreapprovalChange('PREAPPROVAL', source.documentId, {
        summary: original.summary || formData.summary || '立项预算补充',
        formData: updatedFormData,
        accountSetCode: original.accountSetCode || '',
        formId: original.formId || 'PREAPPROVAL',
        businessTypeId: original.businessTypeId || '',
        formVersionId: original.formVersionId || 1,
        changeType: 'BUDGET_SUPPLEMENT',
        supplementReason: budgetSupplementReason.trim(),
        changeReason: `立项预算补充申请：${budgetSupplementReason.trim()}；申请追加 ${formatCnyAmount(addAmount)}，额度由 ${formatCnyAmount(currentLimit)} 调整至 ${formatCnyAmount(updatedLimit)}`,
      });
      setBudgetSupplementPending(true);
      setBudgetSupplementOpen(false);
      message.success('立项补充审批已发起；审批通过、额度生效后，请重新提交本单');
    } catch (error) {
      reportRequestError(error, '发起立项补充审批失败');
    } finally {
      setBudgetSupplementBusy(false);
    }
  };
  /** 保存草稿后并发逐张校验勾选的发票。 */
  const verifySelected = async () => {
    if (!invoiceCheckEnabled || readOnly || submitting) return;
    if (!accountSetCode.trim()) { message.error('请选择账套类别'); return; }
    const departmentCategories = departmentCategoriesFor(selection);
    if (allowedDepartmentIds && !allowedDepartmentIds.has(String(departmentId))) {
      message.error('请选择当前人员管理范围内的部门或门店');
      return;
    }
    if (!isLeafDepartment(departments, departmentId, accountSetCode, departmentCategories, allowedDepartmentIds)) {
      message.error(departmentCategories
        ? '请选择费用分类与当前单据科目映射一致的末级部门'
        : '请选择当前账套下的末级部门');
      return;
    }
    const allRows = feeRowsRef.current || feeRows;
    const rows = allRows.filter((row) => selectedInvoiceIds.includes(row.id));
    if (!rows.length) { message.error('请先勾选需要校验的发票'); return; }
    const invoiceError = invoiceRowsError(rows);
    if (invoiceError) { message.error(invoiceError); return; }
    const type = editDocument?.documentType || selection?.key;
    if (!type) return;
    setSubmitting(true);
    try {
      const values = serializeDateFields(form.getFieldsValue(true), activeFields);
      const firstPayment = paymentRows[0] || emptyPaymentRow();
      const formData = {
        ...values,
        department,
        departmentId,
        businessTypeName: selection?.label,
        ...(showPaymentSection ? {
          paymentDetails: paymentRows.map((row) => ({ ...row, amount: numericValue(row.amount) })),
          payeeName: firstPayment.payeeUnit,
          payeeUnit: firstPayment.payeeUnit,
          bankAccount: firstPayment.bankAccount,
          paymentAmount: numericValue(firstPayment.amount),
        } : {}),
        expenseItems: invoiceFormRows(allRows, isReimbursement ? budgetForInvoice : null),
        invoiceDifferenceReason: invoiceDiffReason.trim(),
      };
      if (schemaAmount) formData[schemaAmount.key] = invoiceTotal;
      const summary = String(formData.summary || selection?.label || '').trim();
      formData.summary = summary;
      const payload = { summary, formData, accountSetCode: accountSetCode.trim(), formId: selection.formId || selection.key,
        businessTypeId: selection.businessTypeId || '', formVersionId: config?.formVersionId || 1 };
      const saved = editDocument
        ? await api.updateDocument(type, editDocument.documentId, payload)
        : await api.createDocument(type, payload);
      setEditDocument({ ...saved, documentType: type });
      const verificationResults = await verifyInvoiceRows(rows, saved.documentId);
      if (verificationResults.every((result) => result.valid !== false)) {
        setSelectedInvoiceIds([]);
        message.success(rows.length === 1 ? '发票校验通过' : '已校验 ' + rows.length + ' 张发票，全部通过');
      } else {
        message.error(invoiceVerificationMessage({ results: verificationResults }));
      }
    } catch (error) {
      reportRequestError(error, '发票校验失败');
    } finally {
      setSubmitting(false);
    }
  };
  const groupSource = config?.groups?.length ? config.groups : [{ id: 'main', name: '申请内容', fields: activeFields }];
  const mainGroups = groupSource.map((group, index) => ({
    ...group, id: String(group.id || 'group-' + index),
    fields: (group.fields || []).filter((field) =>
      !['summary', 'sourcePreapprovalId', 'amount', 'totalAmount'].includes(field.key) &&
      !(isReimbursement && selection?.other?.needApplicationContent === false)),
  })).filter((group) => group.fields.length);
  const applicationAmountField = schemaAmount && !amountInBasicInfo && !invoiceCheckEnabled
    ? { ...schemaAmount, label: '金额' }
    : null;
  const templateGroups = isPreapproval ? formTemplates.map((template) => {
    const configuredGroup = (config?.groups || []).find((group) => group.name === template.name);
    const fields = template.savedFields?.length ? template.savedFields
      : configuredGroup?.fields?.length ? configuredGroup.fields : (template.fields || []).map((field) => ({
      ...(activeFields.find((item) => item.key === field.key) || {}),
      ...field,
    }));
    return {
      id: String(template.id), name: template.name,
      fields: fields.map((field) => ({ ...field, key: specialtyFieldKey(template.id, field.key) })),
    };
  }).filter((group) => group.fields.length) : [];
  const specialtySelectionEnabled = isPreapproval && templateGroups.length > 0;
  const selectedSpecialtyGroups = templateGroups.filter((group) => selectedFormGroupIds.includes(String(group.id)));
  const selectedSpecialtyIds = selectedSpecialtyGroups.map((group) => String(group.id));
  const visibleGroups = specialtySelectionEnabled
    ? selectedSpecialtyGroups
    : mainGroups;
  // 字典型所属部门字段与基础信息的所属部门使用相同费用分类限制。
  const departmentOptions = Array.from(new Set(
    leafDepartments(departments, accountSetCode, allowedDepartmentCategories, allowedDepartmentIds).map((item) => item.name),
  )).map((name) => ({ value: name, label: name }));
  const accountOptions = accountSets
    .filter((item) => item.enabled !== false && (!userAccountSetCode || item.code === userAccountSetCode || item.code === accountSetCode))
    .map((item) => ({ value: item.code, label: item.name }));
  const currentAccount = accountSets.find((item) => item.code === accountSetCode);
  const currentDepartment = departments.find((item) => String(item.id) === String(departmentId)
    && item.accountSetCode === accountSetCode)
    || departments.find((item) => item.accountSetCode === accountSetCode && item.name === department);
  const currentDepartmentMatches = currentDepartment && departmentMatchesCategories(currentDepartment, allowedDepartmentCategories)
    && departmentInScope(currentDepartment, allowedDepartmentIds);
  const departmentTreeValue = currentDepartmentMatches ? String(currentDepartment.id) : department ? '__legacy_department__' : undefined;
  const departmentTreeOptions = useMemo(() => {
    const tree = departmentTreeData(departments, currentAccount, allowedDepartmentCategories, allowedDepartmentIds);
    if (!tree.length || !department || currentDepartmentMatches) return tree;
    const legacyReason = currentDepartment
      ? (!departmentInScope(currentDepartment, allowedDepartmentIds)
        ? '不在当前人员的管理范围内'
        : `费用分类“${currentDepartment.category || '未设置'}”与当前单据科目映射不匹配`)
      : '不在当前账套的部门资料中';
    return [{
      ...tree[0],
      children: [{
        key: '__legacy_department__', value: '__legacy_department__',
        title: `${department}（${legacyReason}）`, selectable: false, disabled: true,
      }, ...(tree[0].children || [])],
    }];
  }, [departments, currentAccount, department, currentDepartment, currentDepartmentMatches, allowedDepartmentCategories, allowedDepartmentIds]);
  const dictionaryOptions = { '所属部门': departmentOptions, '账套类别': accountOptions,
    '角色': roleOptions.map((item) => ({ value: item.name, label: item.name })) };
  /** 转换或呈现数据；关键参数：field。 */
  const renderField = (field) => (
    <div className="report-field" key={field.key}
      style={{ gridColumn: 'span ' + Math.max(1, Math.min(24, Math.round(Number(field.width) || 12))) }}>
      <label className={field.required ? 'required' : ''}>{field.label}</label>
      {field.type === 'file'
        ? <Form.Item name={field.key} noStyle rules={field.required ? [{ required: true, message: '请上传' + field.label }] : []}>
          <FileNameField disabled={readOnly} placeholder={field.placeholder} />
        </Form.Item>
        : <Form.Item name={field.key} noStyle rules={[
            ...(field.required ? [{ required: true, message: '请填写' + field.label }] : []),
            ...(['amount', 'number'].includes(field.type) ? [numericFieldRule(field)] : []),
            ...(['text', 'textarea'].includes(field.type)
              ? [{ max: textMaxLength(field, field.type === 'textarea' ? 1000 : 500), message: (field.label || '内容') + '长度超过限制' }]
              : []),
          ]}>
          {renderControl(field, readOnly, dictionaryOptions)}
        </Form.Item>}
    </div>
  );

  /** 展开或收起类型树中的文件夹。 */
  const toggleTypeFolder = (id) => setCollapsedTypeFolders((current) => current.includes(id)
    ? current.filter((item) => item !== id) : [...current, id]);

  /** 按业务管理的目录层级递归渲染类型树，文件夹为可折叠分组，表单为可选节点。 */
  const renderTypeTree = (nodes, depth = 0) => (nodes || []).map((node) => {
    if (node.kind === 'folder') {
      const collapsed = collapsedTypeFolders.includes(node.id);
      return <React.Fragment key={'folder-' + node.id}>
        <button type="button" className="type-tree-folder" style={{ paddingLeft: 30 + depth * 20 }}
          aria-expanded={!collapsed} onClick={() => toggleTypeFolder(node.id)}>
          <span className={'type-tree-caret' + (collapsed ? ' collapsed' : '')}>▾</span>{node.name}
        </button>
        <div className={'type-tree-children' + (collapsed ? ' collapsed' : '')}>
          <div className="type-tree-children-inner">{renderTypeTree(node.children, depth + 1)}</div>
        </div>
      </React.Fragment>;
    }
    return <button type="button" key={'form-' + node.id}
      className={'type-tree-item' + (typeIndex === node.index ? ' selected' : '')}
      style={{ paddingLeft: 30 + depth * 20 }}
      onClick={() => setTypeIndex(node.index)}>
      <span className="type-tree-icon">▫</span>{node.name}
    </button>;
  });

  return <>
    {categoryOpen && <div className="proto-mask" onMouseDown={(event) => event.target === event.currentTarget && setCategoryOpen(false)}>
      <section className="proto-modal proto-modal-blue" role="dialog" aria-modal="true" aria-label="选择申请类别">
        <header className="proto-modal-title">选择您想要创建的申请<button aria-label="关闭" onClick={() => setCategoryOpen(false)}>×</button></header>
        <div className="category-grid">
          {availableCategoryOptions.map((item) => <button className="category-card" key={item.key} onClick={() => chooseRoot(item)}>
            <span className="category-icon" style={{ background: item.color }}>{item.icon}</span>
            <span>{item.label}</span>
          </button>)}
        </div>
        <button className="add-booking" onClick={() => { setCategoryOpen(false); message.info('请先选择具体的报销或申请类型'); }}>＋ 添加一笔记账　›</button>
      </section>
    </div>}

    {typeOpen && root && <div className="proto-mask" onMouseDown={(event) => event.target === event.currentTarget && setTypeOpen(false)}>
      <section className="proto-modal proto-modal-type" role="dialog" aria-modal="true" aria-label="选择类型">
        <header className="proto-modal-head">选择类型<button aria-label="关闭" onClick={() => setTypeOpen(false)}>×</button></header>
        <div className="proto-modal-body">
          <div className="type-tree">
            <div className="type-tree-folder"><span>▾</span>{root.label}</div>
            {root.tree?.length
              ? renderTypeTree(root.tree)
              : root.types.map((item, index) => <button type="button" key={item.label}
                className={'type-tree-item' + (typeIndex === index ? ' selected' : '') + ' indented'}
                onClick={() => setTypeIndex(index)}>
                <span className="type-tree-icon">▫</span>{item.label}
              </button>)}
          </div>
        </div>
        <footer className="proto-modal-foot"><button className="proto-button" onClick={() => setTypeOpen(false)}>取消</button>
          <button className="proto-button primary" onClick={confirmType}>确定</button></footer>
      </section>
    </div>}

      {pageOpen && <section className="report-page">
      <header className="report-header"><button className="report-back" onClick={resetFlow} aria-label="返回">←</button>
        <span>{selection?.label || '申请单'}{changeMode ? ' · 立项变更' : ''}</span>
        <div className="report-header-actions">
          {readOnly && <span className="report-readonly">只读查看</span>}
          {changeMode && <span className="report-readonly">审批通过后生效</span>}
        </div>
      </header>
      {loading ? <div className="report-loading"><Spin /> 正在读取表单配置…</div> : <Form form={form} className="report-form" layout="vertical"
        onValuesChange={(changedValues) => {
          if (Object.prototype.hasOwnProperty.call(changedValues, 'sourcePreapprovalId')) {
            const nextPreapprovalId = changedValues.sourcePreapprovalId || '';
            if (nextPreapprovalId !== selectedPreapprovalId && isReimbursement) {
              updateInvoiceRows((feeRowsRef.current || feeRows).map((row) => ({ ...row, projectName: '' })));
            }
            linkedPrefillRequest.current = nextPreapprovalId || null;
            setSelectedPreapprovalId(nextPreapprovalId);
            setBudgetSupplementPending(false);
          }
          if (!schemaAmount || !Object.prototype.hasOwnProperty.call(changedValues, schemaAmount.key)) return;
          const nextAmount = changedValues[schemaAmount.key];
          setApplicationAmount(numericValue(nextAmount));
          setPaymentRows((rows) => {
            // 单笔付款时让付款金额跟随基础信息金额；多笔付款保留用户填写的拆分金额，提交时校验合计。
            if (rows.length === 1) {
              return rows.map((row, index) => index === 0 ? { ...row, amount: nextAmount ?? '' } : row);
            }
            return rows;
          });
        }}>
        {changeMode && <>
          <div className="form-section-title">立项基础信息</div>
          <div className="report-row report-row-two">
            <div className="report-field"><label>单据编号</label><Input value={editDocument?.documentNo || ''} disabled /></div>
            <div className="report-field"><label>当前状态</label><Input value={editDocument?.status === 'CHANGED' ? '已变更' : '已生效'} disabled /></div>
            <div className="report-field"><label>当前金额</label><Input value={formatCnyAmount(editDocument?.totalAmount)} disabled /></div>
          </div>
        </>}
        <div className="form-section-title">{changeMode ? '变更后立项信息（原立项内容 · 可修改）' : '基础信息'}</div>
        <div className="report-row">
          <div className="report-field report-field-wide"><label className={summaryField?.required === false ? '' : 'required'}>{summaryField?.label || '摘要'}</label>
            <Form.Item name="summary" noStyle rules={summaryField?.required === false ? [] : [{ required: true, message: '请填写' + (summaryField?.label || '摘要') }]}>
              <Input disabled={readOnly} placeholder={summaryField?.placeholder || '请简要说明本次事由'} maxLength={200} />
            </Form.Item>
          </div>
        </div>
        {amountInBasicInfo && <div className="report-row report-row-two">
          {renderField({ ...schemaAmount, label: isReimbursement ? '报销金额' : '申请金额' })}
        </div>}
        <div className="report-row report-row-two">
          <div className="report-field"><label className="required">账套类别</label>
            <Select value={accountSetCode || undefined} disabled={readOnly} allowClear={!userAccountSetCode} showSearch
              placeholder="请选择账套类别"
              options={accountOptions}
              onChange={(value) => {
                setAccountSetCode(value);
                if (!isLeafDepartment(departments, departmentId, value, allowedDepartmentCategories, allowedDepartmentIds)) {
                  const nextDepartment = leafDepartments(departments, value, allowedDepartmentCategories, allowedDepartmentIds)[0];
                  setDepartment(nextDepartment?.name || '');
                  setDepartmentId(nextDepartment?.id || '');
                }
              }} />
          </div>
          <div className="report-field department-field"><label className="required">所属部门</label>
            <TreeSelect value={departmentTreeValue} disabled={readOnly} allowClear showSearch
              treeDefaultExpandAll treeNodeFilterProp="title" treeData={departmentTreeOptions}
              placeholder="请选择末级部门" dropdownStyle={{ maxHeight: 400, overflow: 'auto' }}
              onChange={(value) => {
                const nextDepartment = departments.find((item) => String(item.id) === String(value)
                  && item.accountSetCode === accountSetCode);
                setDepartment(nextDepartment?.name || '');
                setDepartmentId(nextDepartment?.id || '');
              }} />
            {departmentOptions.length === 0 && <small className="application-department-empty-hint">
              {allowedDepartmentCategories
                ? '当前角色无法申请此类型报销。'
                : '当前人员管理范围内没有可选部门或门店'}
            </small>}
          </div>
        </div>
        {(needsEmployee || needsProjectCode || needsSupplierCode || needsBusinessPerson) && <div className="report-row report-row-two">
          {needsEmployee && <div className="report-field report-field-half"><label className="required">员工工号</label>
            <Input value={currentEmployeeStaffId} disabled placeholder="当前用户未关联员工档案" />
          </div>}
          {needsProjectCode && <div className="report-field"><label className="required">项目编码</label>
            <Form.Item name="auxiliaryProjectCode" noStyle rules={[{ required: true, message: '请选择项目编码' }]}>
              <Select disabled={readOnly} showSearch optionFilterProp="label" placeholder="请选择项目编码"
                onDropdownVisibleChange={(visible) => {
                  if (visible) loadDropdownOptions('projects', api.listApplicationProjects, setProjectOptions, '读取项目选项失败');
                }}
                options={projectOptions.map((item) => ({ value: item.code, label: `${item.code} · ${item.name}` }))} />
            </Form.Item>
          </div>}
          {needsSupplierCode && <div className="report-field"><label className="required">供应商编码</label>
            <Form.Item name="auxiliarySupplierCode" noStyle rules={[{ required: true, message: '请选择供应商编码' }]}>
              <Select disabled={readOnly} showSearch optionFilterProp="label" placeholder="请选择供应商编码"
                onDropdownVisibleChange={(visible) => {
                  if (visible) loadDropdownOptions('suppliers', api.listApplicationSuppliers, setSupplierOptions, '读取供应商选项失败');
                }}
                options={supplierOptions.map((item) => ({ value: item.code, label: `${item.code} · ${item.name}` }))} />
            </Form.Item>
          </div>}
          {needsBusinessPerson && <div className="report-field report-field-half"><label className="required">业务员</label>
            <Form.Item name="auxiliaryBusinessPersonId" noStyle rules={[{ required: true, message: '请选择业务员' }]}>
              <Select disabled={readOnly} showSearch optionFilterProp="label" placeholder="请选择业务员"
                onDropdownVisibleChange={(visible) => {
                  if (visible) loadDropdownOptions('staff', api.listStaffOptions, setStaffOptions, '读取业务员选项失败');
                }}
                options={staffOptions.map((item) => {
                  const staffId = item.id || item.staffId || '';
                  const name = item.name || item.staffName || '';
                  return { value: staffId, label: [staffId, name].filter(Boolean).join(' · ') || staffId };
                })} />
            </Form.Item>
          </div>}
        </div>}

        {sourceField && <>
          <div className="form-section-title">关联事前审批</div>
          <div className="report-row"><div className="report-field report-field-wide">
            <label className={sourceField.required ? 'required' : ''}>{sourceField.label}</label>
            <Form.Item name={sourceField.key} noStyle rules={sourceField.required ? [{ required: true, message: '请选择' + sourceField.label }] : []}>
              {renderControl(sourceField, readOnly, dictionaryOptions)}
            </Form.Item>
          </div></div>
          {selectedPreapprovalId && <div className="linked-preapproval-info">
            <div className="linked-preapproval-heading"><b>关联立项信息</b>
              {linkedPreapprovalInfo?.documentNo && <span>来源单号：{linkedPreapprovalInfo.documentNo}</span>}
            </div>
            {linkedPreapprovalLoading ? <div className="linked-preapproval-state"><Spin size="small" /> 正在读取关联立项内容…</div>
              : linkedPreapprovalInfo?.groups?.length ? linkedPreapprovalInfo.groups.map((group) => <div className="linked-preapproval-group" key={group.id}>
                  {(linkedPreapprovalInfo.groups.length > 1 || isAdvance) && <div className="linked-preapproval-group-title">{group.name}</div>}
                  <div className="linked-preapproval-grid">{group.fields.map((field) => <div className="linked-preapproval-field" key={field.key}>
                    <span>{field.label}</span><b>{linkedFieldValue(field, linkedPreapprovalInfo.formData?.[field.key])}</b>
                  </div>)}</div>
                </div>)
                  : linkedPreapprovalInfo && <div className="linked-preapproval-state">{isEngineeringAdvance
                    ? '该事前审批单未选择硬装专项，因此不能用于工程预付款。'
                    : '该事前审批表单尚未配置“关联立项时展示”字段。'}</div>}
            {Array.isArray(linkedPreapprovalInfo?.supplements) && linkedPreapprovalInfo.supplements.length > 0 &&
              <div className="linked-preapproval-supplements">
                <div className="linked-preapproval-group-title">补充申请信息</div>
                <BudgetSupplementRecords records={linkedPreapprovalInfo.supplements} />
              </div>}
          </div>}
          {!isAdvance && budgetControlEnabled && selectedPreapprovalId && budgetOption && <div className="linked-prepayment-budget">
            <div className="linked-prepayment-budget-heading">立项预算信息</div>
            <div className="linked-prepayment-budget-grid">
              <div><span>立项金额</span><b>{formatCnyAmount(budgetLimit)}</b></div>
              <div><span>报销占用额度</span><b>{formatCnyAmount(committedBudgetAmount)}</b></div>
              <div><span>可支配金额</span><b className={projectAvailableAmount < 0 ? 'is-over-budget' : ''}>{formatCnyAmount(projectAvailableAmount)}</b></div>
            </div>
            <div className="linked-prepayment-budget-documents">
              {budgetOption.budgetCommittedDocuments?.length
                ? `已关联报销单：${budgetOption.budgetCommittedDocuments.map((item) => `${item.documentNo} ${formatCnyAmount(item.totalAmount)}（${budgetDocumentStatus(item.status)}）`).join('；')}`
                : '当前立项暂无待审批或已审批完成的报销单。'}
            </div>
          </div>}
          {showPaymentInfo && <div className="linked-prepayment-budget">
            <div className="linked-prepayment-budget-heading">付款信息</div>
            <div className="linked-prepayment-budget-grid">
              <div><span>立项金额</span><b>{formatCnyAmount(budgetLimit)}</b></div>
              <div><span>累计付款</span><b>{formatCnyAmount(displayedPaidAmount)}</b></div>
              <div><span>已占用金额</span><b>{formatCnyAmount(displayedOccupiedAmount)}</b></div>
              <div><span>可支配金额</span><b className={projectAvailableAmount < 0 ? 'is-over-budget' : ''}>{formatCnyAmount(projectAvailableAmount)}</b></div>
            </div>
            {paymentInfoRows.map((item) => <div className="linked-prepayment-budget-grid linked-specialty-payment-row" key={item.name}>
              <div><span>类型</span><b>{item.name}</b></div>
              <div><span>专项额度</span><b>{item.budgetAmount == null ? '—' : formatCnyAmount(item.budgetAmount)}</b></div>
              <div><span>累计付款</span><b>{formatCnyAmount(item.paidAmount)}</b></div>
              <div><span>已占用金额</span><b>{formatCnyAmount(item.committedAmount)}</b></div>
              <div><span>可支配金额</span><b className={numericValue(item.remainingAmount) < 0 ? 'is-over-budget' : ''}>{item.remainingAmount == null ? '—' : formatCnyAmount(item.remainingAmount)}</b></div>
            </div>)}
            {isEngineeringAdvance && !renovationBudget && <div className="linked-preapproval-state">
              该事前审批单未选择硬装专项或未配置硬装预算，不能发起工程预付款。
            </div>}
            {!readOnly && isAdvance && effectiveApplicationAmount > 0 && budgetOverage > 0.01 && <div style={{ marginTop: 8, color: '#cf1322' }}>
              本次申请后累计将超出预付款额度 {formatCnyAmount(budgetOverage)}，不能提交。
            </div>}
          </div>}
          {budgetSupplementPending && <Alert showIcon type="info" style={{ marginBottom: 16 }}
            message="立项补充审批处理中，通过后额度生效，请重新提交本单" />}
          {budgetExceeded && <Alert showIcon style={{ marginBottom: 16 }} type={budgetControlEnabled ? 'error' : 'warning'}
            message={budgetControlEnabled
              ? `已占用额度 ${formatCnyAmount(committedBudgetAmount)}（含待审批及已审批报销），本次申请 ${formatCnyAmount(effectiveApplicationAmount)}，超出立项额度 ${formatCnyAmount(budgetLimit)} ${formatCnyAmount(budgetOverage)}；提交将被拦截。`
              : `已占用额度 ${formatCnyAmount(committedBudgetAmount)}（含待审批及已审批报销），本次申请 ${formatCnyAmount(effectiveApplicationAmount)}，超出立项额度 ${formatCnyAmount(budgetLimit)}；未启用立项预算控制，仅提醒，不影响提交。`}
            action={budgetControlEnabled && !budgetSupplementPending && !readOnly
              ? <Button size="small" type="primary" onClick={openBudgetSupplement}>立项补充</Button> : null} />}
        </>}

        {specialtySelectionEnabled && !readOnly && <>
          <div className="form-section-title" id="specialty-template-title">本次填写的专项</div>
          <div className="report-row engineering-group-selector">
            <Checkbox.Group
              aria-labelledby="specialty-template-title"
              value={selectedSpecialtyIds}
              options={templateGroups.map((group) => ({ label: group.name || '专项', value: String(group.id) }))}
              onChange={(ids) => {
                const nextIds = ids.map(String);
                const removedGroups = selectedSpecialtyGroups.filter((group) => !nextIds.includes(group.id));
                const cleared = removedGroups.flatMap((group) => group.fields.map((field) => field.key));
                if (cleared.length) form.setFields(cleared.map((name) => ({ name, value: undefined, errors: [] })));
                setSelectedFormGroupIds(nextIds);
              }}
            />
          </div>
        </>}

        {visibleGroups.map((group) => <React.Fragment key={group.id}>
          <div className="form-section-title">{group.name || '申请内容'}</div>
          <div className="report-row report-field-grid">{group.fields.map(renderField)}</div>
        </React.Fragment>)}

        {applicationAmountField && <>
          <div className="form-section-title">申请金额</div>
          <div className="report-row report-row-two">{renderField(applicationAmountField)}</div>
        </>}

        {isPreapproval && budgetSupplements.length > 0 && <>
          <div className="form-section-title">补充申请信息</div>
          <div className="report-table-wrap"><BudgetSupplementRecords records={budgetSupplements} /></div>
        </>}

        {invoiceCheckEnabled && <>
          <div className="form-section-title invoice-section-title"><b>发票校验</b>
            <Tooltip
              placement="topLeft"
              overlayStyle={{ maxWidth: 560 }}
              title={<div className="invoice-manual-tip">
                <div>1.发票代码：发票种类为数电发票时无需填写；</div>
                <div>2.金额：发票类型为增值税专用发票、机动车销售统一发票、电子发票（机动车销售统一发票）、二手车销售统一发票时，金额必须填写。二手车销售统一发票的发票车价合计填写于金额（含税）栏即可；</div>
                <div>3.校验码：发票类型为增值税普通发票、增值税普通发票（卷票）、增值税电子普通发票（通行费）时，校验码必须填写，填写校验码后六位即可。</div>
              </div>}
            >
              <span className="invoice-manual-tip-trigger" tabIndex={0} role="button" aria-label="手工填写提示">手工填写提示❓</span>
            </Tooltip>
          </div>
          <div className="invoice-verification-content">
            {invoiceSpecialtyOverages.map((item) => <Alert key={item.name} showIcon type="warning"
              className="invoice-specialty-warning"
              message={`${item.name}超出可支配金额 ${formatCnyAmount(item.overage)}，本次申请 ${formatCnyAmount(item.requested)}，当前可支配 ${formatCnyAmount(item.available)}。请确认是否继续提交。`} />)}
            {!readOnly && <div className="invoice-toolbar">
              <Upload accept=".pdf,.ofd,.jpg,.jpeg,.png" multiple showUploadList={false} customRequest={uploadAndRecognizeInvoice}>
                <Button>⬆上传发票</Button>
              </Upload>
              <Button onClick={() => updateInvoiceRows([...(feeRowsRef.current || feeRows), newInvoiceRow()])}>＋ 手动填写</Button>
              <Button onClick={verifySelected} loading={submitting} disabled={!selectedInvoiceCount}>
                校验选中{selectedInvoiceCount ? '（' + selectedInvoiceCount + '）' : ''}
              </Button>
            </div>}
            <div className="report-table-wrap invoice-table-wrap">
              <table className={`report-detail-table invoice-detail-table${showInvoiceBudget ? ' with-budget-specialty' : ''}`}><thead><tr>
                <th className="invoice-select-cell">
                  <Checkbox checked={allInvoicesSelected} indeterminate={someInvoicesSelected}
                    disabled={readOnly || !feeRows.length} title="全选"
                    onChange={(event) => toggleAllInvoiceSelection(event.target.checked)} />
                </th>
                <th className="invoice-expense-project-cell">费用项目</th>{showInvoiceBudget && <th>{invoiceSpecialtyOptions.length > 1 && <span className="required-mark">*</span>}预算归属</th>}
                <th><span className="required-mark">*</span> 发票类型</th><th>发票代码</th><th><span className="required-mark">*</span> 发票号码</th><th>税率</th><th><span className="required-mark">*</span> 开票日期</th>
                <th>金额(含税)</th><th>税额</th><th>不含税金额</th><th>校验码（如有）</th><th>查验结果</th><th>操作</th>
              </tr></thead><tbody>{feeRows.map((row, index) => {
                const rowLocked = readOnly || String(row.ocrStatus || '').toUpperCase() === 'PENDING';
                return <tr key={row.id || index}>
                <td className="invoice-select-cell">
                  <Checkbox checked={selectedInvoiceIds.includes(row.id)} disabled={readOnly}
                    title="选择此发票" onChange={(event) => toggleInvoiceSelection(row.id, event.target.checked)} />
                </td>
                <td className="invoice-expense-project-cell" title={row.feeType || undefined}>
                  <AutoComplete value={row.feeType} disabled={rowLocked} placeholder="请输入费用项目"
                  style={{ width: '100%' }} options={expenseProjectOptions}
                  filterOption={(input, option) => option.value.includes(input)}
                  onChange={(value) => editFeeRow(index, 'feeType', value.slice(0, 64))} /></td>
                {showInvoiceBudget && <td>{invoiceSpecialtyOptions.length > 1 && !readOnly
                  ? <Select value={budgetForInvoice(row) || undefined} disabled={rowLocked}
                    placeholder="请选择预算归属" showSearch optionFilterProp="label"
                    options={invoiceSpecialtyOptions} onChange={(value) => editFeeRow(index, 'projectName', value)} />
                  : <span>{budgetForInvoice(row) || row.projectName || (budgetOption ? '整项立项' : '—')}</span>}</td>}
                <td><Select value={row.invoiceType || undefined} disabled={rowLocked} placeholder="请选择发票类型"
                  style={{ width: '100%' }} options={INVOICE_TYPE_OPTIONS} showSearch optionFilterProp="label"
                  popupClassName="invoice-type-dropdown" dropdownMatchSelectWidth={false}
                  dropdownStyle={{ width: 340 }} virtual={false}
                  onChange={(value) => editFeeRow(index, 'invoiceType', value)} /></td>
                <td><Input value={row.invoiceCode} disabled={rowLocked} placeholder="请输入发票代码" maxLength={32} onChange={(event) => editFeeRow(index, 'invoiceCode', event.target.value)} /></td>
                <td><Input value={row.invoiceNo} disabled={rowLocked} placeholder="请输入发票号码" maxLength={64} onChange={(event) => editFeeRow(index, 'invoiceNo', event.target.value)} /></td>
                <td><Input value={row.taxRate} disabled={rowLocked} placeholder="如 6%" maxLength={32} onChange={(event) => editFeeRow(index, 'taxRate', event.target.value)} /></td>
                <td><DateField value={invoiceDateMoment(row.invoiceDate)} disabled={rowLocked} placeholder="开票日期"
                  style={{ width: '100%' }}
                  onChange={(_date, dateString) => editFeeRow(index, 'invoiceDate', dateString || '')} /></td>
                <td><InputNumber min={0} precision={2} value={row.amount === '' ? null : numericValue(row.amount)} disabled={rowLocked} placeholder="0.00"
                  formatter={readOnly ? formatCurrencyAmountInput : rowLocked ? formatAmountInput : undefined} parser={rowLocked ? parseAmountInput : undefined} onChange={(value) => editFeeRow(index, 'amount', value ?? '')} /></td>
                <td><InputNumber min={0} precision={2} value={row.taxAmount === '' ? null : numericValue(row.taxAmount)} disabled={rowLocked} placeholder="0.00"
                  formatter={readOnly ? formatCurrencyAmountInput : rowLocked ? formatAmountInput : undefined} parser={rowLocked ? parseAmountInput : undefined} onChange={(value) => editFeeRow(index, 'taxAmount', value ?? '')} /></td>
                <td><InputNumber min={0} precision={2} value={row.netAmount === '' ? null : numericValue(row.netAmount)} disabled={rowLocked} placeholder="0.00"
                  formatter={readOnly ? formatCurrencyAmountInput : rowLocked ? formatAmountInput : undefined} parser={rowLocked ? parseAmountInput : undefined} onChange={(value) => editFeeRow(index, 'netAmount', value ?? '')} /></td>
                <td><Input value={row.checkCode} disabled={rowLocked} placeholder="校验码后 6 位数字" maxLength={6} inputMode="numeric"
                  onChange={(event) => editFeeRow(index, 'checkCode', event.target.value.replace(/\D/g, '').slice(0, 6))} /></td>
                <td className="invoice-verify-cell">{invoiceVerifyTag(row)}</td>
                <td><button type="button" className="table-action" disabled={readOnly} onClick={() => updateInvoiceRows((feeRowsRef.current || feeRows).filter((_, i) => i !== index))}>删除</button></td>
              </tr>;
              })}{!feeRows.length && <tr><td className="invoice-empty" colSpan={showInvoiceBudget ? 14 : 13}>暂无发票明细，请上传发票或点击“手动填写”新增一行</td></tr>}</tbody></table>
              <div className="amount-summary invoice-total">明细合计： <b>{formatCnyAmount(invoiceTotal)}</b></div>
            </div>
          </div>
        </>}

        {showPaymentSection && <>
          <div className="form-section-title payment-section-title"><b>{isPreapproval ? '付款明细' : isReimbursement ? '付款详情' : '收款信息'}</b>
            <span>{paymentDetailsEnabled ? '可添加多笔付款，付款金额合计需等于申请金额' : '收款账户的付款金额跟随申请金额；可添加多个收款账户'}</span>
          </div>
          <div className="payment-table-wrap">
            <table className="report-detail-table payment-detail-table"><thead><tr>
              <th><span className="required-mark">*</span> 收款单位</th><th><span className="required-mark">*</span> 银行账号</th><th>付款金额</th><th>操作</th>
            </tr></thead><tbody>{paymentRows.map((row, index) => <tr key={index}>
              <td><Input value={row.payeeUnit} disabled={readOnly} placeholder="请输入收款单位" onChange={(event) => editPaymentRow(index, 'payeeUnit', event.target.value)} /></td>
              <td><Input value={row.bankAccount} disabled={readOnly} placeholder="请输入银行账号" onChange={(event) => editPaymentRow(index, 'bankAccount', event.target.value)} /></td>
              <td><InputNumber min={0} precision={2} value={row.amount === '' ? null : numericValue(row.amount)}
                disabled={readOnly || (!paymentDetailsEnabled && paymentRows.length === 1)} placeholder="0.00"
                formatter={readOnly ? formatCurrencyAmountInput : formatAmountInput} parser={parseAmountInput}
                onChange={(value) => editPaymentRow(index, 'amount', value ?? '')} /></td>
              <td><button type="button" className="table-action" disabled={readOnly || paymentRows.length === 1} onClick={() => setPaymentRows((rows) => rows.filter((_, rowIndex) => rowIndex !== index))}>删除</button></td>
            </tr>)}</tbody></table>
            {!readOnly && <button type="button" className="inline-add" onClick={addPaymentRow}>＋ 添加收款卡（多张）</button>}
            {(paymentDetailsEnabled || paymentRows.length > 1) && <div className="amount-summary payment-total">付款金额合计： <b>{formatCnyAmount(paymentTotal)}</b></div>}
          </div>
        </>}

        {changeMode && <>
          <div className="form-section-title">变更说明</div>
          <div className="report-row"><div className="report-field report-field-wide">
            <label className="required">变更说明</label>
            <TextArea rows={3} maxLength={1000} value={changeReason}
              placeholder="请填写本次立项变更的原因与内容"
              onChange={(event) => setChangeReason(event.target.value)} />
          </div></div>
        </>}
      </Form>}
      {!readOnly && <footer className="report-footer">
        {changeMode ? <>
          <button className="proto-button" disabled={loading || submitting} onClick={resetFlow}>取消</button>
          <button className="proto-button primary" disabled={loading || submitting} onClick={requestSubmit}>{submitting ? '提交中…' : '提交变更审批'}</button>
        </> : <>
          {editDocument?.status === 'RETURNED' && <button className="proto-button danger" disabled={loading || submitting} onClick={deleteApplication}>删除申请单</button>}
          <button className="proto-button" disabled={loading || submitting} onClick={() => save(false)}>{submitting ? '保存中…' : '存为草稿'}</button>
          <button className="proto-button primary" disabled={loading || submitting} onClick={requestSubmit}>{submitting ? '提交中…' : '提交审核'}</button>
        </>}
      </footer>}
    </section>}
    <ApprovalFlowTrackingModal visible={flowTrackingVisible} loading={flowTrackingLoading} data={flowTrackingData}
      title="审批流程跟踪" onCancel={() => setFlowTrackingVisible(false)} />
    <Modal title="立项补充审批" open={budgetSupplementOpen} width={480} onCancel={() => setBudgetSupplementOpen(false)}
      onOk={submitBudgetSupplement} okText="发起补充审批" cancelText="取消" confirmLoading={budgetSupplementBusy} destroyOnClose>
      <Alert showIcon type="warning" style={{ marginBottom: 16 }}
        message={`已占用额度 ${formatCnyAmount(committedBudgetAmount)}（含待审批及已审批报销），本次申请 ${formatCnyAmount(effectiveApplicationAmount)}，当前立项额度 ${formatCnyAmount(budgetLimit)}，超出 ${formatCnyAmount(budgetOverage)}。补充审批通过后额度追加到原立项。`} />
      <div className="report-field report-field-wide" style={{ marginBottom: 16 }}>
        <label className="required">申请追加金额</label>
        <InputNumber min={0.01} precision={2} value={budgetSupplementAmount} style={{ width: '100%' }}
          formatter={formatAmountInput} parser={parseAmountInput} onChange={(value) => setBudgetSupplementAmount(value ?? '')} />
      </div>
      <div className="report-field report-field-wide">
        <label className="required">补充事由</label>
        <Input.TextArea rows={3} maxLength={500} value={budgetSupplementReason}
          placeholder="请说明申请追加立项额度的原因"
          onChange={(event) => setBudgetSupplementReason(event.target.value)} />
      </div>
    </Modal>
  </>;
});

export default ApplicationFlow;
