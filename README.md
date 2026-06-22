# JavaAdvance Shop Data Analysis

《JAVA高级编程实践》课程设计：基于 Kaggle Customer Shopping Behavior Dataset 的微型电商平台、数据库建模、Text2SQL 查询和智能分析报告生成系统。

## 运行环境

- JDK 17+
- Maven 3.9+

## 启动

```bash
mvn spring-boot:run
```

访问：

- 首页与购物界面：http://localhost:8080
- Text2SQL：http://localhost:8080/query
- 分析报告：http://localhost:8080/report
- H2 控制台：http://localhost:8080/h2-console

H2 连接信息：

- JDBC URL：`jdbc:h2:file:./data/shopdb`
- User：`sa`
- Password：空

## 数据导入

系统启动时会优先读取 `data/shopping_behavior_updated.csv`。如果没有该文件，则使用 `src/main/resources/sample-shopping-behavior.csv` 演示数据。

请从 Kaggle 下载 `shopping_behavior_updated.csv` 后放入项目 `data/` 目录。

## LangChain4j 配置

未配置模型时，系统使用规则和模板兜底，保证课程演示可运行。

如需启用大模型增强 Text2SQL 与报告润色，可设置：

```bash
set OPENAI_API_KEY=你的Key
set OPENAI_MODEL=gpt-4o-mini
```

## 主要模块

- 前端页面：登录、商品浏览、商品管理、自然语言查询、报告页面。
- 后端服务：Spring MVC + JPA + H2。
- 数据库设计：客户、商品、订单、购物行为四类表。
- Text2SQL：LangChain4j 提示词 + SELECT 安全执行 + 规则兜底。
- 智能报告：指标计算 + LangChain4j 报告生成 + Markdown 输出。
