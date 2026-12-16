/** 项目台账查询页面。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Input, Modal, Select, Space, Table, Tag, Typography } from 'antd';
import { DownloadOutlined, DownOutlined, UpOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { formatCnyAmount } from '../formatters';
import { downloadExcel } from '../services/spreadsheets';

const EMPTY_FILTERS = { projectName: '', department: '', applicant: '', status: '' };
const { Option } = Select;

/** 实现此模块的界面或数据处理逻辑；关键参数：value、fallback。 */
function amountOf(value, fallback = 0) {
  if (value === null || value === undefined || value === '') return '\u2014';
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

const DETAIL_HIDDEN_KEYS = new Set(['summary', 'amount', 'totalAmount', 'department', 'businessTypeName']);

function detailValue(field, value) {
  if (value === null || value === undefined || value === '') return '\u2014';
  if (field?.type === 'amount') return formatCnyAmount(value);
  if (typeof value === 'boolean') return value ? '\u662f' : '\u5426';
  if (Array.isArray(value)) return value.map((item) => detailValue(field, item)).join('\u3001');
  if (typeof value === 'object') return value.label || value.name || value.fileName || JSON.stringify(value);
  if (field?.type === 'select' && Array.isArray(field.options)) {
    const option = field.options.find((item) => String(typeof item === 'object'
      ? item.value ?? item.label ?? '' : item) === String(value));
    if (option) return typeof option === 'object' ? option.label || option.value : option;
  }
  return String(value);
}

function projectDetailGroups(formConfig, formData) {
  const seen = new Set();
  const groups = (formConfig?.groups || []).map((group) => ({
    id: group.id || group.name,
    name: group.name,
    fields: (group.fields || []).filter((field) => {
      if (!field.key || seen.has(field.key) || DETAIL_HIDDEN_KEYS.has(field.key) || formData[field.key] === undefined) return false;
      seen.add(field.key);
      return true;
    }).map((field) => ({ ...field, value: detailValue(field, formData[field.key]) })),
  })).filter((group) => group.fields.length);
  const ungrouped = (formConfig?.schema?.fields || []).filter((field) => {
    if (!field.key || seen.has(field.key) || DETAIL_HIDDEN_KEYS.has(field.key) || formData[field.key] === undefined) return false;
    seen.add(field.key);
    return true;
  }).map((field) => ({ ...field, value: detailValue(field, formData[field.key]) }));
  if (ungrouped.length) groups.unshift({ id: 'base-fields', name: '\u57fa\u672c\u4fe1\u606f', fields: ungrouped });
  return groups;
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

  const detailDocument = selectedDetail?.document || {};
  const detailForm = selectedDetail?.formData || detailDocument.formData || {};
  const detailGroups = projectDetailGroups(selectedDetail?.formConfig, detailForm);
  const selectedAmount = selectedRow ? projectAmount(detailDocument.totalAmount ? { totalAmount: detailDocument.totalAmount } : selectedRow) : 0;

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
      closable={false} footer={null} onCancel={() => setSelectedRow(null)} destroyOnClose bodyStyle={{ padding: 0 }}>
      {selectedRow && <div className="project-ledger-modal-page">
        <header className="project-ledger-modal-topbar">
          <Button type="text" aria-label="返回项目台账" onClick={() => setSelectedRow(null)}>←</Button>
          <strong>{preapprovalTitle(selectedRow)}</strong>
          <span>{preapprovalNumber(selectedRow)}</span>
        </header>
        <section className="project-ledger-detail-card">
          <div className="project-ledger-detail-heading"><b>事前审批信息</b><span>{preapprovalNumber(selectedRow)}</span></div>
          <div className="project-ledger-detail-rows">
            {detailLoading ? <div className="project-ledger-detail-row"><span>正在加载详情…</span></div> : <>
              <div className="project-ledger-detail-row"><label>{"\u6458\u8981"}</label><span>{detailDocument.summary || selectedRow.summary || "\u2014"}</span></div>
              <div className="project-ledger-detail-row"><label>{"\u7533\u8bf7\u91d1\u989d"}</label><span>{formatCnyAmount(detailDocument.totalAmount ?? selectedRow.projectAmount ?? selectedAmount)}</span></div>
              {detailGroups.map((group) => <React.Fragment key={group.id}>
                {group.name && <div className="project-ledger-detail-group-title">{group.name}</div>}
                {group.fields.map((field) => <div className="project-ledger-detail-row" key={field.key}>
                  <label>{field.label || field.key}</label><span>{field.value}</span>
                </div>)}
              </React.Fragment>)}
            </>}
          </div>
        </section>
      </div>}
    </Modal>
  </>;
}
