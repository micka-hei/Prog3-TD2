import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class Order {
    private Integer id;
    private String reference;
    private Instant creationDatetime;
    private List<DishOrder> dishOrders;
    private PaymentStatusEnum paymentStatus;
    private Sale sale;

    public Order() {
        PaymentStatusEnum PaymentStatusEnum = null;
        this.paymentStatus = PaymentStatusEnum.UNPAID;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Instant getCreationDatetime() {
        return creationDatetime;
    }

    public void setCreationDatetime(Instant creationDatetime) {
        this.creationDatetime = creationDatetime;
    }

    public List<DishOrder> getDishOrders() {
        return dishOrders;
    }

    public void setDishOrders(List<DishOrder> dishOrders) {
        this.dishOrders = dishOrders;
    }

    public PaymentStatusEnum getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatusEnum paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Sale getSale() {
        return sale;
    }

    public void setSale(Sale sale) {
        this.sale = sale;
    }

    public void checkIfModifiable() {
        if (this.paymentStatus == PaymentStatusEnum.PAID) {
            throw new IllegalStateException("La commande a déjà été payée et ne peut plus être modifiée.");
        }
    }

    public double getTotalAmountWithoutVAT() {
        if (dishOrders == null || dishOrders.isEmpty()) {
            return 0.0;
        }

        double total = 0.0;
        for (DishOrder dishOrder : dishOrders) {
            Dish dish = dishOrder.getDish();
            Integer quantity = dishOrder.getQuantity();

            if (dish != null && dish.getPrice() != null && quantity != null) {
                total += dish.getPrice() * quantity;
            }
        }
        return total;
    }

    public double getTotalAmountWithVAT() {
        double amountWithoutVAT = getTotalAmountWithoutVAT();
        return amountWithoutVAT * 1.20;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Order order)) return false;
        return Objects.equals(id, order.id) &&
                Objects.equals(reference, order.reference) &&
                Objects.equals(creationDatetime, order.creationDatetime) &&
                Objects.equals(dishOrders, order.dishOrders) &&
                paymentStatus == order.paymentStatus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, reference, creationDatetime, dishOrders, paymentStatus);
    }
}