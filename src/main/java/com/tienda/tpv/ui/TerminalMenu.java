package com.tienda.tpv.ui;

import com.tienda.tpv.model.Product;
import com.tienda.tpv.model.Sale;
import com.tienda.tpv.model.SaleLine;
import com.tienda.tpv.service.ProductService;
import com.tienda.tpv.service.SaleService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class TerminalMenu {
    private final Scanner scanner = new Scanner(System.in);
    private final ProductService productService = new ProductService();
    private final SaleService saleService = new SaleService();

    public void start() {
        boolean running = true;
        while (running) {
            printMainMenu();
            String option = scanner.nextLine().trim();
            try {
                switch (option) {
                    case "1" -> registerProduct();
                    case "2" -> listProducts();
                    case "3" -> searchProduct();
                    case "4" -> makeSale();
                    case "5" -> showSalesHistory();
                    case "6" -> updateProduct();
                    case "7" -> running = false;
                    default -> System.out.println("Opcion no valida.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void printMainMenu() {
        System.out.println("====================================");
        System.out.println("        MINITPV JAVA STORE");
        System.out.println("====================================");
        System.out.println("1. Registrar producto");
        System.out.println("2. Listar productos");
        System.out.println("3. Buscar producto por codigo");
        System.out.println("4. Realizar venta");
        System.out.println("5. Ver historial de ventas");
        System.out.println("6. Actualizar producto");
        System.out.println("7. Salir");
        System.out.print("Seleccione una opcion: ");
    }

    private void registerProduct() throws SQLException {
        Product product = new Product();
        System.out.print("Codigo: ");
        product.setCode(scanner.nextLine().trim());
        System.out.print("Nombre: ");
        product.setName(scanner.nextLine().trim());
        System.out.print("Descripcion: ");
        product.setDescription(scanner.nextLine().trim());
        System.out.print("Precio: ");
        product.setPrice(new BigDecimal(scanner.nextLine().trim()));
        System.out.print("Stock inicial: ");
        product.setStock(Integer.parseInt(scanner.nextLine().trim()));
        productService.registerProduct(product);
        System.out.println("Producto registrado correctamente.");
    }

    private void listProducts() throws SQLException {
        List<Product> products = productService.listActiveProducts();
        if (products.isEmpty()) {
            System.out.println("No hay productos activos.");
            return;
        }
        System.out.printf("%-10s %-25s %-10s %-6s%n", "CODIGO", "NOMBRE", "PRECIO", "STOCK");
        for (Product p : products) {
            System.out.printf("%-10s %-25s %-10.2f %-6d%n", p.getCode(), p.getName(), p.getPrice(), p.getStock());
        }
    }

    private void searchProduct() throws SQLException {
        System.out.print("Codigo: ");
        String code = scanner.nextLine().trim();
        Optional<Product> product = productService.findByCode(code);
        if (product.isEmpty()) {
            System.out.println("Producto no encontrado.");
            return;
        }
        Product p = product.get();
        System.out.println("Producto: " + p.getName());
        System.out.println("Descripcion: " + p.getDescription());
        System.out.println("Precio: " + p.getPrice() + " EUR");
        System.out.println("Stock: " + p.getStock());
    }

    private void updateProduct() throws SQLException {
        System.out.print("Codigo del producto a actualizar: ");
        String code = scanner.nextLine().trim();
        Optional<Product> current = productService.findByCode(code);
        if (current.isEmpty()) {
            System.out.println("Producto no encontrado.");
            return;
        }
        Product product = current.get();
        System.out.print("Nuevo nombre (" + product.getName() + "): ");
        String name = scanner.nextLine().trim();
        if (!name.isEmpty()) product.setName(name);
        System.out.print("Nueva descripcion (" + product.getDescription() + "): ");
        String desc = scanner.nextLine().trim();
        if (!desc.isEmpty()) product.setDescription(desc);
        System.out.print("Nuevo precio (" + product.getPrice() + "): ");
        String price = scanner.nextLine().trim();
        if (!price.isEmpty()) product.setPrice(new BigDecimal(price));
        System.out.print("Nuevo stock (" + product.getStock() + "): ");
        String stock = scanner.nextLine().trim();
        if (!stock.isEmpty()) product.setStock(Integer.parseInt(stock));

        boolean updated = productService.updateProduct(product);
        System.out.println(updated ? "Producto actualizado correctamente." : "No se pudo actualizar.");
    }

    private void makeSale() throws SQLException, IOException {
        List<SaleLine> cart = new ArrayList<>();
        boolean addMore = true;
        while (addMore) {
            System.out.print("Codigo del producto: ");
            String code = scanner.nextLine().trim();
            Optional<Product> productOpt = productService.findByCode(code);
            if (productOpt.isEmpty()) {
                System.out.println("Producto no encontrado.");
                continue;
            }
            Product product = productOpt.get();
            System.out.println("Producto: " + product.getName());
            System.out.println("Precio unitario: " + product.getPrice() + " EUR");
            System.out.println("Stock disponible: " + product.getStock());
            System.out.print("Cantidad: ");
            int qty = Integer.parseInt(scanner.nextLine().trim());
            if (qty <= 0 || qty > product.getStock()) {
                System.out.println("Cantidad invalida o sin stock suficiente.");
                continue;
            }
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(qty));
            cart.add(new SaleLine(product, qty, product.getPrice(), lineTotal));
            System.out.println("Producto anadido al carrito.");
            System.out.print("Desea anadir otro producto? S/N: ");
            addMore = scanner.nextLine().trim().equalsIgnoreCase("S");
        }

        if (cart.isEmpty()) {
            System.out.println("Carrito vacio. Venta cancelada.");
            return;
        }

        SaleService.SaleSummary summary = saleService.calculateTotals(cart);
        System.out.println("Subtotal: " + summary.subtotal() + " EUR");
        System.out.println("IVA: " + summary.tax() + " EUR");
        System.out.println("Total: " + summary.total() + " EUR");
        System.out.print("Confirmar venta? S/N: ");
        if (!scanner.nextLine().trim().equalsIgnoreCase("S")) {
            System.out.println("Venta cancelada.");
            return;
        }

        long saleId = saleService.confirmSale(cart);
        String ticket = buildTicket(saleId, cart, summary);
        System.out.println(ticket);

        System.out.print("Desea guardar ticket en archivo? S/N: ");
        if (scanner.nextLine().trim().equalsIgnoreCase("S")) {
            Path dir = Path.of("tickets");
            Files.createDirectories(dir);
            Path path = dir.resolve("ticket-venta-" + String.format("%03d", saleId) + ".txt");
            Files.writeString(path, ticket, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("Ticket guardado en: " + path);
        }
    }

    private String buildTicket(long saleId, List<SaleLine> lines, SaleService.SaleSummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================\n");
        sb.append("           TICKET DE COMPRA\n");
        sb.append("====================================\n");
        sb.append("Venta No: ").append(saleId).append("\n");
        sb.append("Fecha: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append("\n\n");
        sb.append(String.format("%-20s %-6s %-10s%n", "Producto", "Cant.", "Total"));
        sb.append("------------------------------------\n");
        for (SaleLine line : lines) {
            sb.append(String.format("%-20s %-6d %-10.2f%n", line.getProduct().getName(), line.getQuantity(), line.getLineTotal()));
        }
        sb.append("------------------------------------\n");
        sb.append(String.format("Subtotal: %22.2f EUR%n", summary.subtotal()));
        sb.append(String.format("IVA 21%%:  %22.2f EUR%n", summary.tax()));
        sb.append(String.format("TOTAL:    %22.2f EUR%n", summary.total()));
        sb.append("\nGracias por su compra.\n");
        sb.append("====================================\n");
        return sb.toString();
    }

    private void showSalesHistory() throws SQLException {
        List<Sale> sales = saleService.listSales();
        if (sales.isEmpty()) {
            System.out.println("No hay ventas registradas.");
            return;
        }
        for (Sale sale : sales) {
            System.out.printf("Venta %d | Fecha %s | Subtotal %.2f | IVA %.2f | Total %.2f%n",
                    sale.getId(), sale.getSaleDate(), sale.getSubtotal(), sale.getTax(), sale.getTotal());
        }
    }
}
