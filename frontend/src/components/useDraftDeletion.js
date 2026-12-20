import { useState } from 'react';
import { Modal, message } from 'antd';
import { api, reportRequestError } from '../services/api';

export default function useDraftDeletion(reload) {
  const [deletingId, setDeletingId] = useState(null);

  const deleteDraft = (row) => Modal.confirm({
    title: '删除草稿',
    content: '确定删除「' + (row.summary || row.documentNo) + '」吗？删除后无法恢复。',
    okText: '删除',
    cancelText: '取消',
    okButtonProps: { danger: true },
    onOk: async () => {
      setDeletingId(row.documentType + '-' + row.documentId);
      try {
        await api.deleteDocument(row.documentType, row.documentId);
        message.success('草稿已删除');
        reload();
      } catch (error) {
        reportRequestError(error, '删除失败');
        throw error;
      } finally {
        setDeletingId(null);
      }
    },
  });

  return { deletingId, deleteDraft };
}
