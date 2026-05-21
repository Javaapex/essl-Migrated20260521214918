package com.example.project.service;

import com.example.project.model.AttendanceRecord;
import com.example.project.model.AttendanceSoapData;
import com.example.project.soap.SoapClient;
import com.example.project.soap.SoapParser;
import jakarta.xml.soap.SOAPMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WeeklyAttendanceReportServiceTest {

    @Mock
    private AttendanceService attendanceService;

    @Mock
    private SoapClient soapClient;

    @Mock
    private EmailService emailService;

    @Mock
    private SOAPMessage soapMessage;

    private WeeklyAttendanceReportService service;

    @BeforeEach
    void setUp() {
        service = new WeeklyAttendanceReportService(attendanceService, soapClient, emailService);
    }

    // -------------------------------------------------------------------------
    // buildWeeklyReportHtml – empty records
    // -------------------------------------------------------------------------

    @Test
    void buildWeeklyReportHtml_emptyRecords_returnsHtmlWithZeroEmployees() throws Exception {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(Collections.emptyList());
            when(attendanceService.processSoapData(Collections.emptyList())).thenReturn(Collections.emptyList());

            String html = service.buildWeeklyReportHtml(monday, sunday);

            assertNotNull(html);
            assertTrue(html.contains("Total Employees: 0"));
            assertTrue(html.contains("Dear Team"));
            assertTrue(html.contains("01/01/2024 - 07/01/2024"));
        }
    }

    @Test
    void buildWeeklyReportHtml_singleRecord_containsUserRow() throws Exception {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        AttendanceSoapData soapData = new AttendanceSoapData();
        AttendanceRecord record = new AttendanceRecord();
        record.setUserId("101");
        record.setUserName("Alice");
        record.setDate(monday);
        record.setDuration("8hr 30m");

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(List.of(soapData));
            when(attendanceService.processSoapData(anyList())).thenReturn(List.of(record));

            String html = service.buildWeeklyReportHtml(monday, sunday);

            assertNotNull(html);
            assertTrue(html.contains("Total Employees: 1"));
            assertTrue(html.contains("101"));
            assertTrue(html.contains("Alice"));
            assertTrue(html.contains("8hr 30m"));
        }
    }

    @Test
    void buildWeeklyReportHtml_subjectContainsCorrectDateRange() throws Exception {
        LocalDate monday = LocalDate.of(2024, 3, 4);
        LocalDate sunday = LocalDate.of(2024, 3, 10);

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(Collections.emptyList());
            when(attendanceService.processSoapData(anyList())).thenReturn(Collections.emptyList());

            String html = service.buildWeeklyReportHtml(monday, sunday);

            assertTrue(html.contains("04/03/2024 - 10/03/2024"));
            assertTrue(html.contains("Weekly Attendance Report"));
        }
    }

    // -------------------------------------------------------------------------
    // buildWeeklyReportHtml – color coding (red / yellow)
    // -------------------------------------------------------------------------

    @Test
    void buildWeeklyReportHtml_userWithLessThan25Hours_hasRedBackground() throws Exception {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        // 4 hrs per weekday = 20 hrs total → red
        List<AttendanceRecord> records = buildWeekdayRecords("200", "Bob", monday, "4hr 0m");

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.