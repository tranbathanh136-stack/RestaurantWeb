package model.bean;

import java.io.Serializable;

/**
 * Đối tượng lưu món trong giỏ hàng tạm (HttpSession).
 */
public class CartItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private int menuItemId;
    private String itemName;
    private long unitPrice;
    private String imageUrl;
    private int quantity;
    private String itemNote;

    public CartItem() {
    }

    public CartItem(int menuItemId, String itemName, long unitPrice, String imageUrl, int quantity, String itemNote) {
        this.menuItemId = menuItemId;
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.imageUrl = imageUrl;
        this.quantity = quantity;
        this.itemNote = itemNote == null ? "" : itemNote.trim();
    }

    public int getMenuItemId() {
        return menuItemId;
    }

    public void setMenuItemId(int menuItemId) {
        this.menuItemId = menuItemId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getItemNote() {
        return itemNote;
    }

    public void setItemNote(String itemNote) {
        this.itemNote = itemNote == null ? "" : itemNote.trim();
    }

    public long getLineTotal() {
        return this.unitPrice * this.quantity;
    }
}
