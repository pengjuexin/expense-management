/**
 * 员工基础资料。
 */
package com.crown.expense.pojo.resource;

public class Staff {
    /** 员工唯一标识。 */
    private String id;
    /** 姓名。 */
    private String name;
    /** 部门名称。 */
    private String department;
    /** 岗位。 */
    private String position;
    /** 手机号码。 */
    private String mobile;
    /** 卡号。 */
    private String cardNo;
    /** 证件类型。 */
    private String certificateType;
    /** 证件号码。 */
    private String certificateNo;
    /** 状态：在职、离职等。 */
    private String status;
    /** 所属账套编码。 */
    private String accountSetCode;
    /** 所属部门标识。 */
    private String departmentId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getCardNo() { return cardNo; }
    public void setCardNo(String cardNo) { this.cardNo = cardNo; }

    public String getCertificateType() { return certificateType; }
    public void setCertificateType(String certificateType) { this.certificateType = certificateType; }

    public String getCertificateNo() { return certificateNo; }
    public void setCertificateNo(String certificateNo) { this.certificateNo = certificateNo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAccountSetCode() { return accountSetCode; }
    public void setAccountSetCode(String accountSetCode) { this.accountSetCode = accountSetCode; }

    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
}
