package com.xhzb.nursing.domain.dto;

import com.xhzb.nursing.domain.NursingProjectPlan;
import lombok.Data;

import java.util.List;

@Data
public class NursingPlanDto {


    private Long id;

    /**
     * 排序号
     */
    private Integer sortNo;

    /**
     * 计划名称
     */
    private String planName;

    /**
     * 状态（0：禁用，1：启用）
     */
    private Integer status;

    /**
     * 护理计划关联项目列表
     */
    List<NursingProjectPlanDto> projectPlans;
}