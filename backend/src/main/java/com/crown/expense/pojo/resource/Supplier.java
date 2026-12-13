/**
 * 供应商基础资料。
 */
package com.crown.expense.pojo.resource;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class Supplier {
    /** 供应商唯一标识。 */
    private String id;
    /** 供应商编码。 */
    private String code;
    /** 供应商名称。 */
    private String name;
    /** 简称。 */
    private String shortName;
    /** 分类。 */
    private String category;
    /** 地区。 */
    private String region;
    /** 行业。 */
    private String industry;
    /** 办公地址。 */
    private String address;
    /** 语言。 */
    private String language;
    private Long totalCount;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    @JsonIgnore public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }
}
