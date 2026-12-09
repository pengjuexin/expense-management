/**
 * 审批实例步骤快照：保存实例实际执行的节点、角色和条件。
 */
package com.crown.expense.pojo.approval;

import java.util.ArrayList;
import java.util.List;

public class ApprovalStep {
    /** 实例步骤唯一标识。 */
    private String stepId;
    /** 步骤序号，从 0 开始。 */
    private int stepIndex;
    /** 配置中的节点标识。 */
    private String nodeKey;
    /** 节点名称快照。 */
    private String nodeName;
    /** APPROVER/SIGN/CONDITION。 */
    private String nodeType;
    /** 会签规则 ALL/ANY。 */
    private String signRule;
    /** 条件关系 AND/OR。 */
    private String conditionLogic;
    /** 条件节点是否命中。 */
    private Boolean conditionMatched;
    /** 条件节点选中的角色标识。 */
    private String selectedRoleKey;
    /** 条件节点选中的角色名称快照。 */
    private String selectedRoleName;
    /** 步骤角色。 */
    private List<Role> roles = new ArrayList<>();
    /** 条件判断明细。 */
    private List<Condition> conditions = new ArrayList<>();

    public String getStepId() { return stepId; }
    public void setStepId(String stepId) { this.stepId = stepId; }

    public int getStepIndex() { return stepIndex; }
    public void setStepIndex(int stepIndex) { this.stepIndex = stepIndex; }

    public String getNodeKey() { return nodeKey; }
    public void setNodeKey(String nodeKey) { this.nodeKey = nodeKey; }

    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }

    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }

    public String getSignRule() { return signRule; }
    public void setSignRule(String signRule) { this.signRule = signRule; }

    public String getConditionLogic() { return conditionLogic; }
    public void setConditionLogic(String conditionLogic) { this.conditionLogic = conditionLogic; }

    public Boolean getConditionMatched() { return conditionMatched; }
    public void setConditionMatched(Boolean conditionMatched) { this.conditionMatched = conditionMatched; }

    public String getSelectedRoleKey() { return selectedRoleKey; }
    public void setSelectedRoleKey(String selectedRoleKey) { this.selectedRoleKey = selectedRoleKey; }

    public String getSelectedRoleName() { return selectedRoleName; }
    public void setSelectedRoleName(String selectedRoleName) { this.selectedRoleName = selectedRoleName; }

    public List<Role> getRoles() { return roles; }
    public void setRoles(List<Role> roles) { this.roles = roles; }

    public List<Condition> getConditions() { return conditions; }
    public void setConditions(List<Condition> conditions) { this.conditions = conditions; }

    /** 步骤角色快照。 */
    public static class Role {
        private String roleKey;
        private String roleName;
        private String roleKind;
        private int sortOrder;

        public Role() { }

        public Role(String roleKey, String roleName, String roleKind, int sortOrder) {
            this.roleKey = roleKey;
            this.roleName = roleName;
            this.roleKind = roleKind;
            this.sortOrder = sortOrder;
        }

        public String getRoleKey() { return roleKey; }
        public void setRoleKey(String roleKey) { this.roleKey = roleKey; }
        public String getRoleName() { return roleName; }
        public void setRoleName(String roleName) { this.roleName = roleName; }
        public String getRoleKind() { return roleKind; }
        public void setRoleKind(String roleKind) { this.roleKind = roleKind; }
        public int getSortOrder() { return sortOrder; }
        public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    }

    /** 条件判断快照。 */
    public static class Condition {
        private String fieldCode;
        private String fieldLabel;
        private String operatorCode;
        private String compareValue;
        private String actualValue;
        private boolean matched;
        private int sortOrder;

        public String getFieldCode() { return fieldCode; }
        public void setFieldCode(String fieldCode) { this.fieldCode = fieldCode; }
        public String getFieldLabel() { return fieldLabel; }
        public void setFieldLabel(String fieldLabel) { this.fieldLabel = fieldLabel; }
        public String getOperatorCode() { return operatorCode; }
        public void setOperatorCode(String operatorCode) { this.operatorCode = operatorCode; }
        public String getCompareValue() { return compareValue; }
        public void setCompareValue(String compareValue) { this.compareValue = compareValue; }
        public String getActualValue() { return actualValue; }
        public void setActualValue(String actualValue) { this.actualValue = actualValue; }
        public boolean isMatched() { return matched; }
        public void setMatched(boolean matched) { this.matched = matched; }
        public int getSortOrder() { return sortOrder; }
        public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    }
}
