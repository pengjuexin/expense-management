/** 财务凭证管理页面。 */
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Button, Card, Descriptions, Empty, Input, Modal, Select, Space, Spin, Table, Tag, Typography, message } from 'antd';
import { DownOutlined, UpOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { formatCnyAmount } from '../formatters';

const { Option } = Select;
const EMPTY_FILTERS = { type: '', summary: '', department: '', status: '' };

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function amountOf(value) {
  const parsed = Number(String(value ?? '').replace(/,/g, ''));
  return Number.isFinite(parsed) ? parsed : 0;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function voucherType(row) {
  return row.documentTypeName || row.voucherType || row.bizType || row.approvalType || '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function departmentOf(row) {
  return row.department || row.departmentName || row.dept || '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function statusOf(row) {
  const value = row.pushStatus || row.state || row.status || '';
  if (['PUSHED', 'SUCCESS', 'COMPLETED'].includes(value)) return '已推送';
  if (['FAILED', 'PUSH_FAILED', 'ERROR'].includes(value)) return '推送失败';
  if (['GENERATED', 'PENDING', '待推送', '待推送 U9'].includes(value)) return '已生成';
  return value || '已生成';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function linesOf(row) {
  return row.lines || row.entries || row.details || [];
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function totalsOf(row) {
  const lines = linesOf(row);
  const debit = lines.reduce((sum, line) => sum + amountOf(line.debitAmount ?? line.debit), 0);
  const credit = lines.reduce((sum, line) => sum + amountOf(line.creditAmount ?? line.credit), 0);
  return {
    debit: row.debitTotal != null ? amountOf(row.debitTotal) : row.debitAmount != null ? amountOf(row.debitAmount) : debit || amountOf(row.amount ?? row.totalAmount),
    credit: row.creditTotal != null ? amountOf(row.creditTotal) : row.creditAmount != null ? amountOf(row.creditAmount) : credit || amountOf(row.amount ?? row.totalAmount),
  };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ value }。 */
function StatusTag({ value }) {
  const color = value === '已推送' ? 'green' : value === '推送失败' ? 'red' : 'orange';
  return <Tag color={color} className="voucher-status-tag">{value}</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
export function VoucherDetail({ row }) {
  const lines = linesOf(row);
  const totals = totalsOf(row);
  const paymentTime = row.paymentCompletedAt || row.payTime || row.paymentTime || '—';
  const voucherNo = row.voucherNo || row.internalVoucherNo || '—';
  const detailColumns = [
    { title: '摘要', dataIndex: 'summary', width: 171, render: (value, line) => value || line.description || row.summary || '—' },
    { title: '科目（U9 科目全称）', width: 207, render: (_, line) => line.subject || line.subjectName || line.accountName || '—' },
    { title: '科目编码', width: 99, render: (_, line) => line.subjectCode || line.accountCode || line.code || '—' },
    { title: '辅助核算编码', width: 162, render: (_, line) => line.auxiliaryAccounting || line.auxiliary || line.auxiliaryCode || '—' },
    { title: '现金流量名称', width: 207, render: (_, line) => line.cashFlowName || line.cashFlow || '—' },
    { title: '借方', align: 'right', width: 108, render: (_, line) => amountOf(line.debitAmount ?? line.debit) ? formatCnyAmount(line.debitAmount ?? line.debit) : '—' },
    { title: '贷方', align: 'right', width: 108, render: (_, line) => amountOf(line.creditAmount ?? line.credit) ? formatCnyAmount(line.creditAmount ?? line.credit) : '—' },
  ];
  return <div className="voucher-detail-content">
    <Descriptions className="voucher-detail-descriptions" column={2} bordered size="small">
      <Descriptions.Item label="记账期间">{row.accountingPeriod || paymentTime.slice(0, 7) || '—'}</Descriptions.Item>
      <Descriptions.Item label="凭证来源方式">{row.voucherSource || row.sourceMethod || '外部凭证'}</Descriptions.Item>
      <Descriptions.Item label="凭证编号">{row.externalVoucherNo || '对方系统生成（不传）'}</Descriptions.Item>
      <Descriptions.Item label="制单日期">{row.preparedAt || paymentTime.slice(0, 10) || '—'}</Descriptions.Item>
      <Descriptions.Item label="系统内部编号">{voucherNo}</Descriptions.Item>
      <Descriptions.Item label="附单据数">{row.attachmentCount ?? row.attachments?.length ?? 1}</Descriptions.Item>
      <Descriptions.Item label="制单">{row.preparer || '财务核算'}</Descriptions.Item>
      <Descriptions.Item label="审核">{row.reviewer || row.ukeyReviewer || row.ukey || '（待终审）'}</Descriptions.Item>
    </Descriptions>

    <section className="voucher-detail-section">
      <div className="voucher-detail-section-title">付款返回信息（凭证生成依据）</div>
      <Descriptions className="voucher-detail-descriptions" column={1} bordered size="small">
        <Descriptions.Item label="单据号码">{row.documentNo || '—'}　{voucherType(row)}</Descriptions.Item>
        <Descriptions.Item label="付款金额"><b className="voucher-detail-amount">{formatCnyAmount(row.amount ?? row.totalAmount ?? totals.debit)}</b></Descriptions.Item>
        <Descriptions.Item label="收款方">{row.payeeName || row.payee || '—'}</Descriptions.Item>
        <Descriptions.Item label="收款账号">{row.bankAccount || row.account || '—'}　{row.bankName || row.bank || ''}</Descriptions.Item>
        <Descriptions.Item label="付款渠道">{row.paymentChannel || row.channel || '—'}</Descriptions.Item>
        <Descriptions.Item label="银行流水号">{row.bankTransactionNo || row.tradeNo || '—'}</Descriptions.Item>
        <Descriptions.Item label="付款完成时间">{paymentTime}</Descriptions.Item>
        <Descriptions.Item label="UKey 复核人">{row.ukeyReviewer || row.ukey || '—'}</Descriptions.Item>
      </Descriptions>
    </section>

    <section className="voucher-detail-section">
      <div className="voucher-detail-section-title">凭证分录</div>
      {lines.length ? <>
        <Table className="voucher-entry-table" size="small" rowKey={(line, index) => line.id || String(index)} columns={detailColumns} dataSource={lines} pagination={false} scroll={{ x: 1062 }} />
        <div className="voucher-entry-total"><span>合计</span><b>借方 {formatCnyAmount(totals.debit)}</b><b>贷方 {formatCnyAmount(totals.credit)}</b></div>
      </> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无凭证分录" />}
      <div className="voucher-detail-note">
        借贷平衡：<b className={Math.abs(totals.debit - totals.credit) < 0.01 ? 'balanced' : 'unbalanced'}>
          {Math.abs(totals.debit - totals.credit) < 0.01 ? '平衡' : '差额 ' + formatCnyAmount(Math.abs(totals.debit - totals.credit))}
        </b>
        {row.pushTime && <span>　推送 U9 时间：{row.pushTime}</span>}
      </div>
    </section>
  </div>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
export function VoucherEntriesPreview({ row }) {
  const lines = linesOf(row);
  const columns = [
    { title: '摘要', dataIndex: 'summary', width: 171, render: (value, line) => value || line.description || row.summary || '—' },
    { title: '科目（U9 科目全称）', width: 207, render: (_, line) => line.subject || line.subjectName || line.accountName || '—' },
    { title: '科目编码', width: 99, render: (_, line) => line.subjectCode || line.accountCode || line.code || '—' },
    { title: '辅助核算编码', width: 162, render: (_, line) => line.auxiliaryAccounting || line.auxiliary || line.auxiliaryCode || '—' },
    { title: '现金流量名称', width: 207, render: (_, line) => line.cashFlowName || line.cashFlow || '—' },
    { title: '借方', align: 'right', width: 108, render: (_, line) => amountOf(line.debitAmount ?? line.debit) ? formatCnyAmount(line.debitAmount ?? line.debit) : '—' },
    { title: '贷方', align: 'right', width: 108, render: (_, line) => amountOf(line.creditAmount ?? line.credit) ? formatCnyAmount(line.creditAmount ?? line.credit) : '—' },
  ];

  return <section className="voucher-detail-section">
    {lines.length ? <Table className="voucher-entry-table" size="small" rowKey={(line, index) => line.id || String(index)}
      columns={columns} dataSource={lines} pagination={false} scroll={{ x: 1062 }} />
      : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无凭证分录" />}
  </section>;
}

export default function Vouchers() {
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [loading, setLoading] = useState(true);
  const [draftFilters, setDraftFilters] = useState(EMPTY_FILTERS);
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [detailRow, setDetailRow] = useState(null);
  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [busyId, setBusyId] = useState('');
  const detailRequestId = useRef(0);

  /** 读取或请求数据；无输入参数。 */
  const load = async (pageNum = page.pageNum, pageSize = page.pageSize) => {
    setLoading(true);
    try {
      const result = await api.listFinanceVouchers({ pageNum, pageSize });
      setRows(result?.records || []);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
    } catch (failure) {
      setRows([]);
      reportRequestError(failure, '凭证列表加载失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const types = useMemo(() => [...new Set(rows.map(voucherType).filter((value) => value !== '—'))], [rows]);
  const departments = useMemo(() => [...new Set(rows.map(departmentOf).filter((value) => value !== '—'))], [rows]);
  const filteredRows = rows.filter((row) => {
    if (filters.type && voucherType(row) !== filters.type) return false;
    if (filters.department && departmentOf(row) !== filters.department) return false;
    if (filters.status && statusOf(row) !== filters.status) return false;
    if (filters.summary && !String(row.summary || row.title || '').toLowerCase().includes(filters.summary.trim().toLowerCase())) return false;
    return true;
  });

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openVoucher = async (row) => {
    setDetailRow(row);
    setDetailData(row);
    setDetailLoading(false);
    const documentType = row.documentType || row.sourceDocumentType;
    const documentId = row.documentId || row.sourceDocumentId;
    if (!documentType || !documentId) return;
    const requestId = ++detailRequestId.current;
    setDetailLoading(true);
    try {
      const preview = await api.getVoucherPreview(documentType, documentId);
      if (requestId === detailRequestId.current && preview) setDetailData({ ...row, ...(preview.voucher || preview) });
    } catch (_) {
      // The list response includes a usable demo/detail payload; keep it visible if preview is unavailable.
    } finally {
      if (requestId === detailRequestId.current) setDetailLoading(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const closeVoucher = () => {
    detailRequestId.current += 1;
    setDetailRow(null);
    setDetailData(null);
    setDetailLoading(false);
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const pushVoucher = async (row) => {
    const id = row.id ?? row.documentNo;
    setBusyId(String(id));
    try {
      await api.pushFinanceVoucher(id);
      message.success('凭证已推送至 U9');
      await load();
    } catch (failure) {
      reportRequestError(failure, '凭证推送失败');
    } finally {
      setBusyId('');
    }
  };

  const columns = [
    { title: '业务类型', dataIndex: 'documentTypeName', width: 171, render: (_, row) => voucherType(row) },
    { title: '摘要', dataIndex: 'summary', width: 216, render: (value, row) => value || row.title || '—' },
    { title: '部门', width: 144, render: (_, row) => departmentOf(row) },
    { title: '借方合计', align: 'right', width: 126, render: (_, row) => <b>{formatCnyAmount(totalsOf(row).debit)}</b> },
    { title: '贷方合计', align: 'right', width: 126, render: (_, row) => <b>{formatCnyAmount(totalsOf(row).credit)}</b> },
    { title: '付款返回信息', width: 279, render: (_, row) => <div className="voucher-payment-cell">
      <span>{row.paymentCompletedAt || row.payTime || row.paymentTime || '—'}　·　{row.paymentChannel || row.channel || '—'}</span>
      <small>{row.bankName || row.bank || '—'}　流水号 {row.bankTransactionNo || row.tradeNo || '—'}</small>
    </div> },
    { title: '状态', width: 99, render: (_, row) => <StatusTag value={statusOf(row)} /> },
    { title: '操作', key: 'action', width: 135, render: (_, row) => <Space className="table-actions voucher-row-actions" size={10}>
      <Button type="link" onClick={() => openVoucher(row)}>查看凭证</Button>
      {statusOf(row) !== '已推送' && <Button type="link" loading={busyId === String(row.id ?? row.documentNo)} onClick={() => pushVoucher(row)}>推送U9</Button>}
    </Space> },
  ];

  return <>
    <div className="page-heading voucher-page-heading"><div><Typography.Title level={3}>凭证推送</Typography.Title></div></div>

    <Card className="voucher-filter-card" bordered={false}>
      <div className="voucher-filter-grid">
        <label>业务类型<Select value={draftFilters.type || undefined} placeholder="请选择业务类型" allowClear onChange={(value) => setDraftFilters((current) => ({ ...current, type: value || '' }))}>
          {types.map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>
        <label>摘要<Input value={draftFilters.summary} placeholder="请输入摘要" allowClear onChange={(event) => setDraftFilters((current) => ({ ...current, summary: event.target.value }))} onPressEnter={() => setFilters({ ...draftFilters })} /></label>
        <label>部门<Select value={draftFilters.department || undefined} placeholder="请选择部门" allowClear onChange={(value) => setDraftFilters((current) => ({ ...current, department: value || '' }))}>
          {departments.map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>
        <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
          onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
        <Space className="voucher-filter-actions">
          <Button type="primary" onClick={() => setFilters({ ...draftFilters })}>查询</Button>
          <Button onClick={() => { setDraftFilters(EMPTY_FILTERS); setFilters(EMPTY_FILTERS); }}>重置</Button>
        </Space>
        {showMoreFilters && <label>推送状态<Select value={draftFilters.status || undefined} placeholder="请选择推送状态" allowClear onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>
          {['已生成', '已推送', '推送失败'].map((value) => <Option key={value} value={value}>{value}</Option>)}
        </Select></label>}
      </div>
    </Card>


    <Card className="voucher-list-card" bordered={false} bodyStyle={{ padding: 0 }}>
      <div className="voucher-list-heading"><b>凭证列表</b></div>
      <Table className="voucher-list-table" loading={loading} rowKey={(row) => row.id ?? row.documentNo}
        columns={columns} dataSource={filteredRows} scroll={{ x: 1296 }} pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize) }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无符合条件的凭证" /> }} />
    </Card>

    <Modal className="voucher-detail-modal" visible={!!detailRow} title="记账凭证" width="min(1060px, 94vw)"
      onCancel={closeVoucher} footer={<Button onClick={closeVoucher}>关闭</Button>} destroyOnClose
      bodyStyle={{ maxHeight: 'calc(88vh - 100px)', overflowY: 'auto' }}>
      <Spin spinning={detailLoading}>{detailData && <VoucherDetail row={detailData} />}</Spin>
    </Modal>
  </>;
}
