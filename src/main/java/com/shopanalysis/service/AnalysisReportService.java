package com.shopanalysis.service;

import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AnalysisReportService {
    private final JdbcTemplate jdbcTemplate;
    private final String apiKey;
    private final String modelName;

    public AnalysisReportService(JdbcTemplate jdbcTemplate,
                                 @Value("${app.ai.api-key}") String apiKey,
                                 @Value("${app.ai.model}") String modelName) {
        this.jdbcTemplate = jdbcTemplate;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    public String generateReport() {
        return generateReport("生成综合购物行为分析报告");
    }

    public String generateReport(String requirement) {
        String normalizedRequirement = normalizeRequirement(requirement);
        ReportFacts facts = collectFacts();
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                return polishWithLangChain4j(normalizedRequirement, facts.toPromptFacts());
            } catch (RuntimeException ignored) {
                return fallbackReport(normalizedRequirement, facts);
            }
        }
        return fallbackReport(normalizedRequirement, facts);
    }

    private ReportFacts collectFacts() {
        Map<String, Object> summary = jdbcTemplate.queryForMap("""
                select count(*) as orders,
                       count(distinct customer_id) as customers,
                       round(sum(purchase_amount), 2) as total_amount,
                       round(avg(purchase_amount), 2) as avg_amount,
                       round(avg(review_rating), 2) as avg_rating
                from shopping_behavior
                """);
        List<Map<String, Object>> categories = jdbcTemplate.queryForList("""
                select category, count(*) as orders, round(sum(purchase_amount), 2) as total_amount,
                       round(avg(review_rating), 2) as avg_rating
                from shopping_behavior group by category order by total_amount desc
                """);
        List<Map<String, Object>> seasons = jdbcTemplate.queryForList("""
                select season, count(*) as orders, round(sum(purchase_amount), 2) as total_amount,
                       round(avg(purchase_amount), 2) as avg_amount
                from shopping_behavior group by season order by orders desc
                """);
        List<Map<String, Object>> payments = jdbcTemplate.queryForList("""
                select payment_method, count(*) as orders, round(sum(purchase_amount), 2) as total_amount
                from shopping_behavior group by payment_method order by orders desc
                """);
        List<Map<String, Object>> discounts = jdbcTemplate.queryForList("""
                select case when discount_applied = 1 then 'Yes' else 'No' end as discount_status,
                       count(*) as orders, round(avg(purchase_amount), 2) as avg_amount,
                       round(avg(review_rating), 2) as avg_rating
                from shopping_behavior group by discount_applied order by orders desc
                """);
        List<Map<String, Object>> subscriptions = jdbcTemplate.queryForList("""
                select subscription_status, count(*) as customers, round(sum(purchase_amount), 2) as total_amount,
                       round(avg(purchase_amount), 2) as avg_amount
                from shopping_behavior group by subscription_status order by customers desc
                """);
        List<Map<String, Object>> topProducts = jdbcTemplate.queryForList("""
                select item_purchased, category, count(*) as orders, round(sum(purchase_amount), 2) as total_amount
                from shopping_behavior group by item_purchased, category order by orders desc, total_amount desc limit 10
                """);
        List<Map<String, Object>> ages = jdbcTemplate.queryForList("""
                select case when age < 25 then '18-24'
                            when age < 35 then '25-34'
                            when age < 45 then '35-44'
                            when age < 55 then '45-54'
                            else '55+' end as age_group,
                       count(*) as customers, round(avg(purchase_amount), 2) as avg_amount
                from shopping_behavior group by age_group order by age_group
                """);
        List<Map<String, Object>> genders = jdbcTemplate.queryForList("""
                select gender, count(*) as customers, round(sum(purchase_amount), 2) as total_amount,
                       round(avg(purchase_amount), 2) as avg_amount
                from shopping_behavior group by gender order by total_amount desc
                """);
        List<Map<String, Object>> locations = jdbcTemplate.queryForList("""
                select location, count(*) as orders, round(sum(purchase_amount), 2) as total_amount
                from shopping_behavior group by location order by total_amount desc limit 10
                """);
        List<Map<String, Object>> shipping = jdbcTemplate.queryForList("""
                select shipping_type, count(*) as orders, round(avg(purchase_amount), 2) as avg_amount
                from shopping_behavior group by shipping_type order by orders desc
                """);
        List<Map<String, Object>> frequency = jdbcTemplate.queryForList("""
                select purchase_frequency, count(*) as orders, round(avg(previous_purchases), 2) as avg_previous_purchases
                from shopping_behavior group by purchase_frequency order by orders desc
                """);
        return new ReportFacts(summary, categories, seasons, payments, discounts, subscriptions,
                topProducts, ages, genders, locations, shipping, frequency);
    }

    private String polishWithLangChain4j(String requirement, String facts) {
        OpenAiChatModel model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(Duration.ofSeconds(20))
                .build();
        String prompt = """
                You are a shopping behavior data analysis agent.
                User report requirement: %s
                Based only on the SQL facts below, write a Chinese markdown report matching the user's requirement.
                Requirements:
                - Keep all numbers grounded in facts.
                - If the requirement is broad, include overview, insights and recommendations.
                - If the requirement is focused, prioritize the requested dimension and give actionable suggestions.
                - Do not invent fields or numbers.

                Facts:
                %s
                """.formatted(requirement, facts);
        return model.chat(prompt);
    }

    private String fallbackReport(String requirement, ReportFacts facts) {
        String q = requirement.toLowerCase(Locale.ROOT);
        boolean broad = containsAny(q, "综合", "整体", "全", "总览", "概览", "report", "overview");
        StringBuilder report = new StringBuilder();
        report.append("# 按需求生成的购物行为分析报告\n\n");
        report.append("**分析需求：** ").append(requirement).append("\n\n");
        appendOverview(report, facts);
        if (broad || containsAny(q, "品类", "类别", "类目", "category", "商品结构")) {
            appendCategory(report, facts);
        }
        if (broad || containsAny(q, "季节", "季度", "season")) {
            appendSeason(report, facts);
        }
        if (broad || containsAny(q, "支付", "付款", "payment")) {
            appendPayment(report, facts);
        }
        if (broad || containsAny(q, "折扣", "优惠", "discount")) {
            appendDiscount(report, facts);
        }
        if (broad || containsAny(q, "会员", "订阅", "subscription")) {
            appendSubscription(report, facts);
        }
        if (broad || containsAny(q, "热销", "商品", "product", "item")) {
            appendTopProducts(report, facts);
        }
        if (containsAny(q, "年龄", "age")) {
            appendAge(report, facts);
        }
        if (containsAny(q, "性别", "gender")) {
            appendGender(report, facts);
        }
        if (containsAny(q, "地区", "位置", "州", "location")) {
            appendLocation(report, facts);
        }
        if (containsAny(q, "配送", "物流", "shipping")) {
            appendShipping(report, facts);
        }
        if (containsAny(q, "复购", "频率", "frequency")) {
            appendFrequency(report, facts);
        }
        appendRecommendations(report, q, facts);
        return report.toString();
    }

    private void appendOverview(StringBuilder report, ReportFacts facts) {
        report.append("## 1. 总体概览\n");
        report.append("订单数为 ").append(facts.summary.get("orders"))
                .append("，客户数为 ").append(facts.summary.get("customers"))
                .append("，总销售额为 ").append(facts.summary.get("total_amount"))
                .append(" 美元，平均客单价为 ").append(facts.summary.get("avg_amount"))
                .append(" 美元，平均评分为 ").append(facts.summary.get("avg_rating")).append(" 分。\n\n");
    }

    private void appendCategory(StringBuilder report, ReportFacts facts) {
        report.append("## 品类洞察\n");
        appendRows(report, facts.categories, "category", "orders", "total_amount", "avg_rating");
        report.append("销售额最高的品类是 ").append(first(facts.categories, "category")).append("，应优先保障库存和曝光。\n\n");
    }

    private void appendSeason(StringBuilder report, ReportFacts facts) {
        report.append("## 季节洞察\n");
        appendRows(report, facts.seasons, "season", "orders", "total_amount", "avg_amount");
        report.append("订单量最高的季节是 ").append(first(facts.seasons, "season")).append("，适合提前配置促销和履约资源。\n\n");
    }

    private void appendPayment(StringBuilder report, ReportFacts facts) {
        report.append("## 支付方式洞察\n");
        appendRows(report, facts.payments, "payment_method", "orders", "total_amount", null);
        report.append("使用最多的支付方式是 ").append(first(facts.payments, "payment_method")).append("，建议优先优化该支付链路。\n\n");
    }

    private void appendDiscount(StringBuilder report, ReportFacts facts) {
        report.append("## 折扣洞察\n");
        appendRows(report, facts.discounts, "discount_status", "orders", "avg_amount", "avg_rating");
        report.append("可对比折扣与非折扣订单的客单价和评分，判断折扣是否真正提升消费体验。\n\n");
    }

    private void appendSubscription(StringBuilder report, ReportFacts facts) {
        report.append("## 会员/订阅洞察\n");
        appendRows(report, facts.subscriptions, "subscription_status", "customers", "total_amount", "avg_amount");
        report.append("可围绕订阅用户设计复购权益，同时针对非订阅用户设计转化活动。\n\n");
    }

    private void appendTopProducts(StringBuilder report, ReportFacts facts) {
        report.append("## 热销商品洞察\n");
        appendRows(report, facts.topProducts, "item_purchased", "category", "orders", "total_amount");
        report.append("订单量最高的商品是 ").append(first(facts.topProducts, "item_purchased")).append("，适合作为首页推荐和组合销售入口。\n\n");
    }

    private void appendAge(StringBuilder report, ReportFacts facts) {
        report.append("## 年龄洞察\n");
        appendRows(report, facts.ages, "age_group", "customers", "avg_amount", null);
        report.append("\n");
    }

    private void appendGender(StringBuilder report, ReportFacts facts) {
        report.append("## 性别洞察\n");
        appendRows(report, facts.genders, "gender", "customers", "total_amount", "avg_amount");
        report.append("\n");
    }

    private void appendLocation(StringBuilder report, ReportFacts facts) {
        report.append("## 地区洞察 TOP10\n");
        appendRows(report, facts.locations, "location", "orders", "total_amount", null);
        report.append("\n");
    }

    private void appendShipping(StringBuilder report, ReportFacts facts) {
        report.append("## 配送方式洞察\n");
        appendRows(report, facts.shipping, "shipping_type", "orders", "avg_amount", null);
        report.append("\n");
    }

    private void appendFrequency(StringBuilder report, ReportFacts facts) {
        report.append("## 购买频率/复购洞察\n");
        appendRows(report, facts.frequency, "purchase_frequency", "orders", "avg_previous_purchases", null);
        report.append("\n");
    }

    private void appendRecommendations(StringBuilder report, String q, ReportFacts facts) {
        report.append("## 运营建议\n");
        if (containsAny(q, "折扣", "优惠", "discount")) {
            report.append("- 对折扣订单持续跟踪客单价和评分，保留能提高体验的折扣策略，减少单纯降价。\n");
        }
        if (containsAny(q, "会员", "订阅", "subscription", "复购", "频率")) {
            report.append("- 针对订阅用户设计积分、专属优惠和复购提醒，提高长期价值。\n");
        }
        if (containsAny(q, "品类", "商品", "热销", "category", "product", "item")) {
            report.append("- 围绕 ").append(first(facts.categories, "category")).append(" 和热销商品做首页推荐、捆绑销售和补货计划。\n");
        }
        if (containsAny(q, "季节", "season")) {
            report.append("- 在 ").append(first(facts.seasons, "season")).append(" 前提前准备库存、促销和配送资源。\n");
        }
        if (containsAny(q, "支付", "payment")) {
            report.append("- 优先优化 ").append(first(facts.payments, "payment_method")).append(" 的支付体验，减少结算流失。\n");
        }
        report.append("- 保持 Text2SQL 查询与报告联动，让运营人员能从自然语言问题快速得到分析结论。\n");
    }

    private void appendRows(StringBuilder report, List<Map<String, Object>> rows,
                            String firstKey, String secondKey, String thirdKey, String fourthKey) {
        int limit = Math.min(rows.size(), 10);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = rows.get(i);
            report.append("- ").append(row.get(firstKey));
            appendMetric(report, secondKey, row.get(secondKey));
            appendMetric(report, thirdKey, row.get(thirdKey));
            if (fourthKey != null) {
                appendMetric(report, fourthKey, row.get(fourthKey));
            }
            report.append("\n");
        }
    }

    private void appendMetric(StringBuilder report, String key, Object value) {
        report.append("，").append(key).append("=").append(value);
    }

    private Object first(List<Map<String, Object>> rows, String key) {
        return rows.isEmpty() ? "暂无数据" : rows.get(0).get(key);
    }

    private String normalizeRequirement(String requirement) {
        if (requirement == null || requirement.isBlank()) {
            return "生成综合购物行为分析报告";
        }
        return requirement.trim();
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private record ReportFacts(Map<String, Object> summary,
                               List<Map<String, Object>> categories,
                               List<Map<String, Object>> seasons,
                               List<Map<String, Object>> payments,
                               List<Map<String, Object>> discounts,
                               List<Map<String, Object>> subscriptions,
                               List<Map<String, Object>> topProducts,
                               List<Map<String, Object>> ages,
                               List<Map<String, Object>> genders,
                               List<Map<String, Object>> locations,
                               List<Map<String, Object>> shipping,
                               List<Map<String, Object>> frequency) {
        String toPromptFacts() {
            return "summary=" + summary +
                    "\ncategories=" + categories +
                    "\nseasons=" + seasons +
                    "\npayments=" + payments +
                    "\ndiscounts=" + discounts +
                    "\nsubscriptions=" + subscriptions +
                    "\ntopProducts=" + topProducts +
                    "\nages=" + ages +
                    "\ngenders=" + genders +
                    "\nlocations=" + locations +
                    "\nshipping=" + shipping +
                    "\nfrequency=" + frequency;
        }
    }
}
