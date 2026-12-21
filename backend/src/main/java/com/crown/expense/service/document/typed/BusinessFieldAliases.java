/** Built-in field keys for standard document columns. */
package com.crown.expense.service.document.typed;


import com.crown.expense.common.Java8Compat;
import java.util.Collections;
import java.util.LinkedHashMap;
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

        for (String key : Java8Compat.listOf("advertisingProject", "serviceItem", "repairObject", "softwareName",
                "trainingTopic", "expenseItem", "rewardProject", "purchaseItems", "insuredItem",
                "renovationProject", "recruitmentPosition", "propertyItem")) {
            map(key, "businessObject");
        }
        for (String key : Java8Compat.listOf("expenseDescription", "repairDescription", "serviceDescription",
                "labourContent", "advertisingContent", "trainingAudience", "airconModel")) {
            map(key, "businessContent");
        }
        for (String key : Java8Compat.listOf("partner", "serviceProvider", "repairProvider", "supplier", "lessor",
                "insuranceCompany", "labourProvider", "constructionProvider", "advertisingPartner",
                "softwareProvider", "trainingProvider", "dormLessor", "propertyLessor",
                "airconInstallationUnit", "insuranceProvider")) {
            map(key, "counterpartyName");
        }
        for (String key : Java8Compat.listOf("contractNo", "advertisingContractNo", "labourContractNo")) {
            map(key, "contractNo");
        }
        map("feeType", "feeType");
        map("expenseStartDate", "expenseStartDate");
        map("expenseEndDate", "expenseEndDate");
        for (String key : Java8Compat.listOf(
                "servicePeriod", "advertisingDates", "insurancePeriod", "labourDates", "trainingDates",
                "travelDates", "licensePeriod", "constructionPeriod", "settlementPeriod", "expensePeriod",
                "socialPeriod", "dormDates", "softwarePeriod")) {
            map(key, "businessStartDate");
        }
        for (String key : Java8Compat.listOf("siteStartDate", "renovationStartDate", "rentStartDate")) {
            map(key, "businessStartDate");
        }
        map("completionDate", "businessEndDate");

        for (String key : Java8Compat.listOf("serviceStore", "address", "rentAddress", "dormAddress", "propertyAddress")) {
            map(key, "address");
        }
        for (String key : Java8Compat.listOf("advertisingChannel", "recruitmentChannel", "transportMode", "travelMode",
                "employmentType", "paymentType", "applicationType")) {
            map(key, "channel");
        }
        for (String key : Java8Compat.listOf("airconQuantity", "staffCount", "labourCount", "onboardCount",
                "attendeeCount", "mealCount", "rewardCount", "trainingCount", "softwareAccountCount",
                "dormCount", "actualUsage")) {
            map(key, "quantity");
        }
        for (String key : Java8Compat.listOf("projectArea", "area", "rentArea")) map(key, "areaSqm");

        for (String key : Java8Compat.listOf("advertisingEstimate", "auditEstimate", "renovationEstimate",
                "propertyEstimate", "travelEstimate", "trainingEstimate", "labourEstimate",
                "softwareEstimate", "insuranceEstimate", "dormEstimate", "airconEstimatedAmount",
                "estimate")) {
            map(key, "estimatedTaxInclusiveAmount");
        }
        for (String key : Java8Compat.listOf("advertisingTaxRate", "auditTaxRate", "renovationTaxRate",
                "propertyTaxRate", "airconTaxRate", "rentTaxRate", "insuranceTaxRate", "labourTaxRate",
                "softwareTaxRate", "trainingTaxRate", "taxRate")) {
            map(key, "taxRate");
        }
        for (String key : Java8Compat.listOf("advertisingInvoiceType", "auditInvoiceType", "renovationInvoiceType",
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
        for (String key : Java8Compat.listOf("reimburser", "employeeName", "borrowerName", "rewardRecipients", "receiver")) {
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
        return Collections.unmodifiableMap(new LinkedHashMap<>(FORM_FIELD_TO_BUSINESS_FIELD));
    }
}
