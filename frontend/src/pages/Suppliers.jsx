/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import React, { useEffect, useState } from 'react';
import { Button, Card, Empty, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd';
import { PlusOutlined } from '@ant-design/icons';
import { api, reportRequestError } from '../services/api';

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function maskPhone(value) {
  const phone = String(value || '').replace(/\s/g, '');
  return phone.length < 7 ? String(value || '—') : phone.slice(0, 3) + '****' + phone.slice(-4);
}

/** 实现此模块的界面或数据处理逻辑；关键参数：value。 */
function maskAccount(value) {
  const account = String(value || '').replace(/\s/g, '');
  return account.length < 8 ? String(value || '—') : account.slice(0, 4) + ' **** **** ' + account.slice(-4);
}

export default function Suppliers() {
  const [rows, setRows] = useState([]);
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [form] = Form.useForm();

  /** 读取或请求数据；无输入参数。 */
  const load = async () => {
    setLoading(true);
    try { setRows(await api.listSuppliers() || []); }
    catch (failure) { reportRequestError(failure, '供应商列表加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const openForm = (row) => {
    form.resetFields();
    form.setFieldsValue(row || { status: '启用' });
    setDialog({ row });
  };

  /** 提交或保存数据；无输入参数。 */
  const save = async () => {
    let values;
    try { values = await form.validateFields(); } catch { return; }
    if (rows.some((row) => row.id !== dialog.row?.id && row.code.trim().toLowerCase() === values.code.trim().toLowerCase())) {
      message.error('供应商编码已存在');
      return;
    }
    setBusy(true);
    try {
      await api.saveSupplier(dialog.row?.id, values);
      message.success(dialog.row ? '供应商信息已更新' : '供应商已新增');
      setDialog(null);
      await load();
    } catch (failure) { reportRequestError(failure, '保存失败'); }
    finally { setBusy(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const toggleStatus = async (row) => {
    setBusy(true);
    try {
      const { id, ...values } = row;
      values.status = row.status === '启用' ? '停用' : '启用';
      await api.saveSupplier(id, values);
      message.success(values.status === '启用' ? '供应商已启用' : '供应商已停用');
      await load();
    } catch (failure) { reportRequestError(failure, '状态更新失败'); }
    finally { setBusy(false); }
  };

  /** 实现此模块的界面或数据处理逻辑；关键参数：row。 */
  const deleteSupplier = (row) => Modal.confirm({
    title: '删除供应商',
    content: '确定删除供应商「' + row.name + '」吗？删除后无法恢复。',
    okText: '删除',
    cancelText: '取消',
    okButtonProps: { danger: true },
    onOk: async () => {
      setBusy(true);
      try {
        await api.deleteSupplier(row.id);
        message.success('供应商已删除');
        await load();
      } catch (failure) {
        reportRequestError(failure, '删除供应商失败');
        throw failure;
      } finally { setBusy(false); }
    },
  });

  const columns = [
    { title: '供应商编码', dataIndex: 'code', width: 108, render: (value) => <span className="catalog-code">{value}</span> },
    { title: '供应商名称', dataIndex: 'name', width: 252 },
    { title: '纳税人识别号', dataIndex: 'tax', width: 162, render: (value) => value || '—' },
    { title: '开户行', dataIndex: 'bank', width: 108, render: (value) => value || '—' },
    { title: '银行账号', dataIndex: 'acct', width: 162, render: (value) => <span className="catalog-code">{maskAccount(value)}</span> },
    { title: '联系人', dataIndex: 'contact', width: 90, render: (value) => value || '—' },
    { title: '联系电话', dataIndex: 'phone', width: 117, render: (value) => <span className="catalog-code">{maskPhone(value)}</span> },
    { title: '状态', dataIndex: 'status', width: 81, render: (value) => <Tag color={value === '启用' ? 'green' : 'default'}>{value}</Tag> },
    { title: '操作', key: 'action', width: 154, render: (_, row) => <Space className="table-actions catalog-actions" size={10}>
      <Button type="link" className="catalog-action-link" onClick={() => openForm(row)}>编辑</Button>
      <Button type="link" className={'catalog-action-link' + (row.status === '启用' ? ' catalog-action-danger' : '')} onClick={() => toggleStatus(row)}>{row.status === '启用' ? '停用' : '启用'}</Button>
      <Button type="link" danger className="catalog-action-link" onClick={() => deleteSupplier(row)}>删除</Button>
    </Space> },
  ];

  return <>
    <div className="page-heading config-page-heading">
      <Typography.Title level={3}>供应商管理</Typography.Title>
      <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增供应商</Button>
    </div>
    <Card className="catalog-management-card" bodyStyle={{ padding: 0 }}>
      <Table rowKey="id" columns={columns} dataSource={rows} loading={loading || busy}
        pagination={{ pageSize: 10, showTotal: (total) => '共 ' + total + ' 条' }} scroll={{ x: 1234 }}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无供应商" /> }} />
    </Card>

    <Modal title={dialog?.row ? '编辑供应商' : '新增供应商'} visible={!!dialog} width={540} onCancel={() => !busy && setDialog(null)}
      onOk={save} confirmLoading={busy} cancelText="取消" okText="保存" destroyOnClose>
      <Form form={form} layout="horizontal" labelCol={{ span: 7 }} wrapperCol={{ span: 16 }} initialValues={{ status: '启用' }}>
        <Form.Item name="code" label="供应商编码" rules={[{ required: true, whitespace: true, message: '请填写供应商编码' }]}><Input maxLength={40} placeholder="如 GYS006" /></Form.Item>
        <Form.Item name="name" label="供应商名称" rules={[{ required: true, whitespace: true, message: '请填写供应商名称' }]}><Input maxLength={100} placeholder="请输入供应商名称" /></Form.Item>
        <Form.Item name="tax" label="纳税人识别号"><Input maxLength={40} /></Form.Item>
        <Form.Item name="bank" label="开户行"><Input maxLength={80} /></Form.Item>
        <Form.Item name="acct" label="银行账号"><Input maxLength={40} /></Form.Item>
        <Form.Item name="contact" label="联系人"><Input maxLength={40} /></Form.Item>
        <Form.Item name="phone" label="联系电话"><Input maxLength={30} /></Form.Item>
        <Form.Item name="status" label="状态"><Select options={['启用', '停用'].map((value) => ({ value }))} /></Form.Item>
      </Form>
    </Modal>
  </>;
}
