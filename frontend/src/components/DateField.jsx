/** 统一日期输入组件。 */
import React from 'react';
import { DatePicker } from 'antd';
import moment from 'moment';
import 'moment/locale/zh-cn';
import locale from 'antd/es/date-picker/locale/zh_CN';

moment.locale('zh-cn');

function pickerDate(value, format) {
  if (value == null || moment.isMoment(value)) return value;
  if (typeof value !== 'string') return null;
  const formats = typeof format === 'string' ? [format] : [];
  const date = moment(value, [...formats, 'YYYYMMDD', 'YYYY/MM/DD', moment.ISO_8601], true);
  return date.isValid() ? date : null;
}

export default function DateField({ format = 'YYYY-MM-DD', ...props }) {
  const pickerProps = { ...props };
  for (const key of ['value', 'defaultValue']) {
    if (key in props) pickerProps[key] = pickerDate(props[key], format);
  }
  return <DatePicker {...pickerProps} locale={locale} format={format} />;
}
