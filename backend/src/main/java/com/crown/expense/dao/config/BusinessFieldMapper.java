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

    /** 全部表单字段及其当前业务字段映射，供启动回填使用。 */
    List<Map<String, Object>> selectFormFieldAssignments();

    /** 回填单个表单字段的业务字段 key。 */
    int updateFormFieldBusinessField(@Param("formFieldId") long formFieldId,
                                     @Param("businessFieldKey") String businessFieldKey);
}
