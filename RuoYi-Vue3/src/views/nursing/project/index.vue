<!--
  ============================================================
  页面名称：护理项目管理（CRUD）
  文件说明：负责护理项目的查询、新增、修改、删除、状态启停、图片上传等操作
  技术栈  ：Vue 3 (<script setup>) + Element Plus + RuoYi-Vue3 脚手架
  权限标识：nursing:project:list / query / add / edit / remove
  ============================================================
-->
<template>
  <div class="app-container">
    <!-- ==================== 搜索表单区（仅保留名称、状态） ==================== -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="名称" prop="name">
        <el-input
            v-model="queryParams.name"
            placeholder="请输入名称"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <!-- 遍历状态字典，生成下拉项 -->
          <el-option
              v-for="dict in nursing_project_status"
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
            v-hasPermi="['nursing:project:add']"
        >新增护理项目</el-button>
      </el-col>
    </el-row>

    <!-- ==================== 数据表格区 ==================== -->
    <el-table v-loading="loading" :data="projectList" @selection-change="handleSelectionChange">
      <!-- 多选列 -->
      <el-table-column type="selection" width="55" align="center" />
      <!-- 序号列：随分页连续递增（1、2、3...） -->
      <el-table-column label="序号" align="center" type="index" :index="indexMethod" width="70" />
      <el-table-column label="名称" align="center" prop="name" />
      <el-table-column label="排序号" align="center" prop="orderNo" />
      <el-table-column label="单位" align="center" prop="unit" />
      <el-table-column label="价格" align="center" prop="price" />
      <!-- 图片列：使用 image-preview 组件渲染缩略图 -->
      <el-table-column label="图片" align="center" prop="image" width="100">
        <template #default="scope">
          <image-preview :src="scope.row.image" :width="50" :height="50"/>
        </template>
      </el-table-column>
      <!-- 护理要求：最多显示 5 个字，鼠标悬停显示完整内容 -->
      <el-table-column label="护理要求" align="center" prop="nursingRequirement">
        <template #default="scope">
          <el-tooltip :content="scope.row.nursingRequirement" placement="top" :disabled="!scope.row.nursingRequirement">
            <span>{{ formatRequirement(scope.row.nursingRequirement) }}</span>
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
      <!-- 创建时间列：格式化为 yyyy-MM-dd hh:mm:ss -->
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <!-- 操作列 -->
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['nursing:project:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['nursing:project:remove']">删除</el-button>
          <!-- 状态切换：禁用时显示“启用”，启用时显示“禁用” -->
          <el-button link type="primary" icon="Switch" @click="handleToggleStatus(scope.row)" v-hasPermi="['nursing:project:edit']">
            {{ isEnabled(scope.row.status) ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- ==================== 分页区 ==================== -->
    <pagination
        v-show="total>0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />

    <!-- ==================== 新增/修改弹窗 ==================== -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="projectRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="排序号" prop="orderNo">
          <el-input-number v-model="form.orderNo" :min="0" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单位" prop="unit">
          <el-input v-model="form.unit" placeholder="请输入单位" />
        </el-form-item>
        <el-form-item label="价格" prop="price">
          <el-input-number v-model="form.price" :min="0" controls-position="right" style="width: 100%" />
        </el-form-item>
        <!-- 状态放在价格下面、图片上面 -->
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态">
            <!-- 注意：parseInt 用于统一类型，防止回显失配 -->
            <el-option
                v-for="dict in nursing_project_status"
                :key="dict.value"
                :label="dict.label"
                :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="图片" prop="image">
          <image-upload v-model="form.image"/>
        </el-form-item>
        <el-form-item label="护理要求" prop="nursingRequirement">
          <el-input v-model="form.nursingRequirement" placeholder="请输入护理要求" />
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

<script setup name="Project">
// 引入护理项目相关 API
import { listProject, getProject, delProject, addProject, updateProject } from "@/api/nursing/project"

// 获取全局代理对象（用于挂载组件、弹窗、下载等常用方法）
const { proxy } = getCurrentInstance()
// 加载状态字典
const { nursing_project_status } = proxy.useDict('nursing_project_status')

// -------------------- 响应式数据 --------------------
const projectList = ref([])        // 表格数据
const open = ref(false)            // 弹窗打开状态
const loading = ref(true)          // 表格加载中状态
const showSearch = ref(true)       // 搜索区显隐
const ids = ref([])                // 当前选中的行 ID 集合
const single = ref(true)           // 是否禁用修改按钮（true=禁用）
const multiple = ref(true)         // 是否禁用删除按钮（true=禁用）
const total = ref(0)               // 总记录数
const title = ref("")              // 弹窗标题

/**
 * 页面级响应式数据集合：
 * - form        : 新增/修改表单模型
 * - queryParams : 查询条件 + 分页参数
 * - rules       : 表单校验规则
 */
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
      { required: true, message: "名称不能为空", trigger: "blur" }
    ],
    price: [
      { required: true, message: "价格不能为空", trigger: "change" }
    ],
    image: [
      { required: true, message: "图片不能为空", trigger: "change" }
    ],
    status: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ],
  }
})

// 解构出 refs，便于在模板/脚本中使用 .value
const { queryParams, form, rules } = toRefs(data)

// -------------------- 方法定义 --------------------

/**
 * 查询护理项目列表
 * 根据 queryParams 条件分页获取数据，并写入 projectList / total
 */
function getList() {
  loading.value = true
  listProject(queryParams.value).then(response => {
    projectList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/**
 * 序号：按当前页码连续生成（第一页 1、2、3...，第二页接续上一页）
 */
function indexMethod(index) {
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
}

/**
 * 护理要求展示：最多 5 个字，超出部分以省略号代替（完整内容由 el-tooltip 展示）
 */
function formatRequirement(value) {
  if (!value) return ''
  return value.length > 5 ? value.substring(0, 5) + '...' : value
}

/**
 * 按状态值从字典中读取显示文本
 */
function getStatusLabel(status) {
  if (status === null || status === undefined) return ''
  const dict = nursing_project_status.value.find(item => String(item.value) === String(status))
  return dict ? dict.label : ''
}

/**
 * 判断状态是否为“启用”（以字典中 label 为“启用”的项为准）
 */
function isEnabled(status) {
  const dict = nursing_project_status.value.find(item => item.label === '启用')
  return dict ? String(dict.value) === String(status) : false
}

/**
 * 状态启停切换：把状态值改为字典中相反的状态，并复用 updateProject 提交
 */
function handleToggleStatus(row) {
  const targetLabel = isEnabled(row.status) ? '禁用' : '启用'
  const targetDict = nursing_project_status.value.find(item => item.label === targetLabel)
  if (!targetDict) {
    proxy.$modal.msgError("未找到对应的状态字典")
    return
  }
  const data = { ...row, status: Number(targetDict.value) }
  updateProject(data).then(() => {
    proxy.$modal.msgSuccess("状态修改成功")
    getList()
  })
}

/**
 * 取消按钮操作：关闭弹窗并重置表单
 */
function cancel() {
  open.value = false
  reset()
}

/**
 * 表单重置：清空 form 数据并移除校验提示
 */
function reset() {
  form.value = {
    id: null,
    name: null,
    orderNo: null,
    unit: null,
    price: null,
    image: null,
    nursingRequirement: null,
    status: null,
    createBy: null,
    updateBy: null,
    remark: null,
    createTime: null,
    updateTime: null
  }
  proxy.resetForm("projectRef")
}

/**
 * 搜索按钮操作：重置页码后重新查询
 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/**
 * 重置按钮操作：清空查询条件后重新查询
 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/**
 * 表格多选框选中事件
 * 维护 ids 集合以及 single / multiple 禁用状态
 * @param {Array<Object>} selection 当前选中的行数据数组
 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/**
 * 新增按钮操作：重置表单并打开弹窗
 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加护理项目"
}

/**
 * 修改按钮操作
 * 支持两种调用方式：
 *   1）行内按钮：传入 row
 *   2）工具栏按钮：不传 row，使用当前选中的 ids
 * @param {Object} [row] 行数据
 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getProject(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改护理项目"
  })
}

/**
 * 提交按钮操作：根据 form.id 是否存在自动区分新增/修改
 */
function submitForm() {
  proxy.$refs["projectRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        // 修改
        updateProject(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        // 新增
        addProject(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/**
 * 删除按钮操作
 * 支持行内删除（传入 row）与批量删除（不传 row，使用 ids）
 * @param {Object} [row] 行数据
 */
function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除护理项目编号为"' + _ids + '"的数据项？').then(function() {
    return delProject(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

// 页面初始化：首次加载列表
getList()
</script>
