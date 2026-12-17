/** 报销单列表与详情页面。 */
import React, { useEffect, useRef, useState } from 'react';
import { connect } from 'dva';
import { Button, Card, Input, message, Modal, Select, Space, Table, Tag, Typography } from 'antd';
import { DownOutlined, PlusOutlined, UpOutlined } from '@ant-design/icons';
import ApplicationFlow from '../components/ApplicationFlow';
import ApprovalFlowTrackingModal from '../components/ApprovalFlowTrackingModal';
import { api, reportRequestError } from '../services/api';
import { formatCnyAmount } from '../formatters';

const TYPE_NAME = { PREAPPROVAL: '事前审批', ADVANCE: '预付款', LOAN: '借支', REIMBURSEMENT: '报销' };
const STATUS_NAME = {
  DRAFT: '草稿', PENDING_APPROVAL: '审批中', CHANGE_PENDING: '变更审批中', RETURNED: '已退回',
  APPROVED: '已通过', EFFECTIVE: '已生效', CHANGED: '已变更', PAID: '已付款', ACCOUNTED: '已记账',
};
const STATUS_COLOR = {
  DRAFT: 'default', PENDING_APPROVAL: 'blue', CHANGE_PENDING: 'orange', RETURNED: 'red',
  APPROVED: 'green', EFFECTIVE: 'green', CHANGED: 'cyan', PAID: 'green', ACCOUNTED: 'purple',
};
const EMPTY_DOCUMENT_FILTERS = { documentNo: '', businessType: '', summary: '', status: '' };
const { Option } = Select;

/** 转换或呈现数据；关键参数：value。 */
function formatAccountingDate(value) {
  return value ? String(value).replace('T', ' ').slice(0, 10) : '—';
}

/** 实现此模块的界面或数据处理逻辑；关键参数：{ dispatch、list、loading、preapprovalOnly。 */
function Documents({ dispatch, list, loading, total, pageNum, pageSize, preapprovalOnly = false }) {
  const flowRef = useRef(null);
  const [showReport, setShowReport] = useState(false);
  const [draftFilters, setDraftFilters] = useState(EMPTY_DOCUMENT_FILTERS);
  const [filters, setFilters] = useState(EMPTY_DOCUMENT_FILTERS);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [flowTrackingVisible, setFlowTrackingVisible] = useState(false);
  const [flowTrackingLoading, setFlowTrackingLoading] = useState(false);
  const [flowTrackingData, setFlowTrackingData] = useState(null);
  /** 读取或请求数据；筛选条件由服务端执行。 */
  const load = (nextPage = 1, nextPageSize = pageSize || 10, applied = filters) => dispatch({
    type: 'documents/loadDocuments',
    payload: {
      ...(preapprovalOnly ? { type: 'PREAPPROVAL' } : {}),
      ...applied,
      pageNum: nextPage,
      pageSize: nextPageSize,
    },
  });
  useEffect(() => {
    const empty = EMPTY_DOCUMENT_FILTERS;
    setDraftFilters(empty);
    setFilters(empty);
    setShowMoreFilters(false);
    load(1, 10, empty);
  }, [dispatch, preapprovalOnly]);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const deleteDraft = (row) => {
    if (row.status !== 'DRAFT') return;
    const rowId = row.documentType + '-' + row.documentId;
    Modal.confirm({
      title: '删除草稿',
      content: '确定删除「' + (row.summary || row.documentNo) + '」吗？删除后无法恢复。',
      okText: '删除',
      cancelText: '取消',
      okButtonProps: { danger: true },
      onOk: async () => {
        setDeletingId(rowId);
        try {
          await api.deleteDocument(row.documentType, row.documentId);
          message.success('草稿已删除');
          load();
        } catch (error) {
          reportRequestError(error, '删除失败');
          throw error;
        } finally {
          setDeletingId(null);
        }
      },
    });
  };

  /** 打开流程跟踪弹窗，读取当前单据的流程步骤、待审批人员和历史记录。 */
  const openFlowTracking = async (row) => {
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

  const columns = [
    { title: '单据编号', dataIndex: 'documentNo', width: 171 },
    { title: '业务类型', dataIndex: 'documentType', width: 171, render: (value, row) => row.documentTypeName || row.businessTypeName || TYPE_NAME[value] || value },
    { title: preapprovalOnly ? '立项名' : '摘要', dataIndex: 'summary', ellipsis: true },
    { title: '项目/相对方', dataIndex: 'projectName', width: 160, ellipsis: true, render: (value, row) => value || row.businessObject || row.counterpartyName || row.contractNo || '—' },
    { title: '金额', dataIndex: 'totalAmount', width: 135, align: 'right', render: formatCnyAmount },
    { title: '状态', dataIndex: 'status', width: 108, render: (value) => <Tag color={STATUS_COLOR[value] || 'default'}>{STATUS_NAME[value] || value}</Tag> },
    { title: '创建时间', dataIndex: 'createdAt', width: 135, render: formatAccountingDate },
    { title: '操作', width: preapprovalOnly ? 239 : 219, render: (_, row) => <Space className="table-actions" size={8}>
      {row.status === 'DRAFT' ? <>
        <Button type="link" onClick={() => flowRef.current?.openDocument(row, false)}>编辑</Button>
        <Button type="link" danger loading={deletingId === row.documentType + '-' + row.documentId}
          onClick={() => deleteDraft(row)}>删除</Button>
      </> : row.status === 'RETURNED' ? <>
        <Button type="link" onClick={() => flowRef.current?.openDocument(row, true)}>查看</Button>
        <Button type="link" onClick={() => openFlowTracking(row)}>流程跟踪</Button>
        <Button type="link" onClick={() => flowRef.current?.openDocument(row, false)}>继续处理</Button>
      </> : <>
        <Button type="link" onClick={() => flowRef.current?.openDocument(row, true)}>查看</Button>
        <Button type="link" onClick={() => openFlowTracking(row)}>流程跟踪</Button>
        {preapprovalOnly && ['EFFECTIVE', 'CHANGED', 'APPROVED'].includes(row.status) &&
          <Button type="link" onClick={() => flowRef.current?.openChangeDocument(row)}>变更</Button>}
      </>}
    </Space> },
  ];

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const statusOptions = Object.entries(STATUS_NAME);
  return <>
    {!showReport && <div>
      <div className="page-heading">
        <div><Typography.Title level={3}>{preapprovalOnly ? '事前审批' : '我的申请单'}</Typography.Title></div>
        <Space>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => flowRef.current?.open()}>{preapprovalOnly ? '发起立项' : '创建报销或申请'}</Button>
        </Space>
      </div>
      <Card className="document-filter-card" bordered={false}>
        <div className="voucher-filter-grid">
          <label>单据编号<Input value={draftFilters.documentNo} placeholder="请输入单据编号" allowClear
            onChange={(event) => setDraftFilters((current) => ({ ...current, documentNo: event.target.value }))} /></label>
          <label>业务类型<Input value={draftFilters.businessType} placeholder="请输入业务类型" allowClear
            onChange={(event) => setDraftFilters((current) => ({ ...current, businessType: event.target.value }))} /></label>
          <label>{preapprovalOnly ? '立项名' : '摘要'}<Input value={draftFilters.summary} placeholder={preapprovalOnly ? '请输入立项名' : '请输入摘要'} allowClear
            onChange={(event) => setDraftFilters((current) => ({ ...current, summary: event.target.value }))} /></label>
          <Button type="link" className="filter-more-button" icon={showMoreFilters ? <UpOutlined /> : <DownOutlined />}
            onClick={() => setShowMoreFilters((visible) => !visible)}>{showMoreFilters ? '收起筛选' : '更多筛选'}</Button>
          <Space className="voucher-filter-actions">
            <Button type="primary" onClick={() => { const next = { ...draftFilters }; setFilters(next); load(1, pageSize || 10, next); }}>查询</Button>
            <Button onClick={() => { setDraftFilters(EMPTY_DOCUMENT_FILTERS); setFilters(EMPTY_DOCUMENT_FILTERS); setShowMoreFilters(false); load(1, pageSize || 10, EMPTY_DOCUMENT_FILTERS); }}>重置</Button>
          </Space>
          {showMoreFilters && <label>状态<Select value={draftFilters.status || undefined} placeholder="请选择状态" allowClear
            onChange={(value) => setDraftFilters((current) => ({ ...current, status: value || '' }))}>
            {statusOptions.map(([value, label]) => <Option key={value} value={value}>{label}</Option>)}
          </Select></label>}
        </div>
      </Card>
      <Card className="document-list-card" bordered={false} bodyStyle={{ padding: 0 }}>
        <div className="voucher-list-heading"><b>{preapprovalOnly ? '事前审批列表' : '申请单列表'}</b></div>
        <Table rowKey={(row) => row.documentType + '-' + row.documentId} loading={loading}
          rowClassName={(row) => row.status === 'RETURNED' ? 'document-row-returned' : ''}
          columns={columns} scroll={{ x: 1022 }} dataSource={list}
          pagination={{ current: pageNum, pageSize, total, showTotal: (count) => '共 ' + count + ' 条', onChange: (nextPage, nextPageSize) => load(nextPage, nextPageSize || pageSize || 10, filters) }} />
      </Card>
    </div>}
    <ApplicationFlow ref={flowRef} preapprovalOnly={preapprovalOnly} onPageChange={setShowReport} onComplete={load} />
    <ApprovalFlowTrackingModal visible={flowTrackingVisible} loading={flowTrackingLoading} data={flowTrackingData}
      title="流程跟踪" onCancel={() => setFlowTrackingVisible(false)} />
  </>;
}

export default connect(({ documents }) => ({ list: documents.list, loading: documents.loading, total: documents.total, pageNum: documents.pageNum, pageSize: documents.pageSize }))(Documents);
