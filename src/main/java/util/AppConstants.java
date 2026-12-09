package util;

/**
 * Hằng số dùng chung cho toàn dự án (Session keys, Roles, Defaults).
 */
public final class AppConstants {

    private AppConstants() {
    }

    // HttpSession keys (Locked Baseline - Muc 8.6)
    public static final String SESSION_CURRENT_USER = "currentUser";
    public static final String SESSION_CART = "cart";
    public static final String SESSION_REDIRECT_AFTER_LOGIN = "redirectAfterLogin";
    public static final String SESSION_FLASH_SUCCESS = "flashSuccess";
    public static final String SESSION_FLASH_ERROR = "flashError";

    // Roles
    public static final String ROLE_USER = "USER";
    public static final String ROLE_STAFF = "STAFF";
    public static final String ROLE_ADMIN = "ADMIN";

    // System setting keys
    public static final String SETTING_DEPOSIT_RATE = "deposit_rate";
    public static final String SETTING_SHIPPING_FEE = "shipping_fee";
    public static final String SETTING_FREE_SHIPPING_THRESHOLD = "free_shipping_threshold";
    public static final String SETTING_RESERVATION_DURATION = "reservation_duration_minutes";
    public static final String SETTING_BANK_NAME = "bank_name";
    public static final String SETTING_BANK_ACCOUNT_NO = "bank_account_no";
    public static final String SETTING_BANK_ACCOUNT_NAME = "bank_account_name";
    public static final String SETTING_BANK_QR_IMAGE = "bank_qr_image";

    // Default business values
    public static final int DEFAULT_DEPOSIT_RATE = 30;
    public static final long DEFAULT_SHIPPING_FEE = 25000L;
    public static final long DEFAULT_FREE_SHIPPING_THRESHOLD = 300000L;
    public static final int DEFAULT_RESERVATION_DURATION_MINUTES = 120;
}
