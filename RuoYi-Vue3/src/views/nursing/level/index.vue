<template>
  <div class="app-container">
    <!-- ==================== 搜索表单区（仅保留等级名称、状态） ==================== -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="等级名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入等级名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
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
          v-hasPermi="['nursing:level:add']"
        >新增护理等级</el-button>
      </el-col>
    </el-row>

    <!-- ==================== 数据表格区 ==================== -->
    <el-table v-loading="loading" :data="levelList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <!-- 序号列：随分页连续递增（1、2、3...） -->
      <el-table-column label="序号" align="center" type="index" :index="indexMethod" width="70" />
      <el-table-column label="等级名称" align="center" prop="name" />
      <!-- 护理计划名称：由后端联表 nursing_plan 带出 -->
      <el-table-column label="护理计划" align="center" prop="nursingPlanName" />
      <el-table-column label="护理费用" align="center" prop="fee" />
      <!-- 等级说明：最多显示 5 个字，鼠标悬停显示完整内容 -->
      <el-table-column label="等级说明" align="center" prop="description">
        <template #default="scope">
          <el-tooltip :content="scope.row.description" placement="top" :disabled="!scope.row.description">
            <span>{{ formatDescription(scope.row.description) }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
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
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['nursing:level:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['nursing:level:remove']">删除</el-button>
          <!-- 状态切换：禁用时显示“启用”，启用时显示“禁用” -->
          <el-button link type="primary" icon="Switch" @click="handleToggleStatus(scope.row)" v-hasPermi="['nursing:level:edit']">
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

    <!-- 添加或修改护理等级对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="levelRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="等级名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入等级名称" />
        </el-form-item>
        <el-form-item label="护理计划" prop="lplanId">
          <el-select v-model="form.lplanId" placeholder="请选择护理计划" style="width: 100%">
            <el-option
              v-for="item in planOptions"
              :key="item.id"
              :label="item.planName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="护理费用" prop="fee">
          <el-input-number v-model="form.fee" :min="0" controls-position="right" style="width: 100%" />
        </el-form-item>
        <!-- 状态放在护理费用下面 -->
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="等级说明" prop="description">
          <el-input v-model="form.description" placeholder="请输入等级说明" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" placeholder="请输入备注" />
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

<script setup name="Level">
import { listLevel, getLevel, delLevel, addLevel, updateLevel } from "@/api/nursing/level"
import { getPlanAll } from "@/api/nursing/plan"

const { proxy } = getCurrentInstance()

const levelList = ref([])
const planOptions = ref([])         // 护理计划下拉选项
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: null,
    status: null,
  },
  rules: {
    name: [
      { required: true, message: "等级名称不能为空", trigger: "blur" }
    ],
    lplanId: [
      { required: true, message: "护理计划不能为空", trigger: "change" }
    ],
    fee: [
      { required: true, message: "护理费用不能为空", trigger: "change" }
    ],
    status: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ],
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询护理等级列表 */
function getList() {
  loading.value = true
  listLevel(queryParams.value).then(response => {
    levelList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 序号：按当前页码连续生成（第一页 1、2、3...，第二页接续上一页） */
function indexMethod(index) {
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
}

/** 等级说明展示：最多 5 个字，超出部分以省略号代替（完整内容由 el-tooltip 展示） */
function formatDescription(value) {
  if (!value) return ''
  return value.length > 5 ? value.substring(0, 5) + '...' : value
}

/** 状态显示文本（0：禁用，1：启用） */
function getStatusLabel(status) {
  return Number(status) === 1 ? '启用' : '禁用'
}

/** 判断状态是否为“启用” */
function isEnabled(status) {
  return Number(status) === 1
}

/** 状态启停切换：把状态值改为相反状态，并复用 updateLevel 提交 */
function handleToggleStatus(row) {
  const targetStatus = isEnabled(row.status) ? 0 : 1
  const data = { ...row, status: targetStatus }
  updateLevel(data).then(() => {
    proxy.$modal.msgSuccess("状态修改成功")
    getList()
  })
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
    name: null,
    lplanId: null,
    fee: null,
    status: null,
    description: null,
    createTime: null,
    createBy: null,
    updateBy: null,
    remark: null,
    updateTime: null
  }
  proxy.resetForm("levelRef")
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

/** 加载护理计划下拉选项 */
function loadPlanOptions() {
  getPlanAll().then(response => {
    planOptions.value = response.data || []
  })
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  loadPlanOptions()
  open.value = true
  title.value = "添加护理等级"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  loadPlanOptions()
  const _id = row.id || ids.value
  getLevel(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改护理等级"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["levelRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateLevel(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addLevel(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除护理等级编号为"' + _ids + '"的数据项？').then(function() {
    return delLevel(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

getList()
</script>
