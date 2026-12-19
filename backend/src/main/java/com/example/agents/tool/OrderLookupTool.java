package com.example.agents.tool;

import java.util.Map;
import org.springframework.stereotype.Component;

/** Demo data. Replace the map with your order service / repository. */
@Component
public class OrderLookupTool implements AgentTool {

    private final Map<String, String> orders = Map.of(
            "4521", "Order 4521: Laptop Pro x1, total 1299.00 USD, status DELIVERED on 2026-12-12, refund-eligible until 2027-01-11",
            "4522", "Order 4522: Wireless Mouse x2, total 59.98 USD, status IN_TRANSIT, ETA 2026-12-20");

    @Override
    public String name() {
        return "order_lookup";
    }

    @Override
    public String description() {
        return "Look up an order. Input: the order number only (digits). Returns items, total, status and refund eligibility.";
    }

    @Override
    public String execute(String input) {
        String id = input.replaceAll("\\D", "");
        return orders.getOrDefault(id, "No order found with number '" + id + "'.");
    }
}
