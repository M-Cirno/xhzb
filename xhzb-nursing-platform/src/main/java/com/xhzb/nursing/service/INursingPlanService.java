package com.xhzb.nursing.service;

import java.util.List;
import com.xhzb.nursing.domain.NursingPlan;
import com.xhzb.nursing.domain.dto.NursingPlanDto;
import com.xhzb.nursing.domain.vo.NursingPlanVo;

/**
 * 护理计划Service接口
 * 
 * @author ruoyi
 * @date 2026-07-15
 */
public interface INursingPlanService 
{
    /**
     * 根据ID查询护理计划详情（含关联的护理项目明细）
     * 
     * @param id 护理计划主键
     * @return 护理计划详情VO
     */
    public NursingPlanVo selectNursingPlanById(Long id);

    /**
     * 查询护理计划列表
     * 
     * @param nursingPlan 护理计划
     * @return 护理计划集合
     */
    public List<NursingPlan> selectNursingPlanList(NursingPlan nursingPlan);

    /**
     * 新增护理计划
     *
     * @param dto 护理计划
     * @return 结果
     */
    public int insertNursingPlan(NursingPlanDto dto);

    /**
     * 修改护理计划（含关联的护理项目明细）
     * 
     * @param dto 护理计划请求DTO
     * @return 结果
     */
    public int updateNursingPlan(NursingPlanDto dto);

    /**
     * 批量删除护理计划
     * 
     * @param ids 需要删除的护理计划主键集合
     * @return 结果
     */
    public int deleteNursingPlanByIds(Long[] ids);

    /**
     * 删除护理计划信息
     * 
     * @param id 护理计划主键
     * @return 结果
     */
    public int deleteNursingPlanById(Long id);

    /**
     * 查询所有护理计划（不分页，用于下拉选择等场景）
     * 
     * @return 护理计划集合
     */
    public List<NursingPlan> selectAll();
}
