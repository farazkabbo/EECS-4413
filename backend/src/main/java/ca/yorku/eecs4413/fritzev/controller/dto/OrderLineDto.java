package ca.yorku.eecs4413.fritzev.controller.dto;

import ca.yorku.eecs4413.fritzev.domain.OrderItem;

import java.math.BigDecimal;

/** Customer-safe, immutable description of one purchased vehicle line. */
public record OrderLineDto(
        Long vehicleId,
        String title,
        Integer modelYear,
        String trim,
        int quantity,
        BigDecimal unitPrice,
        String optionsSummary) {

    public static OrderLineDto from(OrderItem item) {
        var vehicle = item.getVehicle();
        String title = item.getVehicleTitleSnapshot() != null
                ? item.getVehicleTitleSnapshot()
                : vehicle.getBrand() + " " + vehicle.getModel();
        Integer year = item.getModelYearSnapshot() != null
                ? item.getModelYearSnapshot()
                : vehicle.getModelYear();
        String trim = item.getTrimSnapshot() != null ? item.getTrimSnapshot() : vehicle.getTrimName();
        return new OrderLineDto(vehicle.getId(), title, year, trim, item.getQuantity(),
                item.getUnitPrice(), item.getOptionsSummary());
    }
}
