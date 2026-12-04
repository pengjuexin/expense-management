/** 根据单据配置生成动态表单。 */
import React, { useEffect } from 'react';
import { Form, Input, InputNumber, Select } from 'antd';
import moment from 'moment';
import DateField from './DateField';

const { TextArea } = Input;

/** 与后端 decimal(18,2) 上限保持一致。 */
const AMOUNT_UPPER_LIMIT = 9999999999999999.99;

/** 文本类字段的最大长度，优先使用表单配置。 */
function textMaxLength(field, fallback) {
  const configured = Number(field.maxLength);
  return Number.isFinite(configured) && configured > 0 ? configured : fallback;
}

/** 数字类字段校验规则，拒绝负数和非数字。 */
function numericFieldRule(field) {
  return {
    validator: (_, value) => {
      if (value === undefined || value === null || value === '') return Promise.resolve();
      const number = Number(String(value).replace(/,/g, ''));
      if (!Number.isFinite(number)) return Promise.reject(new Error((field.label || '数值') + '必须是数字'));
      if (number < 0) return Promise.reject(new Error((field.label || '数值') + '不能为负数'));
      if (number > AMOUNT_UPPER_LIMIT) return Promise.reject(new Error((field.label || '数值') + '超出允许范围'));
      return Promise.resolve();
    },
  };
}

/** 转换或呈现数据；关键参数：field。 */
function renderControl(field) {
  switch (field.type) {
    case 'number':
    case 'amount':
      return <InputNumber min={0} max={AMOUNT_UPPER_LIMIT} precision={2} style={{ width: '100%' }} />;
    case 'textarea':
      return <TextArea rows={3} maxLength={textMaxLength(field, 1000)} />;
    case 'select':
      return <Select options={(field.options || []).map((x) => ({ label: x.label || x, value: x.value ?? x }))} />;
    case 'date':
      return <DateField style={{ width: '100%' }} />;
    default:
      return <Input maxLength={textMaxLength(field, 500)} />;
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
          rules={[
            ...(field.required ? [{ required: true, message: '请填写' + field.label }] : []),
            ...(['amount', 'number'].includes(field.type) ? [numericFieldRule(field)] : []),
          ]}>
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
