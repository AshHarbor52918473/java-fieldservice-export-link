import java.util.List;
import java.util.UUID;

public final class Main {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY first");
        InfraiClient infrai = new InfraiClient(key);
        String bucket = "fieldservice-exports-" + UUID.randomUUID();
        System.out.println("Export bucket: " + bucket);
        FieldServiceExportService service = new FieldServiceExportService(infrai, bucket);
        FieldServiceExportService.WorkOrder order = new FieldServiceExportService.WorkOrder(
                "WO-1042", "completed", List.of("photos/WO-1042/front.jpg", "photos/WO-1042/panel.jpg"), "Return with replacement filter");
        FieldServiceExportService.ExportResult result = service.export(order);
        System.out.println("CSV download URL: " + result.csvUrl);
        System.out.println("PDF result: " + result.pdfResult);
    }
}
