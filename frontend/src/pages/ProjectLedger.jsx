/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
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
  if (value === null || value === undefined || value === '') return fallback;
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

export default function ProjectLedger() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedRow, setSelectedRow] = useState(null);
  const [draftFilters, setDraftFilters] = useState(EMPTY_FILTERS);
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);

  useEffect(() => {
    api.listProjectLedger().then(setRows)
      .catch((failure) => reportRequestError(failure, '无法加载项目台账'))
      .finally(() => setLoading(false));
  }, []);

  const departments = [...new Set(rows.map((row) => row.department || row.departmentName).filter(Boolean))];
  const applicants = [...new Set(rows.map((row) => row.applicantName || row.applicant).filter(Boolean))];
  const statuses = [...new Set(rows.map(projectStatus).filter(Boolean))];
  /** 实现此模块的界面或数据处理逻辑；关键参数：value、keyword。 */
  const includesText = (value, keyword) => String(value || '').toLowerCase().includes(keyword.trim().toLowerCase());
  const matches = rows.filter((row) =>
    (!filters.projectName || includesText(row.projectName || row.summary, filters.projectName))
    && (!filters.department || (row.department || row.departmentName) === filters.department)
    && (!filters.applicant || (row.applicantName || row.applicant) === filters.applicant)
    && (!filters.status || projectStatus(row) === filters.status));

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

  const selectedAmount = selectedRow ? projectAmount(selectedRow) : 0;
  const detailFields = selectedRow ? [
    ['项目名称', selectedRow.projectName || selectedRow.summary || '—'],
    ['项目类型', selectedRow.projectType || '—'],
    ['预估含税金额', formatCnyAmount(selectedRow.estimatedTaxInclusiveAmount ?? selectedAmount)],
    ['约定税率', selectedRow.agreedTaxRate || '—'],
    ['约定发票类型', selectedRow.agreedInvoiceType || '—'],
    ['立项金额', formatCnyAmount(selectedRow.projectAmount ?? selectedAmount)],
  ] : [];

  return <>
    <div className="page-heading">
      <Typography.Title level={3}>项目台账</Typography.Title>
      <Button type="primary" icon={<DownloadOutlined />} onClick={() => downloadExcel('项目台账.xlsx', [
        ['项目名称', '事前审批单', '部门', '申请人', '状态', '申请金额', '已报销金额', '剩余可用金额'],
        ...matches.map((row) => [
          row.projectName || row.summary || '—',
          preapprovalTitle(row) + '（' + preapprovalNumber(row) + '）',
          row.department || row.departmentName || '—',
          row.applicantName || '—',
          projectStatus(row),
          formatCnyAmount(projectAmount(row)),
          formatCnyAmount(reimbursedAmount(row)),
          formatCnyAmount(remainingAmount(row)),
        ]),
      ])}>导出</Button>
    </div>
    <Card bordered={false} className="voucher-filter-card project-ledger-filter-card">
      <div className="voucher-filter-grid">
        <label>项目名称<Input value={draftFilters.projectName} placeholder="请输入项目名称" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, projectName: event.target.value }))} /></label>
        <label>部门<Select value={draftFilters.department || undefined} placeholder="请选择部门" allowClear
          onChange={(value) => setDraftFilters((current) => ({ ...current, department: value || '' }))}>
          {departments.map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>
        <label>申请人<Select value={draftFilters.applicant || undefined} placeholder="请选择申请人" allowClear
          onChange={(value) => setDraftFilters((current) => ({ ...current, applicant: value || '' }))}>
          {applicants.map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>
        <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
          onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
        <Space className="voucher-filter-actions">
          <Button type="primary" onClick={() => setFilters({ ...draftFilters })}>查询</Button>
          <Button onClick={() => { setDraftFilters(EMPTY_FILTERS); setFilters(EMPTY_FILTERS); setShowMoreFilters(false); }}>重置</Button>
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
        scroll={{ x: 1197 }} pagination={{ pageSize: 10, showTotal: (total) => '共 ' + total + ' 条' }} />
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
            {detailFields.map(([label, value]) => <div className="project-ledger-detail-row" key={label}>
              <label>{label}</label><span>{value}</span>
            </div>)}
          </div>
        </section>
      </div>}
    </Modal>
  </>;
}
