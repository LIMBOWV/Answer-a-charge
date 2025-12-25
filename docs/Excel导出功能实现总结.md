# Excel导出功能实现总结

## 1. 功能概述
在客户管理模块中，用户需要将当前查询结果导出为 Excel 文件（.xlsx），以便进行离线查看或数据备份。
**核心特性**:
- 支持 **当前搜索条件**：导出时会保留用户在界面上选择的关键字、状态、销售人员等筛选条件。
- **全量导出**：导出符合条件的所有数据，不受页面分页（每页10条）的限制。

## 2. 技术选型
- **Apache POI**: Java 领域最成熟的 Office 文档处理库。
- **POI-OOXML**: 专门用于处理 Office 2007+ 格式（.xlsx），比旧版 .xls 格式支持更多行数且体积更小。
- **HTML Form Submit**: 利用浏览器原生表单提交机制，实现文件下载，避免 AJAX 异步请求无法直接弹出下载框的问题。

## 3. 实现步骤详解

### 3.1 环境依赖 (pom.xml)
引入 Apache POI 的核心包和 OOXML 扩展包。

```xml
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi</artifactId>
    <version>4.1.2</version>
</dependency>
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version>4.1.2</version>
</dependency>
```

### 3.2 业务逻辑层 (Service)
**目标**: 获取不分页的全量数据。

在 `CustomerService` 中新增 `listAll` 方法。它复用了 Mapper 层已有的动态 SQL 查询 (`list`)，但在调用前**不执行** `PageHelper.startPage()`，从而获取所有符合条件的数据。

```java
@Override
public List<Customer> listAll(CustomerQuery qo) {
    // 处理状态参数
    Integer status = qo.getStatus() != null ? qo.getStatus().intValue() : null;
    // 直接查询，不进行分页拦截
    List<Customer> customers = customerMapper.list(qo.getKeyword(), status, qo.getSellerId());
    
    // 填充关联对象（如职业、来源、销售人员名称）
    for (Customer customer : customers) {
        fillCustomerRelations(customer);
    }
    return customers;
}
```

### 3.3 控制层 (Controller)
**目标**: 构建 Excel 文件并写入响应流。

`/customer/export` 接口的核心逻辑：
1. **设置响应头**: 
   - `Content-Type`: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
   - `Content-Disposition`: `attachment; filename=customers.xlsx`
2. **构建 Workbook**: 使用 `XSSFWorkbook` 创建内存中的 Excel 对象。
3. **创建表头**: 在第一行写入固定标题（姓名、电话等）。
4. **填充数据**: 遍历查询结果，将对象属性写入单元格。注意处理空值（Null Safety）。
5. **输出流**: 使用 `workbook.write(response.getOutputStream())` 将二进制数据发送给浏览器。

```java
@RequestMapping("/export")
public void export(HttpServletResponse response, CustomerQuery qo) throws IOException {
    // ... 设置响应头 ...
    List<Customer> customers = customerService.listAll(qo);
    
    try (Workbook workbook = new XSSFWorkbook()) {
        Sheet sheet = workbook.createSheet("客户列表");
        // ... 创建表头 ...
        // ... 循环填充数据 ...
        workbook.write(response.getOutputStream());
    }
}
```

### 3.4 前端交互 (HTML/JS)
**技巧**: 动态修改表单 Action。

为了将当前页面的搜索条件（关键字、状态下拉框等）传递给后端，我们直接复用现有的搜索表单 `#searchForm`。
当点击“导出”按钮时：
1. 暂存表单原本的 `action` (`/customer/list`)。
2. 将表单 `action` 修改为 `/customer/export`。
3. 提交表单（触发浏览器下载）。
4. 立即将表单 `action` 改回原值（防止用户后续点击“查询”时误触发导出）。

```javascript
$(".btn-export").click(function () {
    var url = $("#searchForm").attr("action");
    $("#searchForm").attr("action", "/customer/export");
    $("#searchForm").submit();
    $("#searchForm").attr("action", url);
});
```

## 4. 验证与测试
1. **启动应用**: 确保在 `Excel` 分支上运行。
2. **筛选测试**: 在客户列表页输入关键字（如“张三”），点击“导出”。检查下载的 Excel 中是否只有张三的数据。
3. **数据完整性**: 检查 Excel 中的关联字段（如“职业”、“销售人员”）是否正确显示文本而非 ID。
