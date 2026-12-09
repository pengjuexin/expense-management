/** 财务凭证管理页面。 */
import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Button, Card, Descriptions, Empty, Input, InputNumber, Modal, Select, Space, Spin, Table, Tag, Typography, message } from 'antd';
import { DeleteOutlined, DownOutlined, PlusOutlined, UpOutlined } from '@ant-design/icons';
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

function subjectDisplayNameOf(line) {
  const value = line.accountingSubjectDisplayName || line['凭证分录集合.会计科目显示名称'] || line['会计科目显示名称'] || line.subjectDisplayName ||
    line.accountingSubject?.displayName || line.subject || line.subjectName || line.accountName || '—';
  return String(value).replace(/\|/g, '｜');
}

function accountingCodeOf(line) {
  return line.accountingCode || line['凭证分录集合.科目.编码'] || line['科目.编码'] || line.accountCombinationCode ||
    line.u9AccountCode || line.account?.code || line.subjectCode || line.accountCode || line.code || '';
}

function cashFlowNameOf(line) {
  return line.cashFlowName || line['凭证分录集合.现金流量名称'] || line.cashFlow || '';
}

function normalizeVoucherDetail(row) {
  return {
    ...row,
    lines: linesOf(row).map((line, index) => ({
      ...line,
      id: line.id || line.lineId || 'voucher-line-' + index,
      debitAmount: line.debitAmount ?? line.debit,
      creditAmount: line.creditAmount ?? line.credit,
    })),
    wireFeeConfirmed: row.wireFeeConfirmed === true,
  };
}

function hasWireFeePair(row) {
  const pairs = new Map();
  linesOf(row).forEach((line) => {
    if (!line.wireFeePairId) return;
    const pair = pairs.get(line.wireFeePairId) || [];
    pair.push(line);
    pairs.set(line.wireFeePairId, pair);
  });
  const entries = [...pairs.values()];
  return entries.length > 0 && entries.every((pair) => {
    if (pair.length !== 2) return false;
    const debit = pair.find((line) => line.wireFeeSide === 'debit');
    const credit = pair.find((line) => line.wireFeeSide === 'credit');
    return debit && credit && Math.abs(amountOf(debit.debitAmount) - amountOf(credit.creditAmount)) < 0.005;
  });
}

function hasWireFeeLines(row) {
  return linesOf(row).some((line) => line.wireFee === true || Boolean(line.wireFeePairId));
}

function isBankAccountLine(line) {
  const name = subjectDisplayNameOf(line);
  const code = accountingCodeOf(line);
  return /银行存款/.test(name) || /^1002(?:\d|\||$)/.test(code);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function totalsOf(row) {
  const lines = linesOf(row);
  const debit = lines.reduce((sum, line) => sum + amountOf(line.debitAmount ?? line.debit), 0);
  const credit = lines.reduce((sum, line) => sum + amountOf(line.creditAmount ?? line.credit), 0);
  const hasLineAmounts = lines.some((line) => line.debitAmount != null || line.debit != null || line.creditAmount != null || line.credit != null);
  return {
    debit: hasLineAmounts ? debit : row.debitTotal != null ? amountOf(row.debitTotal) : row.debitAmount != null ? amountOf(row.debitAmount) : amountOf(row.amount ?? row.totalAmount),
    credit: hasLineAmounts ? credit : row.creditTotal != null ? amountOf(row.creditTotal) : row.creditAmount != null ? amountOf(row.creditAmount) : amountOf(row.amount ?? row.totalAmount),
  };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ value }。 */
function StatusTag({ value }) {
  const color = value === '已推送' ? 'green' : value === '推送失败' ? 'red' : 'orange';
  return <Tag color={color} className="voucher-status-tag">{value}</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
export function VoucherDetail({ row, editable = false, onChange, onAddWireFee, onRemoveWireFee }) {
  const lines = linesOf(row);
  const totals = totalsOf(row);
  const voucherNo = row.voucherNo || row.internalVoucherNo || '—';
  const changeWireFeeAmount = (line, field, value) => {
    const pairId = line.wireFeePairId;
    const linkedField = field === 'debitAmount' ? 'creditAmount' : 'debitAmount';
    const amountAlias = field === 'debitAmount' ? 'debit' : 'credit';
    const linkedAlias = linkedField === 'debitAmount' ? 'debit' : 'credit';
    const nextLines = lines.map((candidate) => {
      if (candidate.wireFeePairId !== pairId) return candidate;
      return candidate.id === line.id
        ? { ...candidate, [field]: value, [amountAlias]: value }
        : { ...candidate, [linkedField]: value, [linkedAlias]: value };
    });
    onChange?.({ ...row, lines: nextLines, wireFeeConfirmed: false });
  };
  const amountColumn = (field, fallback, side) => ({
    title: field === 'debitAmount' ? '借方金额' : '贷方金额',
    align: 'right',
    width: 128,
    render: (_, line) => {
      const canEdit = editable && line.wireFeePairId && line.wireFeeSide === side;
      if (canEdit) {
        return <InputNumber min={0} precision={2} step={0.01} value={line[field]}
          onChange={(value) => changeWireFeeAmount(line, field, value)} style={{ width: 112 }} />;
      }
      const value = line[field] ?? line[fallback];
      return amountOf(value) ? formatCnyAmount(value) : '—';
    },
  });
  const detailColumns = [
    { title: '摘要', dataIndex: 'summary', width: 190, render: (value, line) => <div className="voucher-summary-cell">
      <span>{value || line.description || row.summary || '—'}</span>
    </div> },
    { title: '会计科目', width: 300, render: (_, line) => subjectDisplayNameOf(line) },
    amountColumn('debitAmount', 'debit', 'debit'),
    amountColumn('creditAmount', 'credit', 'credit'),
    { title: '会计编码', width: 235, render: (_, line) => accountingCodeOf(line) || '—' },
    { title: '现金流名称', width: 230, render: (_, line) => cashFlowNameOf(line) || '—' },
  ];
  return <div className="voucher-detail-content">
    <Descriptions className="voucher-detail-descriptions" column={2} bordered size="small">
      <Descriptions.Item label="记账期间">{row.accountingPeriod || row.voucherDate?.slice(0, 7) || '—'}</Descriptions.Item>
      <Descriptions.Item label="凭证来源方式">{row.voucherSource || row.sourceMethod || '外部凭证'}</Descriptions.Item>
      <Descriptions.Item label="凭证编号">{row.externalVoucherNo || '对方系统生成（不传）'}</Descriptions.Item>
      <Descriptions.Item label="制单日期">{row.preparedAt || row.voucherDate || row.createdAt?.slice(0, 10) || '—'}</Descriptions.Item>
      <Descriptions.Item label="系统内部编号">{voucherNo}</Descriptions.Item>
      <Descriptions.Item label="附单据数">{row.attachmentCount ?? row.attachments?.length ?? 1}</Descriptions.Item>
      <Descriptions.Item label="制单">{row.preparer || '财务核算'}</Descriptions.Item>
      <Descriptions.Item label="审核">{row.reviewer || row.auditUser || '（待终审）'}</Descriptions.Item>
    </Descriptions>

    <section className="voucher-detail-section">
      <div className="voucher-detail-section-title">凭证分录</div>
      {lines.length ? <>
        <Table className="voucher-entry-table" size="small" rowKey={(line, index) => line.id || String(index)} columns={detailColumns} dataSource={lines} pagination={false} scroll={{ x: 1211 }} />
        <div className="voucher-entry-total"><span>合计</span><b>借方 {formatCnyAmount(totals.debit)}</b><b>贷方 {formatCnyAmount(totals.credit)}</b></div>
      </> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无凭证分录" />}
      {editable && <Space className="voucher-wire-fee-actions" size={8}>
        <Button className="voucher-add-wire-fee" type="dashed" icon={<PlusOutlined />} disabled={hasWireFeeLines(row)} onClick={onAddWireFee}>添加电汇手续费</Button>
        <Button className="voucher-add-wire-fee voucher-remove-wire-fee" type="dashed" icon={<DeleteOutlined />} disabled={!hasWireFeeLines(row)} onClick={onRemoveWireFee}>删除电汇手续费</Button>
      </Space>}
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
  const totals = totalsOf(row);
  const columns = [
    { title: '摘要', dataIndex: 'summary', width: 190, render: (value, line) => value || line.description || row.summary || '—' },
    { title: '会计科目', width: 300, render: (_, line) => subjectDisplayNameOf(line) },
    { title: '借方金额', align: 'right', width: 128, render: (_, line) => {
      const value = line.debitAmount ?? line.debit;
      return amountOf(value) ? formatCnyAmount(value) : '—';
    } },
    { title: '贷方金额', align: 'right', width: 128, render: (_, line) => {
      const value = line.creditAmount ?? line.credit;
      return amountOf(value) ? formatCnyAmount(value) : '—';
    } },
    { title: '会计编码', width: 235, render: (_, line) => accountingCodeOf(line) || '—' },
    { title: '现金流名称', width: 230, render: (_, line) => cashFlowNameOf(line) || '—' },
  ];

  return <section className="voucher-detail-section">
    {lines.length ? <Table className="voucher-entry-table" size="small" rowKey={(line, index) => line.id || String(index)}
      columns={columns} dataSource={lines} pagination={false} scroll={{ x: 1211 }} />
      : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无凭证分录" />}
    {lines.length > 0 && <div className="voucher-entry-total"><span>合计</span><b>借方 {formatCnyAmount(totals.debit)}</b><b>贷方 {formatCnyAmount(totals.credit)}</b></div>}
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
  const [savingVoucher, setSavingVoucher] = useState(false);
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
    setDetailData(normalizeVoucherDetail(row));
    setDetailLoading(false);
    const documentType = row.documentType || row.sourceDocumentType;
    const documentId = row.documentId || row.sourceDocumentId;
    if (!documentType || !documentId) return;
    const requestId = ++detailRequestId.current;
    setDetailLoading(true);
    try {
      const preview = await api.getVoucherPreview(documentType, documentId);
      if (requestId === detailRequestId.current && preview) {
        setDetailData(normalizeVoucherDetail({ ...row, ...(preview.voucher || preview) }));
      }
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
    setSavingVoucher(false);
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const pushVoucherNow = async (row, allowWithoutWireFee = false) => {
    const id = row.id ?? row.documentNo;
    setBusyId(String(id));
    try {
      await api.pushFinanceVoucher(id, allowWithoutWireFee);
      message.success('凭证已推送至 U9');
      await load();
    } catch (failure) {
      reportRequestError(failure, '凭证推送失败');
    } finally {
      setBusyId('');
    }
  };

  const pushVoucher = (row) => {
    if (row.wireFeeConfirmed === true) return pushVoucherNow(row);
    Modal.confirm({
      title: '电汇手续费尚未确认',
      content: '可返回查看凭证后添加电汇手续费，或跳过手续费直接推送 U9。',
      okText: '跳过并直接推送',
      cancelText: '返回',
      onOk: () => pushVoucherNow(row, true),
    });
  };

  const addWireFee = () => {
    if (!detailData) return;
    const existingLines = linesOf(detailData);
    const bankLine = existingLines.find((line) => !line.wireFeePairId && isBankAccountLine(line));
    if (!bankLine) {
      message.warning('凭证中没有银行存款分录，无法沿用银行账户添加电汇手续费');
      return;
    }
    const bankCode = accountingCodeOf(bankLine);
    if (!bankCode) {
      message.warning('银行存款分录缺少会计编码，无法添加电汇手续费');
      return;
    }
    const pairId = window.crypto?.randomUUID?.() || 'wire-fee-' + Date.now() + '-' + Math.random().toString(36).slice(2, 7);
    const debitCode = '660303|0|0|0103|0|0|0|0';
    const debitName = '财务费用┆金融机构手续费｜行政管理部┆财务部';
    const nextLines = [
      ...existingLines,
      {
        id: pairId + '-debit', summary: '电汇手续费', subject: debitName,
        subjectName: debitName, accountingSubjectDisplayName: debitName,
        subjectCode: debitCode, accountingCode: debitCode,
        debitAmount: 0, creditAmount: 0, debit: 0, credit: 0, cashFlowName: '',
        wireFee: true, wireFeePairId: pairId, wireFeeSide: 'debit',
      },
      {
        ...bankLine,
        id: pairId + '-credit', summary: '电汇手续费',
        subject: subjectDisplayNameOf(bankLine), subjectName: subjectDisplayNameOf(bankLine),
        accountingSubjectDisplayName: subjectDisplayNameOf(bankLine),
        subjectCode: bankCode, accountingCode: bankCode,
        debitAmount: 0, creditAmount: 0, debit: 0, credit: 0, amount: 0,
        cashFlowName: cashFlowNameOf(bankLine) || '支付其他与经营活动有关的现金',
        wireFee: true, wireFeePairId: pairId, wireFeeSide: 'credit',
      },
    ];
    setDetailData({ ...detailData, lines: nextLines, wireFeeConfirmed: false });
  };

  const removeWireFee = () => {
    if (!detailData || !hasWireFeeLines(detailData)) return;
    setDetailData({
      ...detailData,
      lines: linesOf(detailData).filter((line) => line.wireFee !== true && !line.wireFeePairId),
      wireFeeConfirmed: false,
    });
  };

  const confirmVoucher = async () => {
    if (!detailData || savingVoucher) return;
    if (hasWireFeeLines(detailData) && !hasWireFeePair(detailData)) {
      message.warning('电汇手续费分录不完整或借贷金额不一致，请修正后再确认保存');
      return;
    }
    const id = detailData.id ?? detailRow?.id ?? detailData.documentNo;
    if (!id) {
      message.error('凭证缺少唯一标识，无法保存');
      return;
    }
    const payload = { ...detailData, wireFeeConfirmed: true };
    setSavingVoucher(true);
    try {
      await api.saveFinanceVoucher(id, payload);
      closeVoucher();
      message.success('凭证已确认并保存');
      await load();
    } catch (failure) {
      reportRequestError(failure, '凭证确认保存失败');
    } finally {
      setSavingVoucher(false);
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
      onCancel={closeVoucher} closable={!savingVoucher} keyboard={!savingVoucher} maskClosable={!savingVoucher} footer={[
        <Button key="close" disabled={savingVoucher} onClick={closeVoucher}>关闭</Button>,
        detailData && statusOf(detailData) !== '已推送' && <Button key="confirm" type="primary" loading={savingVoucher} disabled={detailLoading} onClick={confirmVoucher}>确认</Button>,
      ]} destroyOnClose
      bodyStyle={{ maxHeight: 'calc(88vh - 100px)', overflowY: 'auto' }}>
      <Spin spinning={detailLoading}>{detailData && <VoucherDetail row={detailData}
        editable={!savingVoucher && !detailLoading && statusOf(detailData) !== '已推送'} onChange={setDetailData}
        onAddWireFee={addWireFee} onRemoveWireFee={removeWireFee} />}</Spin>
    </Modal>
  </>;
}
