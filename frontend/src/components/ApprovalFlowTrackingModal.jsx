/** 审批流程跟踪弹窗：展示历史处理记录、当前待审批人员及后续节点具体审批人和状态。 */
import React from 'react';
import { Modal, Table, Tag } from 'antd';

/** 组装审批流程跟踪表格行：历史操作记录 + 当前待审批人员 + 后续节点具体审批人。 */
export function buildFlowTrackingRows(data) {
  if (!data) return [];
  const rows = [];
  const history = Array.isArray(data.history) ? data.history : [];
  history.forEach((item, index) => {
    const actionText = [item?.actionName, item?.actionCode].filter(Boolean).join(' ');
    const submitted = /提交|重新提交|CREATE|SUBMIT/i.test(actionText);
    const returned = !submitted && /退回|RETURN/i.test(actionText);
    const approved = !submitted && /通过|APPROVE/i.test(actionText);
    const action = submitted ? (/重新/.test(actionText) ? '重新提交' : '提交申请')
      : approved ? '审批通过' : returned ? '退回' : (item?.actionName || item?.actionCode || '处理');
    rows.push({
      key: 'history-' + index,
      stage: item?.nodeCode || item?.nodeName || (submitted ? '提单人' : '—'),
      handler: item?.actorName || item?.actorId || '—',
      status: submitted ? '已提交' : returned ? '已退回' : approved ? '已通过' : '已处理',
      action,
      time: item?.createdAt ? String(item.createdAt).replace('T', ' ').slice(0, 16) : '—',
      opinion: item?.opinion || '—',
    });
  });
  const pendingTasks = Array.isArray(data.pendingTasks) ? data.pendingTasks : [];
  pendingTasks.forEach((task, index) => {
    const candidates = Array.isArray(task?.candidateNames) ? task.candidateNames.filter(Boolean) : [];
    rows.push({
      key: 'pending-' + (task?.taskId || index),
      stage: task?.nodeName || data.currentNode || '审批节点',
      handler: candidates.length ? candidates.join('、') : (task?.assignedUserName || task?.assignedRole || '待审批人员'),
      status: '待审批',
      action: '待处理',
      time: '—',
      opinion: '—',
    });
  });
  const pendingSteps = pendingTasks.map((task) => task?.stepIndex).filter((value) => value !== null && value !== undefined);
  const currentPendingStep = pendingSteps.length ? Math.min(...pendingSteps) : null;
  const flow = Array.isArray(data.flow) ? data.flow : [];
  if (currentPendingStep !== null) {
    flow.forEach((step, index) => {
      const stepIndex = step?.stepIndex ?? index;
      if (stepIndex <= currentPendingStep) return;
      const approvers = Array.isArray(step?.approvers) ? step.approvers.filter(Boolean) : [];
      const roleText = step?.role || (Array.isArray(step?.roles) ? step.roles.filter(Boolean).join('、') : '');
      rows.push({
        key: 'upcoming-' + stepIndex,
        stage: step?.name || step?.nodeName || '审批节点',
        handler: approvers.length ? approvers.join('、') : (roleText || '—'),
        status: '待审批',
        action: '待处理',
        time: '—',
        opinion: '—',
      });
    });
  }
  return rows;
}

/** 渲染审批流程跟踪弹窗；loading 为读取接口时的加载态，data 为流程跟踪接口返回数据。 */
export default function ApprovalFlowTrackingModal({ visible, loading, data, onCancel, title = '审批流程跟踪' }) {
  return <Modal visible={visible} title={title} width={900} footer={null} onCancel={onCancel} destroyOnClose>
    <Table size="small" loading={loading} rowKey="key" pagination={false}
      dataSource={buildFlowTrackingRows(data)} scroll={{ x: 828, y: 460 }}
      locale={{ emptyText: '暂无流程记录' }} columns={[
        { title: '流程环节', dataIndex: 'stage', width: 135 },
        { title: '处理人（候选人员）', dataIndex: 'handler', width: 180, ellipsis: true, render: (value) => <span title={value}>{value}</span> },
        { title: '状态', dataIndex: 'status', width: 90, render: (value) => <Tag color={value === '待审批' ? 'blue' : value === '已退回' ? 'red' : 'green'}>{value}</Tag> },
        { title: '操作', dataIndex: 'action', width: 117 },
        { title: '处理时间', dataIndex: 'time', width: 149 },
        { title: '处理意见', dataIndex: 'opinion', ellipsis: true, render: (value) => <span title={value}>{value}</span> },
      ]} />
  </Modal>;
}
