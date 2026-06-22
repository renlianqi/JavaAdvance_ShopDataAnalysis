package com.shopanalysis.service;

import com.shopanalysis.domain.Customer;
import com.shopanalysis.domain.Product;
import com.shopanalysis.domain.ShoppingBehavior;
import com.shopanalysis.domain.ShoppingOrder;
import com.shopanalysis.repository.CustomerRepository;
import com.shopanalysis.repository.ProductRepository;
import com.shopanalysis.repository.ShoppingBehaviorRepository;
import com.shopanalysis.repository.ShoppingOrderRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Service
public class CsvImportService implements CommandLineRunner {
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ShoppingOrderRepository orderRepository;
    private final ShoppingBehaviorRepository behaviorRepository;
    private final ResourceLoader resourceLoader;
    private final String csvPath;
    private final String sampleCsvPath;

    public CsvImportService(CustomerRepository customerRepository,
                            ProductRepository productRepository,
                            ShoppingOrderRepository orderRepository,
                            ShoppingBehaviorRepository behaviorRepository,
                            ResourceLoader resourceLoader,
                            @Value("${app.csv-path}") String csvPath,
                            @Value("${app.sample-csv-path}") String sampleCsvPath) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.behaviorRepository = behaviorRepository;
        this.resourceLoader = resourceLoader;
        this.csvPath = csvPath;
        this.sampleCsvPath = sampleCsvPath;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (behaviorRepository.count() > 0) {
            return;
        }
        try (Reader reader = openDatasetReader();
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {
            Map<String, Product> products = new HashMap<>();
            for (CSVRecord record : parser) {
                Customer customer = customerRepository.save(new Customer(
                        longValue(record, "Customer ID"),
                        intValue(record, "Age"),
                        text(record, "Gender"),
                        text(record, "Location"),
                        text(record, "Subscription Status")
                ));
                String productKey = String.join("|",
                        text(record, "Item Purchased"),
                        text(record, "Category"),
                        text(record, "Size"),
                        text(record, "Color"));
                Product product = products.computeIfAbsent(productKey, ignored -> productRepository.save(new Product(
                        text(record, "Item Purchased"),
                        text(record, "Category"),
                        text(record, "Size"),
                        text(record, "Color"),
                        doubleValue(record, "Purchase Amount (USD)")
                )));
                ShoppingOrder order = new ShoppingOrder(
                        customer,
                        product,
                        text(record, "Season"),
                        doubleValue(record, "Purchase Amount (USD)"),
                        text(record, "Payment Method"),
                        text(record, "Shipping Type"),
                        yes(record, "Discount Applied"),
                        yes(record, "Promo Code Used"),
                        intValue(record, "Previous Purchases"),
                        text(record, "Frequency of Purchases"),
                        doubleValue(record, "Review Rating")
                );
                orderRepository.save(order);
                behaviorRepository.save(new ShoppingBehavior(
                        customer.getId(),
                        customer.getAge(),
                        customer.getGender(),
                        product.getName(),
                        product.getCategory(),
                        order.getPurchaseAmount(),
                        customer.getLocation(),
                        product.getSize(),
                        product.getColor(),
                        order.getSeason(),
                        order.getReviewRating(),
                        customer.getSubscriptionStatus(),
                        order.getShippingType(),
                        order.getDiscountApplied(),
                        order.getPromoCodeUsed(),
                        order.getPreviousPurchases(),
                        order.getPaymentMethod(),
                        order.getPurchaseFrequency()
                ));
            }
        }
    }

    private Reader openDatasetReader() throws Exception {
        Path userCsv = Path.of(csvPath);
        if (Files.exists(userCsv)) {
            return Files.newBufferedReader(userCsv, StandardCharsets.UTF_8);
        }
        Resource sample = resourceLoader.getResource(sampleCsvPath);
        return Files.newBufferedReader(sample.getFile().toPath(), StandardCharsets.UTF_8);
    }

    private String text(CSVRecord record, String column) {
        return record.isMapped(column) ? record.get(column) : "";
    }

    private Long longValue(CSVRecord record, String column) {
        return Long.parseLong(text(record, column));
    }

    private Integer intValue(CSVRecord record, String column) {
        String value = text(record, column);
        return value.isBlank() ? 0 : Integer.parseInt(value);
    }

    private Double doubleValue(CSVRecord record, String column) {
        String value = text(record, column);
        return value.isBlank() ? 0D : Double.parseDouble(value);
    }

    private Boolean yes(CSVRecord record, String column) {
        return "yes".equalsIgnoreCase(text(record, column));
    }
}
