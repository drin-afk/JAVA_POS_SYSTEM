# Laboratory 9 — Creating the POS Sales Interface
### DCIT 26 — Application Development and Emerging Technologies
Cashier-facing POS Sales module for the pastry shop POS (JavaFX + MySQL/MariaDB)

---

## Steps 1–6 — Implementation Summary

| Step | What was done | Result |
| :--- | :--- | :--- |
| **1. Verify products table** | Ran the Active-with-stock SQL query on `pos_db` (joining `products` and `categories`). | 16 Active pastry-shop products with `quantity > 0` returned. |
| **2. Create CartItem.java** | Created `com.pos.model.CartItem` with `productId`, `productCode`, `productName`, `price`, `quantity`, `setQuantity()`, and computed `getSubtotal()`. | Compiles cleanly; feeds the Shopping Cart `TableView`. |
| **3. Create sales.fxml** | Built the two-panel cashier layout using JavaFX `25.0.2` namespace, explicit `<Insets>` blocks, and pastry shop `pos.css` styling. | Loads with zero FXML warnings; all required `fx:id` and `onAction` hooks match. |
| **4. Create SalesController.java** | Implemented product loading, search/refresh, in-memory `ObservableList<CartItem>`, stock validation, change calculation, and Exercises 1–5. | All cart, validation, payment, and exercise behaviors pass. |
| **5. Connect Dashboard** | Replaced the placeholder `openSales()` in `DashboardController.java` to open `sales.fxml` and pass `userId`, `fullName`, and `role`. | POS / SALES opens the Sales window with cashier badge populated. |
| **6. Run and test** | Verified Activities A, B, C, all 5 exercises, and confirmed `transactions` table count stayed unchanged (3 before, 3 after). | 100% of test cases passed; no premature DB writes. |

---

## Step 1 — Verification SQL Result Before Testing

```sql
SELECT p.product_id,
       p.product_code,
       p.product_name,
       c.category_name,
       p.price,
       p.quantity,
       p.status
FROM products p
LEFT JOIN categories c ON p.category_id = c.category_id
WHERE p.status = 'Active'
  AND p.quantity > 0
ORDER BY p.product_name;
```

**Observed result:** 16 Active pastry-shop products loaded (including *Brazo de Mercedes Slice*, *Buko Pie Slice*, *Ensaymada*, *Pandesal (6 pcs)*, *Hot Brewed Coffee*, *Iced Milk Tea*, *Ube Glazed Donut*, and *Plain Glazed Donut*).

---

## Guided Laboratory Activities

### Activity A — Product Search

| Search Term | Expected / Actual Result Count | Observation |
| :--- | :--- | :--- |
| **P002** *(product code)* | Expected: 1 / Actual: **1** | Returned only *Ensaymada* (`P002`, ₱35.00, stock 38). |
| **Donut** *(partial product name)* | Expected: 2 / Actual: **2** | Returned *Plain Glazed Donut* (`P015`) and *Ube Glazed Donut* (`P014`). |
| **Beverage** *(category name)* | Expected: 2 / Actual: **2** | Returned *Hot Brewed Coffee* (`P009`) and *Iced Milk Tea* (`P010`). |

Clicking **REFRESH** cleared `txtSearch` and restored all **16** Active products.

### Activity B — Cart Validation

| Test | Input / Action | Expected Output | Actual Observed Output |
| :--- | :--- | :--- | :--- |
| **No product selected** | Click `ADD TO CART` | Select a product first. | `Select a product first.` (Pass) |
| **Zero quantity** | `Quantity = 0` | Quantity must be greater than zero. | `Quantity must be greater than zero.` (Pass) |
| **Text quantity** | `Quantity = abc` | Quantity must be a whole number. | `Quantity must be a whole number.` (Pass) |
| **Excess quantity** | Requested `100` for *Brazo de Mercedes Slice* (stock `15`) | Insufficient stock; item not added. | `Insufficient stock. Available: 15` (Pass) |
| **Valid quantity** | Add *Brazo de Mercedes Slice* (`1`), *Ensaymada* (`4`), *Buko Pie Slice* (`2`) | Product appears in cart and total updates. | Items added cleanly; `TOTAL` updated automatically. (Pass) |
| **Duplicate product** | Add *Brazo de Mercedes Slice* (`1`) a second time | Existing cart quantity increases. | Stayed 1 row; quantity increased `1 → 2`, subtotal `PHP 120.00`. (Pass) |

### Activity C — Payment and Change

*Cart items used to reach exact `PHP 350.00` total:* 2 × Brazo de Mercedes Slice (₱120.00) + 4 × Ensaymada (₱140.00) + 2 × Buko Pie Slice (₱90.00) = **PHP 350.00**.

| Cart Total | Amount Paid | Expected Change | Actual Result |
| :--- | :--- | :--- | :--- |
| **PHP 350.00** | **PHP 500.00** | PHP 150.00 | `CHANGE: PHP 150.00` — `Payment is sufficient.` (**Pass**) |
| **PHP 350.00** | **PHP 350.00** | PHP 0.00 | `CHANGE: PHP 0.00` — `Payment is sufficient.` (**Pass**) |
| **PHP 350.00** | **PHP 300.00** | Error: insufficient payment | `CHANGE: PHP 0.00` — `Amount paid is less than the total.` (**Pass**) |
| **PHP 350.00** | **abc** | Error: invalid amount | `CHANGE: PHP 0.00` — `Enter a valid amount paid.` (**Pass**) |

---

## Screenshots

### 1. Sales Window Showing Loaded Products
![Loaded Products](docs/images/lab9_shot1_loaded.png)

### 2. Shopping Cart with Multiple Pastry Items and Computed Total (PHP 350.00)
![Cart and Total](docs/images/lab9_shot2_cart_total.png)

### 3. Payment (PHP 500.00) and Computed Change (PHP 150.00)
![Payment and Change](docs/images/lab9_shot3_payment_change.png)

### 4. Validation Case — Insufficient Stock
![Insufficient Stock Validation](docs/images/lab9_shot4_validation.png)

---

## Exercises 1–5 — Code Implementation Summary

1. **Exercise 1 — Quantity `+` / `-` Controls:** Added `-` (`#handleDecreaseQty`) and `+` (`#handleIncreaseQty`) buttons beside `txtQuantity`. Pressing `+` increments the value; pressing `-` decrements it and clamps at `1` (never below 1).
2. **Exercise 2 — Low Stock Indicator:** Added a `TableRow` factory on `tblProducts` using the `:low-stock` CSS pseudo-class in `pos.css` so any pastry with `quantity <= 5` displays with a warm amber highlight and left accent bar. Selecting a low-stock product also shows a warning in `lblMessage`.
3. **Exercise 3 — Cart Quantity Editing:** Added an `EDIT QUANTITY` button (`#handleEditCartQuantity`) that opens a styled `TextInputDialog` for the selected `CartItem`, validates that the new quantity is a whole number > 0, checks it against available product stock, refreshes `tblCart`, and recalculates `lblTotal`.
4. **Exercise 4 — Keyboard-Friendly Search:** Bound `onAction="#handleSearch"` directly on `txtSearch` so pressing **Enter** triggers the search immediately (and bound `onAction="#handleCalculateChange"` on `txtAmountPaid` for faster checkout).
5. **Exercise 5 — Cashier Interface Improvement:** Styled `sales.fxml` with the bakery's `pos.css` theme, crisp two-panel card layout, larger touch-friendly buttons, 2-decimal formatted price/subtotal columns, and a highlighted payment summary box—while keeping every required `fx:id` and `onAction` name intact.

---

## Reflection Questions

### 1. Why should the cart be treated separately from the products table?
The `products` table holds the bakery's permanent master inventory, whereas the shopping cart (`ObservableList<CartItem>`) is a temporary scratchpad for a single customer who is still deciding at the counter. Customers frequently change their minds—adding an extra ensaymada, removing a slice of cake, or canceling an order. Keeping the cart in memory until payment is finalized prevents messy half-finished writes and avoids locking or corrupting the live `products` table.

### 2. Why is stock validation performed before adding an item to the cart?
Validating stock up front stops a cashier from promising a customer pastries we do not have on the tray—especially during the morning pandesal rush. Checking both the requested quantity and any quantity already in the cart prevents overselling and avoids awkward apologies at payment time.

### 3. What could go wrong if the application permanently deducts stock in Laboratory 9 before a sale is successfully saved?
If stock were deducted before the sale was committed, a canceled order, insufficient payment, or sudden power outage would leave the database with missing inventory ("phantom shrinkage") and no matching sales record. Our inventory counts would drift away from what is actually on the bakery racks, causing inaccurate daily reports and falsely marking available items as sold out.

### 4. Why is the logged-in user ID important for Laboratory 10?
In Laboratory 10, every saved row in `transactions` has a `user_id` foreign key pointing to the `users` table (`fk_transactions_user`). Passing `loggedInUserId` from `DashboardController` to `SalesController` ensures the POS records exactly which cashier rang up each sale, enabling end-of-shift cash drawer reconciliation and staff accountability.

### 5. Which part of the Sales interface was most difficult to implement, and how did you test it?
Handling duplicate cart items alongside live stock validation—and making sure `EDIT QUANTITY` (Exercise 3) still checks stock accurately even when the product table is filtered by a search term—was the trickiest part. I solved it by combining the existing cart quantity with the new requested quantity before comparing against stock, and adding a database fallback in `getAvailableStock(int productId)`. I tested it by adding *Brazo de Mercedes Slice* (`P007`, stock 15) twice, attempting to add `100` (blocked with `"Insufficient stock. Available: 15"`), and verifying that the cart updated the single row's quantity and subtotal accurately.
