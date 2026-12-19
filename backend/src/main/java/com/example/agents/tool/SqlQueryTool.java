package com.example.agents.tool;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Read-only SQL. In production ALSO connect with a read-only DB user: string checks are a second line of defence.
 */
@Component
public class SqlQueryTool implements AgentTool {

    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|create|truncate|grant|revoke|merge|call|exec|execute)\\b",
            Pattern.CASE_INSENSITIVE);

    private final JdbcTemplate jdbc;

    public SqlQueryTool(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.jdbc.setMaxRows(50);
        this.jdbc.setQueryTimeout(10);
    }

    @Override
    public String name() {
        return "sql_query";
    }

    @Override
    public String description() {
        return "Run ONE read-only SQL SELECT. Input: the SQL text only. Schema: "
                + "products(id, name, category, price), sales(id, product_id, quantity, amount, sale_date). "
                + "Returns up to 50 rows as key=value pairs.";
    }

    @Override
    public String execute(String input) {
        String sql = input.trim().replaceAll(";\\s*$", "");
        if (!sql.toLowerCase().startsWith("select") || sql.contains(";") || FORBIDDEN.matcher(sql).find()) {
            return "ERROR: only a single read-only SELECT statement is allowed.";
        }
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(sql);
            if (rows.isEmpty()) return "No rows.";
            return rows.stream()
                    .map(r -> r.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(" | ")))
                    .collect(Collectors.joining("\n"));
        } catch (DataAccessException e) {
            // Returned as an observation so the agent can fix its own SQL and retry.
            return "ERROR: " + e.getMostSpecificCause().getMessage();
        }
    }
}
