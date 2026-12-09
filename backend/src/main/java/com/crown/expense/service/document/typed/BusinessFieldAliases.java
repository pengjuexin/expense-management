/**
 * 表单字段 key 到业务字段字典 key 的兼容别名表。
 *
 * 新表单由配置中心显式指定 businessField；这里的别名仅用于两类场景：
 * 1. 存量表单启动时回填 business_field_key；
 * 2. 尚未配置映射的表单继续按旧字段名落到 typed 业务列。
 */
package com.crown.expense.service.document.typed;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BusinessFieldAliases {
    private static final Map<String, String> FORM_FIELD_TO_BUSINESS_FIELD = new LinkedHashMap<>();

    static {
        map("sourcePreapprovalId", "sourcePreapprovalNo");
        map("sourceAdvanceDocumentNo", "sourceAdvanceNo");
        map("offsetAmount", "offsetAmount");
        map("prepaymentOffsetAmount", "offsetAmount");
        map("prepaidOffsetAmount", "offsetAmount");
        map("offset", "offsetAmount");
        map("expectedReturnDate", "expectedReturnDate");
        map("description", "description");
        map("reason", "reason");
        map("applicationDescription", "reason");
        map("projectCode", "projectCode");
        map("projectName", "projectName");
        map("projectType", "projectType");

        for (String key : List.of("advertisingProject", "serviceItem", "repairObject", "softwareName",
                "trainingTopic", "expenseItem", "rewardProject", "purchaseItems", "insuredItem",
                "renovationProject", "recruitmentPosition", "propertyItem")) {
            map(key, "businessObject");
        }
        for (String key : List.of("expenseDescription", "repairDescription", "serviceDescription",
                "labourContent", "advertisingContent", "trainingAudience", "airconModel")) {
            map(key, "businessContent");
        }
        for (String key : List.of("partner", "serviceProvider", "repairProvider", "supplier", "lessor",
                "insuranceCompany", "labourProvider", "constructionProvider", "advertisingPartner",
                "softwareProvider", "trainingProvider", "dormLessor", "propertyLessor",
                "airconInstallationUnit", "insuranceProvider")) {
            map(key, "counterpartyName");
        }
        for (String key : List.of("contractNo", "advertisingContractNo", "labourContractNo")) {
            map(key, "contractNo");
        }
        map("feeType", "feeType");
        map("expenseStartDate", "expenseStartDate");
        map("expenseEndDate", "expenseEndDate");
        for (String key : List.of(
                "servicePeriod", "advertisingDates", "insurancePeriod", "labourDates", "trainingDates",
                "travelDates", "licensePeriod", "constructionPeriod", "settlementPeriod", "expensePeriod",
                "socialPeriod", "dormDates", "softwarePeriod")) {
            map(key, "businessStartDate");
        }
        for (String key : List.of("siteStartDate", "renovationStartDate", "rentStartDate")) {
            map(key, "businessStartDate");
        }
        map("completionDate", "businessEndDate");

        for (String key : List.of("serviceStore", "address", "rentAddress", "dormAddress", "propertyAddress")) {
            map(key, "address");
        }
        for (String key : List.of("advertisingChannel", "recruitmentChannel", "transportMode", "travelMode",
                "employmentType", "paymentType", "applicationType")) {
            map(key, "channel");
        }
        for (String key : List.of("airconQuantity", "staffCount", "labourCount", "onboardCount",
                "attendeeCount", "mealCount", "rewardCount", "trainingCount", "softwareAccountCount",
                "dormCount", "actualUsage")) {
            map(key, "quantity");
        }
        for (String key : List.of("projectArea", "area", "rentArea")) map(key, "areaSqm");

        for (String key : List.of("advertisingEstimate", "auditEstimate", "renovationEstimate",
                "propertyEstimate", "travelEstimate", "trainingEstimate", "labourEstimate",
                "softwareEstimate", "insuranceEstimate", "dormEstimate", "airconEstimatedAmount",
                "estimate")) {
            map(key, "estimatedTaxInclusiveAmount");
        }
        for (String key : List.of("advertisingTaxRate", "auditTaxRate", "renovationTaxRate",
                "propertyTaxRate", "airconTaxRate", "rentTaxRate", "insuranceTaxRate", "labourTaxRate",
                "softwareTaxRate", "trainingTaxRate", "taxRate")) {
            map(key, "taxRate");
        }
        for (String key : List.of("advertisingInvoiceType", "auditInvoiceType", "renovationInvoiceType",
                "propertyInvoiceType", "airconInvoiceType", "rentInvoiceType", "insuranceInvoiceType",
                "labourInvoiceType", "softwareInvoiceType", "trainingInvoiceType", "invoiceType")) {
            map(key, "invoiceType");
        }

        map("departure", "origin");
        map("destination", "destination");
        map("transport", "transportMode");
        map("travelReason", "travelReason");
        map("vehiclePlate", "vehiclePlate");
        map("fuelCard", "fuelCardNo");
        map("fuelCardNo", "fuelCardNo");
        for (String key : List.of("reimburser", "employeeName", "borrowerName", "rewardRecipients", "receiver")) {
            map(key, "relatedPersonName");
        }
        map("position", "relatedPersonPosition");
        map("expectedPaymentDate", "expectedPaymentDate");
        map("receiptDate", "receiptDate");
        map("rechargeAmount", "rechargeAmount");
        map("retentionAmount", "retentionAmount");
        map("invoicePeriod", "invoicePeriod");
        map("prepaymentAmount", "prepaymentAmount");
        map("invoiceDifferenceReason", "invoiceDifferenceReason");
        map("monthlyRent", "monthlyRent");
        map("dormMonthlyRent", "monthlyRent");
        map("propertyMonthlyFee", "monthlyPropertyFee");
        map("monthlyPropertyFee", "monthlyPropertyFee");
        map("deposit", "depositAmount");
        map("rentIncrease", "rentIncrease");
        map("paymentMethod", "paymentMethod");
        map("meterPower", "meterPower");
        map("rentNature", "rentNature");
        map("rentInvoice", "rentInvoice");
        map("contractYears", "contractYears");
        map("negotiator", "negotiator");
        map("departmentManager", "departmentManager");
        map("engineeringUnitPrice", "unitPrice");
        map("unitPrice", "unitPrice");
        map("unit", "unit");
        map("invoiceCount", "invoiceCount");
    }

    private BusinessFieldAliases() {
    }

    private static void map(String key, String businessFieldKey) {
        FORM_FIELD_TO_BUSINESS_FIELD.put(key, businessFieldKey);
    }

    /** 返回表单字段 key 对应的业务字段 key；没有别名时返回 null。 */
    public static String canonical(String formFieldKey) {
        return formFieldKey == null ? null : FORM_FIELD_TO_BUSINESS_FIELD.get(formFieldKey);
    }

    /** 全部兼容别名，供启动回填和测试使用。 */
    public static Map<String, String> all() {
        return Map.copyOf(FORM_FIELD_TO_BUSINESS_FIELD);
    }
}
