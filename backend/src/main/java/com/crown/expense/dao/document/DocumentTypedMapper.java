/**
 * 单据 typed 侧表数据访问接口，SQL 位于 DocumentTypedMapper.xml。
 */
package com.crown.expense.dao.document;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DocumentTypedMapper {
    int deleteBusiness(@Param("type") String type, @Param("id") String id);
    int insertBusiness(@Param("type") String type, @Param("id") String id,
                       @Param("organizationId") String organizationId, @Param("b") Map<String, Object> business);
    int deleteItems(@Param("type") String type, @Param("id") String id);
    int insertItem(@Param("item") Map<String, Object> item);
    int insertItems(@Param("items") List<Map<String, Object>> items);
    int deletePayments(@Param("type") String type, @Param("id") String id);
    int insertPayment(@Param("payment") Map<String, Object> payment);
    int insertPayments(@Param("payments") List<Map<String, Object>> payments);
    int deleteAttachments(@Param("type") String type, @Param("id") String id);
    int insertAttachment(@Param("attachment") Map<String, Object> attachment);
    int insertAttachments(@Param("attachments") List<Map<String, Object>> attachments);
    int deleteAttributes(@Param("type") String type, @Param("id") String id);
    int insertAttribute(@Param("attribute") Map<String, Object> attribute);
    int insertAttributes(@Param("attributes") List<Map<String, Object>> attributes);

    Map<String, Object> selectBusiness(@Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> selectItems(@Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> selectPayments(@Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> selectAttachments(@Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> selectAttributes(@Param("type") String type, @Param("id") String id);

    /** 按单据 ID 批量加载 typed 侧表，避免列表逐行查询。 */
    List<Map<String, Object>> selectBusinessBatch(@Param("type") String type, @Param("ids") List<String> ids);
    List<Map<String, Object>> selectItemsBatch(@Param("type") String type, @Param("ids") List<String> ids);
    List<Map<String, Object>> selectPaymentsBatch(@Param("type") String type, @Param("ids") List<String> ids);
    List<Map<String, Object>> selectAttachmentsBatch(@Param("type") String type, @Param("ids") List<String> ids);
    List<Map<String, Object>> selectAttributesBatch(@Param("type") String type, @Param("ids") List<String> ids);
}
