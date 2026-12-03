package com.friopar.back.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    public static final String ID_PREFIX = "ORD-";

    @Id
    private String id;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "customer_email")
    private String customerEmail;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "customer_document")
    private String customerDocument;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(name = "payment_method")
    private String paymentMethod;

    private BigDecimal total;

    @Column(name = "tracking_code")
    private String trackingCode;

    @Column(name = "invoice_number")
    private String invoiceNumber;

    @Column(name = "mp_preference_id")
    private String mpPreferenceId;

    @Column(name = "mp_payment_id")
    private String mpPaymentId;

    @Column(name = "shipping_cep")
    private String shippingCep;

    @Column(name = "shipping_street")
    private String shippingStreet;

    @Column(name = "shipping_number")
    private String shippingNumber;

    @Column(name = "shipping_complement")
    private String shippingComplement;

    @Column(name = "shipping_neighborhood")
    private String shippingNeighborhood;

    @Column(name = "shipping_city")
    private String shippingCity;

    @Column(name = "shipping_state")
    private String shippingState;

    @Column(name = "shipping_ibge_code")
    private String shippingIbgeCode;

    @Column(name = "shipping_cost")
    private BigDecimal shippingCost;

    @Column(name = "shipping_carrier")
    private String shippingCarrier;

    @Column(name = "shipping_service_name")
    private String shippingServiceName;

    @Column(name = "shipping_delivery_days")
    private Integer shippingDeliveryDays;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    public Order(String customerName, String customerEmail, String customerPhone, String paymentMethod) {
        this.id = ID_PREFIX + UUID.randomUUID();
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
        this.paymentMethod = paymentMethod;
        this.status = OrderStatus.PENDING;
        this.total = BigDecimal.ZERO;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getCustomerDocument() {
        return customerDocument;
    }

    public void setCustomerDocument(String customerDocument) {
        this.customerDocument = customerDocument;
        this.updatedAt = Instant.now();
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
        this.updatedAt = Instant.now();
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public void setTrackingCode(String trackingCode) {
        this.trackingCode = trackingCode;
        this.updatedAt = Instant.now();
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
        this.updatedAt = Instant.now();
    }

    public String getMpPreferenceId() {
        return mpPreferenceId;
    }

    public void setMpPreferenceId(String mpPreferenceId) {
        this.mpPreferenceId = mpPreferenceId;
    }

    public String getMpPaymentId() {
        return mpPaymentId;
    }

    public void setMpPaymentId(String mpPaymentId) {
        this.mpPaymentId = mpPaymentId;
    }

    public void setShippingAddress(String cep, String street, String number, String complement,
                                     String neighborhood, String city, String state) {
        this.shippingCep = cep;
        this.shippingStreet = street;
        this.shippingNumber = number;
        this.shippingComplement = complement;
        this.shippingNeighborhood = neighborhood;
        this.shippingCity = city;
        this.shippingState = state;
    }

    public void setShippingIbgeCode(String ibgeCode) {
        this.shippingIbgeCode = ibgeCode;
    }

    public String getShippingIbgeCode() {
        return shippingIbgeCode;
    }

    public void setShippingOption(BigDecimal cost, String carrierName, String serviceName, Integer deliveryDays) {
        this.shippingCost = cost;
        this.shippingCarrier = carrierName;
        this.shippingServiceName = serviceName;
        this.shippingDeliveryDays = deliveryDays;
    }

    public String getShippingCep() {
        return shippingCep;
    }

    public String getShippingStreet() {
        return shippingStreet;
    }

    public String getShippingNumber() {
        return shippingNumber;
    }

    public String getShippingComplement() {
        return shippingComplement;
    }

    public String getShippingNeighborhood() {
        return shippingNeighborhood;
    }

    public String getShippingCity() {
        return shippingCity;
    }

    public String getShippingState() {
        return shippingState;
    }

    public BigDecimal getShippingCost() {
        return shippingCost;
    }

    public String getShippingCarrier() {
        return shippingCarrier;
    }

    public String getShippingServiceName() {
        return shippingServiceName;
    }

    public Integer getShippingDeliveryDays() {
        return shippingDeliveryDays;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }
}
