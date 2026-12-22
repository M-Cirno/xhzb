package com.xhzb.nursing.domain.dto;

import lombok.Data;

import java.util.Date;

@Data
public class NursingProjectPlanDto {

    /** $column.columnComment */
    private Long id;

    /** 计划id */
    private Long planId;

    /** 项目id */
    private Long projectId;

    /** 计划执行时间 */
    private String executeTime;

    /** 执行周期 0 天 1 周 2月 */
    private Integer executeCycle;

    /** 执行频次 */
    private Integer executeFrequency;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 备注
     */
    private String remark;
}