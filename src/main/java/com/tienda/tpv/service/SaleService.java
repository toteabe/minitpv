package com.tienda.tpv.service;

import com.tienda.tpv.config.DatabaseConnection;
import com.tienda.tpv.model.Sale;
import com.tienda.tpv.model.SaleLine;
import com.tienda.tpv.repository.ProductRepository;
import com.tienda.tpv.repository.SaleRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

public class SaleService {
    private final SaleRepository saleRepository = new SaleRepository();
    private final ProductRepository productRepository = new ProductRepository();
    private final BigDecimal taxRate;

    public SaleService() {
        Properties properties = DatabaseConnection.getProperties();
        this.taxRate = new BigDecimal(properties.getProperty("tax.rate", "0.21"));
    }

    public SaleSummary calculateTotals(List<SaleLine> lines) {
        BigDecimal subtotal = lines.stream().map(SaleLine::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new SaleSummary(subtotal, tax, total);
    }

    public long confirmSale(List<SaleLine> lines) throws SQLException {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("No hay lineas en la venta");
        }
        SaleSummary summary = calculateTotals(lines);
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Sale sale = new Sale();
                sale.setSubtotal(summary.subtotal());
                sale.setTax(summary.tax());
                sale.setTotal(summary.total());
                long saleId = saleRepository.saveSale(connection, sale);
                saleRepository.saveSaleLines(connection, saleId, lines);
                for (SaleLine line : lines) {
                    boolean updated = productRepository.decreaseStock(connection, line.getProduct().getId(), line.getQuantity());
                    if (!updated) {
                        throw new SQLException("Stock insuficiente para " + line.getProduct().getCode());
                    }
                }
                connection.commit();
                return saleId;
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Sale> listSales() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return saleRepository.findAll(connection);
        }
    }

    public record SaleSummary(BigDecimal subtotal, BigDecimal tax, BigDecimal total) {}
}
