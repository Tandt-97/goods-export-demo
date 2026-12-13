# 商品后台多条件筛选 + Excel 导出

基于开源商城 [newbee-mall](https://github.com/newbee-ltd/newbee-mall)（GPL-3.0）后台做的功能改造：给商品列表加**上架状态 + 三级分类**筛选，加一个**Excel 导出**，让运营能把筛出来的商品直接导成表格。

> 本仓库是个人练习性质的二次开发，不是任何公司的商业交付。上游项目说明见 [README-upstream.md](README-upstream.md)，许可证见 [LICENSE](LICENSE)（GPL-3.0，本仓库同样遵循）。

## 改了什么

| 层 | 改动 |
|---|---|
| Mapper | 商品查询增加 `goodsCategoryId` 等值条件；分类名用 left join 取，脏数据不丢行 |
| Service | 导出走 EasyExcel 流式写，7 列固定顺序，售价整数补两位小数 |
| Controller | 新增 `GET /admin/goods/export` |
| 前端 | jqGrid 筛选区（状态下拉 + 三级联动分类），翻页不丢条件 |
| 测试 | 5 个测试类 19 个用例：空结果只出表头、脏分类、状态文案、时间格式、非法状态 |

## 实测数据

| 项 | 值 |
|---|---|
| 商品行数 | 575（预期半年内 ≤ 2 万） |
| 导出耗时 | 49 / 60 / 67 ms |
| 导出文件 | 7 列，28,048 字节 |
| 测试 | 19 个用例全绿 |
| 依赖 | EasyExcel 3.3.4（已用 `dependency:tree` 确认与 Spring Boot 2.7.5 无冲突） |

## 如何运行

1. 建库导入 `src/main/resources/db/` 下脚本（上游自带）
2. 设环境变量：`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DB`、`MYSQL_USER`、`MYSQL_PASSWORD`（口令无默认值，必须显式设置）
3. `mvn spring-boot:run`，后台 `/admin` 登录后进商品列表

细节见 `docs/商品导出-部署说明.md`。

## 已知限制

- 只做同步导出，没有单次行数上限保护
- 没有导出审计日志（谁在什么时候导了什么条件）
- 前端仍是 jQuery + jqGrid 老技术栈，只在既有框架里加东西，没有重构
