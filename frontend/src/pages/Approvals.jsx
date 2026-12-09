/** 待审批列表和审批操作页面。 */
import React, { useEffect, useRef, useState } from 'react';
import { connect } from 'dva';
import { Button, Card, Descriptions, Empty, Input, message, Modal, Select, Space, Spin, Table, Tag, Typography } from 'antd';
import { CheckOutlined, DownOutlined, UpOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';
import { findConfigNode } from '../services/configSeed';
import { formatCnyAmount } from '../formatters';
import { VoucherEntriesPreview } from './Vouchers';

const TYPE_NAME = { PREAPPROVAL: '事前审批', ADVANCE: '预付款', LOAN: '借支', REIMBURSEMENT: '报销' };
const HIDDEN_FORM_FIELDS = new Set(['summary', 'amount', 'totalAmount', 'department', 'accountSetCode', 'expenseItems', 'invoiceItems', 'businessTypeName', 'sourcePreapprovalId', 'sourceAdvanceDocumentNo', 'offsetAmount', 'prepaymentOffsetAmount', 'prepaidOffsetAmount']);
const TAB_PATHS = { todo: '/approvals', done: '/approvals/done', history: '/approvals/history' };
const TAB_TITLES = { todo: '我的待办', done: '我的已办', history: '审批历史' };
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

/** 转换或呈现数据；关键参数：value、field。 */
function formatDetailValue(value, field) {
  if (value === null || value === undefined || value === '') return '—';
  if (field?.type === 'amount' || ['amount', 'totalAmount', 'budget', 'committed', 'paid', 'available'].includes(field?.key)) {
    return formatCnyAmount(value);
  }
  if (field?.type === 'number') return String(value);
  if (field?.type === 'file' && typeof value === 'object') return value.name || value.fileName || '附件';
  if (field?.type === 'table' && Array.isArray(value)) return value.map((row) => Object.entries(row || {}).map(([key, item]) => key + '：' + item).join(' / ')).join('；');
  if (Array.isArray(value)) return value.map((item) => typeof item === 'object' ? JSON.stringify(item) : String(item)).join('、');
  if (typeof value === 'object') return JSON.stringify(value);
  return String(value);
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

/** 实现此模块的界面或数据处理逻辑；关键参数：item。 */
function isSubmissionHistory(item) {
  return /提交|重新提交|CREATE|SUBMIT/i.test([item?.actionName, item?.actionCode].filter(Boolean).join(' '));
}

/** 实现此模块的界面或数据处理逻辑；关键参数：item。 */
function historyActionName(item) {
  const action = item?.actionName || item?.actionCode || '';
  if (/CREATE|SUBMIT/i.test(action)) return /重新/.test(action) ? '重新提交' : '提交申请';
  if (/APPROVE/i.test(action)) return '审批通过';
  if (/RETURN/i.test(action)) return '退回';
  return action || '处理';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value、configuredNodes。 */
function configuredNodeName(value, configuredNodes = []) {
  if (!value) return '';
  const raw = typeof value === 'string' ? value : approvalStepLabel(value);
  const matched = configuredNodes.find((node) => {
    const names = [node.id, node.name, node.nodeName, node.yesRoute, node.noRoute].filter(Boolean).map(String);
    return names.includes(String(raw)) || (node.name && String(raw).startsWith(node.name + ' · '));
  });
  return matched?.name || matched?.nodeName || raw;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：flow、history、task、configuredNodes、includeCurrentStep。 */
function buildFlowTrackingRows(flow, history, task, configuredNodes = [], includeCurrentStep = false) {
  const runtimeNodes = (flow || []).map((step) => approvalStepLabel(step));
  const startNode = configuredNodes.find((node) => node.type === 'start');
  const startLabel = startNode?.name || startNode?.nodeName || runtimeNodes.find((label) => /提单人|发起人/.test(label)) || '提单人';
  const currentRuntimeIndex = runtimeNodes.findIndex((label) => label === task?.nodeCode);
  const currentDesignerName = configuredNodeName(task?.nodeCode, configuredNodes);
  const currentConfigIndex = configuredNodes.findIndex((node) => (node.name || node.nodeName) === currentDesignerName);
  const previousRuntimeNode = currentRuntimeIndex > 1 ? runtimeNodes[currentRuntimeIndex - 1] : '';
  const previousConfiguredNode = currentConfigIndex > 1
    ? configuredNodes.slice(0, currentConfigIndex).filter((node) => !['start', 'end'].includes(node.type)).slice(-1)[0]?.name
    : '';
  const fallbackStage = previousRuntimeNode
    ? configuredNodeName(previousRuntimeNode, configuredNodes)
    : previousConfiguredNode || currentDesignerName || runtimeNodes[currentRuntimeIndex] || '—';

  const rows = (history || []).map((item, index) => ({ item, index }))
    .sort((a, b) => String(a.item?.createdAt || a.item?.operatedAt || '').localeCompare(String(b.item?.createdAt || b.item?.operatedAt || '')) || a.index - b.index)
    .map(({ item, index }) => {
      const submitted = isSubmissionHistory(item);
      const rawStage = item?.nodeCode || item?.nodeName || item?.returnNode;
      const stage = submitted ? startLabel : configuredNodeName(rawStage, configuredNodes) || fallbackStage;
      const action = historyActionName(item);
      const status = submitted ? '已提交' : /退回|RETURN/i.test([item?.actionName, item?.actionCode].join(' ')) ? '已退回'
        : /通过|APPROVE/i.test([item?.actionName, item?.actionCode].join(' ')) ? '已通过' : '已处理';
      return {
        key: item?.id || 'history-' + index,
        stage,
        handler: item?.actorName || (item?.actorId === 'demo.applicant' ? task?.applicantName : item?.actorId) || task?.applicantName || '—',
        status,
        action,
        time: formatSubmissionDate(item?.createdAt || item?.operatedAt),
        opinion: item?.opinion || '—',
      };
    });

  if (includeCurrentStep && task?.nodeCode) {
    const assignees = Array.isArray(task.assigneeNames) ? task.assigneeNames.filter(Boolean).join('、') : '';
    rows.push({
      key: 'current-' + (task.taskId || task.documentId || task.nodeCode),
      stage: currentDesignerName || configuredNodeName(task.nodeCode, configuredNodes) || task.nodeCode,
      handler: assignees || task.assigneeName || task.assignedRole || '当前处理人',
      status: '处理中',
      action: '待处理',
      time: formatSubmissionDate(currentNodeArrivalTime(task)),
      opinion: '—',
    });
  }

  return rows;
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ dispatch、location、history }。 */
function Approvals({ dispatch, location, history }) {
  const activeTab = Object.keys(TAB_PATHS).find((key) => TAB_PATHS[key] === location?.pathname) || 'todo';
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
  const [busy, setBusy] = useState(false);
  const [activeTask, setActiveTask] = useState(null);
  const [approvalDetail, setApprovalDetail] = useState(null);
  const [formConfig, setFormConfig] = useState(null);
  const [documentConfig, setDocumentConfig] = useState(null);
  const [flowDefinition, setFlowDefinition] = useState(null);
  const [linkedProject, setLinkedProject] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [opinion, setOpinion] = useState('');
  const [approvalAction, setApprovalAction] = useState(null);
  const [flowTrackingVisible, setFlowTrackingVisible] = useState(false);
  const [returnTo, setReturnTo] = useState('start');
  const [returnNode, setReturnNode] = useState('');
  const detailRequestId = useRef(0);
  const voucherRequestId = useRef(0);
  const [voucherVisible, setVoucherVisible] = useState(false);
  const [voucherLoading, setVoucherLoading] = useState(false);
  const [voucherData, setVoucherData] = useState(null);
  const [voucherError, setVoucherError] = useState('');

  useEffect(() => {
    let current = true;
    setListLoading(true);
    setSelectedTaskIds([]);
    api.listApprovalRecords(activeTab, activeTab === 'history' ? {} : { pageNum, pageSize }).then((result) => {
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
  }, [activeTab, refreshToken, pageNum, pageSize]);

  useEffect(() => {
    setPageNum(1);
    setDraftFilters(EMPTY_APPROVAL_FILTERS);
    setFilters(EMPTY_APPROVAL_FILTERS);
    setShowMoreFilters(false);
  }, [activeTab]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openApproval = async (row) => {
    const requestId = ++detailRequestId.current;
    setActiveTask(row);
    setApprovalDetail(null);
    setFormConfig(null);
    setDocumentConfig(null);
    setFlowDefinition(null);
    setLinkedProject(null);
    setOpinion('');
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    setReturnTo('start');
    setReturnNode('');
    setDetailLoading(true);
    try {
      const detail = await api.getDocument(row.documentType, row.documentId);
      if (requestId !== detailRequestId.current) return;
      setApprovalDetail(detail);
      const document = detail?.document || row;
      const flowId = document.formId || document.businessTypeId || row.businessTypeId || row.documentType;
      const [catalog, loadedFlow] = await Promise.all([
        api.getPublishedConfigCatalog().catch(() => api.getConfigCatalog().catch(() => [])),
        api.getFlow(flowId).catch(() => null),
      ]);
      if (requestId !== detailRequestId.current) return;
      const configNode = findConfigNode(catalog, document.businessTypeId || document.formId || row.businessTypeId || row.documentType)?.node || null;
      setDocumentConfig(configNode);
      setFlowDefinition(loadedFlow);
      if (configNode?.other?.requirePreapproval === true) {
        const sourceNo = document.sourcePreapprovalNo || detail?.formData?.sourcePreapprovalId || document.formData?.sourcePreapprovalId;
        if (sourceNo) {
          const [preapprovals, projectRows] = await Promise.all([
            api.listDocuments({ type: 'PREAPPROVAL' }).catch(() => []),
            api.listProjectLedger().catch(() => []),
          ]);
          if (requestId !== detailRequestId.current) return;
          let sourceDocument = (preapprovals || []).find((item) => String(item.documentNo) === String(sourceNo) || String(item.documentId) === String(sourceNo));
          let projectRow = (projectRows || []).find((item) => [item.documentNo, item.preapprovalNo, item.registrationNo].some((value) => String(value || '') === String(sourceNo)));
          if (!sourceDocument && projectRow?.documentNo) {
            sourceDocument = (preapprovals || []).find((item) => String(item.documentNo) === String(projectRow.documentNo));
          }
          if (!projectRow && sourceDocument) {
            projectRow = (projectRows || []).find((item) => String(item.documentNo) === String(sourceDocument.documentNo) || String(item.preapprovalNo) === String(sourceDocument.documentNo));
          }
          setLinkedProject({ document: sourceDocument || null, ledger: projectRow || null });
        }
      }
      if (detail?.document?.formVersionId) {
        try {
          const loadedForm = await api.getFormVersion(detail.document.formId || detail.document.businessTypeId || row.documentType, detail.document.formVersionId);
          if (requestId === detailRequestId.current) setFormConfig(loadedForm);
        } catch (_) {
          // If a historical form version is unavailable, show the saved form data as-is.
        }
      }
    } catch (error) {
      if (requestId === detailRequestId.current) {
        reportRequestError(error, '单据详情加载失败');
        setApprovalDetail({ document: row, formData: row.formData || {}, history: row.history || [] });
      }
    } finally {
      if (requestId === detailRequestId.current) setDetailLoading(false);
    }
  };

  useEffect(() => {
    detailRequestId.current += 1;
    voucherRequestId.current += 1;
    setActiveTask(null);
    setApprovalDetail(null);
    setDetailLoading(false);
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    setVoucherVisible(false);
    setVoucherLoading(false);
  }, [location?.pathname]);

  useEffect(() => {
    const task = location?.state?.approvalTask;
    if (!task) return;
    openApproval(task);
    history?.replace({
      pathname: location.pathname,
      search: location.search,
      hash: location.hash,
      state: location.state.returnPath ? { returnPath: location.state.returnPath } : undefined,
    });
  }, [location?.key]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row、actionCode、approvalOpinion、closeDetail、actionOptions。 */
  const processApproval = async (row, actionCode, approvalOpinion = '', closeDetail = false, actionOptions = {}) => {
    if (busy) return;
    if (actionCode === 'RETURN' && !approvalOpinion.trim()) {
      message.error('请填写退回意见');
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
      }
    } catch (error) {
      reportRequestError(error, '审批处理失败');
    } finally {
      setBusy(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const openVoucher = async () => {
    if (!activeTask || activeTask.documentType === 'PREAPPROVAL') return;
    const requestId = ++voucherRequestId.current;
    setVoucherVisible(true);
    setVoucherLoading(true);
    setVoucherData(null);
    setVoucherError('');
    try {
      const result = await api.getVoucherPreview(activeTask.documentType, activeTask.documentId);
      if (requestId !== voucherRequestId.current) return;
      const preview = result?.voucher || result;
      if (!preview || !(preview.lines || preview.entries || preview.details)) {
        setVoucherError('暂无可预览的记账凭证');
      } else {
        setVoucherData({
          ...activeTask,
          ...preview,
          documentNo: preview.documentNo || activeTask.documentNo,
          documentType: preview.documentType || activeTask.documentType,
          documentTypeName: preview.documentTypeName || activeTask.documentTypeName || TYPE_NAME[activeTask.documentType],
          amount: preview.amount ?? activeTask.totalAmount,
          totalAmount: preview.totalAmount ?? activeTask.totalAmount,
        });
      }
    } catch (error) {
      if (requestId === voucherRequestId.current) reportRequestError(error, '凭证加载失败');
    } finally {
      if (requestId === voucherRequestId.current) setVoucherLoading(false);
    }
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const closeVoucher = () => {
    voucherRequestId.current += 1;
    setVoucherVisible(false);
    setVoucherLoading(false);
  };

  /** 实现此模块的界面或数据处理逻辑；无输入参数。 */
  const runBatchApproval = async () => {
    const selected = records.filter((row) => selectedTaskIds.includes(row.taskId));
    if (!selected.length || busy) return;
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
  const businessTypes = [...new Set(records.map(approvalBusinessType).filter((value) => value && value !== '—'))];
  const statusOptions = [...new Set(records.map(approvalStatus).filter((value) => value && value !== '—'))];
  /** 实现此模块的界面或数据处理逻辑；关键参数：value、keyword。 */
  const includesText = (value, keyword) => String(value || '').toLowerCase().includes(keyword.trim().toLowerCase());
  const filteredRecords = records.filter((row) =>
    (!filters.documentNo || includesText(row.documentNo, filters.documentNo))
    && (!filters.businessType || approvalBusinessType(row) === filters.businessType)
    && (!filters.summary || includesText(row.summary, filters.summary))
    && (!filters.applicant || includesText(row.applicantName || row.applicant, filters.applicant))
    && (!filters.status || isTodo || approvalStatus(row) === filters.status));
  const columns = isTodo ? [
    { title: '单据号码', dataIndex: 'documentNo', width: 167 },
    { title: '业务类型', dataIndex: 'documentTypeName', width: 149, render: (_, row) => approvalBusinessType(row) },
    { title: '摘要', dataIndex: 'summary', ellipsis: true, width: 198 },
    { title: '提单人', dataIndex: 'applicantName', width: 86, render: (value, row) => value || row.applicant || '—' },
    { title: '账套', dataIndex: 'accountSetName', width: 126, render: (value, row) => value || row.accountSet || row.accountSetCode || '—' },
    { title: '金额', dataIndex: 'totalAmount', width: 126, align: 'right', render: formatCnyAmount },
    { title: '当前节点', dataIndex: 'nodeCode', width: 131, render: (value) => <Tag color="blue">{value || '待审批'}</Tag> },
    { title: '提报时间', dataIndex: 'currentNodeAt', width: 198, render: (_, row) => <span>{formatSubmissionDate(currentNodeArrivalTime(row))}{isOverdue(row) && <Tag className="approval-overtime-tag" color="red">超时</Tag>}</span> },
    { title: '操作', width: 131, render: (_, row) => <Space className="table-actions" size={10}>
      <Button type="link" disabled={busy} onClick={() => openApproval(row)}>审批</Button>
      <Button type="link" disabled={busy} onClick={() => processApproval(row, 'APPROVE', '一键通过')}>一键通过</Button>
    </Space> },
  ] : [
    { title: '单据号码', dataIndex: 'documentNo', width: 167 },
    { title: '业务类型', dataIndex: 'documentTypeName', width: 149, render: (_, row) => approvalBusinessType(row) },
    { title: '摘要', dataIndex: 'summary', ellipsis: true, width: 207 },
    { title: '提单人', dataIndex: 'applicantName', width: 90, render: (value, row) => value || row.applicant || '—' },
    { title: '金额', dataIndex: 'totalAmount', width: 131, align: 'right', render: formatCnyAmount },
    { title: '状态', dataIndex: 'status', width: 113, render: (_, row) => <Tag color={statusColor(approvalStatus(row))}>{approvalStatus(row)}</Tag> },
    { title: '提报时间', dataIndex: 'submittedAt', width: 162, render: (_, row) => formatSubmissionDate(row.submittedAt || row.createdAt || row.updatedAt) },
    { title: '操作', width: 68, render: (_, row) => <Button type="link" className="approval-view-action" onClick={() => openApproval(row)}>查看</Button> },
  ];

  const detailDocument = approvalDetail?.document || {};
  const formData = approvalDetail?.formData || {};
  const configuredFields = formConfig?.schema?.fields || [];
  const customFields = configuredFields.length
    ? configuredFields.filter((field) => !HIDDEN_FORM_FIELDS.has(field.key) && formData[field.key] !== undefined).map((field) => ({ ...field, value: formData[field.key] }))
    : Object.entries(formData).filter(([key]) => !HIDDEN_FORM_FIELDS.has(key)).map(([key, value]) => ({ key, label: key, value }));
  const invoiceRows = Array.isArray(formData.expenseItems) ? formData.expenseItems : Array.isArray(formData.invoiceItems) ? formData.invoiceItems : [];
  const invoiceDetails = Array.isArray(approvalDetail?.invoiceDetails) ? approvalDetail.invoiceDetails : [];
  const invoiceDetailMap = new Map(invoiceDetails.map((item) => [String(item.invoiceNo || '').toUpperCase(), item]));
  const invoiceCheckEnabled = documentConfig?.other?.needInvoice === true;
  const linkedProjectEnabled = documentConfig?.other?.requirePreapproval === true;
  const sourceDocument = linkedProject?.document;
  const projectLedger = linkedProject?.ledger;
  const linkedProjectName = projectLedger?.projectName || sourceDocument?.formData?.projectName || sourceDocument?.formData?.projectCode || sourceDocument?.summary || formData.sourcePreapprovalId;
  const projectBudget = projectLedger?.projectAmount || projectLedger?.estimatedTaxInclusiveAmount || sourceDocument?.totalAmount || sourceDocument?.formData?.amount || sourceDocument?.formData?.totalAmount;
  const projectUsed = projectLedger?.reimbursedAmount ?? projectLedger?.committed;
  const offsetAmount = formData.offsetAmount ?? formData.prepaymentOffsetAmount ?? formData.prepaidOffsetAmount ?? formData.offset ?? 0;
  const advanceDocumentNo = formData.sourceAdvanceDocumentNo || formData.prepaymentDocumentNo || formData.prepayDocumentNo || formData.relatedAdvanceDocumentNo;
  const approvalFlow = Array.isArray(activeTask?.approvalFlow) && activeTask.approvalFlow.length
    ? activeTask.approvalFlow : [activeTask?.nodeCode || '当前审批人'];
  const currentStep = approvalFlow.findIndex((step) => approvalStepLabel(step) === activeTask?.nodeCode);
  const detailHistory = Array.isArray(approvalDetail?.history) ? approvalDetail.history : [];
  const flowTrackingRows = buildFlowTrackingRows(
    approvalFlow,
    detailHistory,
    activeTask,
    flowDefinition?.nodes || [],
    activeTab === 'todo',
  );
  const canTakeAction = activeTab === 'todo';
  const returnableNodes = approvalFlow.map((step, index) => ({ index, label: approvalStepLabel(step) }))
    .filter((step) => step.index > 0 && !/完成|结束/.test(step.label) && (currentStep < 0 || step.index >= currentStep));
  /** 实现此模块的界面或数据处理逻辑；关键参数：action。 */
  const openActionDialog = (action) => {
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
    voucherRequestId.current += 1;
    setActiveTask(null);
    setApprovalAction(null);
    setFlowTrackingVisible(false);
    setVoucherVisible(false);
    setVoucherLoading(false);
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
                <Descriptions.Item label="账套">{detailDocument.accountSetName || detailDocument.accountSetCode || activeTask.accountSetName || activeTask.accountSetCode || '—'}</Descriptions.Item>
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

            <Card title="费用明细" bordered={false}>
              {invoiceCheckEnabled ? <Table size="small" rowKey={(row, index) => row.id || index} pagination={false} dataSource={invoiceRows}
                scroll={{ x: 990 }} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无发票校验明细" /> }} columns={[
                { title: '项目名称', dataIndex: 'projectName', width: 144, render: (value, row) => value || row.feeType || '—' },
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
              ]} /> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="此单据未启用发票校验" />}
            </Card>

            <Card title="关联立项与冲抵" bordered={false}>
              {!linkedProjectEnabled ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="此单据未启用关联立项" /> : formData.sourcePreapprovalId ? <div className="approval-offset-grid">
                <div className="approval-offset-box">
                  <Typography.Text type="secondary">关联立项</Typography.Text>
                  <Typography.Text strong>{linkedProjectName || '—'}</Typography.Text>
                  <Typography.Text type="secondary">立项参考额度 {formatCnyAmount(projectBudget)}　累计发生 {formatCnyAmount(projectUsed)}</Typography.Text>
                </div>
                <div className="approval-offset-box">
                  <Typography.Text type="secondary">关联预付款</Typography.Text>
                  <Typography.Text strong>{advanceDocumentNo || '—'}</Typography.Text>
                  <Typography.Text type="secondary">{advanceDocumentNo ? '可冲抵余额按预付款单校验（硬拦截）' : '未关联预付款'}</Typography.Text>
                </div>
                <div className="approval-offset-box">
                  <Typography.Text type="secondary">本次冲抵</Typography.Text>
                  <Typography.Text strong className="approval-offset-amount">{formatCnyAmount(offsetAmount)}</Typography.Text>
                  <Typography.Text type="secondary">冲抵跟立项单走：立项、预付款与报销关联</Typography.Text>
                </div>
              </div> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="未关联立项（按单据配置决定是否必填）" />}
            </Card>
          </div>

        </div>
      </Spin>
      <div className="approval-detail-footer">
        <span>当前节点：<b>{activeTask.nodeCode || '—'}</b></span>
        <Space>
          {activeTask.documentType !== 'PREAPPROVAL' && <Button disabled={voucherLoading || detailLoading} onClick={openVoucher}>预览凭证</Button>}
          <Button type="primary" disabled={detailLoading} onClick={() => setFlowTrackingVisible(true)}>流程跟踪</Button>
          {canTakeAction && <>
            <Button danger disabled={busy} onClick={() => openActionDialog('RETURN')}>退回</Button>
            <Button type="primary" disabled={busy} onClick={() => openActionDialog('APPROVE')}>通过</Button>
          </>}
        </Space>
      </div>
      <Modal visible={!!approvalAction} title="审批处理" width={480} onCancel={() => !busy && setApprovalAction(null)} maskClosable={!busy}
        okText="确定" cancelText="取消" confirmLoading={busy}
        okButtonProps={{ danger: approvalAction === 'RETURN', disabled: approvalAction === 'RETURN' && (!opinion.trim() || (returnTo === 'node' && !returnNode)) }}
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
      <Modal visible={flowTrackingVisible} title="流程跟踪" width={900} footer={null}
        onCancel={() => setFlowTrackingVisible(false)} destroyOnClose>
        <Table size="small" rowKey="key" pagination={false} dataSource={flowTrackingRows}
          scroll={{ x: 828, y: 460 }} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无流程记录" /> }} columns={[
          { title: '流程环节', dataIndex: 'stage', width: 135 },
          { title: '处理人', dataIndex: 'handler', width: 135 },
          { title: '状态', dataIndex: 'status', width: 90, render: (value) => <Tag color={value === '处理中' ? 'blue' : value === '已退回' ? 'red' : value === '待处理' || value === '待完成' ? 'default' : 'green'}>{value}</Tag> },
          { title: '操作', dataIndex: 'action', width: 117 },
          { title: '处理时间', dataIndex: 'time', width: 149 },
          { title: '处理意见', dataIndex: 'opinion', ellipsis: true, render: (value) => <Typography.Text title={value}>{value}</Typography.Text> },
        ]} />
      </Modal>
      <Modal className="voucher-detail-modal" visible={voucherVisible} title="凭证分录" width="min(1060px, 94vw)"
        onCancel={closeVoucher} footer={<Button onClick={closeVoucher}>关闭</Button>} destroyOnClose
        bodyStyle={{ maxHeight: 'calc(88vh - 100px)', overflowY: 'auto' }}>
        {voucherError ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={voucherError} />
          : <Spin spinning={voucherLoading}>{voucherData && <VoucherEntriesPreview row={voucherData} />}</Spin>}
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
  <div className="approval-center-page">
    <div className="page-heading approval-list-page-heading">
      <div className="approval-list-page-title">
        <Typography.Title level={3}>{TAB_TITLES[activeTab]}</Typography.Title>
        {isTodo && <Typography.Text type="secondary">站内待办 · 超过 24 小时未处理标记「超时」</Typography.Text>}
      </div>
    </div>

    <Card className="approval-filter-card" bordered={false}>
      <div className="voucher-filter-grid approval-filter-grid">
        <label>单据编号<Input value={draftFilters.documentNo} placeholder="请输入单据编号" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, documentNo: event.target.value }))} /></label>
        <label>业务类型<Select value={draftFilters.businessType || undefined} placeholder="请选择业务类型" allowClear
          onChange={(value) => setDraftFilters((current) => ({ ...current, businessType: value || '' }))}>
          {businessTypes.map((value) => <Select.Option key={value} value={value}>{value}</Select.Option>)}
        </Select></label>
        <label>摘要<Input value={draftFilters.summary} placeholder="请输入摘要" allowClear
          onChange={(event) => setDraftFilters((current) => ({ ...current, summary: event.target.value }))} /></label>
        <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
          onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
        <Space className="voucher-filter-actions">
          <Button type="primary" onClick={() => { setFilters({ ...draftFilters }); setSelectedTaskIds([]); }}>查询</Button>
          <Button onClick={() => { setDraftFilters(EMPTY_APPROVAL_FILTERS); setFilters(EMPTY_APPROVAL_FILTERS); setSelectedTaskIds([]); setShowMoreFilters(false); }}>重置</Button>
        </Space>
        {showMoreFilters && <>
          <label className="approval-extra-filter">提单人<Input value={draftFilters.applicant} placeholder="请输入提单人" allowClear
            onChange={(event) => setDraftFilters((current) => ({ ...current, applicant: event.target.value }))} /></label>
          {!isTodo && <label className="approval-extra-filter">状态<Select value={draftFilters.status || undefined} placeholder="请选择状态" allowClear
            onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>
            {statusOptions.map((value) => <Select.Option key={value} value={value}>{value}</Select.Option>)}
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
        rowSelection={rowSelection} columns={columns} dataSource={filteredRecords} loading={listLoading || busy}
        pagination={{ current: pageNum, pageSize, total: totalRecords, showTotal: (count) => '共 ' + count + ' 条', onChange: (nextPage, nextSize) => { setPageNum(nextPage); setPageSize(nextSize); } }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={activeTab === 'todo' ? '暂无待办事项' : '暂无审批记录'} /> }}
        scroll={{ x: isTodo ? 1368 : 1188 }} />
    </Card>
  </div>
  {approvalDetailModal}
  </>;
}

export default connect()(Approvals);
