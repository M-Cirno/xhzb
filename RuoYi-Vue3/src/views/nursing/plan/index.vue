<template>
  <div class="app-container">
    <!-- ==================== 搜索表单区（仅保留名称、状态） ==================== -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="名称" prop="planName">
        <el-input
          v-model="queryParams.planName"
          placeholder="请输入名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in nursing_plan_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- ==================== 工具栏（仅保留新增按钮，右对齐） ==================== -->
    <el-row :gutter="10" class="mb8" style="display: flex; justify-content: flex-end">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['nursing:plan:add']"
        >新增护理计划</el-button>
      </el-col>
    </el-row>

    <!-- ==================== 数据表格区 ==================== -->
    <el-table v-loading="loading" :data="planList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <!-- 序号列：随分页连续递增（1、2、3...） -->
      <el-table-column label="序号" align="center" type="index" :index="indexMethod" width="70" />
      <el-table-column label="排序号" align="center" prop="sortNo" />
      <el-table-column label="名称" align="center" prop="planName" />
      <!-- 状态列：启用=绿色底色，禁用=红色底色 -->
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-tag :type="isEnabled(scope.row.status) ? 'success' : 'danger'" effect="dark">
            {{ getStatusLabel(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" align="center" prop="remark" />
      <!-- 创建时间列：yyyy-MM-dd hh:mm:ss -->
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <!-- 操作列 -->
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['nursing:plan:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['nursing:plan:remove']">删除</el-button>
          <!-- 状态切换：禁用时显示“启用”，启用时显示“禁用” -->
          <el-button link type="primary" icon="Switch" @click="handleToggleStatus(scope.row)" v-hasPermi="['nursing:plan:edit']">
            {{ isEnabled(scope.row.status) ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- ==================== 添加或修改护理计划对话框（含护理项目明细） ==================== -->
    <el-dialog :title="title" v-model="open" width="900px" append-to-body>
      <el-form ref="planRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="计划名称" prop="planName">
          <el-input v-model="form.planName" placeholder="请输入护理计划名称" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :label="0">禁用</el-radio>
            <el-radio :label="1">启用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序号" prop="sortNo">
          <el-input-number v-model="form.sortNo" :min="0" :precision="0" controls-position="right" />
        </el-form-item>
        <!-- 关联护理项目明细表格 -->
        <el-form-item label="护理项目" prop="projectPlans">
          <el-table :data="form.projectPlans" border size="small">
            <el-table-column label="护理项目名称" align="center" min-width="180">
              <template #default="scope">
                <el-select v-model="scope.row.projectId" placeholder="请选择护理项目" style="width: 100%" filterable>
                  <el-option
                    v-for="item in projectOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="Number(item.value)"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="期望服务时间" align="center" width="150">
              <template #default="scope">
                <el-time-picker
                  v-model="scope.row.executeTime"
                  value-format="HH:mm:ss"
                  format="HH:mm:ss"
                  placeholder="选择时间"
                  style="width: 100%"
                />
              </template>
            </el-table-column>
            <el-table-column label="执行周期" align="center" width="120">
              <template #default="scope">
                <el-select v-model="scope.row.executeCycle" placeholder="请选择" style="width: 100%">
                  <el-option label="天" :value="0" />
                  <el-option label="周" :value="1" />
                  <el-option label="月" :value="2" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="执行频次(次)" align="center" width="140">
              <template #default="scope">
                <el-input-number v-model="scope.row.executeFrequency" :min="0" :precision="0" controls-position="right" style="width: 100%" />
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="80">
              <template #default="scope">
                <el-button link type="danger" icon="Delete" @click="removeProjectPlan(scope.$index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button type="primary" plain icon="Plus" @click="addProjectPlan" style="width: 100%; margin-top: 8px">添加护理项目</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Plan">
import { listPlan, getPlan, delPlan, addPlan, updatePlan } from "@/api/nursing/plan"
import { getProjectAll } from "@/api/nursing/project"

const { proxy } = getCurrentInstance()
const { nursing_plan_status } = proxy.useDict('nursing_plan_status')

const planList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
// 护理项目下拉选项（label=项目名称，value=项目ID）
const projectOptions = ref([])

/**
 * 校验关联护理项目明细：至少添加一条，且每条都必须选择护理项目
 */
function validateProjectPlans(rule, value, callback) {
  if (!Array.isArray(value) || value.length === 0) {
    callback(new Error("请至少添加一个护理项目"))
  } else if (value.some(item => item.projectId === null || item.projectId === undefined)) {
    callback(new Error("护理项目明细中的护理项目不能为空"))
  } else {
    callback()
  }
}

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    planName: null,
    status: null,
  },
  rules: {
    planName: [
      { required: true, message: "名称不能为空", trigger: "blur" }
    ],
    status: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ],
    projectPlans: [
      { validator: validateProjectPlans, trigger: "change" }
    ],
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询护理计划列表 */
function getList() {
  loading.value = true
  listPlan(queryParams.value).then(response => {
    planList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 序号：按当前页码连续生成（第一页 1、2、3...，第二页接续上一页） */
function indexMethod(index) {
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
}

/** 按状态值从字典中读取显示文本 */
function getStatusLabel(status) {
  if (status === null || status === undefined) return ''
  const dict = nursing_plan_status.value.find(item => String(item.value) === String(status))
  return dict ? dict.label : ''
}

/** 判断状态是否为“启用”（以字典中 label 为“启用”的项为准） */
function isEnabled(status) {
  const dict = nursing_plan_status.value.find(item => item.label === '启用')
  return dict ? String(dict.value) === String(status) : false
}

/** 状态启停切换：把状态值改为字典中相反的状态，并复用 updatePlan 提交 */
function handleToggleStatus(row) {
  const targetLabel = isEnabled(row.status) ? '禁用' : '启用'
  const targetDict = nursing_plan_status.value.find(item => item.label === targetLabel)
  if (!targetDict) {
    proxy.$modal.msgError("未找到对应的状态字典")
    return
  }
  // 只传 DTO 需要的字段，不传 projectPlans，后端只修改主表状态、不动中间表明细
  const payload = {
    id: row.id,
    sortNo: row.sortNo,
    planName: row.planName,
    status: Number(targetDict.value)
  }
  updatePlan(payload).then(() => {
    proxy.$modal.msgSuccess("状态修改成功")
    getList()
  })
}

/** 加载护理项目下拉选项 */
function loadProjectOptions() {
  getProjectAll().then(response => {
    projectOptions.value = response.data || []
  })
}

/** 新增一条护理项目明细行 */
function addProjectPlan() {
  form.value.projectPlans.push({
    projectId: null,
    executeTime: null,
    executeCycle: 0,
    executeFrequency: 1
  })
}

/** 删除指定下标的护理项目明细行 */
function removeProjectPlan(index) {
  form.value.projectPlans.splice(index, 1)
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    id: null,
    sortNo: null,
    planName: null,
    status: null,
    projectPlans: [],
    createTime: null,
    updateTime: null,
    createBy: null,
    updateBy: null,
    remark: null
  }
  proxy.resetForm("planRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  loadProjectOptions()
  addProjectPlan()
  open.value = true
  title.value = "添加护理计划"
}

/** 修改按钮操作：查询详情（含关联护理项目明细）并回显 */
function handleUpdate(row) {
  reset()
  loadProjectOptions()
  const _id = row.id || ids.value
  getPlan(_id).then(response => {
    const detail = response.data
    // 详情接口返回 projectPlans，确保其为数组以便表格渲染
    if (!Array.isArray(detail.projectPlans)) {
      detail.projectPlans = []
    }
    form.value = detail
    open.value = true
    title.value = "修改护理计划"
  })
}

/** 提交按钮：按 NursingPlanDto 结构提交（含 projectPlans 明细） */
function submitForm() {
  proxy.$refs["planRef"].validate(valid => {
    if (valid) {
      const payload = {
        id: form.value.id,
        sortNo: form.value.sortNo,
        planName: form.value.planName,
        status: form.value.status,
        projectPlans: form.value.projectPlans
      }
      if (form.value.id != null) {
        updatePlan(payload).then(() => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addPlan(payload).then(() => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除护理计划编号为"' + _ids + '"的数据项？').then(function() {
    return delPlan(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

getList()
</script>
