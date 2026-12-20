/** 项目台账查询页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Input, Modal, Select, Space, Table, Tag, Typography } from 'antd';
import { CloseOutlined, DownloadOutlined, DownOutlined, UpOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { compareEngineeringSpecialties } from '../services/engineeringSpecialties';
import BudgetSupplementRecords from '../components/BudgetSupplementRecords';
import { formatCnyAmount } from '../formatters';
import { downloadExcel } from '../services/spreadsheets';

const EMPTY_FILTERS = { projectName: '', department: '', applicant: '', status: '' };
const { Option } = Select;

/** 实现此模块的界面或数据处理逻辑；关键参数：value、fallback。 */
function amountOf(value, fallback = 0) {
  if (value === null || value === undefined || value === '') return '—';
  const amount = Number(value);
  return Number.isFinite(amount) ? amount : fallback;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function projectAmount(row) {
  return amountOf(row.applicationAmount ?? row.budget ?? row.totalAmount);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function reimbursedAmount(row) {
  return amountOf(row.reimbursedAmount ?? row.paid);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function remainingAmount(row) {
  return amountOf(row.availableAmount ?? row.available, projectAmount(row) - reimbursedAmount(row));
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function projectStatus(row) {
  return row.status || row.statusName || (remainingAmount(row) > 0 ? '进行中' : '已完成');
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
function ProjectStatusTag({ row }) {
  const status = projectStatus(row);
  const color = ['已完成', '已结项', '已结束', '已到期', '已结清'].includes(status) ? 'default' : 'blue';
  return <Tag color={color} className="lease-status-tag">{status}</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function preapprovalNumber(row) {
  return row.preapprovalNo || row.documentNo || '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function preapprovalTitle(row) {
  return row.preapprovalTitle || row.relatedDocumentName || '事前审批';
}

const DETAIL_SKIP_KEYS = new Set(['businessTypeName']);

/** 与表单设计器一致：字段占 24 栅格中的 width 列，缺省为 12 列。 */
function ledgerFieldWidth(field) {
  return Math.max(1, Math.min(24, Math.round(Number(field?.width) || 12)));
}

function detailValue(field, value) {
  if (value === null || value === undefined || value === '') return '—';
  // Keep attachment IDs intact so ledger detail can download the original file.
  if (field?.type === 'file') return value;
  if (field?.type === 'amount') return formatCnyAmount(value);
  if (typeof value === 'boolean') return value ? '是' : '否';
  if (Array.isArray(value)) return value.map((item) => detailValue(field, item)).join('、');
  if (typeof value === 'object') return value.label || value.name || value.fileName || JSON.stringify(value);
  if (field?.type === 'select' && Array.isArray(field.options)) {
    const option = field.options.find((item) => String(typeof item === 'object'
      ? item.value ?? item.label ?? '' : item) === String(value));
    if (option) return typeof option === 'object' ? option.label || option.value : option;
  }
  return String(value);
}

function renderLedgerFieldValue(field) {
  const value = field?.value;
  const isAttachment = field?.type === 'file' || value?.attachmentId
    || (Array.isArray(value) && value.some((file) => file?.attachmentId));
  if (!isAttachment) return value;
  const files = (Array.isArray(value) ? value : [value]).map((file) => ({
    id: file?.attachmentId || (field?.type === 'file' ? file?.id : null),
    name: file?.name || file?.fileName || (typeof file === 'string' ? file : '附件'),
  }));
  return <Space direction="vertical" size={2}>{files.map((file, index) => file.id
    ? <Button key={file.id + '-' + index} type="link" size="small" style={{ padding: 0 }}
      onClick={() => api.downloadAttachment(file.id, file.name)
        .catch((error) => reportRequestError(error, '下载附件失败'))}>{file.name}</Button>
    : <span key={'file-' + index}>{file.name}</span>)}</Space>;
}

/** 表单字段取值；摘要、金额等基础字段缺失时从单据头回填，保证台账查看内容完整。 */
function documentFormValue(key, formData, document) {
  const value = formData?.[key];
  if (value !== undefined && value !== null && value !== '') return value;
  if (key === 'summary') return document?.summary;
  if (key === 'amount' || key === 'totalAmount') return document?.totalAmount;
  if (key === 'department') return document?.department;
  if (key === 'businessTypeName') return document?.documentTypeName;
  return value;
}

/** 按表单设计器配置还原分组与字段顺序：基础信息在前，其余分组及字段宽度完全沿用表单配置。 */
function ledgerFormGroups(formConfig, formData, document) {
  const formGroups = [...(formConfig?.groups || [])];
  for (const snapshot of (formData?.selectedFormGroups || [])) {
    if (!formGroups.some((group) => group.name === snapshot.name)) formGroups.push(snapshot);
  }
  if (document?.formId === 'engineering-preapproval') formGroups.sort(compareEngineeringSpecialties);
  const groupedKeys = new Set(formGroups.flatMap((group) => (group.fields || []).map((field) => field?.key)));
  const shownKeys = new Set();
  const selection = Array.isArray(formData?.selectedFormGroupIds)
    ? new Set(formData.selectedFormGroupIds.map(String)) : null;
  const selectionNames = Array.isArray(formData?.selectedFormGroupNames)
    ? new Set(formData.selectedFormGroupNames.map(String)) : new Set();
  const configuredGroups = [];
  formGroups.forEach((group, index) => {
    const id = group.id || 'group-' + index;
    if (selection?.size && !selection.has(String(id)) && !selectionNames.has(String(group.name || ''))) return;
    const fields = (group.fields || []).filter((field) => {
      if (!field?.key || DETAIL_SKIP_KEYS.has(field.key) || shownKeys.has(field.key)) return false;
      shownKeys.add(field.key);
      return true;
    }).map((field) => ({
      ...field,
      label: field.label || field.key,
      value: detailValue(field, documentFormValue(field.key, formData, document)),
    }));
    if (fields.length) configuredGroups.push({ id, name: group.name || '申请内容', fields });
  });
  // 未出现在任何分组中的设计器字段（如摘要、申请金额）放在表单最前的基础信息分组。
  const baseFields = (formConfig?.schema?.fields || []).filter((field) =>
    field?.key && !DETAIL_SKIP_KEYS.has(field.key) && !groupedKeys.has(field.key)
  ).map((field) => ({
    ...field,
    label: field.label || field.key,
    value: detailValue(field, documentFormValue(field.key, formData, document)),
  }));
  const groups = [];
  if (baseFields.length) {
    groups.push({ id: 'base-info', name: '基本信息', fields: baseFields });
  } else if (document) {
    groups.push({
      id: 'base-info',
      name: '基本信息',
      fields: [
        { key: 'summary', label: '摘要', type: 'text', width: 12, value: detailValue({ type: 'text' }, document.summary) },
        { key: 'amount', label: '申请金额', type: 'amount', width: 12, value: detailValue({ type: 'amount' }, document.totalAmount) },
      ],
    });
  }
  return [...groups, ...configuredGroups];
}

export default function ProjectLedger() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [loading, setLoading] = useState(true);
  const [selectedRow, setSelectedRow] = useState(null);
  const [selectedDetail, setSelectedDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [draftFilters, setDraftFilters] = useState(EMPTY_FILTERS);
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [exporting, setExporting] = useState(false);

  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, queryFilters = filters) => {
    setLoading(true);
    try {
      const result = await api.listProjectLedger({ pageNum, pageSize, ...queryFilters });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    } catch (failure) {
      setRows([]);
      reportRequestError(failure, '无法加载项目台账');
    } finally { setLoading(false); }
  };
  useEffect(() => { load(1, page.pageSize, EMPTY_FILTERS); }, []);
  useEffect(() => {
    if (!selectedRow?.documentId) return undefined;
    let active = true;
    setSelectedDetail(null);
    setDetailLoading(true);
    api.getProjectLedgerDetail(selectedRow.documentId)
      .then((detail) => { if (active) setSelectedDetail(detail); })
      .catch((failure) => { if (active) reportRequestError(failure, '无法加载立项详情'); })
      .finally(() => { if (active) setDetailLoading(false); });
    return () => { active = false; };
  }, [selectedRow]);

  const statuses = ['进行中', '已完成', '补充审批中'];
  const matches = rows;

  const exportLedger = async () => {
    setExporting(true);
    try {
      const first = await api.listProjectLedger({ pageNum: 1, pageSize: 100, ...filters });
      const allRows = [...(first?.records || [])];
      const pageCount = Math.ceil((first?.total || 0) / 100);
      if (pageCount > 1) {
        const pages = await Promise.all(Array.from({ length: pageCount - 1 }, (_, index) =>
          api.listProjectLedger({ pageNum: index + 2, pageSize: 100, ...filters })));
        pages.forEach((result) => allRows.push(...(result?.records || [])));
      }
      downloadExcel('项目台账.xlsx', [
        ['项目名称', '事前审批单', '部门', '申请人', '状态', '申请金额', '已报销金额', '剩余可用金额'],
        ...allRows.map((row) => [
          row.projectName || row.summary || '—',
          preapprovalTitle(row) + '（' + preapprovalNumber(row) + '）',
          row.department || row.departmentName || '—',
          row.applicantName || '—',
          projectStatus(row),
          formatCnyAmount(projectAmount(row)),
          formatCnyAmount(reimbursedAmount(row)),
          formatCnyAmount(remainingAmount(row)),
        ]),
      ]);
    } catch (failure) {
      reportRequestError(failure, '项目台账导出失败');
    } finally {
      setExporting(false);
    }
  };

  const columns = [
    { title: '项目名称', dataIndex: 'projectName', width: 306, render: (value, row) => <div className="project-ledger-name-cell">
      <button type="button" className="project-ledger-name-link" onClick={() => setSelectedRow(row)}>{value || row.summary || '—'}</button>
      <div className="project-ledger-subtitle">{preapprovalTitle(row)}（{preapprovalNumber(row)}）</div>
    </div> },
    { title: '部门', dataIndex: 'department', width: 135, render: (_, row) => row.department || row.departmentName || '—' },
    { title: '申请人', dataIndex: 'applicantName', width: 108, render: (value) => value || '—' },
    { title: '状态', dataIndex: 'status', width: 99, render: (_, row) => <ProjectStatusTag row={row} /> },
    { title: '申请金额', dataIndex: 'applicationAmount', width: 144, align: 'right', render: (_, row) => formatCnyAmount(projectAmount(row)) },
    { title: '已报销金额', dataIndex: 'reimbursedAmount', width: 144, align: 'right', render: (_, row) => formatCnyAmount(reimbursedAmount(row)) },
    { title: '剩余可用金额', dataIndex: 'availableAmount', width: 153, align: 'right', render: (_, row) => <span className="project-ledger-available">{formatCnyAmount(remainingAmount(row))}</span> },
    { title: '操作', key: 'action', width: 108, render: (_, row) => <Button type="link" className="project-ledger-view-action" onClick={() => setSelectedRow(row)}>查看</Button> },
  ];

  columns.splice(6, 0, { title: '已关联预付款', dataIndex: 'advanceAmount', width: 144, align: 'right', render: (_, row) => formatCnyAmount(row.advanceAmount) });
  const detailDocument = selectedDetail?.document || {};
  const detailForm = selectedDetail?.formData || detailDocument.formData || {};
  const detailGroups = ledgerFormGroups(selectedDetail?.formConfig, detailForm, detailDocument);
  const selectedAmount = selectedRow ? projectAmount(detailDocument.totalAmount ? { totalAmount: detailDocument.totalAmount } : selectedRow) : 0;
  const supplementRecords = [
    ...(Array.isArray(detailForm.budgetSupplements) ? detailForm.budgetSupplements : []),
    ...(selectedDetail?.pendingBudgetSupplement ? [selectedDetail.pendingBudgetSupplement] : []),
  ];

  return <>
    <div className="page-heading">
      <Typography.Title level={3}>项目台账</Typography.Title>
      <Button type="primary" icon={<DownloadOutlined />} loading={exporting} onClick={exportLedger}>导出</Button>
    </div>
    <Card bordered={false} className="voucher-filter-card project-ledger-filter-card">
      <div className="voucher-filter-grid">
        <label>项目名称<Input value={draftFilters.projectName} placeholder="请输入项目名称" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, projectName: event.target.value }))} /></label>
        <label>部门<Input value={draftFilters.department} placeholder="请输入部门" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, department: event.target.value }))} /></label>
        <label>申请人<Input value={draftFilters.applicant} placeholder="请输入申请人" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, applicant: event.target.value }))} /></label>
        <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
          onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
        <Space className="voucher-filter-actions">
          <Button type="primary" onClick={() => { setFilters({ ...draftFilters }); load(1, page.pageSize, draftFilters); }}>查询</Button>
          <Button onClick={() => { setDraftFilters(EMPTY_FILTERS); setFilters(EMPTY_FILTERS); setShowMoreFilters(false); load(1, page.pageSize, EMPTY_FILTERS); }}>重置</Button>
        </Space>
        {showMoreFilters && <label>状态<Select value={draftFilters.status || undefined} placeholder="请选择状态" allowClear
          onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>
          {statuses.map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>}
      </div>
    </Card>
    <Card bordered={false} className="project-ledger-card">
      <div className="voucher-list-heading"><b>项目台账列表</b></div>
      <Table rowKey={(row) => row.preapprovalNo || row.documentNo || row.projectCode} dataSource={matches} columns={columns} loading={loading}
        scroll={{ x: 1197 }} pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total,
          showTotal: (total) => '共 ' + total + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize, filters) }} />
    </Card>

    <Modal className="project-ledger-detail-modal" visible={!!selectedRow} width="min(1000px, 94vw)"
      closable={false} footer={<Space>
        <Button onClick={() => setSelectedRow(null)}>关闭</Button>
        <Button type="primary" onClick={() => setSelectedRow(null)}>确认</Button>
      </Space>} onCancel={() => setSelectedRow(null)} destroyOnClose bodyStyle={{ padding: 0 }}>
      {selectedRow && <div className="project-ledger-modal-page">
        <header className="project-ledger-modal-topbar">
          <Button type="text" aria-label="返回项目台账" onClick={() => setSelectedRow(null)}>←</Button>
          <strong>{preapprovalTitle(selectedRow)}</strong>
          <span>{preapprovalNumber(selectedRow)}</span>
          <Button type="text" className="project-ledger-modal-close" aria-label="关闭详情" icon={<CloseOutlined />}
            onClick={() => setSelectedRow(null)} />
        </header>
        <section className="project-ledger-detail-card">
          <div className="project-ledger-detail-heading"><b>事前审批信息</b><span>{preapprovalNumber(selectedRow)}</span></div>
          {detailLoading ? <div className="project-ledger-detail-loading">正在加载详情…</div>
            : <div className="project-ledger-form">
              {detailGroups.map((group) => <div className="form-group-card" key={group.id}>
                <div className="form-group-heading"><b>{group.name}</b></div>
                <div className="form-group-fields-grid">
                  {group.fields.map((field) => <div className="form-field-preview" key={field.key}
                    style={{ gridColumn: 'span ' + ledgerFieldWidth(field) }}>
                    <label>{field.label || field.key}{field.required && <em>*</em>}</label>
                    <div className={'project-ledger-field-value' + (field.type === 'textarea' ? ' is-textarea' : '')
                      + (field.value === '—' ? ' is-empty' : '')}>{renderLedgerFieldValue(field)}</div>
                  </div>)}
                </div>
              </div>)}
              {!detailGroups.length && <div className="project-ledger-detail-loading">
                摘要：{detailDocument.summary || selectedRow.summary || '—'}　申请金额：{formatCnyAmount(detailDocument.totalAmount ?? selectedRow.projectAmount ?? selectedAmount)}
              </div>}
              {supplementRecords.length > 0 && <div className="form-group-card project-ledger-supplements">
                <div className="form-group-heading"><b>补充申请信息</b></div>
                <BudgetSupplementRecords records={supplementRecords} />
              </div>}
              {(selectedDetail?.advanceDocuments || []).length > 0 && <div className="form-group-card project-ledger-advances">
                <div className="form-group-heading"><b>关联预付款</b></div>
                <div className="form-group-fields-grid">
                  <div className="form-field-preview" style={{ gridColumn: 'span 24' }}>
                    <label>预付款预算上限</label>
                    <div className="project-ledger-field-value">{formatCnyAmount(selectedDetail?.advanceLimitAmount)}</div>
                  </div>
                  <div className="form-field-preview" style={{ gridColumn: 'span 24' }}>
                    <label>累计关联预付款</label>
                    <div className="project-ledger-field-value">{formatCnyAmount(selectedDetail?.advanceAmount)}</div>
                  </div>
                  {selectedDetail.advanceDocuments.map((advance) => <div className="form-field-preview" key={advance.documentId} style={{ gridColumn: 'span 12' }}>
                    <label>{advance.documentNo} · {advance.status}</label>
                    <div className="project-ledger-field-value">{advance.summary || '预付款申请'}　{formatCnyAmount(advance.totalAmount)}</div>
                  </div>)}
                </div>
              </div>}
            </div>}
        </section>
      </div>}
    </Modal>
  </>;
}
