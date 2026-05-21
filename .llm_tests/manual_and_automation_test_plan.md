# Test Plan: Migrated Java Spring Boot Attendance Project

---

## 1. Unit Test Inventory

### 1.1 `ProjectApplication`

| Class/Method | What to Assert |
|---|---|
| `main()` | Application context loads without errors; `@EnableScheduling` bean is registered; `@SpringBootApplication` triggers component scan |

```java
@SpringBootTest
class ProjectApplicationTest {
    @Test
    void contextLoads() { }

    @Test
    void schedulingIsEnabled() {
        // Assert ScheduledTaskHolder bean exists in context
    }
}
```

---

### 1.2 `AttendanceController`

| Method | What to Assert |
|---|---|
| `buildSummary(int count, String source)` | Returns `"1 Employee (Manual)"` when count=1, source="Manual" |
| `buildSummary(int count, String source)` | Returns `"5 Employees (Manual)"` when count=5, source="Manual" |
| `buildSummary(int count, String source)` | Returns correct label for non-Manual source |
| `buildSummary(int count, String source)` | Case-insensitive match on "manual", "MANUAL", "Manual" |
| `sendAttendanceEmailHtml()` | Returns `200 OK` on valid input |
| `sendAttendanceEmailHtml()` | Returns `400` or `500` on null/invalid params |
| `sendAttendanceEmailHtml()` | Delegates to `EmailService` exactly once |

```java
class AttendanceControllerTest {

    @Test
    void buildSummary_singleEmployee_manual() {
        // Assert: "1 Employee (Manual)"
    }

    @Test
    void buildSummary_multipleEmployees_manual() {
        // Assert: "5 Employees (Manual)"
    }

    @Test
    void buildSummary_caseInsensitive_manual() {
        // Assert: "MANUAL" and "manual" produce same result
    }

    @Test
    void buildSummary_nonManualSource_noManualLabel() {
        // Assert: label does not contain "(Manual)"
    }
}
```

---

### 1.3 `AttendanceCronPM`

| Method | What to Assert |
|---|---|
| `sendDailyEmail()` | Calls `attendanceController.sendAttendanceEmailHtml(null, null, null, "Cron")` exactly once |
| `sendDailyEmail()` | Catches and logs exceptions without rethrowing |
| `sendDailyEmail()` | Does not propagate exception when `attendanceController` throws |
| Cron expression | `"0 0 21 * * *"` is valid and fires at 21:00 daily |

```java
@ExtendWith(MockitoExtension.class)
class AttendanceCronPMTest {

    @Mock AttendanceController attendanceController;
    @Mock WeeklyAttendanceReportService weeklyReportService;
    @InjectMocks AttendanceCronPM cronPM;

    @Test
    void sendDailyEmail_invokesController_withCronSource() throws Exception {
        cronPM.sendDailyEmail();
        verify(attendanceController, times(1))
            .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test
    void sendDailyEmail_doesNotThrow_whenControllerFails() throws Exception {
        doThrow(new RuntimeException("SOAP failure"))
            .when(attendanceController)
            .sendAttendanceEmailHtml(any(), any(), any(), eq("Cron"));
        assertDoesNotThrow(() -> cronPM.sendDailyEmail());
    }

    @Test
    void cronExpression_isValid() {
        // Use CronExpression.parse("0 0 21 * * *") — Spring 5.3+
        assertDoesNotThrow(() -> CronExpression.parse("0 0 21 * * *"));
    }
}
```

---

### 1.4 Supporting Services (Inferred)

| Class | Key Assertions |
|---|---|
| `AttendanceService` | Returns correct `AttendanceRecord` list for a given date range; handles empty result |
| `EmailService` | Constructs valid HTML email body; does not throw on null attendance list |
| `WeeklyAttendanceReportService` | Aggregates records correctly per week; boundary dates (Mon/Sun) handled |
| `AttendanceReportLogService` | Persists log entry; retrieves by date range |
| `SoapClient` | Returns non-null `SOAPMessage`; throws on connection failure |
| `SoapParser` | Parses valid SOAP XML into `AttendanceSoapData`; throws on malformed XML |

---

## 2. Automated Test Plan

### 2.1 Integration Tests

```
Framework: Spring Boot Test + Testcontainers (DB) + WireMock (SOAP)
```

| Test ID | Scenario | Endpoint / Component | Expected Result |
|---|---|---|---|
| INT-01 | Fetch attendance for today | `GET /api/attendance?date=TODAY` | `200 OK`, non-null JSON array |
| INT-02 | Fetch attendance for date range | `GET /api/attendance?from=X&to=Y` | `200 OK`, records within range only |
| INT-03 | Trigger email manually | `POST /api/attendance/send-email` | `200 OK`, email service invoked |
| INT-04 | SOAP client returns valid data | Mock SOAP endpoint via WireMock | `AttendanceSoapData` populated correctly |
| INT-05 | SOAP client receives malformed XML | WireMock returns bad XML | Exception caught; error logged; `500` returned |
| INT-06 | Database persistence of report log | Call service → query DB | Log entry exists with correct timestamp |
| INT-07 | Cron job fires in test context | Use `@Scheduled` with short interval |