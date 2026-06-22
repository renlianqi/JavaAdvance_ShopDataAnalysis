package com.shopanalysis.controller;

import com.shopanalysis.domain.Customer;
import com.shopanalysis.domain.Product;
import com.shopanalysis.domain.ShoppingBehavior;
import com.shopanalysis.domain.ShoppingOrder;
import com.shopanalysis.repository.CustomerRepository;
import com.shopanalysis.repository.ProductRepository;
import com.shopanalysis.repository.ShoppingBehaviorRepository;
import com.shopanalysis.repository.ShoppingOrderRepository;
import com.shopanalysis.service.AnalysisReportService;
import com.shopanalysis.service.Text2SqlService;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PageController {
    private static final String CART_SESSION_KEY = "cart";
    private static final long DEMO_CUSTOMER_ID = 1L;

    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final ShoppingOrderRepository orderRepository;
    private final ShoppingBehaviorRepository behaviorRepository;
    private final Text2SqlService text2SqlService;
    private final AnalysisReportService reportService;

    public PageController(ProductRepository productRepository,
                          CustomerRepository customerRepository,
                          ShoppingOrderRepository orderRepository,
                          ShoppingBehaviorRepository behaviorRepository,
                          Text2SqlService text2SqlService,
                          AnalysisReportService reportService) {
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
        this.behaviorRepository = behaviorRepository;
        this.text2SqlService = text2SqlService;
        this.reportService = reportService;
    }

    @GetMapping({"/", "/login"})
    public String login() {
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String username,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        session.setAttribute("username", username == null || username.isBlank() ? "admin" : username);
        redirectAttributes.addFlashAttribute("message", "登录成功，欢迎使用 ShopInsight。");
        return "redirect:/shop";
    }

    @GetMapping("/shop")
    public String shop(Model model, HttpSession session) {
        model.addAttribute("products", productRepository.findTop12ByOrderByIdAsc());
        addCartModel(model, session);
        return "shop";
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        if (!productRepository.existsById(productId)) {
            redirectAttributes.addFlashAttribute("error", "商品不存在。");
            return "redirect:/shop";
        }
        Map<Long, Integer> cart = getCart(session);
        cart.merge(productId, Math.max(quantity, 1), Integer::sum);
        redirectAttributes.addFlashAttribute("message", "商品已加入购物车。");
        return "redirect:/shop";
    }

    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam Long productId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        getCart(session).remove(productId);
        redirectAttributes.addFlashAttribute("message", "商品已从购物车移除。");
        return "redirect:/shop";
    }

    @PostMapping("/cart/checkout")
    public String checkout(HttpSession session, RedirectAttributes redirectAttributes) {
        Map<Long, Integer> cart = getCart(session);
        if (cart.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "购物车为空，无法结算。");
            return "redirect:/shop";
        }
        Customer customer = customerRepository.findById(DEMO_CUSTOMER_ID)
                .orElseThrow(() -> new IllegalStateException("演示客户不存在，请先导入 CSV 数据。"));
        int orderCount = 0;
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Product product = productRepository.findById(entry.getKey()).orElse(null);
            if (product == null) {
                continue;
            }
            for (int i = 0; i < entry.getValue(); i++) {
                ShoppingOrder order = new ShoppingOrder(customer, product, "Spring", product.getPrice(),
                        "Credit Card", "Standard", false, false, 0, "One-time", 5.0);
                orderRepository.save(order);
                behaviorRepository.save(new ShoppingBehavior(customer.getId(), customer.getAge(), customer.getGender(),
                        product.getName(), product.getCategory(), product.getPrice(), customer.getLocation(),
                        product.getSize(), product.getColor(), order.getSeason(), order.getReviewRating(),
                        customer.getSubscriptionStatus(), order.getShippingType(), order.getDiscountApplied(),
                        order.getPromoCodeUsed(), order.getPreviousPurchases(), order.getPaymentMethod(),
                        order.getPurchaseFrequency()));
                orderCount++;
            }
        }
        cart.clear();
        redirectAttributes.addFlashAttribute("message", "结算完成，已生成 " + orderCount + " 笔订单。");
        return "redirect:/shop";
    }

    @GetMapping("/admin/products")
    public String products(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "20") int size,
                           Model model) {
        int pageSize = Math.max(5, Math.min(size, 100));
        int currentPage = Math.max(page, 0);
        Page<Product> productPage = productRepository.findAll(
                PageRequest.of(currentPage, pageSize, Sort.by("id").ascending())
        );
        if (productPage.getTotalPages() > 0 && currentPage >= productPage.getTotalPages()) {
            currentPage = productPage.getTotalPages() - 1;
            productPage = productRepository.findAll(PageRequest.of(currentPage, pageSize, Sort.by("id").ascending()));
        }
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("productPage", productPage);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalItems", productPage.getTotalElements());
        model.addAttribute("product", new Product());
        return "products";
    }

    @PostMapping("/admin/products")
    public String saveProduct(@ModelAttribute Product product) {
        productRepository.save(product);
        return "redirect:/admin/products";
    }

    @PostMapping("/admin/products/delete")
    public String deleteProduct(@RequestParam Long id,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                RedirectAttributes redirectAttributes) {
        try {
            productRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "商品已删除。");
        } catch (DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("error", "该商品已有订单数据，不能直接删除。");
        }
        return "redirect:/admin/products?page=" + Math.max(page, 0) + "&size=" + Math.max(5, Math.min(size, 100));
    }

    @GetMapping("/query")
    public String queryPage(Model model) {
        model.addAttribute("question", "按品类统计销售额");
        return "query";
    }

    @PostMapping("/query")
    public String query(@RequestParam String question, Model model) {
        try {
            model.addAttribute("result", text2SqlService.query(question));
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("question", question);
        return "query";
    }

    @GetMapping("/report")
    public String report(Model model) {
        String requirement = "生成综合购物行为分析报告";
        model.addAttribute("requirement", requirement);
        model.addAttribute("report", reportService.generateReport(requirement));
        return "report";
    }

    @PostMapping("/report")
    public String customReport(@RequestParam String requirement, Model model) {
        model.addAttribute("requirement", requirement);
        model.addAttribute("report", reportService.generateReport(requirement));
        return "report";
    }

    private void addCartModel(Model model, HttpSession session) {
        List<CartItem> cartItems = new ArrayList<>();
        double cartTotal = 0D;
        int cartCount = 0;
        for (Map.Entry<Long, Integer> entry : getCart(session).entrySet()) {
            Product product = productRepository.findById(entry.getKey()).orElse(null);
            if (product == null) {
                continue;
            }
            int quantity = entry.getValue();
            double subtotal = product.getPrice() * quantity;
            cartItems.add(new CartItem(product, quantity, subtotal));
            cartTotal += subtotal;
            cartCount += quantity;
        }
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartTotal", cartTotal);
        model.addAttribute("cartCount", cartCount);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getCart(HttpSession session) {
        Object value = session.getAttribute(CART_SESSION_KEY);
        if (value instanceof Map<?, ?>) {
            return (Map<Long, Integer>) value;
        }
        Map<Long, Integer> cart = new LinkedHashMap<>();
        session.setAttribute(CART_SESSION_KEY, cart);
        return cart;
    }

    public record CartItem(Product product, int quantity, double subtotal) {
    }
}
