/** 事前审批单的预算补充申请记录列表（按申请顺序依次展示，含补充审批中的申请）。 */
import React from 'react';
import { Tag } from 'antd';
import { formatCnyAmount } from '../formatters';

const STATUS_TEXT = { PENDING: '审批中', APPROVED: '已通过', RETURNED: '已退回' };
const STATUS_COLOR = { PENDING: 'orange', APPROVED: 'green', RETURNED: 'red' };

/** 补充记录状态：历史记录未存 status 时按已通过处理。 */
export function budgetSupplementStatus(item) {
  return String(item?.status || 'APPROVED').toUpperCase();
}

export default function BudgetSupplementRecords({ records }) {
  const list = Array.isArray(records) ? records : [];
  if (!list.length) return null;
  return <div className="budget-supplement-records">
    <table className="budget-supplement-table">
      <thead>
        <tr>
          <th>序号</th>
          <th>状态</th>
          <th>申请时间</th>
          <th>申请人</th>
          <th>追加金额</th>
          <th>补充前额度</th>
          <th>补充后额度</th>
          <th>申请原因</th>
        </tr>
      </thead>
      <tbody>
        {list.map((item, index) => {
          const status = budgetSupplementStatus(item);
          return <tr key={item.changeId || index}>
            <td>{item.sequence ?? index + 1}</td>
            <td><Tag color={STATUS_COLOR[status] || 'default'}>{STATUS_TEXT[status] || status}</Tag></td>
            <td>{item.appliedAt || '—'}</td>
            <td>{item.applicantName || item.applicantId || '—'}</td>
            <td>{formatCnyAmount(item.additionalAmount)}</td>
            <td>{formatCnyAmount(item.previousAmount)}</td>
            <td>{formatCnyAmount(item.amountAfter)}</td>
            <td className="budget-supplement-reason">{item.reason || '—'}</td>
          </tr>;
        })}
      </tbody>
    </table>
  </div>;
}
