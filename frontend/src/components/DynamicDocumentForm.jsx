/** 项目源码模块：实现文件名所示的页面、组件或基础功能。 */
import React, { useEffect } from 'react';
import { Form, Input, InputNumber, Select } from 'antd';
import moment from 'moment';
import DateField from './DateField';

const { TextArea } = Input;

/** 转换或呈现数据；关键参数：field。 */
function renderControl(field) {
  switch (field.type) {
    case 'number':
    case 'amount':
      return <InputNumber min={0} precision={2} style={{ width: '100%' }} />;
    case 'textarea':
      return <TextArea rows={3} maxLength={1000} />;
    case 'select':
      return <Select options={(field.options || []).map((x) => ({ label: x.label || x, value: x.value ?? x }))} />;
    case 'date':
      return <DateField style={{ width: '100%' }} />;
    default:
      return <Input maxLength={500} />;
  }
}

export default function DynamicDocumentForm({ schema, onFinish, onSaveDraft, initialValues }) {
  const [form] = Form.useForm();
  useEffect(() => {
    form.resetFields();
    if (initialValues) {
      const values = { ...initialValues };
      (schema?.fields || []).filter((field) => field.type === 'date').forEach((field) => {
        if (values[field.key]) values[field.key] = moment(values[field.key]);
      });
      form.setFieldsValue(values);
    }
  }, [schema, form, initialValues]);
  /** 提交或保存数据；关键参数：values。 */
  const submit = (values) => {
    const normalized = { ...values };
    Object.keys(normalized).forEach((key) => {
      if (normalized[key] && typeof normalized[key].format === 'function') {
        normalized[key] = normalized[key].format('YYYY-MM-DD');
      }
    });
    onFinish(normalized);
  };
  return (
    <Form form={form} layout="vertical" onFinish={submit} id="dynamic-document-form">
      {(schema?.fields || []).map((field) => (
        <Form.Item key={field.key} name={field.key} label={field.label}
          rules={field.required ? [{ required: true, message: '请填写' + field.label }] : []}>
          {renderControl(field)}
        </Form.Item>
      ))}
      <button type="button" id="save-draft-action" hidden onClick={() => {
        const values = { ...form.getFieldsValue() };
        Object.keys(values).forEach((key) => { if (values[key] && typeof values[key].format === 'function') values[key] = values[key].format('YYYY-MM-DD'); });
        onSaveDraft(values);
      }} />
      <button type="submit" className="hidden-submit" />
    </Form>
  );
}
