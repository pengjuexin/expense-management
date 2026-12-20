/** 待审批列表和审批操作页面。 */
import React, { useEffect, useRef, useState } from 'react';
import { connect } from 'dva';
import { Button, Card, Descriptions, Empty, Input, message, Modal, Select, Space, Spin, Table, Tag, Typography } from 'antd';
import { CheckOutlined, DownOutlined, UpOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { findConfigNode } from '../services/configSeed';
import { formatCnyAmount } from '../formatters';
import { PAGE_URLS } from '../pageRoutes';
import ApprovalFlowTrackingModal from '../components/ApprovalFlowTrackingModal';
import BudgetSupplementRecords from '../components/BudgetSupplementRecords';

const TYPE_NAME = { PREAPPROVAL: '事前审批', ADVANCE: '预付款', LOAN: '借支', REIMBURSEMENT: '报销' };
const HIDDEN_FORM_FIELDS = new Set(['summary', 'amount', 'totalAmount', 'department', 'accountSetCode', 'expenseItems', 'invoiceItems', 'businessTypeName', 'sourcePreapprovalId', 'sourceAdvanceDocumentNo', 'offsetAmount', 'prepaymentOffsetAmount', 'prepaidOffsetAmount']);
const SPECIALTY_METADATA_FIELDS = new Set(['selectedFormGroupIds', 'selectedFormGroupNames', 'selectedFormGroups']);
const TAB_PATHS = { todo: PAGE_URLS.approvalsTodo, done: PAGE_URLS.approvalsDone };
const TAB_TITLES = { todo: '我的待办', done: '我的已办', preapproval: '全部事前审批' };
const EMPTY_APPROVAL_FILTERS = { documentNo: '', businessType: '', summary: '', applicant: '', status: '' };
/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function currentNodeArrivalTime(row) {
  return row.currentNodeAt || row.currentNodeEnteredAt || row.nodeEnteredAt || row.assignedAt || row.taskCreatedAt || row.createdAt;
}

/** 转换或呈现数据；关键参数：value。 */
function formatSubmissionDate(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function approvalBusinessType(row) {
  return row.documentTypeName || row.businessTypeName || TYPE_NAME[row.documentType] || row.documentType || '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function isOverdue(row) {
  const timestamp = new Date(currentNodeArrivalTime(row)).getTime();
  return Number.isFinite(timestamp) && Date.now() - timestamp > 24 * 60 * 60 * 1000;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：step。 */
function approvalStepLabel(step) {
  if (typeof step === 'string') return step;
  return step?.label || step?.nodeName || step?.name || step?.nodeCode || '审批节点';
}

function requiresPaymentMethod(row) {
  if (!row || String(row.documentType || '').toUpperCase() === 'PREAPPROVAL') return false;
  const flow = Array.isArray(row.approvalFlow) ? row.approvalFlow : [];
  if (!flow.length) return false;
  const paymentStep = flow.find((step) => step?.id === '__cashier_payment__');
  return !!paymentStep && row.stepIndex != null && Number(row.stepIndex) === Number(paymentStep.stepIndex);
}

/** 转换或呈现数据；关键参数：value、field。 */
function formatDetailValue(value, field) {
  if (value === null || value === undefined || value === '') return '—';
  if (field?.type === 'amount' || ['amount', 'totalAmount', 'budget', 'committed', 'paid', 'available'].includes(field?.key)) {
    return formatCnyAmount(value);
  }
  if (field?.type === 'number') return String(value);
  if (field?.type === 'file' || value?.attachmentId
      || (Array.isArray(value) && value.some((file) => file?.attachmentId))) {
    const files = Array.isArray(value) ? value : [value];
    return files.length ? <Space direction="vertical" size={2}>{files.map((file, index) => {
      const id = file?.attachmentId || (field?.type === 'file' ? file?.id : null);
      const name = file?.name || file?.fileName || (typeof file === 'string' ? file : '附件');
      return id ? <Button key={index} type="link" size="small" style={{ padding: 0 }}
        onClick={() => api.downloadAttachment(id, name).catch((error) => reportRequestError(error, '下载附件失败'))}>
        {name}
      </Button> : <span key={index}>{name}</span>;
    })}</Space> : '—';
  }
  if (Array.isArray(value)) return value.map((item) => typeof item === 'object' ? JSON.stringify(item) : String(item)).join('、');
  if (typeof value === 'object') return JSON.stringify(value);
  return String(value);
}

function approvalContentGroups(config, values) {
  if (!values) return [];
  const snapshots = Array.isArray(values.selectedFormGroups) ? values.selectedFormGroups : [];
  const configuredGroups = snapshots.length ? snapshots : (config?.groups || []);
  const seen = new Set();
  const groups = configuredGroups.map((group, index) => ({
    id: group.id || 'group-' + index,
    name: group.name || '申请内容',
    fields: (group.fields || []).filter((field) => field?.key && !HIDDEN_FORM_FIELDS.has(field.key)
      && values[field.key] !== undefined && !seen.has(field.key) && seen.add(field.key))
      .map((field) => ({ ...field, value: values[field.key] })),
  })).filter((group) => group.fields.length);
  const groupedKeys = new Set(groups.flatMap((group) => group.fields.map((field) => field.key)));
  const baseFields = (config?.schema?.fields || []).filter((field) => field?.key
    && !HIDDEN_FORM_FIELDS.has(field.key) && !groupedKeys.has(field.key) && values[field.key] !== undefined)
    .map((field) => ({ ...field, value: values[field.key] }));
  if (baseFields.length) groups.unshift({ id: 'base-info', name: '基本信息', fields: baseFields });
  return groups;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
function approvalStatus(row) {
  const raw = row.mainStatus || row.status || row.documentStatus || 'PENDING_APPROVAL';
  const labels = {
    PENDING_APPROVAL: '审批中', APPROVED: '已通过', EFFECTIVE: '已通过', CHANGED: '已通过',
    RETURNED: '已退回', REJECTED: '已退回', DRAFT: '草稿', CHANGE_PENDING: '变更审批中',
  };
  return labels[raw] || raw;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：status。 */
function statusColor(status) {
  if (/通过|生效|完成/.test(status)) return 'success';
  if (/退回|拒绝|驳回/.test(status)) return 'error';
  if (/审批中|待审批|处理中/.test(status)) return 'processing';
  if (/草稿/.test(status)) return 'default';
  return 'warning';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ dispatch、location、history }。 */
function Approvals({ dispatch, location, history, modalOnly = false, initialTask = null, onClose }) {
  const routeTab = Object.keys(TAB_PATHS).find((key) => TAB_PATHS[key] === location?.pathname) || 'todo';
  const [canReadAllPreapprovals, setCanReadAllPreapprovals] = useState(false);
  const [preapprovalViewPath, setPreapprovalViewPath] = useState(null);
  const showPreapprovals = !modalOnly && canReadAllPreapprovals && preapprovalViewPath === location?.pathname;
  const activeTab = showPreapprovals ? 'preapproval' : routeTab;
  const [records, setRecords] = useState([]);
  const [pageNum, setPageNum] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [totalRecords, setTotalRecords] = useState(0);
  const [listLoading, setListLoading] = useState(false);
  const [draftFilters, setDraftFilters] = useState(EMPTY_APPROVAL_FILTERS);
  const [filters, setFilters] = useState(EMPTY_APPROVAL_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [refreshToken, setRefreshToken] = useState(0);
  const [selectedTaskIds, setSelectedTaskIds] = useState([]);
  const [lastTab, setLastTab] = useState(activeTab);
  const [busy, setBusy] = useState(false);
  const [activeTask, setActiveTask] = useState(null);
  const [approvalDetail, setApprovalDetail] = useState(null);
  const [formConfig, setFormConfig] = useState(null);
  const [documentConfig, setDocumentConfig] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [opinion, setOpinion] = useState('');
  const [approvalAction, setApprovalAction] = useState(null);
  const [flowTrackingVisible, setFlowTrackingVisible] = useState(false);
  const [flowTrackingLoading, setFlowTrackingLoading] = useState(false);
  const [flowTrackingData, setFlowTrackingData] = useState(null);
  const [returnTo, setReturnTo] = useState('start');
  const [returnNode, setReturnNode] = useState('');
  const [configuredPaymentMethods, setConfiguredPaymentMethods] = useState([]);
  const [paymentMethodsLoading, setPaymentMethodsLoading] = useState(false);
  const [selectedPaymentMethodId, setSelectedPaymentMethodId] = useState('');
  const [approvalAccountSetName, setApprovalAccountSetName] = useState('');
  const detailRequestId = useRef(0);
  const catalogPromiseRef = useRef(null);
  const accountSetsPromiseRef = useRef(null);

  // 切换待办/已办时在渲染阶段同步重置筛选和分页，避免先按旧筛选发一次列表请求。
  if (activeTab !== lastTab) {
    setLastTab(activeTab);
    setPageNum(1);
    setDraftFilters(EMPTY_APPROVAL_FILTERS);
    setFilters(EMPTY_APPROVAL_FILTERS);
    setShowMoreFilters(false);
  }

  useEffect(() => {
    if (modalOnly) return undefined;
    let current = true;
    api.canReadAllPreapprovals().then((allowed) => {
      if (current) setCanReadAllPreapprovals(allowed === true);
    }).catch(() => {
      if (current) setCanReadAllPreapprovals(false);
    });
    return () => { current = false; };
  }, [modalOnly]);

  useEffect(() => {
    if (modalOnly) {
      setListLoading(false);
      return undefined;
    }
    let current = true;
    setListLoading(true);
    setSelectedTaskIds([]);
    const request = showPreapprovals
      ? api.listDocuments({ pageNum, pageSize, ...filters, type: 'PREAPPROVAL' })
      : api.listApprovalRecords(activeTab, { pageNum, pageSize, ...filters });
    request.then((result) => {
      if (current) {
        const rows = Array.isArray(result) ? result : result?.records || [];
        setRecords(rows); setTotalRecords(Array.isArray(result) ? rows.length : result?.total || 0);
      }
    }).catch((error) => {
      if (current) {
        setRecords([]);
        reportRequestError(error, '审批列表加载失败');
      }
    }).finally(() => {
      if (current) setListLoading(false);
    });
    return () => { current = false; };
  }, [modalOnly, activeTab, showPreapprovals, refreshToken, pageNum, pageSize, filters]);

  /** 配置目录在当前页面会话内复用，避免每次打开审批详情都重新请求。 */
  const loadConfigCatalog = () => {
    if (!catalogPromiseRef.current) {
      catalogPromiseRef.current = api.getPublishedConfigCatalog()
        .catch(() => api.getConfigCatalog())
        .then((catalog) => catalog || [])
        .catch((error) => { catalogPromiseRef.current = null; throw error; });
    }
    return catalogPromiseRef.current;
  };

  /** 读取账套名称目录，在当前审批页面会话内复用。 */
  const loadAccountSets = () => {
    if (!accountSetsPromiseRef.current) {
      accountSetsPromiseRef.current = api.listAccountSets()
        .then((items) => Array.isArray(items) ? items : [])
        .catch(() => { accountSetsPromiseRef.current = null; return []; });
    }
    return accountSetsPromiseRef.current;
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openApproval = async (row) => {
    const requestId = ++detailRequestId.current;
    setActiveTask(row);
    setApprovalDetail(null);
    setFormConfig(null);
    setDocumentConfig(null);
    setOpinion('');
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    setFlowTrackingLoading(false);
    setFlowTrackingData(null);
    setReturnTo('start');
    setReturnNode('');
    setApprovalAccountSetName('');
    setConfiguredPaymentMethods([]);
    setPaymentMethodsLoading(requiresPaymentMethod(row));
    setSelectedPaymentMethodId('');
    setDetailLoading(true);
    try {
      const [detail, catalog, accountSets] = await Promise.all([
        api.getDocument(row.documentType, row.documentId),
        loadConfigCatalog().catch(() => []),
        loadAccountSets(),
      ]);
      if (requestId !== detailRequestId.current) return;
      const document = detail?.document || row;
      const accountSetCode = document.accountSetCode || row.accountSetCode || '';
      const accountSet = accountSets.find((item) => String(item.code) === String(accountSetCode));
      const accountSetName = [document.accountSetName, row.accountSetName, accountSet?.name]
        .find((value) => value && String(value) !== String(accountSetCode)) || '';
      setApprovalAccountSetName(accountSetName);
      const methods = requiresPaymentMethod(row) && accountSetCode
        ? await api.listAccountPaymentMethods(accountSetCode).catch(() => [])
        : [];
      if (requestId !== detailRequestId.current) return;
      setApprovalDetail(detail);
      setConfiguredPaymentMethods(Array.isArray(methods) ? methods : []);
      const configNode = findConfigNode(catalog, document.businessTypeId || document.formId || row.businessTypeId || row.documentType)?.node || null;
      setDocumentConfig(configNode);

      // 表单版本单独加载，审批详情不重复查询关联立项与台账。
      const formPromise = detail?.document?.formVersionId
        ? api.getFormVersion(detail.document.formId || detail.document.businessTypeId || row.documentType, detail.document.formVersionId)
          .then((loadedForm) => { if (requestId === detailRequestId.current) setFormConfig(loadedForm); })
          .catch(() => {
            // If a historical form version is unavailable, show the saved form data as-is.
          })
        : Promise.resolve();
      await formPromise;
    } catch (error) {
      if (requestId === detailRequestId.current) {
        reportRequestError(error, '单据详情加载失败');
        setApprovalDetail({ document: row, formData: row.formData || {}, history: row.history || [] });
      }
    } finally {
      if (requestId === detailRequestId.current) {
        setDetailLoading(false);
        setPaymentMethodsLoading(false);
      }
    }
  };

  useEffect(() => {
    if (modalOnly) return undefined;
    detailRequestId.current += 1;
    setActiveTask(null);
    setApprovalDetail(null);
    setDetailLoading(false);
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    setFlowTrackingLoading(false);
    setFlowTrackingData(null);
  }, [location?.pathname, modalOnly]);

  useEffect(() => {
    if (modalOnly) return;
    const task = location?.state?.approvalTask;
    if (!task) return;
    openApproval(task);
    history?.replace({
      pathname: location.pathname,
      search: location.search,
      hash: location.hash,
      state: location.state.returnPath ? { returnPath: location.state.returnPath } : undefined,
    });
  }, [location?.key, modalOnly]);

  useEffect(() => {
    if (modalOnly && initialTask) openApproval(initialTask);
  }, [modalOnly, initialTask]);

  /** 打开流程跟踪弹窗，读取当前单据的流程步骤、待审批人员、后续节点审批人和历史记录。 */
  const openFlowTracking = async (task = activeTask) => {
    if (!task?.documentType || !task?.documentId) {
      message.warning('缺少单据标识，无法查看审批流程');
      return;
    }
    setFlowTrackingVisible(true);
    setFlowTrackingLoading(true);
    setFlowTrackingData(null);
    try {
      const data = await api.getDocumentFlowTracking(task.documentType, task.documentId);
      setFlowTrackingData(data || null);
    } catch (error) {
      reportRequestError(error, '读取流程跟踪失败');
    } finally {
      setFlowTrackingLoading(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row、actionCode、approvalOpinion、closeDetail、actionOptions。 */
  const processApproval = async (row, actionCode, approvalOpinion = '', closeDetail = false, actionOptions = {}) => {
    if (busy) return;
    if (actionCode === 'RETURN' && !approvalOpinion.trim()) {
      message.error('请填写退回意见');
      return;
    }
    if (actionCode === 'APPROVE' && requiresPaymentMethod(row) && !selectedPaymentMethodId) {
      message.warning(configuredPaymentMethods.length
        ? '请选择支付方式'
        : '当前账套尚未配置支付方式，请到部门与人员管理中配置');
      return;
    }
    const actionKey = window.crypto?.randomUUID?.() || 'approval-' + row.taskId + '-' + actionCode + '-' + Date.now();
    setBusy(true);
    try {
      const result = await api.actApproval(row.documentType, row.documentId, {
        actionCode,
        opinion: approvalOpinion.trim(),
        taskId: row.taskId,
        actionKey,
        ...(actionCode === 'RETURN' ? actionOptions : {}),
        ...(actionCode === 'APPROVE' && requiresPaymentMethod(row) ? { paymentMethodId: selectedPaymentMethodId } : {}),
      });
      dispatch({ type: 'documents/loadTodos' });
      dispatch({ type: 'documents/loadDocuments' });
      setRefreshToken((value) => value + 1);
      if (actionCode === 'RETURN' && actionOptions.returnTo === 'node') message.success('已退回至「' + actionOptions.returnNode + '」');
      else if (actionCode === 'RETURN') message.success('已退回给申请人');
      else if (result?.completed === false && result?.nextNode) message.success('已通过，流转至「' + approvalStepLabel(result.nextNode) + '」');
      else message.success('审批已通过');
      if (closeDetail) {
        setActiveTask(null);
        setApprovalAction(null);
        setOpinion('');
        if (modalOnly) onClose?.();
      }
    } catch (error) {
      reportRequestError(error, '审批处理失败');
    } finally {
      setBusy(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const runBatchApproval = async () => {
    const selected = records.filter((row) => selectedTaskIds.includes(row.taskId));
    if (!selected.length || busy) return;
    if (selected.some(requiresPaymentMethod)) {
      message.warning('所选单据包含出纳付款任务，请逐张打开审批详情选择支付方式');
      return;
    }
    setBusy(true);
    let completed = 0;
    let failed = 0;
    for (const row of selected) {
      try {
        await api.actApproval(row.documentType, row.documentId, {
          actionCode: 'APPROVE',
          opinion: '批量通过',
          taskId: row.taskId,
          actionKey: window.crypto?.randomUUID?.() || 'batch-' + row.taskId + '-' + Date.now(),
        });
        completed += 1;
      } catch (_) {
        failed += 1;
      }
    }
    dispatch({ type: 'documents/loadTodos' });
    dispatch({ type: 'documents/loadDocuments' });
    setRefreshToken((value) => value + 1);
    setBusy(false);
    if (failed) message.warning('已处理 ' + completed + ' 条，' + failed + ' 条未成功，请刷新后核对');
    else message.success('已通过 ' + completed + ' 张单据');
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const batchApprove = () => {
    const selected = records.filter((row) => selectedTaskIds.includes(row.taskId));
    if (!selected.length) {
      message.info('请先勾选待办单据');
      return;
    }
    if (selected.some(requiresPaymentMethod)) {
      message.warning('所选单据包含出纳付款任务，请逐张打开审批详情选择支付方式');
      return;
    }
    const hasLargeAmount = selected.some((row) => Number(row.totalAmount || 0) > 50000);
    if (hasLargeAmount) {
      Modal.confirm({
        title: '批量通过确认',
        content: '所选单据中有金额超过 ¥50,000 的单据，仍要按各自审批流程继续流转吗？',
        okText: '确认通过',
        cancelText: '取消',
        onOk: runBatchApproval,
      });
      return;
    }
    runBatchApproval();
  };

  const isTodo = activeTab === 'todo';
  const statusOptions = [
    ['PENDING_APPROVAL', '审批中'], ['APPROVED', '已通过'], ['EFFECTIVE', '已通过'], ['CHANGED', '已通过'],
    ['RETURNED', '已退回'], ['REJECTED', '已退回'], ['DRAFT', '草稿'], ['CHANGE_PENDING', '变更审批中'],
  ];
  const columns = isTodo ? [
    { title: '单据号码', dataIndex: 'documentNo', width: 167 },
    { title: '业务类型', dataIndex: 'documentTypeName', width: 149, render: (_, row) => approvalBusinessType(row) },
    { title: '摘要', dataIndex: 'summary', ellipsis: true, width: 198 },
    { title: '提单人', dataIndex: 'applicantName', width: 86, render: (value, row) => value || row.applicant || '—' },
    { title: '账套', dataIndex: 'accountSetName', width: 126, render: (value, row) => value || row.accountSet || row.accountSetCode || '—' },
    { title: '金额', dataIndex: 'totalAmount', width: 126, align: 'right', render: formatCnyAmount },
    { title: '当前节点', dataIndex: 'nodeCode', width: 131, render: (value) => <Tag color="blue">{value || '待审批'}</Tag> },
    { title: '提报时间', dataIndex: 'currentNodeAt', width: 198, render: (_, row) => <span>{formatSubmissionDate(currentNodeArrivalTime(row))}{isOverdue(row) && <Tag className="approval-overtime-tag" color="red">超时</Tag>}</span> },
    { title: '操作', width: 175, render: (_, row) => <Space className="table-actions" size={10}>
      <Button type="link" disabled={busy} onClick={() => openApproval(row)}>审批</Button>
      <Button type="link" disabled={busy} onClick={() => openFlowTracking(row)}>流程</Button>
      <Button type="link" disabled={busy || requiresPaymentMethod(row)}
        title={requiresPaymentMethod(row) ? '请打开审批详情配置支付方式' : undefined}
        onClick={() => processApproval(row, 'APPROVE', '一键通过')}>一键通过</Button>
    </Space> },
  ] : [
    { title: '单据号码', dataIndex: 'documentNo', width: 167 },
    { title: '业务类型', dataIndex: 'documentTypeName', width: 149, render: (_, row) => approvalBusinessType(row) },
    { title: '摘要', dataIndex: 'summary', ellipsis: true, width: 207 },
    { title: '提单人', dataIndex: 'applicantName', width: 90, render: (value, row) => value || row.applicant || '—' },
    { title: '金额', dataIndex: 'totalAmount', width: 131, align: 'right', render: formatCnyAmount },
    { title: '状态', dataIndex: 'status', width: 113, render: (_, row) => <Tag color={statusColor(approvalStatus(row))}>{approvalStatus(row)}</Tag> },
    { title: '提报时间', dataIndex: 'submittedAt', width: 162, render: (_, row) => formatSubmissionDate(row.submittedAt || row.createdAt || row.updatedAt) },
    { title: '操作', width: 116, render: (_, row) => <Space className="table-actions" size={8}>
      <Button type="link" className="approval-view-action" onClick={() => openApproval(row)}>查看</Button>
      <Button type="link" onClick={() => openFlowTracking(row)}>流程</Button>
    </Space> },
  ];

  const detailDocument = approvalDetail?.document || {};
  const formData = approvalDetail?.formData || {};
  const configuredFields = formConfig?.schema?.fields || [];
  const customGroups = (Array.isArray(formData.selectedFormGroups) ? formData.selectedFormGroups : []).map((group) => ({
    ...group,
    fields: (group.fields || []).filter((field) => field?.key && !HIDDEN_FORM_FIELDS.has(field.key)
      && formData[field.key] !== undefined).map((field) => ({ ...field, value: formData[field.key] })),
  })).filter((group) => group.fields.length);
  const specialtyFieldKeys = new Set(customGroups.flatMap((group) => group.fields.map((field) => field.key)));
  const isApplicationContentField = (key) =>
    !HIDDEN_FORM_FIELDS.has(key) && !SPECIALTY_METADATA_FIELDS.has(key) && !specialtyFieldKeys.has(key);
  const customFields = configuredFields.length
    ? configuredFields.filter((field) => isApplicationContentField(field.key) && formData[field.key] !== undefined)
      .map((field) => ({ ...field, value: formData[field.key] }))
    : Object.entries(formData).filter(([key]) => isApplicationContentField(key))
      .map(([key, value]) => ({ key, label: key, value }));
  const invoiceRows = Array.isArray(formData.expenseItems) ? formData.expenseItems : Array.isArray(formData.invoiceItems) ? formData.invoiceItems : [];
  const linkedPreapproval = approvalDetail?.linkedPreapproval || null;
  const linkedPreapprovalDocument = linkedPreapproval?.document || {};
  const linkedPreapprovalForm = linkedPreapproval?.formData || {};
  const linkedPaymentProgress = linkedPreapproval?.paymentProgress || null;
  const linkedPreapprovalGroups = approvalContentGroups(linkedPreapproval?.formConfig, linkedPreapprovalForm);
  const invoiceDetails = Array.isArray(approvalDetail?.invoiceDetails) ? approvalDetail.invoiceDetails : [];
  const invoiceDetailMap = new Map(invoiceDetails.map((item) => [String(item.invoiceNo || '').toUpperCase(), item]));
  const invoiceCheckEnabled = documentConfig?.other?.needInvoice === true;
  // 已生效的补充记录 + 当前待审批的补充申请（补充审批中），按顺序展示。
  const supplementRecords = [
    ...(Array.isArray(formData.budgetSupplements) ? formData.budgetSupplements : []),
    ...(approvalDetail?.pendingBudgetSupplement ? [approvalDetail.pendingBudgetSupplement] : []),
  ];
  const approvalFlow = Array.isArray(activeTask?.approvalFlow) && activeTask.approvalFlow.length
    ? activeTask.approvalFlow : [activeTask?.nodeCode || '当前审批人'];
  const currentStep = approvalFlow.findIndex((step) => approvalStepLabel(step) === activeTask?.nodeCode);
  const canTakeAction = activeTab === 'todo';
  const paymentMethodRequired = canTakeAction && requiresPaymentMethod(activeTask);
  const returnableNodes = approvalFlow.map((step, index) => ({ index, label: approvalStepLabel(step) }))
    .filter((step) => currentStep > 0 && step.index < currentStep && !/完成|结束/.test(step.label));
  /** 实现此模块的界面或数据处理逻辑；关键参数：action。 */
  const openActionDialog = (action) => {
    if (action === 'APPROVE' && paymentMethodRequired && paymentMethodsLoading) {
      message.info('正在加载当前账套的支付方式，请稍后再试');
      return;
    }
    if (action === 'APPROVE' && paymentMethodRequired && !selectedPaymentMethodId) {
      message.warning(configuredPaymentMethods.length
        ? '请选择支付方式'
        : '当前账套尚未配置支付方式，请到部门与人员管理中配置');
      return;
    }
    setApprovalAction(action);
    setOpinion('');
    setReturnTo('start');
    setReturnNode(returnableNodes[0]?.label || '');
  };

  const returnPath = location?.state?.returnPath;
  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const returnToSource = () => {
    if (busy) return;
    detailRequestId.current += 1;
    setActiveTask(null);
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    if (modalOnly) {
      onClose?.();
      return;
    }
    if (returnPath) history?.push(returnPath);
  };
  const approvalDetailModal = <Modal className="approval-detail-modal" visible={!!activeTask}
    title={activeTask ? <Space size={10}><span>审批详情</span><Tag color={statusColor(approvalStatus(activeTask))}>{approvalStatus(activeTask)}</Tag></Space> : '审批详情'}
    width="min(1000px, 94vw)" footer={null} onCancel={returnToSource} closable={!busy} maskClosable={!busy} keyboard={!busy} destroyOnClose
    bodyStyle={{ maxHeight: 'calc(90vh - 100px)', overflowY: 'auto', padding: '16px 18px 18px' }}>
    {activeTask && <section className="approval-detail-page">
      <Spin spinning={detailLoading}>
        <div className="approval-detail-grid">
          <div className="approval-detail-main">
            <Card title="基本信息" bordered={false}>
              <Descriptions bordered size="small" column={2}>
                <Descriptions.Item label="单据编号">{activeTask.documentNo || '—'}</Descriptions.Item>
                <Descriptions.Item label="单据类型">{TYPE_NAME[activeTask.documentType] || activeTask.documentType || '—'}</Descriptions.Item>
                <Descriptions.Item label="业务类型">{activeTask.documentTypeName || activeTask.businessTypeName || '—'}</Descriptions.Item>
                <Descriptions.Item label="申请人 / 部门">{[activeTask.applicantName, formData.department || activeTask.departmentName].filter(Boolean).join(' · ') || '—'}</Descriptions.Item>
                <Descriptions.Item label="账套">{approvalAccountSetName || '—'}</Descriptions.Item>
                <Descriptions.Item label="当前节点">{activeTask.nodeCode || '—'}</Descriptions.Item>
                <Descriptions.Item label={activeTask.documentType === 'PREAPPROVAL' ? '立项名称' : '事由'} span={2}>{activeTask.summary || detailDocument.summary || '—'}</Descriptions.Item>
                <Descriptions.Item label="金额">{formatCnyAmount(activeTask.totalAmount ?? detailDocument.totalAmount)}</Descriptions.Item>
                <Descriptions.Item label="提报时间">{formatSubmissionDate(currentNodeArrivalTime(activeTask))}</Descriptions.Item>
                {activeTask.changeRequest && <Descriptions.Item label="变更说明" span={2}>{activeTask.changeReason || '—'}</Descriptions.Item>}
              </Descriptions>
            </Card>

            {customFields.length > 0 && <Card title="申请内容" bordered={false}>
              <Descriptions bordered size="small" column={2}>
                {customFields.map((field) => <Descriptions.Item key={field.key} label={field.label || field.key}>
                  {formatDetailValue(field.value, field)}
                </Descriptions.Item>)}
              </Descriptions>
            </Card>}

            {customGroups.map((group) => <Card key={group.id || group.name} title={group.name || '专项内容'} bordered={false}>
              <Descriptions bordered size="small" column={2}>
                {group.fields.map((field) => <Descriptions.Item key={field.key} label={field.label || field.key}>
                  {formatDetailValue(field.value, field)}
                </Descriptions.Item>)}
              </Descriptions>
            </Card>)}

            {linkedPreapproval && <Card title={`关联事前审批内容 · ${linkedPreapprovalDocument.documentNo || ''}`} bordered={false}>
              <Descriptions bordered size="small" column={2}>
                <Descriptions.Item label="立项名称">{linkedPreapprovalForm.projectName || linkedPreapprovalForm.projectTitle
                  || linkedPreapprovalDocument.summary || '—'}</Descriptions.Item>
                <Descriptions.Item label="申请金额">{formatCnyAmount(linkedPreapprovalDocument.totalAmount
                  ?? linkedPreapprovalForm.amount ?? linkedPreapprovalForm.totalAmount)}</Descriptions.Item>
              </Descriptions>
              {activeTask.documentType === 'ADVANCE' && linkedPaymentProgress && <Card size="small" title="付款信息" bordered={false}>
                <Descriptions bordered size="small" column={2}>
                  <Descriptions.Item label="立项金额">{formatCnyAmount(linkedPaymentProgress.limitAmount)}</Descriptions.Item>
                  <Descriptions.Item label="已支付金额">{formatCnyAmount(linkedPaymentProgress.paidAmount)}</Descriptions.Item>
                  <Descriptions.Item label="已占用金额">{formatCnyAmount(linkedPaymentProgress.occupiedAmount)}</Descriptions.Item>
                  <Descriptions.Item label="剩余可用金额">{formatCnyAmount(linkedPaymentProgress.remainingAmount)}</Descriptions.Item>
                </Descriptions>
              </Card>}
              {linkedPreapprovalGroups.map((group) => <Card key={group.id} size="small" title={group.name} bordered={false}>
                <Descriptions bordered size="small" column={2}>
                  {group.fields.map((field) => <Descriptions.Item key={field.key} label={field.label || field.key}>
                    {formatDetailValue(field.value, field)}
                  </Descriptions.Item>)}
                </Descriptions>
              </Card>)}
            </Card>}

            {supplementRecords.length > 0 && <Card title="补充申请信息" bordered={false}>
              <BudgetSupplementRecords records={supplementRecords} />
            </Card>}

            {invoiceCheckEnabled && <Card title="费用明细" bordered={false}>
              <Table size="small" rowKey={(row, index) => row.id || index} pagination={false} dataSource={invoiceRows}
                scroll={{ x: 990 }} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无发票校验明细" /> }} columns={[
                { title: '费用项目', dataIndex: 'feeType', width: 144, render: (value) => value || '—' },
                ...(detailDocument.documentType === 'REIMBURSEMENT' && formData.sourcePreapprovalId
                  ? [{ title: '预算归属', dataIndex: 'projectName', width: 144, render: (value) => value || '—' }] : []),
                { title: '发票号', dataIndex: 'invoiceNo', width: 135, render: (value) => value || '—' },
                { title: '税率', dataIndex: 'taxRate', width: 81, render: (value, row) => value || row.rate || '—' },
                { title: '金额(含税)', dataIndex: 'amount', width: 126, align: 'right', render: (value, row) => formatCnyAmount(value ?? row.grossAmount) },
                { title: '税额', dataIndex: 'taxAmount', width: 117, align: 'right', render: (value, row) => formatCnyAmount(value ?? row.tax) },
                { title: '不含税金额', dataIndex: 'netAmount', width: 126, align: 'right', render: (value, row) => formatCnyAmount(value ?? row.amountExcludingTax) },
                { title: '查验结果', key: 'verifyStatus', width: 110, render: (_, row) => {
                  const detail = invoiceDetailMap.get(String(row.invoiceNo || '').toUpperCase());
                  const status = String(detail?.verifyStatus || row.verifyStatus || '').toUpperCase();
                  const message = detail?.verifyMessage || row.verifyMessage;
                  if (status === 'PASSED') return <Tag color="green">查验通过</Tag>;
                  if (status === 'FAILED') return <Tag color="red" title={message}>查验未通过</Tag>;
                  return <Tag>未查验</Tag>;
                } },
              ]} />
            </Card>}

          </div>

        </div>
      </Spin>
      {paymentMethodRequired && <Card className="approval-payment-method-card" title="支付方式" bordered={false}>
        <div className="approval-payment-method-grid">
          <label>
            <Select allowClear showSearch loading={paymentMethodsLoading}
              value={selectedPaymentMethodId || undefined}
              placeholder="请选择当前账套配置的支付方式"
              optionFilterProp="label"
              disabled={!configuredPaymentMethods.length}
              onChange={(value) => setSelectedPaymentMethodId(value || '')}>
              {configuredPaymentMethods.map((method) => <Select.Option key={method.paymentMethodId}
                value={method.paymentMethodId}
                label={[method.subjectName, method.paymentChannelName, method.auxiliaryAccount].filter(Boolean).join(' ')}>
                {[method.subjectName, method.paymentChannelName, method.auxiliaryAccount].filter(Boolean).join(' · ')}
              </Select.Option>)}
            </Select>
          </label>
          {!paymentMethodsLoading && !configuredPaymentMethods.length && <Typography.Text type="warning">
            当前账套尚未配置支付方式，请到部门与人员管理中配置。
          </Typography.Text>}
        </div>
      </Card>}
      <div className="approval-detail-footer">
        <span>当前节点：<b>{activeTask.nodeCode || '—'}</b></span>
        <Space>
          <Button disabled={detailLoading} onClick={openFlowTracking}>流程跟踪</Button>
          {canTakeAction && <>
            <Button danger disabled={busy} onClick={() => openActionDialog('RETURN')}>退回</Button>
            <Button type="primary" disabled={busy || detailLoading || (paymentMethodRequired && paymentMethodsLoading)}
              onClick={() => openActionDialog('APPROVE')}>通过</Button>
          </>}
        </Space>
      </div>
      <Modal visible={!!approvalAction} title="审批处理" width={480} onCancel={() => !busy && setApprovalAction(null)} maskClosable={!busy}
        okText="确定" cancelText="取消" confirmLoading={busy}
        okButtonProps={{ danger: approvalAction === 'RETURN', disabled: (approvalAction === 'RETURN' && (!opinion.trim() || (returnTo === 'node' && !returnNode)))
          || (approvalAction === 'APPROVE' && paymentMethodRequired && !selectedPaymentMethodId) }}
        onOk={() => processApproval(activeTask, approvalAction, opinion, true, {
          returnTo,
          returnNode,
        })}>
        <Descriptions size="small" column={1} bordered style={{ marginBottom: 16 }}>
          <Descriptions.Item label="单据">{activeTask.documentNo || '—'}　·　{activeTask.documentTypeName || TYPE_NAME[activeTask.documentType] || '单据'}</Descriptions.Item>
          <Descriptions.Item label="当前节点">{activeTask.nodeCode || '—'}</Descriptions.Item>
        </Descriptions>
        {approvalAction === 'RETURN' && <>
          <div className="approval-action-field">
            <Typography.Text>退回至</Typography.Text>
            <Select value={returnTo} onChange={(value) => setReturnTo(value)}>
              <Select.Option value="start">退回发起人（全链重跑，版本 +1）</Select.Option>
              <Select.Option value="node" disabled={!returnableNodes.length}>退回中间节点（保留意见，版本不变）</Select.Option>
            </Select>
          </div>
          {returnTo === 'node' && <div className="approval-action-field">
            <Typography.Text>退回节点</Typography.Text>
            <Select value={returnNode || undefined} placeholder="请选择退回节点" onChange={(value) => setReturnNode(value)}>
              {returnableNodes.map((step) => <Select.Option key={step.index} value={step.label}>{step.label}</Select.Option>)}
            </Select>
          </div>}
        </>}
        <div className="approval-action-field">
          <Typography.Text>审批意见</Typography.Text>
          <Input.TextArea rows={4} maxLength={1000} showCount value={opinion}
            placeholder={approvalAction === 'RETURN' ? '退回必须填写审批意见' : '通过可留空；如需说明可填写审批意见'}
            onChange={(event) => setOpinion(event.target.value)} />
        </div>
      </Modal>
    </section>}
  </Modal>;

  const selectedCount = selectedTaskIds.length;
  const rowSelection = isTodo ? {
    selectedRowKeys: selectedTaskIds,
    onChange: (keys) => setSelectedTaskIds(keys),
    getCheckboxProps: () => ({ disabled: busy }),
  } : undefined;

  return <>
  {!modalOnly && <div className="approval-center-page">
    <div className="page-heading approval-list-page-heading">
      <div className="approval-list-page-title">
        <Typography.Title level={3}>{TAB_TITLES[activeTab]}</Typography.Title>
        {canReadAllPreapprovals && <Button type="link"
          onClick={() => setPreapprovalViewPath(showPreapprovals ? null : location?.pathname)}>
          {showPreapprovals ? `返回${TAB_TITLES[routeTab]}` : '全部事前审批'}
        </Button>}
      </div>
    </div>

    <Card className="approval-filter-card" bordered={false}>
      <div className="voucher-filter-grid approval-filter-grid">
        <label>单据编号<Input value={draftFilters.documentNo} placeholder="请输入单据编号" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, documentNo: event.target.value }))} /></label>
        <label>业务类型<Input value={draftFilters.businessType} placeholder="请输入业务类型" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, businessType: event.target.value }))} /></label>
        <label>摘要<Input value={draftFilters.summary} placeholder="请输入摘要" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, summary: event.target.value }))} /></label>
        <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
          onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
        <Space className="voucher-filter-actions">
          <Button type="primary" onClick={() => { setPageNum(1); setFilters({ ...draftFilters }); setSelectedTaskIds([]); }}>查询</Button>
          <Button onClick={() => { setDraftFilters(EMPTY_APPROVAL_FILTERS); setFilters(EMPTY_APPROVAL_FILTERS); setPageNum(1); setSelectedTaskIds([]); setShowMoreFilters(false); }}>重置</Button>
        </Space>
        {showMoreFilters && <>
          {!showPreapprovals && <label className="approval-extra-filter">提单人<Input value={draftFilters.applicant} placeholder="请输入提单人" allowClear
            onChange={(event) => setDraftFilters((current) => ({ ...current, applicant: event.target.value }))} /></label>}
          {!isTodo && <label className="approval-extra-filter">状态<Select value={draftFilters.status || undefined} placeholder="请选择状态" allowClear
            onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>
            {statusOptions.map(([value, label]) => <Select.Option key={value} value={value}>{label}</Select.Option>)}
          </Select></label>}
        </>}
      </div>
    </Card>

    <Card className="approval-center-card" bordered={false}>
      <div className="voucher-list-heading">
        <b>{TAB_TITLES[activeTab]}列表</b>
        {isTodo && <Button type="link" className="approval-batch-action" icon={<CheckOutlined />} disabled={!selectedCount || busy}
          onClick={batchApprove}>批量通过所选{selectedCount ? '（' + selectedCount + '）' : ''}</Button>}
      </div>
      <Table rowKey={(row) => row.taskId || row.id || row.documentId || row.documentNo}
        rowSelection={rowSelection} columns={columns} dataSource={records} loading={listLoading || busy}
        pagination={{ current: pageNum, pageSize, total: totalRecords, showTotal: (count) => '共 ' + count + ' 条', onChange: (nextPage, nextSize) => { setPageNum(nextPage); setPageSize(nextSize); } }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={activeTab === 'todo' ? '暂无待办事项' : '暂无审批记录'} /> }}
        scroll={{ x: isTodo ? 1368 : 1188 }} />
    </Card>
  </div>}
  {approvalDetailModal}
  <ApprovalFlowTrackingModal visible={flowTrackingVisible} loading={flowTrackingLoading} data={flowTrackingData}
    title="流程跟踪" onCancel={() => setFlowTrackingVisible(false)} />
  </>;
}

export default connect()(Approvals);
