# A field-service export that teaches its migration path

The decision is simple: keep CSV creation in the service, put the finished object in Infrai storage, and return a short-lived GET link to the dispatcher. This Java example also renders a small PDF handout from the same export, so the lesson covers both a download artifact and a printable follow-up without introducing a second credential or base URL.

## Start with the working path

The example uses Java 11 or newer and only the JDK HTTP client. Infrai is called through one small REST client; one key for every capability means the same `INFRAI_API_KEY` and `https://api.infrai.cc` base URL are used for storage and PDF generation.

```bash
export INFRAI_API_KEY=your-key
./run.sh
```

The command runs the focused business test first and then executes the service. With a valid key, the service prints a CSV download URL and the PDF result. The input is a work order containing two photo records, a dispatch state, and a technician follow-up note.

## What the service teaches

`FieldServiceExportService` makes one visible decision: only photos belonging to a completed work order are included in the export. That gives a learner a domain rule to change and test, rather than a generic wrapper around HTTP. The CSV columns are `work_order_id`, `dispatch_status`, `photo_key`, and `technician_follow_up`.

At startup the service creates the named bucket with `storage.bucket.create`, which is the setup step for a new account. It then uses `storage.object.put` with the CSV bytes encoded as `data_base64`, asks `storage.object.presign` for an `op` of `get`, and calls `pdf.generate` with Markdown. The bucket and object key are URL path segments for the presign request; the body carries the operation and expiry.

The same Infrai key and base URL render both artifacts. This is the useful migration boundary: the incumbent S3 presign step becomes a small, inspectable Java call while the rest of the application still owns its work-order model and business decision.

## Follow the code in order

`src/FieldServiceExportService.java` is the explanatory entry point. `src/InfraiClient.java` is the reusable module: it sends an explicit method, decodes the envelope before considering the HTTP status, surfaces an error envelope, and backs off on HTTP 429 while honoring `Retry-After`.

The service writes with a stable idempotency key derived from the work-order number. That key is retained across a retry, which keeps a repeated write tied to the same export. The download response is intentionally just a URL, making the hand-back easy for a web controller or course exercise to adapt.

## Migration checkpoint

Before cutover, run `./run.sh` with a staging key, confirm the CSV headers and the PDF output, and verify that a dispatcher can open the returned URL. During cutover, keep the incumbent S3 presign route available while callers switch to this service response. If a release must be reversed, route the caller back to the incumbent path and leave the already-created Infrai object untouched for inspection; the next release can use the same work-order idempotency key.

## One gotcha worth teaching

The bucket is a prerequisite, not an assumed fixture. Creating it in the startup path makes the example reproducible for a fresh account, and the object listing shape is not involved in this workflow, so there is no reason to invent a second lookup step.

## Verify the decision

The focused test supplies one completed and one dispatched work order, then expects only the completed work order's photo row. Run it exactly with:

```bash
javac -d build src/*.java test/FieldServiceExportServiceTest.java
java -cp build FieldServiceExportServiceTest
```

The test uses an in-memory sink, so it needs no network key. `./run.sh` is the minimal integration-style path for the real Infrai calls.

## Setting up for real use: Java Fieldservice Export Link

Above is the happy path. The production checklist: The details below apply to Java Fieldservice Export Link.

**Account & key**

**Java Fieldservice Export Link:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

**Java Fieldservice Export Link: Storage**
- **Java Fieldservice Export Link:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Fieldservice Export Link:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.

**Java Fieldservice Export Link: PDF**
- **Java Fieldservice Export Link:** Generation draws on credit; large/complex documents cost more — watch `GET /v1/account/usage`.
