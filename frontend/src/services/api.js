/** 前端 HTTP 请求封装和错误提示。 */
import { message } from 'antd';

const API_BASE = window.FEIKONG_API_BASE || '/api';

/** 实现此模块的界面或数据处理逻辑；关键参数：error、fallback。 */
export function reportRequestError(error, fallback = '请求失败') {
  if (error?.requestErrorNotified) return;
  if (error && typeof error === 'object') error.requestErrorNotified = true;
  message.error(error?.message || fallback);
}

/** 读取或请求数据；关键参数：path、options。 */
export async function request(path, options = {}, responseType = 'json') {
  const { silent = false, ...fetchOptions } = options;
  try {
    const headers = new Headers(options.headers);
    if (typeof options.body === 'string') headers.set('Content-Type', 'application/json');
    if (process.env.NODE_ENV === 'development' && window.location.hostname === 'localhost') {
      headers.set('X-User-Id', sessionStorage.getItem('devActor') || 'demo.applicant');
      headers.set('X-Org-Id', '1');
      const devActorName = sessionStorage.getItem('devActorName');
      if (devActorName) headers.set('X-User-Name', encodeURIComponent(devActorName));
    }
    const response = await fetch(API_BASE + path, { ...fetchOptions, headers, credentials: 'same-origin' });
    if (response.ok && responseType === 'blob'
        && response.headers.get('content-disposition')?.startsWith('attachment')) return await response.blob();
    const body = response.status === 204 ? null : response.headers.get('content-type')?.includes('application/json')
      ? await response.json() : null;
    if (!response.ok || body?.success === false || (!body && response.status !== 204)) {
      const error = new Error(body?.message || (response.status === 404 || response.status === 501
        ? '当前环境尚未开放此接口' : response.status === 401 ? '登录已过期，请重新登录' : '请求失败（' + response.status + '）'));
      error.status = response.status;
      error.isRequestError = true;
      throw error;
    }
    return body?.data;
  } catch (error) {
    if (!silent && error?.name !== 'AbortError') reportRequestError(error);
    throw error;
  }
}

export const api = {
  listDocuments: (params = {}) => {
    const query = new URLSearchParams();
    Object.keys(params).forEach((key) => params[key] !== undefined && params[key] !== null && params[key] !== '' && query.set(key, params[key]));
    return request('/documents?' + query.toString());
  },
  getDocumentBusinessTypes: (params = {}) => {
    const query = new URLSearchParams();
    Object.keys(params).forEach((key) => params[key] !== undefined && params[key] !== null && params[key] !== '' && query.set(key, params[key]));
    return request('/documents/business-types?' + query.toString());
  },
  listProjectLedger: (params = {}) => {
    const query = new URLSearchParams();
    Object.keys(params).forEach((key) => params[key] !== undefined && params[key] !== null && params[key] !== '' && query.set(key, params[key]));
    return request('/project-ledger?' + query.toString());
  },
  getProjectLedgerDetail: (documentId) => request('/project-ledger/' + encodeURIComponent(documentId)),
  listLeases: (params = {}) => request('/leases?' + new URLSearchParams(params).toString()),
  listLeasePaymentReminders: () => request('/leases/payment-reminders'),
  getLease: (id) => request('/leases/' + encodeURIComponent(id)),
  previewLeaseRenewal: (id) => request('/leases/' + encodeURIComponent(id) + '/renewals/preview'),
  createLeaseRenewal: (id, payload) => request('/leases/' + encodeURIComponent(id) + '/renewals', {
    method: 'POST', body: JSON.stringify(payload),
  }),
  createLeaseInvoiceProcess: (id, payload) => request('/leases/' + encodeURIComponent(id) + '/invoice-processes', {
    method: 'POST', body: JSON.stringify(payload),
  }),
  listFinanceVouchers: (params = {}) => request('/finance/vouchers?' + new URLSearchParams(params).toString()),
  saveFinanceVoucher: (id, data) => request('/finance/vouchers/' + encodeURIComponent(id), {
    method: 'PUT', body: JSON.stringify(data),
  }),
  pushFinanceVoucher: (id, allowWithoutWireFee = false) => request('/finance/vouchers/' + encodeURIComponent(id) + '/actions', {
    method: 'POST', body: JSON.stringify({ action: 'push', allowWithoutWireFee }),
  }),
  simulateFinancePaymentSuccess: (id) => request('/finance/vouchers/' + encodeURIComponent(id) + '/simulate-payment-success', {
    method: 'POST',
  }),
  getConfigCatalog: () => request('/config/catalog/tree'),
  getLedgerSubjects: () => request('/config/ledger-subjects'),
  getPublishedConfigCatalog: () => request('/config/catalog/tree/active'),
  getApplicationCatalog: () => request('/config/application/catalog'),
  getApplicationForm: (nodeId) => request('/config/application/forms/' + encodeURIComponent(nodeId)),
  getApplicationDirectory: () => request('/directory/application-options'),
  getManageableDepartments: () => request('/directory/manageable-departments'),
  listApplicationProjects: () => request('/directory/application-options/projects'),
  listApplicationSuppliers: () => request('/directory/application-options/suppliers'),
  listConfigTemplates: () => request('/config/templates'),
  saveConfigTemplates: (templates) => request('/config/templates', { method: 'PUT', body: JSON.stringify(templates) }),
  uploadAttachment: async (file) => {
    const data = new FormData(); data.append('file', file);
    return request('/attachments', { method: 'POST', body: data });
  },
  downloadAttachment: async (id, name) => {
    const blob = await request('/attachments/' + encodeURIComponent(id), {}, 'blob');
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = name || '附件';
    link.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  },
  recognizeInvoice: (attachmentId) => request('/finance/invoices/recognize', {
    method: 'POST', body: JSON.stringify({ attachmentId }),
  }),
  getInvoiceOcrTasks: (attachmentIds) => request('/finance/invoices/ocr-tasks', {
    method: 'POST', body: JSON.stringify({ attachmentIds }),
  }),
  refreshInvoiceOcrTasks: (attachmentIds) => request('/finance/invoices/ocr-tasks/refresh', {
    method: 'POST', body: JSON.stringify({ attachmentIds }),
  }),
  verifyInvoice: (data) => request('/finance/invoices/verify-one', {
    method: 'POST', body: JSON.stringify(data),
  }),
  verifyInvoiceBatch: (data) => request('/finance/invoices/verify-batch', {
    method: 'POST', body: JSON.stringify(data),
  }),
  saveConfigCatalog: (catalog) => request('/config/catalog/tree', { method: 'PUT', body: JSON.stringify(catalog) }),
  renameConfigCatalogNode: (nodeId, name) => request('/config/catalog/tree/nodes/' + encodeURIComponent(nodeId) + '/name', {
    method: 'PUT', body: JSON.stringify({ name }),
  }),
  updateConfigCatalogNodeSettings: (nodeId, settings) => request('/config/catalog/tree/nodes/' + encodeURIComponent(nodeId) + '/settings', {
    method: 'PATCH', body: JSON.stringify(settings),
  }),
  createAccountMapping: (formId, mapping) => request('/config/forms/' + encodeURIComponent(formId) + '/account-mappings', { method: 'POST', body: JSON.stringify(mapping) }),
  updateAccountMapping: (formId, mappingId, mapping) => request('/config/forms/' + encodeURIComponent(formId) + '/account-mappings/' + encodeURIComponent(mappingId), { method: 'PUT', body: JSON.stringify(mapping) }),
  deleteAccountMapping: (formId, mappingId) => request('/config/forms/' + encodeURIComponent(formId) + '/account-mappings/' + encodeURIComponent(mappingId), { method: 'DELETE' }),
  activateConfigCatalog: () => request('/admin/config/catalog/tree/publish', { method: 'POST', body: JSON.stringify({}) }),
  listStaff: (params = {}) => request('/settings/staff?' + new URLSearchParams(params).toString()),
  listStaffOptions: () => request('/settings/staff/options'),
  getCurrentStaff: () => request('/settings/staff/current'),
  syncStaff: () => request('/settings/staff/sync', { method: 'POST' }),
  listRoles: (params = {}) => request('/settings/roles?' + new URLSearchParams(params).toString()),
  listRolesWithMembers: () => request('/settings/roles/with-members'),
  listRoleOptions: () => request('/settings/roles/options'),
  createRole: (data) => request('/settings/roles', { method: 'POST', body: JSON.stringify(data) }),
  updateRole: (id, data) => request('/settings/roles/' + encodeURIComponent(id), { method: 'PUT', body: JSON.stringify(data) }),
  deleteRole: (id) => request('/settings/roles/' + encodeURIComponent(id), { method: 'DELETE' }),
  pageRoleMembers: (id, params = {}) => request('/settings/roles/' + encodeURIComponent(id) + '/members?' + new URLSearchParams(params).toString()),
  assignRoleMembers: (id, data) => request('/settings/roles/' + encodeURIComponent(id) + '/members', { method: 'POST', body: JSON.stringify(data) }),
  updateRoleMember: (roleId, roleMemberId, data) => request('/settings/roles/' + encodeURIComponent(roleId) + '/members/' + encodeURIComponent(roleMemberId), { method: 'PUT', body: JSON.stringify(data) }),
  removeRoleMember: (roleId, roleMemberId) => request('/settings/roles/' + encodeURIComponent(roleId) + '/members/' + encodeURIComponent(roleMemberId), { method: 'DELETE' }),
  removeRoleMembers: (roleId, roleMemberIds) => request('/settings/roles/' + encodeURIComponent(roleId) + '/members/bulk-delete', { method: 'POST', body: JSON.stringify({ roleMemberIds }) }),
  listAccountSets: () => request('/settings/accounts'),
  listOrganizationTree: () => request('/settings/organization-tree'),
  syncOrganizationTree: () => request('/settings/organization-tree/sync', { method: 'POST' }),
  updateDepartmentFeeCategory: (id, category) => request('/settings/departments/' + encodeURIComponent(id) + '/fee-category', { method: 'PUT', body: JSON.stringify({ category }) }),
  listSuppliers: (params = {}) => request('/settings/suppliers?' + new URLSearchParams(params).toString()),
  saveSupplier: (id, data) => request(id ? '/settings/suppliers/' + encodeURIComponent(id) : '/settings/suppliers', { method: id ? 'PUT' : 'POST', body: JSON.stringify(data) }),
  importSuppliers: (rows) => request('/settings/suppliers/batch', { method: 'POST', body: JSON.stringify(rows) }),
  deleteSupplier: (id) => request('/settings/suppliers/' + encodeURIComponent(id), { method: 'DELETE' }),
  listManagedProjects: (params = {}) => request('/settings/projects?' + new URLSearchParams(params).toString()),
  saveManagedProject: (id, data) => request(id ? '/settings/projects/' + encodeURIComponent(id) : '/settings/projects', { method: id ? 'PUT' : 'POST', body: JSON.stringify(data) }),
  importManagedProjects: (rows) => request('/settings/projects/batch', { method: 'POST', body: JSON.stringify(rows) }),
  deleteManagedProject: (id) => request('/settings/projects/' + encodeURIComponent(id), { method: 'DELETE' }),
  listDepartments: () => request('/directory/departments'),
  getFlow: (type) => request('/config/flows/' + encodeURIComponent(type) + '/active'),
  listEffectivePreapprovals: (formIds = []) => {
    const query = new URLSearchParams();
    (formIds || []).filter(Boolean).forEach((formId) => query.append('formIds', formId));
    const queryString = query.toString();
    return request('/documents/preapproval-options' + (queryString ? '?' + queryString : ''));
  },
  canReadAllPreapprovals: () => request('/documents/preapproval-access', { silent: true }),
  getForm: (type) => request('/config/forms/' + encodeURIComponent(type) + '/active'),
  getFormVersion: (type, versionId) => request('/config/forms/' + type + '/versions/' + versionId),
  createDocument: (type, payload) =>
    request('/documents/' + type, { method: 'POST', body: JSON.stringify(payload) }),
  getDocument: (type, id) => request('/documents/' + type + '/' + id),
  getDocumentFlowTracking: (type, id) => request('/documents/' + type + '/' + id + '/flow-tracking'),
  updateDocument: (type, id, payload) =>
    request('/documents/' + type + '/' + id, { method: 'PUT', body: JSON.stringify(payload) }),
  deleteDocument: (type, id) =>
    request('/documents/' + type + '/' + id, { method: 'DELETE' }),
  submitDocument: (type, id) =>
    request('/documents/' + type + '/' + id + '/submit', { method: 'POST' }),
  saveAndSubmitDocument: (type, id, payload) =>
    request('/documents/' + type + (id ? '/' + encodeURIComponent(id) : '') + '/save-and-submit',
      { method: 'POST', body: JSON.stringify(payload) }),
  requestPreapprovalChange: (type, id, payload) =>
    request('/documents/' + type + '/' + id + '/changes', { method: 'POST', body: JSON.stringify(payload) }),
  listTodos: (params = { pageNum: 1, pageSize: 10 }) => request('/approvals/todo?' + new URLSearchParams(params).toString()),
  listApprovalRecords: (tab, params = {}) => {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => value != null && value !== '' && query.set(key, value));
    return request('/approvals/' + ({ todo: 'todo', done: 'done' }[tab] || 'todo') + (query.size ? '?' + query.toString() : ''));
  },
  actApproval: (type, id, payload) =>
    request('/approvals/' + type + '/' + id + '/actions', { method: 'POST', body: JSON.stringify(payload) }),
  listAccountPaymentMethods: (accountSetCode) => request('/settings/accounts/' + encodeURIComponent(accountSetCode) + '/payment-methods'),
  createAccountPaymentMethod: (accountSetCode, data) => request('/settings/accounts/' + encodeURIComponent(accountSetCode) + '/payment-methods', { method: 'POST', body: JSON.stringify(data) }),
  updateAccountPaymentMethod: (accountSetCode, id, data) => request('/settings/accounts/' + encodeURIComponent(accountSetCode) + '/payment-methods/' + encodeURIComponent(id), { method: 'PUT', body: JSON.stringify(data) }),
  deleteAccountPaymentMethod: (accountSetCode, id) => request('/settings/accounts/' + encodeURIComponent(accountSetCode) + '/payment-methods/' + encodeURIComponent(id), { method: 'DELETE' }),
  getVoucherPreview: (type, id) => {
    const query = new URLSearchParams({ documentType: type, documentId: id });
    return request('/finance/vouchers/preview?' + query.toString());
  },
};
