/** 租赁管理页面。 */
import React, { useEffect, useRef, useState } from 'react';
import {
  Alert, Button, Card, Descriptions, Input, InputNumber, Modal, Pagination, Select, Space, Spin, Table, Tag, Typography, message,
} from 'antd';
import { BellOutlined, DownloadOutlined, DownOutlined, UpOutlined } from '@ant-design/icons';
import moment from 'moment';
import ApplicationFlow from '../components/ApplicationFlow';
import DateField from '../components/DateField';
import { api, reportRequestError } from '../services/api';
import { formatCnyAmount, formatPreapprovalDescription } from '../formatters';
import { downloadExcel } from '../services/spreadsheets';

const { Option } = Select;
function leasePreapprovalDescription(row) {
  return formatPreapprovalDescription({ ...row, summary: row.preapprovalSummary, documentTypeName: '租房事项审批' });
}

const EMPTY_LEASE_FILTERS = { store: '', lessor: '', status: '', range: '', invoice: '', contractNo: '' };
const STATUS_OPTIONS = ['执行中', '已到期', '已结清'];
const RANGE_OPTIONS = [
  { value: '7', label: '7天内到期' },
  { value: '30', label: '30天内到期' },
  { value: '90', label: '90天内到期' },
];

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function numberOf(value) {
  const result = Number(String(value ?? '').replace(/,/g, ''));
  return Number.isFinite(result) ? result : 0;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：startDate、endDate。 */
function termMonths(startDate, endDate) {
  if (!startDate || !endDate) return 0;
  const start = moment(startDate, 'YYYY-MM-DD', true);
  const end = moment(endDate, 'YYYY-MM-DD', true);
  if (!start.isValid() || !end.isValid()) return 0;
  return Math.max(1, (end.year() - start.year()) * 12 + end.month() - start.month() + 1);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：months。 */
function termText(months) {
  if (!months) return '—';
  return months % 12 === 0 ? months / 12 + '年' : months + '个月';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function daysRemaining(row) {
  if (typeof row.daysRemaining === 'number' && Number.isFinite(row.daysRemaining)) return row.daysRemaining;
  const end = moment(row.endDate, 'YYYY-MM-DD', true).startOf('day');
  return end.isValid() ? end.diff(moment().startOf('day'), 'days') : null;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function statusOf(row) {
  if (row.contractStatus === '已结清') return '已结清';
  const days = daysRemaining(row);
  if (days === null) return '待补充租期';
  if (days < 0) return '已到期';
  if (days <= 7) return '7天内到期';
  if (days <= 30) return '30天内到期';
  return '执行中';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：status。 */
/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
function StatusTag({ row }) {
  const status = statusOf(row);
  const color = status === '已结清' || status === '已到期' ? 'default'
    : status === '7天内到期' ? 'red' : status === '30天内到期' ? 'orange' : 'blue';
  return <Tag color={color} className="lease-status-tag">{status}</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ value }。 */
function InvoiceTag({ value }) {
  const color = value === '是' ? 'green' : value === '部分回票' ? 'blue' : 'orange';
  return <Tag color={color} className="lease-invoice-tag">{value || '否'}</Tag>;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function dateRange(row) {
  return (row.startDate || '—') + ' ~ ' + (row.endDate || '—');
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function leaseTotal(row) {
  return numberOf(row.monthlyRent) * termMonths(row.startDate, row.endDate);
}

/** 实现此模块的界面或数据处理逻辑；无输入参数。 */
function historyColumns() {
  return [
    { title: '合同编号', dataIndex: 'contractNo', width: 135 },
    { title: '起止期限', width: 207, render: (_, row) => dateRange(row) },
    { title: '面积', dataIndex: 'area', width: 81, render: (value) => value ? value + ' m²' : '—' },
    { title: '月租金', dataIndex: 'monthlyRent', width: 108, render: formatCnyAmount },
    { title: '押金', dataIndex: 'deposit', width: 108, render: formatCnyAmount },
    { title: '每平方价格', dataIndex: 'unitRent', width: 117, render: (value) => value ? formatCnyAmount(value) + '/m²' : '—' },
    { title: '月物业费', dataIndex: 'propertyFee', width: 108, render: (value) => numberOf(value) ? formatCnyAmount(value) : '—' },
    { title: '付款方式', dataIndex: 'paymentMethod', width: 90 },
    { title: '状态', dataIndex: 'status', width: 81, render: (value) => <Tag>{value || '已结清'}</Tag> },
  ];
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function renewalMonths(value) {
  if (value === '半年') return 6;
  if (value === '一年') return 12;
  if (value === '两年') return 24;
  if (value === '三年') return 36;
  const years = String(value || '').match(/^(\d+)\s*年$/);
  if (years) return Number(years[1]) * 12;
  const months = String(value || '').match(/^(\d+)\s*个月$/);
  return months ? Number(months[1]) : 12;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：startDate、term。 */
function renewalEndDate(startDate, term) {
  if (!startDate) return '';
  return moment(startDate).add(renewalMonths(term), 'months').subtract(1, 'day').format('YYYY-MM-DD');
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function defaultRenewalPayload(row) {
  const contractYears = '一年';
  const renewalStartDate = moment(row.endDate, 'YYYY-MM-DD', true).add(1, 'day');
  return { renewal: {
    address: row.address,
    area: numberOf(row.area),
    contractYears,
    termMonths: renewalMonths(contractYears),
    monthlyRent: numberOf(row.monthlyRent),
    deposit: numberOf(row.deposit),
    unitRent: numberOf(row.unitRent),
    rentIncrease: row.rentIncrease || '不递增',
    monthlyPropertyFee: numberOf(row.propertyFee),
    renewalStartDate: renewalStartDate.format('YYYY-MM-DD'),
    renewalEndDate: renewalEndDate(renewalStartDate, contractYears),
    contractSignDate: moment().format('YYYY-MM-DD'),
    paymentMethod: row.paymentMethod,
    meterPower: row.meterPower,
    rentNature: row.rentNature || '房东直租',
    rentInvoice: row.rentInvoice || '有',
    rentDepartment: row.department,
    negotiator: row.negotiator,
    departmentManager: row.departmentManager,
    reason: '为 ' + row.storeName + ' 办理合同续租，原合同编号：' + row.contractNo,
  } };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function renewalInitialValues(row) {
  return {
    address: row.address,
    area: numberOf(row.area),
    contractYears: termText(termMonths(row.startDate, row.endDate)),
    monthlyRent: numberOf(row.monthlyRent),
    deposit: numberOf(row.deposit),
    unitRent: numberOf(row.unitRent),
    rentIncrease: row.rentIncrease || '不递增',
    monthlyPropertyFee: numberOf(row.propertyFee),
    renewalStartDate: moment(),
    contractSignDate: moment(),
    paymentMethod: row.paymentMethod,
    meterPower: row.meterPower,
    rentNature: row.rentNature,
    rentInvoice: row.rentInvoice,
    rentDepartment: row.department,
    negotiator: row.negotiator,
    departmentManager: row.departmentManager,
    remark: row.remark,
    reason: '为 ' + row.storeName + ' 办理合同续租，原合同编号：' + row.contractNo,
  };
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ field、value、onChange、disabled。 */
function RenewalControl({ field, value, onChange, disabled = false }) {
  const placeholder = '请选择' + field.label;
  if (field.key === 'contractYears') {
    const options = [...new Set([...(field.options || []), '半年', '一年', '两年', '三年'])];
    return <Select value={value} onChange={onChange} disabled={disabled} placeholder={placeholder} options={options.map((option) => ({ value: option, label: option }))} style={{ width: '100%' }} />;
  }
  if (field.key === 'paymentMethod') {
    return <Select value={value} onChange={onChange} disabled={disabled} placeholder={placeholder} options={['年付', '半年付', '季付', '月付'].map((option) => ({ value: option, label: option }))} style={{ width: '100%' }} />;
  }
  if (field.key === 'rentNature') {
    return <Select value={value} onChange={onChange} disabled={disabled} placeholder={placeholder} options={['房东直租', '转租', '中介直租'].map((option) => ({ value: option, label: option }))} style={{ width: '100%' }} />;
  }
  if (field.key === 'rentInvoice') {
    return <Select value={value} onChange={onChange} disabled={disabled} placeholder={placeholder} options={['有', '无', '我方税务代开'].map((option) => ({ value: option, label: option }))} style={{ width: '100%' }} />;
  }
  if (field.type === 'date') return <DateField value={value || null} onChange={onChange} disabled={disabled} placeholder={placeholder} style={{ width: '100%' }} />;
  if (field.type === 'amount') return <InputNumber value={value} onChange={onChange} disabled={disabled} min={0} precision={2} placeholder={'请输入' + field.label} style={{ width: '100%' }} />;
  if (field.type === 'number') return <InputNumber value={value} onChange={onChange} disabled={disabled} min={0} precision={2} placeholder={'请输入' + field.label} style={{ width: '100%' }} />;
  return <Input value={value} onChange={(event) => onChange(event.target.value)} disabled={disabled} maxLength={500} placeholder={'请输入' + field.label} style={{ width: '100%' }} />;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ row }。 */
function LeaseDetail({ row }) {
  if (!row) return null;
  const months = termMonths(row.startDate, row.endDate);
  const total = leaseTotal(row);
  const paid = numberOf(row.paidAmount);
  const prepayments = row.prepayments || [];
  const history = row.historyContracts || [];
  const prepaymentColumns = [
    { title: '预付款单号', dataIndex: 'documentNo', width: 144 },
    { title: '摘要', dataIndex: 'summary', width: 225 },
    { title: '金额', dataIndex: 'amount', width: 117, render: formatCnyAmount },
    { title: '票种 / 税率', width: 180, render: (_, item) => (item.invoiceMethod || '—') + ' / ' + (item.taxRate || '—') },
    { title: '付款日期', dataIndex: 'date', width: 117 },
    { title: '状态', dataIndex: 'status', width: 90, render: (value) => <Tag color={value === '已核销' ? 'green' : 'blue'}>{value || '已付款'}</Tag> },
  ];
  const basicItems = [
    ['所属门店', row.storeName], ['出租方', row.lessor], ['租赁地址', row.address], ['合同编号', row.contractNo],
    ['租赁日期', dateRange(row)], ['合同年限', termText(months)], ['责任部门', row.department],
    ['经办人 / 审批人', (row.negotiator || '—') + ' / ' + (row.departmentManager || '—')],
    ['签约日期', row.signDate], ['执行状态', <StatusTag row={row} />],
  ];
  const rentalItems = [
    ['面积', row.area ? row.area + ' m²' : '—'], ['每平方价格', row.unitRent ? formatCnyAmount(row.unitRent) + '/m²' : '—'],
    ['月租金', formatCnyAmount(row.monthlyRent)], ['本期租金', formatCnyAmount(numberOf(row.monthlyRent) * 12)],
    ['本期物业费', numberOf(row.propertyFee) ? formatCnyAmount(row.propertyFee) : '—'], ['押金', formatCnyAmount(row.deposit)],
    ['付款方式', row.paymentMethod], ['电表功率', row.meterPower], ['租赁性质', row.rentNature], ['租金有无发票', row.rentInvoice],
  ];
  const invoiceItems = [
    ['发票所属月份', row.invoicePeriod], ['开票单位', row.invoiceUnit], ['应开发票张数', (row.expectedInvoiceCount || 0) + ' 张'],
    ['是否回票', <InvoiceTag value={row.invoiceReturnStatus} />], ['开票方式', row.invoiceMethod], ['税率', row.taxRate], ['开票方', row.invoiceIssuer],
  ];
  /** 转换或呈现数据；关键参数：items。 */
  const renderDescriptions = (items) => <Descriptions bordered size="small" column={2} className="lease-detail-descriptions">
    {items.map(([label, value]) => <Descriptions.Item label={label} key={label}>{value || '—'}</Descriptions.Item>)}
  </Descriptions>;

  return <div className="lease-detail-content">
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">当前合同 · 基本信息</div>
      {renderDescriptions(basicItems)}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">当前合同 · 租赁条件与月度分摊</div>
      {renderDescriptions(rentalItems)}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">当前合同 · 付款情况</div>
      {renderDescriptions([
        ['应付租金总额', formatCnyAmount(total) + '（' + months + ' 期 × ' + formatCnyAmount(row.monthlyRent) + '）'],
        ['已付款情况', '已付 ' + formatCnyAmount(paid) + (total ? ' · 占应付 ' + Math.round(paid / total * 100) + '%' : '')],
        ['未付款情况', paid < total ? formatCnyAmount(total - paid) : '已结清'], ['备注', row.remark],
      ])}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">发票 / 回票信息</div>
      {renderDescriptions(invoiceItems)}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">历史合同（当前合同前期情况）</div>
      {history.length ? <Table className="lease-detail-table" size="small" rowKey="contractNo" columns={historyColumns()} dataSource={history} pagination={false} scroll={{ x: 945 }} />
        : <div className="lease-detail-empty">首期租赁合同，无前期合同记录。</div>}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">立项租赁信息（事前审批填报）</div>
      <div className="lease-detail-source">来源：{leasePreapprovalDescription(row)}</div>
      {renderDescriptions([
        ['出租方名称', row.lessor], ['合同编号', row.contractNo], ['地址', row.address], ['面积', row.area ? row.area + ' m²' : '—'],
        ['合同年限', termText(months)], ['月租金（元）', formatCnyAmount(row.monthlyRent)], ['押金（元）', formatCnyAmount(row.deposit)],
        ['约定发票类型', row.invoiceMethod], ['约定税率', row.taxRate], ['租金有无发票', row.rentInvoice],
      ])}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">预付款信息</div>
      {prepayments.length ? <Table className="lease-detail-table" size="small" rowKey="documentNo" columns={prepaymentColumns} dataSource={prepayments} pagination={false} scroll={{ x: 855 }} />
        : <div className="lease-detail-empty">该项目暂无预付/待核销的预付款单。</div>}
    </section>
    <section className="lease-detail-section">
      <div className="lease-detail-section-title">关联单证（全量信息）</div>
      {renderDescriptions([
        ['关联事前审批单', leasePreapprovalDescription(row)],
        ['关联预付款单', prepayments.map((item) => item.documentNo).join('、') || '—'],
        ['关联结算报销单', row.settlementDocumentNo || '—'],
        ['续租申请单', (row.renewals || []).map((item) => item.documentNo).join('、') || '—'],
        ['回票申请单', (row.invoiceProcesses || []).map((item) => item.documentNo).join('、') || '—'],
        ['发票附件', (row.files || []).length ? (row.files || []).map((file) => <Tag key={file}>{file}</Tag>) : '—'],
      ])}
    </section>
  </div>;
}

export default function Leases() {
  const flowRef = useRef(null);
  const [rows, setRows] = useState([]);
  const [page, setPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [reminderRows, setReminderRows] = useState([]);
  const [reminderPage, setReminderPage] = useState({ pageNum: 1, pageSize: 10, total: 0 });
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [flowOpen, setFlowOpen] = useState(false);
  const [draftFilters, setDraftFilters] = useState(EMPTY_LEASE_FILTERS);
  const [filters, setFilters] = useState(EMPTY_LEASE_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [detailRow, setDetailRow] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [renewRow, setRenewRow] = useState(null);
  const [invoiceRow, setInvoiceRow] = useState(null);
  const [selectedPrepaymentNo, setSelectedPrepaymentNo] = useState('');
  const [renewalBusy, setRenewalBusy] = useState(false);
  const [invoiceBusy, setInvoiceBusy] = useState(false);
  const [reminderOpen, setReminderOpen] = useState(false);
  const [batchRenewalBusy, setBatchRenewalBusy] = useState(false);
  const [renewalValues, setRenewalValues] = useState({});

  /** 读取或请求数据；无输入参数。 */
  const load = async (pageNum = page.pageNum, pageSize = page.pageSize, queryFilters = filters) => {
    setLoading(true);
    try {
      const result = await api.listLeases({ pageNum, pageSize, ...queryFilters });
      const loadedRows = result?.records || [];
      setRows(loadedRows);
      setPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
      return loadedRows;
    } catch (failure) {
      setRows([]);
      reportRequestError(failure, '无法加载租房记录');
      return [];
    } finally {
      setLoading(false);
    }
  };

  const loadReminders = async (pageNum = 1, pageSize = reminderPage.pageSize) => {
    try {
      const result = await api.listLeases({ pageNum, pageSize, range: '30' });
      setReminderRows(result?.records || []);
      setReminderPage({ pageNum: result?.pageNum || pageNum, pageSize: result?.pageSize || pageSize, total: result?.total || 0 });
      return result;
    } catch (failure) {
      setReminderRows([]);
      setReminderPage((current) => ({ ...current, total: 0 }));
      reportRequestError(failure, '租赁到期提醒加载失败');
      return null;
    }
  };

  useEffect(() => {
    let mounted = true;
    load();
    loadReminders(1, reminderPage.pageSize).then((result) => {
      if (mounted && (result?.total || 0) > 0) setReminderOpen(true);
    });
    return () => { mounted = false; };
  }, []);

  const filteredRows = rows;

  const openLeaseDetail = async (row) => {
    setDetailRow(row);
    setDetailLoading(true);
    try { setDetailRow(await api.getLease(row.id)); }
    catch (failure) { reportRequestError(failure, '租房详情加载失败'); }
    finally { setDetailLoading(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openRenewal = (row) => {
    if (row.contractStatus === '已结清') {
      message.info('该合同已结清，无需续租：' + row.storeName);
      return;
    }
    const initial = renewalInitialValues(row);
    setRenewalValues(initial);
    setRenewRow(row);
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const startInvoiceProcess = async (row) => {
    if (row.invoiceReturnStatus === '是') {
      message.info('该租房记录已完成回票：' + row.storeName + '（' + row.contractNo + '）');
      return;
    }
    let lease = row;
    try { lease = await api.getLease(row.id); }
    catch (failure) { reportRequestError(failure, '关联预付款加载失败'); return; }
    const prepayments = lease.prepayments || [];
    if (!prepayments.length) {
      message.warning('该租房记录暂无可关联的已审批预付款单');
      return;
    }
    const matched = prepayments.find((item) => item.documentNo === row.prepaymentDocumentNo) || prepayments[0];
    setSelectedPrepaymentNo(matched.documentNo);
    setInvoiceRow(lease);
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const finishRenewal = async () => {
    if (!renewRow) return;
    const values = renewalValues;
    if (!values.renewalStartDate) {
      message.error('请选择交接及租金起计日');
      return;
    }
    setRenewalBusy(true);
    try {
      const months = renewalMonths(values.contractYears);
      const startDate = values.renewalStartDate.format('YYYY-MM-DD');
      const endDate = renewalEndDate(values.renewalStartDate, values.contractYears);
      const renewal = {
        ...values,
        area: numberOf(values.area),
        monthlyRent: numberOf(values.monthlyRent),
        deposit: numberOf(values.deposit),
        unitRent: numberOf(values.unitRent),
        monthlyPropertyFee: numberOf(values.monthlyPropertyFee),
        contractYears: values.contractYears,
        termMonths: months,
        renewalStartDate: startDate,
        renewalEndDate: endDate,
        contractSignDate: values.contractSignDate?.format('YYYY-MM-DD') || '',
      };
      const document = await api.createLeaseRenewal(renewRow.id, { renewal });
      setRenewRow(null);
      await load();
      message.success('续租预付款草稿已创建：' + document.documentNo);
      flowRef.current?.openDocument(document, false);
    } catch (failure) {
      reportRequestError(failure, '发起续租失败');
    } finally {
      setRenewalBusy(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const finishInvoiceProcess = async () => {
    if (!invoiceRow || !selectedPrepaymentNo) return;
    setInvoiceBusy(true);
    try {
      const document = await api.createLeaseInvoiceProcess(invoiceRow.id, { prepaymentDocumentNo: selectedPrepaymentNo });
      setInvoiceRow(null);
      await load();
      message.success('回票申请单草稿已创建：' + document.documentNo);
      flowRef.current?.openDocument(document, false);
    } catch (failure) {
      reportRequestError(failure, '发起回票处理失败');
    } finally {
      setInvoiceBusy(false);
    }
  };

  const reminders = [...reminderRows].sort((left, right) => daysRemaining(left) - daysRemaining(right));

  const exportLeases = async () => {
    setExporting(true);
    try {
      const first = await api.listLeases({ pageNum: 1, pageSize: 100, ...filters });
      const allRows = [...(first?.records || [])];
      const pageCount = Math.ceil((first?.total || 0) / 100);
      if (pageCount > 1) {
        const pages = await Promise.all(Array.from({ length: pageCount - 1 }, (_, index) =>
          api.listLeases({ pageNum: index + 2, pageSize: 100, ...filters })));
        pages.forEach((result) => allRows.push(...(result?.records || [])));
      }
      downloadExcel('租房明细.xlsx', [
        ['所属门店', '租赁日期', '月租金', '本期租金', '本期物业费', '开票方式', '税率', '开票单位', '应开发票张数', '是否回票', '状态'],
        ...allRows.map((row) => [row.storeName, dateRange(row), numberOf(row.monthlyRent), numberOf(row.monthlyRent) * 12, numberOf(row.propertyFee) || '—', row.invoiceMethod, row.taxRate, row.invoiceUnit, row.expectedInvoiceCount, row.invoiceReturnStatus, statusOf(row)]),
      ]);
    } catch (failure) {
      reportRequestError(failure, '租房明细导出失败');
    } finally {
      setExporting(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const generateRenewalTodos = async () => {
    if (!reminderPage.total) {
      setReminderOpen(false);
      message.info('当前没有待生成续租待办的租赁记录');
      return;
    }
    setBatchRenewalBusy(true);
    try {
      const first = await api.listLeases({ pageNum: 1, pageSize: 100, range: '30' });
      const allRows = [...(first?.records || [])];
      const pageCount = Math.ceil((first?.total || 0) / 100);
      if (pageCount > 1) {
        const pages = await Promise.all(Array.from({ length: pageCount - 1 }, (_, index) =>
          api.listLeases({ pageNum: index + 2, pageSize: 100, range: '30' })));
        pages.forEach((result) => allRows.push(...(result?.records || [])));
      }
      const eligible = allRows.filter((row) => {
        const days = daysRemaining(row);
        return row.contractStatus !== '已结清' && days !== null && days >= 0 && days <= 30;
      });
      const results = await Promise.allSettled(eligible.map((row) => api.createLeaseRenewal(row.id, defaultRenewalPayload(row))));
      const createdCount = results.filter((result) => result.status === 'fulfilled').length;
      const failedCount = results.length - createdCount;
      setReminderOpen(false);
      if (createdCount) {
        await load();
        await loadReminders(1, reminderPage.pageSize);
        message.success('已生成 ' + createdCount + ' 条续租待办草稿，可在我的申请单中继续完善');
      }
      if (failedCount) message.error(createdCount ? failedCount + ' 条续租待办生成失败，请稍后重试' : '续租待办生成失败，请稍后重试');
    } finally {
      setBatchRenewalBusy(false);
    }
  };
  const columns = [
    { title: '所属门店', dataIndex: 'storeName', width: 234, render: (value, row) => <Button type="link" className="lease-store-link" onClick={() => openLeaseDetail(row)}>{value}</Button> },
    { title: '租赁日期', width: 225, render: (_, row) => <div className="lease-date-cell">{dateRange(row)}<small>{termText(termMonths(row.startDate, row.endDate))}</small></div> },
    { title: '月租金', dataIndex: 'monthlyRent', width: 126, render: (value) => <b>{formatCnyAmount(value)}</b> },
    { title: '本期租金', width: 135, render: (_, row) => <b>{formatCnyAmount(numberOf(row.monthlyRent) * 12)}</b> },
    { title: '本期物业费', dataIndex: 'propertyFee', width: 135, render: (value) => numberOf(value) ? <b>{formatCnyAmount(value)}</b> : '—' },
    { title: '开票方式', dataIndex: 'invoiceMethod', width: 207 },
    { title: '税率', dataIndex: 'taxRate', width: 81 },
    { title: '开票单位', dataIndex: 'invoiceUnit', width: 234 },
    { title: '应开发票张数', dataIndex: 'expectedInvoiceCount', width: 117, render: (value) => <b>{value || 0} 张</b> },
    { title: '是否回票', dataIndex: 'invoiceReturnStatus', width: 108, render: (value) => <InvoiceTag value={value} /> },
    { title: '状态', width: 126, render: (_, row) => <StatusTag row={row} /> },
    { title: '操作', key: 'action', width: 257, render: (_, row) => <Space className="lease-table-actions table-actions" size={10}>
      <Button type="link" onClick={() => openLeaseDetail(row)}>查看</Button>
      <Button type="link" onClick={() => openRenewal(row)}>发起续租</Button>
      <Button type="link" onClick={() => startInvoiceProcess(row)}>回票处理</Button>
    </Space> },
  ];

  const renewalFields = renewRow ? [
    { key: 'address', label: '地址', old: renewRow.address, width: 24 },
    { key: 'area', label: '面积（m²）', old: renewRow.area, type: 'number', width: 8 },
    { key: 'contractYears', label: '合同年限', old: termText(termMonths(renewRow.startDate, renewRow.endDate)), options: [termText(termMonths(renewRow.startDate, renewRow.endDate))], note: '续租需重新约定租期', width: 8 },
    { key: 'monthlyRent', label: '月租金', old: formatCnyAmount(renewRow.monthlyRent), type: 'amount', width: 8 },
    { key: 'deposit', label: '押金', old: formatCnyAmount(renewRow.deposit), type: 'amount', width: 8 },
    { key: 'unitRent', label: '每平方价格', old: renewRow.unitRent ? formatCnyAmount(renewRow.unitRent) + '/m²' : '—', type: 'amount', width: 8 },
    { key: 'rentIncrease', label: '租金增长率', old: renewRow.rentIncrease || '不递增', note: '与原合同对比', width: 8 },
    { key: 'monthlyPropertyFee', label: '物业费（元/月）', old: numberOf(renewRow.propertyFee) ? formatCnyAmount(renewRow.propertyFee) : '无', type: 'amount', width: 8 },
    { key: 'renewalStartDate', label: '交接及租金起计日', old: renewRow.startDate, note: '新租期起算日', type: 'date', required: true, width: 8 },
    { key: 'contractSignDate', label: '合同签定时间', old: renewRow.signDate, type: 'date', width: 8 },
    { key: 'paymentMethod', label: '租金支付方式', old: renewRow.paymentMethod, width: 8 },
    { key: 'meterPower', label: '电表功率', old: renewRow.meterPower, width: 8 },
    { key: 'rentNature', label: '租赁性质', old: renewRow.rentNature, width: 8 },
    { key: 'rentInvoice', label: '租金有无发票', old: renewRow.rentInvoice, width: 8 },
    { key: 'remark', label: '备注', old: renewRow.remark, width: 24 },
    { key: 'rentDepartment', label: '部门', old: renewRow.department, width: 8 },
    { key: 'negotiator', label: '谈判人', old: renewRow.negotiator, width: 8 },
    { key: 'departmentManager', label: '部门经理', old: renewRow.departmentManager, width: 8 },
  ] : [];
  const renewalColumns = [
    { title: '项目', dataIndex: 'label', width: 149, render: (value) => <span className="lease-renew-label">{value}</span> },
    { title: '原租赁内容', dataIndex: 'old', width: 216, render: (value) => value || '—' },
    { title: '现租赁内容', width: 252, render: (_, field) => <RenewalControl field={field} value={renewalValues[field.key]}
      onChange={(value) => setRenewalValues((current) => ({ ...current, [field.key]: value }))} /> },
    { title: '备注', dataIndex: 'note', width: 162, render: (value) => <span className="lease-renew-note">{value || ''}</span> },
  ];
  const selectedPrepayment = (invoiceRow?.prepayments || []).find((item) => item.documentNo === selectedPrepaymentNo);
  const prepaymentColumns = [
    { title: '预付款单号', dataIndex: 'documentNo', width: 140 },
    { title: '关联立项', width: 135, render: () => invoiceRow ? leasePreapprovalDescription(invoiceRow) : '—' },
    { title: '项目 / 事项', width: 198, render: () => invoiceRow?.storeName || '—' },
    { title: '可核销金额', dataIndex: 'amount', width: 122, render: formatCnyAmount },
    { title: '票种 / 约定税率', width: 189, render: (_, item) => (item.invoiceMethod || '—') + ' / ' + (item.taxRate || '—') },
    { title: '收款人账号', width: 225, render: (_, item) => (item.payeeName || '—') + ' · ' + (item.bankAccount || '—') },
  ];

  return <>
    {!flowOpen && <>
      <div className="page-heading lease-page-heading">
        <div><Typography.Title level={3}>租房管理</Typography.Title></div>
        <Space>
          <Button icon={<BellOutlined />} onClick={async () => { await loadReminders(1, reminderPage.pageSize); setReminderOpen(true); }}>到期提醒{reminderPage.total ? '（' + reminderPage.total + '）' : ''}</Button>
          <Button type="primary" icon={<DownloadOutlined />} loading={exporting} onClick={exportLeases}>导出</Button>
        </Space>
      </div>

      <Card className="lease-filter-card" bordered={false}>
        <div className="lease-filters">
          <label>所属门店<Input value={draftFilters.store} placeholder="请输入所属门店" allowClear onChange={(event) => setDraftFilters((current) => ({ ...current, store: event.target.value }))} /></label>
          <label>出租方<Input value={draftFilters.lessor} placeholder="请输入出租方" allowClear onChange={(event) => setDraftFilters((current) => ({ ...current, lessor: event.target.value }))} /></label>
          <label>租赁状态<Select value={draftFilters.status || undefined} placeholder="请选择租赁状态" allowClear onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>{STATUS_OPTIONS.map((value) => <Option key={value} value={value}>{value}</Option>)}</Select></label>
          <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
            onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
          <Space className="lease-filter-actions">
            <Button type="primary" onClick={() => { setFilters({ ...draftFilters }); load(1, page.pageSize, draftFilters); }}>查询</Button>
            <Button onClick={() => { setDraftFilters(EMPTY_LEASE_FILTERS); setFilters(EMPTY_LEASE_FILTERS); load(1, page.pageSize, EMPTY_LEASE_FILTERS); }}>重置</Button>
          </Space>
          {showMoreFilters && <>
            <label>到期时间<Select value={draftFilters.range || undefined} placeholder="请选择到期时间" allowClear onChange={(value) => setDraftFilters((current) => ({ ...current, range: value || '' }))}>{RANGE_OPTIONS.map((item) => <Option key={item.value} value={item.value}>{item.label}</Option>)}</Select></label>
            <label>开票方式<Input value={draftFilters.invoice} placeholder="请输入开票方式" allowClear onChange={(event) => setDraftFilters((current) => ({ ...current, invoice: event.target.value }))} /></label>
            <label>合同编号<Input allowClear placeholder="请输入合同编号" value={draftFilters.contractNo}
              onChange={(event) => setDraftFilters((current) => ({ ...current, contractNo: event.target.value }))} /></label>
          </>}
        </div>
      </Card>

      <Card className="lease-table-card" bordered={false} bodyStyle={{ padding: 0 }}>
        <div className="lease-table-heading"><b>租房记录</b></div>
        <Table rowKey="id" className="lease-table" columns={columns} dataSource={filteredRows} loading={loading}
          scroll={{ x: 1805 }} pagination={{ current: page.pageNum, pageSize: page.pageSize, total: page.total, showTotal: (count) => '共 ' + count + ' 条', onChange: (pageNum, pageSize) => load(pageNum, pageSize, filters) }} />
      </Card>
    </>}

    <ApplicationFlow ref={flowRef} onPageChange={setFlowOpen} onComplete={load} />

    <Modal className="lease-detail-modal" title={detailRow ? detailRow.storeName + ' · 租房详情' : '租房详情'} visible={!!detailRow}
      width={1000} onCancel={() => setDetailRow(null)} footer={<Button onClick={() => setDetailRow(null)}>关闭</Button>}
      destroyOnClose bodyStyle={{ maxHeight: 'calc(88vh - 100px)', overflowY: 'auto' }}>
      {detailLoading ? <Spin /> : <LeaseDetail row={detailRow} />}
    </Modal>

    <Modal className="lease-renew-modal" title={renewRow ? '发起续租 · 续租租金情况' : '发起续租'} visible={!!renewRow}
      width={960} onCancel={() => !renewalBusy && setRenewRow(null)} confirmLoading={renewalBusy}
      okText="生成租金预付款草稿" cancelText="取消" onOk={finishRenewal} destroyOnClose>
      {renewRow && <>
        <Alert type="info" showIcon className="lease-renew-alert"
          message={'原合同 ' + renewRow.contractNo + '：' + dateRange(renewRow)}
          description="请核对并填写本次拟续租条件。确认后会创建租金预付款申请单草稿，并打开单据供继续补充或提交。" />
        <div className="lease-renew-period">续租开始日期：{renewalValues.renewalStartDate?.format('YYYY-MM-DD') || '请选择开始日期'}</div>
        <Table className="lease-renew-table" size="small" rowKey="key" columns={renewalColumns} dataSource={renewalFields} pagination={false} scroll={{ x: 765 }} />
        <div className="lease-renew-preview">本次续租金额估算：<b>{formatCnyAmount(numberOf(renewalValues.monthlyRent) * renewalMonths(renewalValues.contractYears))}</b></div>
      </>}
    </Modal>

    <Modal className="lease-invoice-modal" title="回票处理 · 关联预付款信息" visible={!!invoiceRow}
      width={960} onCancel={() => !invoiceBusy && setInvoiceRow(null)} confirmLoading={invoiceBusy}
      okText="进入回票处理" cancelText="取消" onOk={finishInvoiceProcess} destroyOnClose>
      {invoiceRow && <>
        <Alert type="info" showIcon className="lease-invoice-alert"
          message={'将为 ' + invoiceRow.storeName + ' 创建「租金回票」'}
          description={'合同 ' + invoiceRow.contractNo + ' · 发票所属月份 ' + (invoiceRow.invoicePeriod || '—') + ' · 应开发票 ' + (invoiceRow.expectedInvoiceCount || 0) + ' 张。已自动匹配该租赁合同的预付款，可在回收单中补充发票明细。'} />
        <div className="lease-invoice-selector"><label>关联预付款单</label>
          <Select value={selectedPrepaymentNo} onChange={setSelectedPrepaymentNo} style={{ width: '100%' }}>
            {(invoiceRow.prepayments || []).map((item) => <Option key={item.documentNo} value={item.documentNo}>
              {item.documentNo}　{item.summary}　（可核销 {formatCnyAmount(item.amount)}）
            </Option>)}
          </Select>
        </div>
        <Table className="lease-linked-prepayment-table" size="small" rowKey="documentNo" columns={prepaymentColumns}
          dataSource={selectedPrepayment ? [selectedPrepayment] : []} pagination={false} scroll={{ x: 990 }} />
      </>}
    </Modal>

    <Modal className="lease-reminder-modal" title="租赁到期提醒" visible={reminderOpen} width={700}
      onCancel={() => !batchRenewalBusy && setReminderOpen(false)} closable={!batchRenewalBusy}
      footer={<div className="lease-reminder-footer">
        <Button disabled={batchRenewalBusy} onClick={() => setReminderOpen(false)}>稍后处理</Button>
        <Button type="primary" loading={batchRenewalBusy} disabled={!reminderPage.total} onClick={generateRenewalTodos}>一键生成续租待办</Button>
      </div>}>
      <div className="lease-reminder-intro">共 {reminderPage.total} 条租赁即将到期（已到期、已结清记录不纳入提醒）：</div>
      {reminders.length ? <div className="lease-reminder-list">{reminders.map((row) => {
        const days = daysRemaining(row);
        const urgent = days <= 7;
        return <div key={row.id} className={'lease-reminder-row ' + (urgent ? 'urgent' : 'upcoming')}>
          <strong className="lease-reminder-status"><i />{urgent ? '7天内到期' : '30天内到期'}</strong>
          <span className="lease-reminder-store">{row.storeName}</span>
          <span className="lease-reminder-address">{row.address || '—'}</span>
          <span className="lease-reminder-due">到期 {row.endDate}</span>
          <span className="lease-reminder-days">剩余 <b>{days}</b> 天</span>
          <Button type="link" className="lease-action" onClick={() => { setReminderOpen(false); openRenewal(row); }}>发起续租</Button>
        </div>;
      })}</div> : <div className="lease-reminder-empty">暂无 30 天内到期的租赁合同。</div>}
      {reminderPage.total > reminderPage.pageSize && <Pagination size="small" current={reminderPage.pageNum} pageSize={reminderPage.pageSize}
        total={reminderPage.total} showTotal={(total) => '共 ' + total + ' 条'} onChange={(pageNum, pageSize) => loadReminders(pageNum, pageSize)} />}
    </Modal>
  </>;
}
