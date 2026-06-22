package com.shopanalysis.service;

import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class Text2SqlService {
    private static final Pattern SAFE_SELECT = Pattern.compile("(?is)^\\s*select\\s+.+");
    private static final Pattern DANGEROUS = Pattern.compile("(?is).*(insert|update|delete|drop|alter|truncate|merge|call|;|--|/\\*).*");

    private final JdbcTemplate jdbcTemplate;
    private final String apiKey;
    private final String modelName;

    public Text2SqlService(JdbcTemplate jdbcTemplate,
                           @Value("${app.ai.api-key}") String apiKey,
                           @Value("${app.ai.model}") String modelName) {
        this.jdbcTemplate = jdbcTemplate;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    public QueryResult query(String question) {
        String sql = toSql(question);
        assertSafe(sql);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        return new QueryResult(question, sql, rows);
    }

    public String toSql(String question) {
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                return generateByLangChain4j(question);
            } catch (RuntimeException ignored) {
                return ruleBasedSql(question);
            }
        }
        return ruleBasedSql(question);
    }

    private String generateByLangChain4j(String question) {
        OpenAiChatModel model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(Duration.ofSeconds(20))
                .build();
        String prompt = """
                You are a Text2SQL assistant for a MySQL database. Return only one safe SELECT SQL.
                Tables:
                shopping_behavior(customer_id, age, gender, item_purchased, category, purchase_amount,
                location, size, color, season, review_rating, subscription_status, shipping_type,
                discount_applied, promo_code_used, previous_purchases, payment_method, purchase_frequency)
                customers(id, age, gender, location, subscription_status)
                products(id, name, category, size, color, price)
                orders(id, customer_id, product_id, season, purchase_amount, payment_method, shipping_type,
                discount_applied, promo_code_used, previous_purchases, purchase_frequency, review_rating)
                Rules:
                - Return one SELECT statement only.
                - Do not use semicolons, comments, write operations, stored procedures, or DDL.
                - Prefer shopping_behavior for analytics.
                - For detail rows, add limit 50.
                Question: %s
                SQL:
                """.formatted(question);
        return model.chat(prompt).replace("```sql", "").replace("```", "").trim();
    }

    private String ruleBasedSql(String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (containsAny(q, "销售额", "金额", "收入", "营收", "revenue", "amount")
                && containsAny(q, "品类", "类别", "类目", "category")) {
            return "select category, round(sum(purchase_amount), 2) as total_amount, count(*) as orders " +
                    "from shopping_behavior group by category order by total_amount desc";
        }
        if (containsAny(q, "季节", "季度", "season")) {
            return "select season, count(*) as orders, round(sum(purchase_amount), 2) as total_amount, " +
                    "round(avg(purchase_amount), 2) as avg_amount from shopping_behavior group by season order by orders desc";
        }
        if (containsAny(q, "支付", "付款", "payment")) {
            return "select payment_method, count(*) as orders, round(sum(purchase_amount), 2) as total_amount " +
                    "from shopping_behavior group by payment_method order by orders desc";
        }
        if (containsAny(q, "折扣", "优惠", "discount")) {
            return "select case when discount_applied = 1 then 'Yes' else 'No' end as discount_status, " +
                    "count(*) as orders, round(avg(purchase_amount), 2) as avg_amount, " +
                    "round(avg(review_rating), 2) as avg_rating from shopping_behavior group by discount_applied";
        }
        if (containsAny(q, "订阅", "会员", "subscription")) {
            return "select subscription_status, count(*) as customers, round(avg(purchase_amount), 2) as avg_amount, " +
                    "round(sum(purchase_amount), 2) as total_amount from shopping_behavior group by subscription_status";
        }
        if (containsAny(q, "评分", "评价", "rating")) {
            return "select category, round(avg(review_rating), 2) as avg_rating, count(*) as orders " +
                    "from shopping_behavior group by category order by avg_rating desc";
        }
        if (containsAny(q, "年龄", "age")) {
            return "select case when age < 25 then '18-24' when age < 35 then '25-34' when age < 45 then '35-44' " +
                    "when age < 55 then '45-54' else '55+' end as age_group, count(*) as customers, " +
                    "round(avg(purchase_amount), 2) as avg_amount from shopping_behavior group by age_group order by age_group";
        }
        if (containsAny(q, "性别", "gender")) {
            return "select gender, count(*) as customers, round(sum(purchase_amount), 2) as total_amount, " +
                    "round(avg(purchase_amount), 2) as avg_amount from shopping_behavior group by gender order by total_amount desc";
        }
        if (containsAny(q, "地区", "位置", "州", "location")) {
            return "select location, count(*) as orders, round(sum(purchase_amount), 2) as total_amount " +
                    "from shopping_behavior group by location order by total_amount desc limit 10";
        }
        if (containsAny(q, "配送", "物流", "shipping")) {
            return "select shipping_type, count(*) as orders, round(avg(purchase_amount), 2) as avg_amount " +
                    "from shopping_behavior group by shipping_type order by orders desc";
        }
        if (containsAny(q, "频率", "复购", "frequency")) {
            return "select purchase_frequency, count(*) as orders, round(avg(previous_purchases), 2) as avg_previous_purchases " +
                    "from shopping_behavior group by purchase_frequency order by orders desc";
        }
        if (containsAny(q, "热销", "商品", "购买最多", "item", "product")) {
            return "select item_purchased, category, count(*) as orders, round(sum(purchase_amount), 2) as total_amount " +
                    "from shopping_behavior group by item_purchased, category order by orders desc, total_amount desc limit 10";
        }
        return "select customer_id, age, gender, item_purchased, category, purchase_amount, season, payment_method " +
                "from shopping_behavior order by purchase_amount desc limit 20";
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private void assertSafe(String sql) {
        if (!SAFE_SELECT.matcher(sql).matches() || DANGEROUS.matcher(sql).matches()) {
            throw new IllegalArgumentException("Only a single safe SELECT statement is allowed.");
        }
    }

    public record QueryResult(String question, String sql, List<Map<String, Object>> rows) {
    }
}
