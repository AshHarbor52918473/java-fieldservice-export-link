import java.util.List;

public final class FieldServiceExportServiceTest {
    public static void main(String[] args) {
        FieldServiceExportService service = new FieldServiceExportService(null, "test-bucket");
        FieldServiceExportService.WorkOrder completed = new FieldServiceExportService.WorkOrder("WO-1", "completed", List.of("front.jpg"), "Call customer");
        FieldServiceExportService.WorkOrder dispatched = new FieldServiceExportService.WorkOrder("WO-2", "dispatched", List.of("panel.jpg"), "Await arrival");
        String included = service.csvFor(completed);
        String excluded = service.csvFor(dispatched);
        if (!included.contains("WO-1,completed,front.jpg,Call customer")) throw new AssertionError("completed work order should export its photo");
        if (excluded.contains("panel.jpg")) throw new AssertionError("dispatched work order should not export a photo");
        System.out.println("business decision passed");
    }
}
