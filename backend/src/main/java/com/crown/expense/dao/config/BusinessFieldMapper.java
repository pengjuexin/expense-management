/**
 * 业务字段字典和表单字段映射的数据访问接口。
 */
package com.crown.expense.dao.config;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BusinessFieldMapper {
    /** 全部业务字段字典项。 */
    List<Map<String, Object>> selectBusinessFields();
}
