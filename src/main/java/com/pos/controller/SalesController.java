package com.pos.controller;

import com.pos.database.DatabaseConnection;
import com.pos.model.CartItem;
import com.pos.model.Product;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.cell.PropertyValueFactory;

public class SalesController implements Initializable {

    // Exercise 2: Low Stock threshold and CSS pseudo-class
    private static final int LOW_STOCK_THRESHOLD = 5;
    private static final PseudoClass LOW_STOCK = PseudoClass.getPseudoClass("low-stock");

    @FXML private Label lblCashier;
    @FXML private Label lblTotal;
    @FXML private Label lblChange;
    @FXML private Label lblMessage;

    @FXML private TextField txtSearch;
    @FXML private TextField txtQuantity;
    @FXML private TextField txtAmountPaid;

    @FXML private TableView<Product> tblProducts;
    @FXML private TableColumn<Product, String> colProductCode;
    @FXML private TableColumn<Product, String> colProductName;
    @FXML private TableColumn<Product, Double> colProductPrice;
    @FXML private TableColumn<Product, Integer> colProductStock;

    @FXML private TableView<CartItem> tblCart;
    @FXML private TableColumn<CartItem, String> colCartCode;
    @FXML private TableColumn<CartItem, String> colCartName;
    @FXML private TableColumn<CartItem, Double> colCartPrice;
    @FXML private TableColumn<CartItem, Integer> colCartQuantity;
    @FXML private TableColumn<CartItem, Double> colCartSubtotal;

    private final ObservableList<Product> productList =
            FXCollections.observableArrayList();

    private final ObservableList<CartItem> cartList =
            FXCollections.observableArrayList();

    private int loggedInUserId;
    private String loggedInFullName = "Cashier";
    private String loggedInRole = "Cashier";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colProductCode.setCellValueFactory(
                new PropertyValueFactory<>("productCode"));
        colProductName.setCellValueFactory(
                new PropertyValueFactory<>("productName"));
        colProductPrice.setCellValueFactory(
                new PropertyValueFactory<>("price"));
        colProductStock.setCellValueFactory(
                new PropertyValueFactory<>("quantity"));

        colCartCode.setCellValueFactory(
                new PropertyValueFactory<>("productCode"));
        colCartName.setCellValueFactory(
                new PropertyValueFactory<>("productName"));
        colCartPrice.setCellValueFactory(
                new PropertyValueFactory<>("price"));
        colCartQuantity.setCellValueFactory(
                new PropertyValueFactory<>("quantity"));
        colCartSubtotal.setCellValueFactory(
                new PropertyValueFactory<>("subtotal"));

        // Format currency columns cleanly to 2 decimal places
        formatCurrencyColumn(colProductPrice);
        formatCurrencyColumn(colCartPrice);
        formatCurrencyColumn(colCartSubtotal);

        // Exercise 2: Low Stock Indicator row factory (quantity <= 5)
        tblProducts.setRowFactory(table -> new TableRow<Product>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                boolean lowStock = !empty && product != null
                        && product.getQuantity() <= LOW_STOCK_THRESHOLD;
                pseudoClassStateChanged(LOW_STOCK, lowStock);
            }
        });

        // Exercise 2: Show a Low Stock alert message when a low-stock product is selected
        tblProducts.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, selected) -> {
                    if (selected != null && selected.getQuantity() <= LOW_STOCK_THRESHOLD) {
                        showMessage("Low Stock: " + selected.getProductName()
                                + " has only " + selected.getQuantity() + " left!", true);
                    }
                });

        tblProducts.setItems(productList);
        tblCart.setItems(cartList);

        txtQuantity.setText("1");
        updateTotals();
        loadProducts("");
    }

    private <T> void formatCurrencyColumn(TableColumn<T, Double> column) {
        column.setCellFactory(col -> new TableCell<T, Double>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", value));
                }
            }
        });
    }

    public void setLoggedInUser(int userId,
                                String fullName,
                                String role) {
        this.loggedInUserId = userId;
        this.loggedInFullName = fullName;
        this.loggedInRole = role;

        lblCashier.setText(
                "Cashier: " + fullName + " (" + role + ")");
    }

    private void loadProducts(String keyword) {
        productList.clear();

        // Joins products with categories table to match pos_db schema
        String sql = """
                SELECT p.product_id,
                       p.product_code,
                       p.product_name,
                       COALESCE(c.category_name, 'Uncategorized') AS category_name,
                       p.price,
                       p.quantity,
                       p.status
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.category_id
                WHERE p.status = 'Active'
                  AND p.quantity > 0
                  AND (p.product_code LIKE ?
                       OR p.product_name LIKE ?
                       OR c.category_name LIKE ?)
                ORDER BY p.product_name
                """;

        String searchValue = "%" + (keyword == null ? "" : keyword) + "%";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, searchValue);
            ps.setString(2, searchValue);
            ps.setString(3, searchValue);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product product = new Product(
                            rs.getInt("product_id"),
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getString("category_name"),
                            rs.getDouble("price"),
                            rs.getInt("quantity"),
                            rs.getString("status")
                    );
                    productList.add(product);
                }
            }

            showMessage("Products loaded: " + productList.size(), false);

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Unable to load products: " + e.getMessage(), true);
        }
    }

    // Exercise 4: Also triggered by pressing Enter inside txtSearch
    @FXML
    private void handleSearch() {
        loadProducts(txtSearch.getText().trim());
    }

    @FXML
    private void handleRefresh() {
        txtSearch.clear();
        loadProducts("");
    }

    // Exercise 1: + button increases quantity
    @FXML
    private void handleIncreaseQty() {
        int current = parseQuantityOrDefault(1);
        txtQuantity.setText(String.valueOf(current + 1));
    }

    // Exercise 1: - button decreases quantity, never below 1
    @FXML
    private void handleDecreaseQty() {
        int current = parseQuantityOrDefault(1);
        txtQuantity.setText(String.valueOf(Math.max(1, current - 1)));
    }

    private int parseQuantityOrDefault(int fallback) {
        try {
            int val = Integer.parseInt(txtQuantity.getText().trim());
            return val > 0 ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @FXML
    private void handleAddToCart() {
        Product selected = tblProducts.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Select a product first.", true);
            return;
        }

        int requestedQuantity;

        try {
            requestedQuantity = Integer.parseInt(
                    txtQuantity.getText().trim());
        } catch (NumberFormatException e) {
            showMessage("Quantity must be a whole number.", true);
            return;
        }

        if (requestedQuantity <= 0) {
            showMessage("Quantity must be greater than zero.", true);
            return;
        }

        CartItem existing = findCartItem(selected.getProductId());
        int quantityAlreadyInCart =
                existing == null ? 0 : existing.getQuantity();

        int newQuantity = quantityAlreadyInCart + requestedQuantity;

        if (newQuantity > selected.getQuantity()) {
            showMessage(
                    "Insufficient stock. Available: "
                            + selected.getQuantity(), true);
            return;
        }

        if (existing == null) {
            cartList.add(new CartItem(
                    selected.getProductId(),
                    selected.getProductCode(),
                    selected.getProductName(),
                    selected.getPrice(),
                    requestedQuantity));
        } else {
            existing.setQuantity(newQuantity);
            tblCart.refresh();
        }

        txtQuantity.setText("1");
        updateTotals();
        showMessage("Product added to cart.", false);
    }

    // Exercise 3: Edit quantity for a selected CartItem while respecting current product stock
    @FXML
    private void handleEditCartQuantity() {
        CartItem selected = tblCart.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Select a cart item to edit.", true);
            return;
        }

        int availableStock = getAvailableStock(selected.getProductId());

        TextInputDialog dialog = new TextInputDialog(String.valueOf(selected.getQuantity()));
        dialog.setTitle("Edit Cart Quantity");
        dialog.setHeaderText(selected.getProductName() + " (Available stock: " + availableStock + ")");
        dialog.setContentText("New quantity:");
        styleDialog(dialog.getDialogPane());

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }

        int newQty;
        try {
            newQty = Integer.parseInt(result.get().trim());
        } catch (NumberFormatException e) {
            showMessage("Quantity must be a whole number.", true);
            return;
        }

        if (newQty <= 0) {
            showMessage("Quantity must be greater than zero.", true);
            return;
        }

        if (newQty > availableStock) {
            showMessage("Insufficient stock. Available: " + availableStock, true);
            return;
        }

        selected.setQuantity(newQty);
        tblCart.refresh();
        updateTotals();
        showMessage("Cart quantity updated to " + newQty + ".", false);
    }

    private int getAvailableStock(int productId) {
        // Check loaded products first
        for (Product p : productList) {
            if (p.getProductId() == productId) {
                return p.getQuantity();
            }
        }
        // Fallback query in case the product table is currently filtered by search
        String sql = "SELECT quantity FROM products WHERE product_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("quantity");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private CartItem findCartItem(int productId) {
        for (CartItem item : cartList) {
            if (item.getProductId() == productId) {
                return item;
            }
        }
        return null;
    }

    @FXML
    private void handleRemove() {
        CartItem selected = tblCart.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Select a cart item to remove.", true);
            return;
        }

        cartList.remove(selected);
        updateTotals();
        showMessage("Item removed from cart.", false);
    }

    @FXML
    private void handleClearCart() {
        cartList.clear();
        txtAmountPaid.clear();
        updateTotals();
        lblChange.setText("CHANGE: PHP 0.00");
        showMessage("Cart cleared.", false);
    }

    private double getCartTotal() {
        double total = 0.0;
        for (CartItem item : cartList) {
            total += item.getSubtotal();
        }
        return total;
    }

    private void updateTotals() {
        lblTotal.setText(
                String.format("TOTAL: PHP %,.2f", getCartTotal()));
    }

    @FXML
    private void handleCalculateChange() {
        if (cartList.isEmpty()) {
            showMessage("The cart is empty.", true);
            return;
        }

        double amountPaid;

        try {
            amountPaid = Double.parseDouble(
                    txtAmountPaid.getText().trim());
        } catch (NumberFormatException e) {
            showMessage("Enter a valid amount paid.", true);
            return;
        }

        double total = getCartTotal();

        if (amountPaid < total) {
            showMessage("Amount paid is less than the total.", true);
            lblChange.setText("CHANGE: PHP 0.00");
            return;
        }

        double change = amountPaid - total;
        lblChange.setText(
                String.format("CHANGE: PHP %,.2f", change));

        showMessage("Payment is sufficient.", false);
    }

    @FXML
    private void handleCompleteSale() {
        if (cartList.isEmpty()) {
            showMessage("The cart is empty.", true);
            return;
        }

        double amountPaid;

        try {
            amountPaid = Double.parseDouble(
                    txtAmountPaid.getText().trim());
        } catch (NumberFormatException e) {
            showMessage("Enter a valid amount paid.", true);
            return;
        }

        double total = getCartTotal();

        if (amountPaid < total) {
            showMessage("Amount paid is less than the total.", true);
            return;
        }

        double change = amountPaid - total;

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Laboratory 9");
        alert.setHeaderText("Sale Ready for Saving");
        alert.setContentText(
                String.format(
                        "Cashier: %s%nTotal: PHP %,.2f%n"
                                + "Amount Paid: PHP %,.2f%nChange: PHP %,.2f%n%n"
                                + "Laboratory 10 will save this transaction "
                                + "and deduct inventory.",
                        loggedInFullName,
                        total,
                        amountPaid,
                        change));
        styleDialog(alert.getDialogPane());
        alert.showAndWait();
    }

    private void showMessage(String message, boolean error) {
        lblMessage.setText(message);

        if (error) {
            lblMessage.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #C00000;");
        } else {
            lblMessage.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #008000;");
        }
    }

    private void styleDialog(javafx.scene.control.DialogPane pane) {
        try {
            URL cssUrl = getClass().getResource("/com/pos/view/pos.css");
            if (cssUrl != null) {
                pane.getStylesheets().add(cssUrl.toExternalForm());
                pane.getStyleClass().add("pos-dialog");
            }
        } catch (Exception ignored) {
        }
    }
}
