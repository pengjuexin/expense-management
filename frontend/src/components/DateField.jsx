/** 统一日期输入组件。 */
import React from 'react';
import { DatePicker } from 'antd';
import moment from 'moment';
import 'moment/locale/zh-cn';
import locale from 'antd/es/date-picker/locale/zh_CN';

moment.locale('zh-cn');

export default function DateField({ format = 'YYYY-MM-DD', ...props }) {
  return <DatePicker {...props} locale={locale} format={format} />;
}
