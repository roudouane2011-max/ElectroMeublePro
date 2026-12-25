package com.electrofurniture.desktop.model;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public class CartItem {

    private final ProductItem product;
    private final IntegerProperty quantity = new SimpleIntegerProperty(1);
    private final ObjectProperty<BigDecimal> unitPrice = new SimpleObjectProperty<>(BigDecimal.ZERO);
    private final ObjectProperty<BigDecimal> discount = new SimpleObjectProperty<>(BigDecimal.ZERO);
    private final StringProperty serialNumber = new SimpleStringProperty("");

    public CartItem(ProductItem product) {
        this.product = product;
        if (product != null) {
            this.unitPrice.set(product.getEffectivePrice());
        }
    }

    public CartItem(ProductItem product, int quantity, BigDecimal unitPrice) {
        this.product = product;
        this.quantity.set(quantity);
        this.unitPrice.set(unitPrice);
    }

    public ProductItem getProduct() { return product; }
    public UUID getProductId() { return product.getId(); }
    public String getSku() { return product.getSku(); }
    public String getProductName() { return product.getDisplayName(); }

    public int getQuantity() { return quantity.get(); }
    public void setQuantity(int q) { this.quantity.set(Math.max(1, q)); }
    public IntegerProperty quantityProperty() { return quantity; }

    public BigDecimal getUnitPrice() { return unitPrice.get(); }
    public void setUnitPrice(BigDecimal price) { this.unitPrice.set(price); }
    public ObjectProperty<BigDecimal> unitPriceProperty() { return unitPrice; }

    public BigDecimal getDiscount() { return discount.get(); }
    public void setDiscount(BigDecimal disc) { this.discount.set(disc != null ? disc : BigDecimal.ZERO); }
    public ObjectProperty<BigDecimal> discountProperty() { return discount; }

    public String getSerialNumber() { return serialNumber.get(); }
    public void setSerialNumber(String sn) { this.serialNumber.set(sn); }
    public StringProperty serialNumberProperty() { return serialNumber; }

    public BigDecimal getSubtotal() {
        BigDecimal qty = BigDecimal.valueOf(getQuantity());
        BigDecimal total = getUnitPrice().multiply(qty).subtract(getDiscount());
        return total.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : total.setScale(2, RoundingMode.HALF_UP);
    }
}
