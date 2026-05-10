package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.response.report.*;
import com.example.SpringBoot_BE.repository.RoleRepository;
import com.example.SpringBoot_BE.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final MongoTemplate mongoTemplate;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AttendanceService attendanceService;

    // ---------------------------------------------------
    // 🔧 Helper Functions
    // ---------------------------------------------------
    private Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private LocalDate firstDayOfMonth(int year, int month) {
        return LocalDate.of(year, month, 1);
    }

    // ---------------------------------------------------
    // 🌍 1️⃣ Overview (All Time)
    // ---------------------------------------------------
    public OverviewResponse getOverview() {
        // Tổng doanh thu (COMPLETED)
        MatchOperation matchDelivered = Aggregation.match(Criteria.where("status").is("COMPLETED"));
        GroupOperation group = Aggregation.group().sum("finalTotal").as("totalRevenue");
        Document result = mongoTemplate.aggregate(Aggregation.newAggregation(matchDelivered, group),
                "orders", Document.class).getUniqueMappedResult();
        double totalRevenue = result != null ? result.getDouble("totalRevenue") : 0.0;

        // Số nhân viên
        var employeeRole = roleRepository.findByName("EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("Role 'EMPLOYEE' not found"));
        long totalEmployees = userRepository.countByRoleId(employeeRole.getId());

        // Số khách hàng (có ít nhất 1 đơn hàng)
        Aggregation aggCustomer = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").ne("CANCELLED")),
                Aggregation.group("userId", "email")
        );
        long totalCustomers = mongoTemplate.aggregate(aggCustomer, "orders", Document.class).getMappedResults().size();

        // Khác
        long totalCategories = mongoTemplate.getCollection("categories").countDocuments();
        long totalProducts = mongoTemplate.getCollection("products").countDocuments();
        long totalOrders = mongoTemplate.getCollection("orders").countDocuments();

        return OverviewResponse.builder()
                .totalRevenue(totalRevenue)
                .totalEmployees(totalEmployees)
                .totalCustomers(totalCustomers)
                .totalCategories(totalCategories)
                .totalProducts(totalProducts)
                .totalOrders(totalOrders)
                .build();
    }

    // ---------------------------------------------------
    // 💰 2️⃣ Revenue Summary (This Month vs Last Month)
    // ---------------------------------------------------
    public RevenueSummaryResponse getRevenueSummary() {
        LocalDate now = LocalDate.now();
        LocalDate currentStart = now.withDayOfMonth(1);
        LocalDate previousStart = currentStart.minusMonths(1);

        double currentRevenue = sumRevenue(currentStart, currentStart.plusMonths(1));
        double previousRevenue = sumRevenue(previousStart, currentStart);
        long currentOrders = countOrders(currentStart, currentStart.plusMonths(1));
        long previousOrders = countOrders(previousStart, currentStart);

        double growth = previousRevenue == 0 ? 100 : ((currentRevenue - previousRevenue) / previousRevenue) * 100;

        return RevenueSummaryResponse.builder()
                .currentMonthRevenue(currentRevenue)
                .previousMonthRevenue(previousRevenue)
                .currentMonthOrders(currentOrders)
                .previousMonthOrders(previousOrders)
                .growthRate(Math.round(growth * 100.0) / 100.0)
                .build();
    }

    private double sumRevenue(LocalDate start, LocalDate end) {
        MatchOperation match = Aggregation.match(Criteria.where("status").is("COMPLETED")
                .and("createdAt").gte(start.atStartOfDay()).lt(end.atStartOfDay()));
        GroupOperation group = Aggregation.group().sum("finalTotal").as("revenue");
        Document doc = mongoTemplate.aggregate(Aggregation.newAggregation(match, group),
                "orders", Document.class).getUniqueMappedResult();
        return doc != null ? doc.getDouble("revenue") : 0.0;
    }

    private long countOrders(LocalDate start, LocalDate end) {
        MatchOperation match = Aggregation.match(Criteria.where("status").is("COMPLETED")
                .and("createdAt").gte(start.atStartOfDay()).lt(end.atStartOfDay()));
        return mongoTemplate.aggregate(Aggregation.newAggregation(match, Aggregation.group()), "orders", Document.class).getMappedResults().size();
    }

    // ---------------------------------------------------
    // 👥 3️⃣ Customer Summary (This Month vs Last Month)
    // ---------------------------------------------------
    public CustomerSummaryResponse getCustomerSummary() {
        LocalDate now = LocalDate.now();
        LocalDate currentStart = now.withDayOfMonth(1);
        LocalDate previousStart = currentStart.minusMonths(1);

        long currentNew = countNewCustomers(currentStart, currentStart.plusMonths(1));
        long previousNew = countNewCustomers(previousStart, currentStart);

        return CustomerSummaryResponse.builder()
                .currentNewCustomers(currentNew)
                .previousNewCustomers(previousNew)
                .growthCount(currentNew - previousNew)
                .build();
    }

    private long countNewCustomers(LocalDate start, LocalDate end) {
        MatchOperation match = Aggregation.match(Criteria.where("status").ne("CANCELLED")
                .and("createdAt").gte(start.atStartOfDay()).lt(end.atStartOfDay()));
        GroupOperation group = Aggregation.group("userId", "email");
        return mongoTemplate.aggregate(Aggregation.newAggregation(match, group), "orders", Document.class)
                .getMappedResults().size();
    }

    // ---------------------------------------------------
    // 📈 4️⃣ Revenue Trend (6 months)
    // ---------------------------------------------------
    public List<TrendResponse> getRevenueTrend() {
        LocalDate start = LocalDate.now().minusMonths(5).withDayOfMonth(1);

        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").is("COMPLETED").and("createdAt").gte(start.atStartOfDay())),
                Aggregation.project("finalTotal")
                        .andExpression("year(createdAt)").as("year")
                        .andExpression("month(createdAt)").as("month"),
                Aggregation.group("year", "month").sum("finalTotal").as("value"),
                Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id.year", "_id.month"))
        );

        return mongoTemplate.aggregate(agg, "orders", Document.class)
                .getMappedResults()
                .stream()
                .map(d -> {
                    Document id = (Document) d.get("_id");
                    return TrendResponse.builder()
                            .year(id.getInteger("year"))
                            .month(id.getInteger("month"))
                            .value(d.getDouble("value"))
                            .build();
                }).toList();
    }

    // ---------------------------------------------------
    // 👥 5️⃣ Customer Trend (6 months)
    // ---------------------------------------------------
    public List<TrendResponse> getCustomerTrend() {
        LocalDate start = LocalDate.now().minusMonths(5).withDayOfMonth(1);

        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").ne("CANCELLED").and("createdAt").gte(start.atStartOfDay())),
                Aggregation.project("userId", "email")
                        .andExpression("year(createdAt)").as("year")
                        .andExpression("month(createdAt)").as("month"),
                Aggregation.group("userId", "email").first("year").as("year").first("month").as("month"),
                Aggregation.group("year", "month").count().as("value"),
                Aggregation.sort(Sort.by(Sort.Direction.ASC, "_id.year", "_id.month"))
        );

        return mongoTemplate.aggregate(agg, "orders", Document.class)
                .getMappedResults()
                .stream()
                .map(d -> {
                    Document id = (Document) d.get("_id");
                    return TrendResponse.builder()
                            .year(id.getInteger("year"))
                            .month(id.getInteger("month"))
                            .value(d.getInteger("value"))
                            .build();
                }).toList();
    }

    // ---------------------------------------------------
    // 📦 7️⃣ Top 5 Products Monthly
    // ---------------------------------------------------
    public List<TopProductResponse> getTopProductsMonthly() {
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1);
        Date startDate = toDate(start);
        Date endDate = toDate(end);

        MatchOperation match = Aggregation.match(Criteria.where("status").is("COMPLETED")
                .and("createdAt").gte(startDate).lt(endDate));

        LookupOperation lookupItems = Aggregation.lookup("order_items", "_id", "orderId", "items");
        UnwindOperation unwindItems = Aggregation.unwind("items", true);

        LookupOperation lookupProduct = Aggregation.lookup("products", "items.productId", "_id", "product");
        UnwindOperation unwindProduct = Aggregation.unwind("product", true);

        LookupOperation lookupImage = Aggregation.lookup("product_images", "product._id", "productId", "images");
        UnwindOperation unwindImage = Aggregation.unwind("images", true);

        MatchOperation matchThumb = Aggregation.match(Criteria.where("images.isThumbnail").is(true));

        GroupOperation group = Aggregation.group("product._id")
                .first("product.name").as("productName")
                .first("images.url").as("thumbnailUrl")
                .sum("items.quantity").as("sold")
                .sum(ArithmeticOperators.Multiply.valueOf("$items.price").multiplyBy("$items.quantity")).as("revenue");

        SortOperation sort = Aggregation.sort(Sort.Direction.DESC, "sold");
        LimitOperation limit = Aggregation.limit(4);

        Aggregation agg = Aggregation.newAggregation(
                match, lookupItems, unwindItems,
                lookupProduct, unwindProduct,
                lookupImage, unwindImage, matchThumb,
                group, sort, limit
        );

        return mongoTemplate.aggregate(agg, "orders", Document.class)
                .getMappedResults()
                .stream()
                .map(d -> TopProductResponse.builder()
                        .productId(d.get("_id").toString())
                        .productName(d.getString("productName"))
                        .thumbnailUrl(d.getString("thumbnailUrl"))
                        .sold(((Number) d.get("sold")).longValue())
                        .revenue(d.getDouble("revenue"))
                        .build())
                .toList();
    }

    public List<TopEmployeeResponse> getTopEmployeesMonthly(Integer month, Integer year) {
        int m = (month != null) ? month : LocalDate.now().getMonthValue();
        int y = (year != null) ? year : LocalDate.now().getYear();

        var empRole = roleRepository.findByName("EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("Role EMPLOYEE not found"));

        // lấy tối đa 100 nhân viên EMPLOYEE (đủ dùng)
        return userRepository.findByRoleIdOrderByCreatedAtDesc(empRole.getId(), PageRequest.of(0, 100))
                .stream()
                .map(u -> {
                    var attendances = attendanceService.getAttendance(u.getId().toHexString(), m, y);

                    double totalHours = attendances.stream()
                            .mapToDouble(a -> a.getWorkingHours() != null ? a.getWorkingHours() : 0.0)
                            .sum();

                    double totalSalary = attendances.stream()
                            .mapToDouble(a -> a.getSalary() != null ? a.getSalary() : 0.0)
                            .sum();

                    return TopEmployeeResponse.builder()
                            .id(u.getId().toHexString())
                            .fullName(u.getFullName())
                            .email(u.getEmail())
                            .hourlyRate(u.getHourlyRate())
                            .totalHours(totalHours)
                            .totalSalary(totalSalary)
                            .month(m)
                            .year(y)
                            .build();
                })
                // sắp xếp theo tổng giờ làm giảm dần
                .sorted((a, b) -> Double.compare(b.getTotalHours(), a.getTotalHours()))
                .toList();
    }

    // ---------------------------------------------------
    // 📄 9️⃣ Monthly Revenue Report (data cho PDF)
    // ---------------------------------------------------
    public MonthlyRevenueReportResponse getMonthlyRevenueReport(Integer month, Integer year) {
        int m = (month != null) ? month : LocalDate.now().getMonthValue();
        int y = (year != null) ? year : LocalDate.now().getYear();

        LocalDate start = firstDayOfMonth(y, m);
        LocalDate end = start.plusMonths(1);

        // Tổng doanh thu & số đơn (COMPLETED)
        double totalRevenue = sumRevenue(start, end);
        long totalOrders = countOrders(start, end);

        // Số khách hàng trong tháng
        long distinctCustomers = countDistinctCustomersMonthly(start, end);

        // Giá trị đơn trung bình
        double averageOrderValue = totalOrders > 0 ? totalRevenue / totalOrders : 0.0;

        // Tổng tiền hoàn trả
        double totalRefund = sumRefundAmountMonthly(start, end);

        // Danh sách sản phẩm bán được
        var products = getMonthlyProductSales(start, end);

        return MonthlyRevenueReportResponse.builder()
                .month(m)
                .year(y)
                .totalRevenue(totalRevenue)
                .totalOrders(totalOrders)
                .distinctCustomers(distinctCustomers)
                .averageOrderValue(averageOrderValue)
                .totalRefund(totalRefund)
                .products(products)
                .build();
    }

    // Đếm số khách hàng khác nhau trong tháng (status != CANCELLED)
    private long countDistinctCustomersMonthly(LocalDate start, LocalDate end) {
        MatchOperation match = Aggregation.match(
                Criteria.where("status").ne("CANCELLED")
                        .and("createdAt").gte(start.atStartOfDay())
                        .lt(end.atStartOfDay())
        );

        GroupOperation group = Aggregation.group("userId", "email");

        return mongoTemplate.aggregate(
                        Aggregation.newAggregation(match, group),
                        "orders",
                        Document.class
                )
                .getMappedResults()
                .size();
    }

    // Tổng tiền hoàn trả trong tháng (return_orders, status = COMPLETED)
    private double sumRefundAmountMonthly(LocalDate start, LocalDate end) {
        MatchOperation match = Aggregation.match(
                Criteria.where("status").is("COMPLETED")
                        .and("createdAt").gte(start.atStartOfDay())
                        .lt(end.atStartOfDay())
        );

        GroupOperation group = Aggregation.group().sum("refundAmount").as("totalRefund");

        Document doc = mongoTemplate.aggregate(
                        Aggregation.newAggregation(match, group),
                        "return_orders",
                        Document.class
                )
                .getUniqueMappedResult();

        if (doc == null || doc.get("totalRefund") == null) {
            return 0.0;
        }
        return ((Number) doc.get("totalRefund")).doubleValue();
    }

    // Danh sách sản phẩm bán được trong tháng (orders COMPLETED)
    private List<MonthlyProductSalesRow> getMonthlyProductSales(LocalDate start, LocalDate end) {
        MatchOperation matchOrders = Aggregation.match(
                Criteria.where("status").is("COMPLETED")
                        .and("createdAt").gte(start.atStartOfDay())
                        .lt(end.atStartOfDay())
        );

        // join order_items
        LookupOperation lookupItems = Aggregation.lookup(
                "order_items",
                "_id",          // orders._id
                "orderId",      // order_items.orderId
                "items"
        );
        UnwindOperation unwindItems = Aggregation.unwind("items", true);

        // join products
        LookupOperation lookupProduct = Aggregation.lookup(
                "products",
                "items.productId",
                "_id",
                "product"
        );
        UnwindOperation unwindProduct = Aggregation.unwind("product", true);

        // group by product
        GroupOperation group = Aggregation.group("product._id")
                .first("product.name").as("productName")
                .first("product.slug").as("slug")
                .sum("items.quantity").as("totalQuantity")
                .sum(
                        ArithmeticOperators.Multiply
                                .valueOf("$items.price")
                                .multiplyBy("$items.quantity")
                ).as("totalRevenue");

        SortOperation sort = Aggregation.sort(Sort.Direction.ASC, "productName");

        Aggregation agg = Aggregation.newAggregation(
                matchOrders,
                lookupItems,
                unwindItems,
                lookupProduct,
                unwindProduct,
                group,
                sort
        );

        return mongoTemplate.aggregate(agg, "orders", Document.class)
                .getMappedResults()
                .stream()
                .map(d -> MonthlyProductSalesRow.builder()
                        .productId(d.get("_id") != null ? d.get("_id").toString() : null)
                        .productName(d.getString("productName"))
                        .slug(d.getString("slug"))
                        .totalQuantity(
                                d.get("totalQuantity") != null
                                        ? ((Number) d.get("totalQuantity")).longValue()
                                        : 0L
                        )
                        .totalRevenue(
                                d.get("totalRevenue") != null
                                        ? ((Number) d.get("totalRevenue")).doubleValue()
                                        : 0.0
                        )
                        .build()
                )
                .toList();
    }
}
