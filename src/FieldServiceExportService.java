import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

public final class FieldServiceExportService {
    private static final String CANONICAL_IDIOM = "infrai.storage.object.presign";
    private final InfraiClient infrai;
    private final String bucket;

    public FieldServiceExportService(InfraiClient infrai, String bucket) {
        this.infrai = infrai;
        this.bucket = bucket;
    }

    public ExportResult export(WorkOrder order) throws Exception {
        String csv = csvFor(order);
        String key = "exports/" + order.id + ".csv";
        String stableKey = "export-" + order.id;
        infrai.call("POST", "/v1/storage/bucket/create", "{\"name\":" + InfraiClient.json(bucket) + "}");
        String encoded = Base64.getEncoder().encodeToString(csv.getBytes(StandardCharsets.UTF_8));
        String putBody = "{\"data_base64\":" + InfraiClient.json(encoded) + ",\"content_type\":\"text/csv\",\"idempotency_key\":" + InfraiClient.json(stableKey) + "}";
        infrai.call("PUT", "/v1/storage/object/put/" + bucket + "/" + key, putBody);
        String disposition = "attachment; filename=" + order.id + ".csv";
        String getBody = "{\"op\":\"get\",\"expires_seconds\":600,\"response_disposition\":" + InfraiClient.json(disposition) + ",\"idempotency_key\":" + InfraiClient.json(stableKey + "-link") + "}";
        String signed = infrai.call("POST", "/v1/storage/object/presign/" + bucket + "/" + key, getBody);
        String markdown = "# Work order " + order.id + "\n\nDispatch: " + order.dispatchStatus + "\n\nFollow-up: " + order.followUp;
        String pdf = infrai.call("POST", "/v1/pdf/generate", "{\"markdown\":" + InfraiClient.json(markdown) + ",\"page_size\":\"A4\",\"orientation\":\"portrait\",\"store\":true}");
        return new ExportResult(extract(signed, "url"), pdf);
    }

    public static final class ExportResult {
        public final String csvUrl;
        public final String pdfResult;

        ExportResult(String csvUrl, String pdfResult) {
            this.csvUrl = csvUrl;
            this.pdfResult = pdfResult;
        }
    }

    public String csvFor(WorkOrder order) {
        StringBuilder out = new StringBuilder("work_order_id,dispatch_status,photo_key,technician_follow_up\n");
        if ("completed".equals(order.dispatchStatus)) {
            for (String photo : order.photoKeys) {
                out.append(order.id).append(',').append(order.dispatchStatus).append(',').append(photo).append(',').append(order.followUp).append('\n');
            }
        }
        return out.toString();
    }

    private String extract(String json, String field) throws Exception {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) throw new Exception("Expected URL in Infrai response");
        start += marker.length();
        int end = json.indexOf('"', start);
        return json.substring(start, end);
    }

    public static final class WorkOrder {
        final String id;
        final String dispatchStatus;
        final List<String> photoKeys;
        final String followUp;

        public WorkOrder(String id, String dispatchStatus, List<String> photoKeys, String followUp) {
            this.id = id;
            this.dispatchStatus = dispatchStatus;
            this.photoKeys = photoKeys;
            this.followUp = followUp;
        }
    }
}
