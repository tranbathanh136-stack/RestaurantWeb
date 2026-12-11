package model.bean;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;

public class Reservation {
    private int id;
    private String reservationCode;
    private int userId;
    private Integer tableId;
    private String tableCode;
    private Date reservationDate;
    private Time reservationTime;
    private int durationMinutes;
    private int guestCount;
    private String areaPreference;
    private String customerName;
    private String customerPhone;
    private String note;
    private boolean hasPreorder;
    private long preorderSubtotal;
    private long depositRequired;
    private long depositPaid;
    private String depositStatus;
    private String status;
    private Integer handledBy;
    private String handlerName;
    private String handlerUsername;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Reservation() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public void setReservationCode(String reservationCode) {
        this.reservationCode = reservationCode;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getTableId() {
        return tableId;
    }

    public void setTableId(Integer tableId) {
        this.tableId = tableId;
    }

    public String getTableCode() {
        return tableCode;
    }

    public void setTableCode(String tableCode) {
        this.tableCode = tableCode;
    }

    public Date getReservationDate() {
        return reservationDate;
    }

    public void setReservationDate(Date reservationDate) {
        this.reservationDate = reservationDate;
    }

    public Time getReservationTime() {
        return reservationTime;
    }

    public void setReservationTime(Time reservationTime) {
        this.reservationTime = reservationTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public int getGuestCount() {
        return guestCount;
    }

    public void setGuestCount(int guestCount) {
        this.guestCount = guestCount;
    }

    public String getAreaPreference() {
        return areaPreference;
    }

    public void setAreaPreference(String areaPreference) {
        this.areaPreference = areaPreference;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public boolean isHasPreorder() {
        return hasPreorder;
    }

    public void setHasPreorder(boolean hasPreorder) {
        this.hasPreorder = hasPreorder;
    }

    public long getPreorderSubtotal() {
        return preorderSubtotal;
    }

    public void setPreorderSubtotal(long preorderSubtotal) {
        this.preorderSubtotal = preorderSubtotal;
    }

    public long getDepositRequired() {
        return depositRequired;
    }

    public void setDepositRequired(long depositRequired) {
        this.depositRequired = depositRequired;
    }

    public long getDepositPaid() {
        return depositPaid;
    }

    public void setDepositPaid(long depositPaid) {
        this.depositPaid = depositPaid;
    }

    public String getDepositStatus() {
        return depositStatus;
    }

    public void setDepositStatus(String depositStatus) {
        this.depositStatus = depositStatus;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getHandledBy() {
        return handledBy;
    }

    public void setHandledBy(Integer handledBy) {
        this.handledBy = handledBy;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public void setHandlerName(String handlerName) {
        this.handlerName = handlerName;
    }

    public String getHandlerUsername() {
        return handlerUsername;
    }

    public void setHandlerUsername(String handlerUsername) {
        this.handlerUsername = handlerUsername;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
