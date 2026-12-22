package com.xhzb.nursing.mapper;

import java.util.List;
import com.xhzb.nursing.domain.NursingProjectPlan;
import org.apache.ibatis.annotations.Param;

/**
 * 护理计划和项目关联Mapper接口
 * 
 * @author ruoyi
 * @date 2026-07-15
 */
public interface NursingProjectPlanMapper 
{
    /**
     * 查询护理计划和项目关联
     * 
     * @param id 护理计划和项目关联主键
     * @return 护理计划和项目关联
     */
    public NursingProjectPlan selectNursingProjectPlanById(Long id);

    /**
     * 查询护理计划和项目关联列表
     * 
     * @param nursingProjectPlan 护理计划和项目关联
     * @return 护理计划和项目关联集合
     */
    public List<NursingProjectPlan> selectNursingProjectPlanList(NursingProjectPlan nursingProjectPlan);

    /**
     * 新增护理计划和项目关联
     * 
     * @param nursingProjectPlan 护理计划和项目关联
     * @return 结果
     */
    public int insertNursingProjectPlan(NursingProjectPlan nursingProjectPlan);

    /**
     * 修改护理计划和项目关联
     * 
     * @param nursingProjectPlan 护理计划和项目关联
     * @return 结果
     */
    public int updateNursingProjectPlan(NursingProjectPlan nursingProjectPlan);

    /**
     * 删除护理计划和项目关联
     * 
     * @param id 护理计划和项目关联主键
     * @return 结果
     */
    public int deleteNursingProjectPlanById(Long id);

    /**
     * 批量删除护理计划和项目关联
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteNursingProjectPlanByIds(Long[] ids);


    /**
     * 批量插入
     * @param nursingProjectPlans
     * @return
     * 注意：若依框架中，如何是集合参数必须设置参数别名@Param("nursingProjectPlans")，否则xml映射文件不认识
     */
    int batchInsert(@Param("nursingProjectPlans") List<NursingProjectPlan> nursingProjectPlans);

    /**
     * 根据护理计划ID删除中间表关联数据
     * @param planId 护理计划ID
     * @return 结果
     */
    int deleteNursingProjectPlanByPlanId(Long planId);

    /**
     * 根据护理计划ID集合批量删除中间表关联数据
     * @param planIds 护理计划ID集合
     * @return 结果
     */
    int deleteNursingProjectPlanByPlanIds(@Param("planIds") Long[] planIds);
}
