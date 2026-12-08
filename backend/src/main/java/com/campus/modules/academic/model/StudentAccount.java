package com.campus.modules.academic.model;

/**
 * 学生账号只读视图（来自 sys_account，身份模块负责写入；本模块只读用于导入校验）。
 */
public class StudentAccount {

    private String id;
    private String accountNo;
    private String displayName;
    private boolean enabled;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
