package com.xhzb.nursing.domain.vo;

import com.xhzb.nursing.domain.NursingProjectPlan;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 护理计划详情响应VO
 * 包含护理计划主表信息及其关联的护理项目明细列表
 *
 * @author ruoyi
 */
@Data
public class NursingPlanVo {

    /** 护理计划ID */
    private Long id;

    /** 排序号 */
    private Integer sortNo;

    /** 计划名称 */
    private String planName;

    /** 状态（0：禁用，1：启用） */
    private Integer status;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    /** 备注 */
    private String remark;

    /** 关联的护理项目明细列表（来自中间表 nursing_project_plan） */
    private List<NursingProjectPlan> projectPlans;
}
