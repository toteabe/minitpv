package com.tienda.tpv.repository;

import com.tienda.tpv.model.Sale;
import com.tienda.tpv.model.SaleLine;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SaleRepository {
    public long saveSale(Connection connection, Sale sale) throws SQLException {
        String sql = "INSERT INTO sales(subtotal, tax, total) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, sale.getSubtotal());
            ps.setBigDecimal(2, sale.getTax());
            ps.setBigDecimal(3, sale.getTotal());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new SQLException("No se pudo recuperar id de venta");
            }
        }
    }

    public void saveSaleLines(Connection connection, long saleId, List<SaleLine> lines) throws SQLException {
        String sql = "INSERT INTO sale_lines(sale_id, product_id, quantity, unit_price, line_total) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (SaleLine line : lines) {
                ps.setLong(1, saleId);
                ps.setLong(2, line.getProduct().getId());
                ps.setInt(3, line.getQuantity());
                ps.setBigDecimal(4, line.getUnitPrice());
                ps.setBigDecimal(5, line.getLineTotal());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<Sale> findAll(Connection connection) throws SQLException {
        String sql = "SELECT id, sale_date, subtotal, tax, total FROM sales ORDER BY id DESC";
        List<Sale> sales = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Sale sale = new Sale();
                sale.setId(rs.getLong("id"));
                sale.setSaleDate(rs.getTimestamp("sale_date").toLocalDateTime());
                sale.setSubtotal(rs.getBigDecimal("subtotal"));
                sale.setTax(rs.getBigDecimal("tax"));
                sale.setTotal(rs.getBigDecimal("total"));
                sales.add(sale);
            }
        }
        return sales;
    }
}
