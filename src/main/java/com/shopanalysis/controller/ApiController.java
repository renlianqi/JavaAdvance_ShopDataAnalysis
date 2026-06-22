package com.shopanalysis.controller;

import com.shopanalysis.domain.Product;
import com.shopanalysis.repository.ProductRepository;
import com.shopanalysis.service.AnalysisReportService;
import com.shopanalysis.service.Text2SqlService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final ProductRepository productRepository;
    private final Text2SqlService text2SqlService;
    private final AnalysisReportService reportService;

    public ApiController(ProductRepository productRepository,
                         Text2SqlService text2SqlService,
                         AnalysisReportService reportService) {
        this.productRepository = productRepository;
        this.text2SqlService = text2SqlService;
        this.reportService = reportService;
    }

    @GetMapping("/products")
    public List<Product> products() {
        return productRepository.findAll();
    }

    @PostMapping("/query")
    public Text2SqlService.QueryResult query(@RequestBody Map<String, String> body) {
        return text2SqlService.query(body.getOrDefault("question", ""));
    }

    @GetMapping("/report")
    public Map<String, String> report() {
        return Map.of("report", reportService.generateReport());
    }

    @PostMapping("/report")
    public Map<String, String> customReport(@RequestBody Map<String, String> body) {
        String requirement = body.getOrDefault("requirement", "生成综合购物行为分析报告");
        return Map.of("requirement", requirement, "report", reportService.generateReport(requirement));
    }
}
