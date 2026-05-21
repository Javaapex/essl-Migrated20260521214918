package com.example.project.cron;

import com.example.project.controller.AttendanceController;
import com.example.project.service.WeeklyAttendanceReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AttendanceCronPMTest {

    @Mock
    private WeeklyAttendanceReportService weeklyReportService;

    @Mock
    private AttendanceController attendanceController;

    @InjectMocks
    private AttendanceCronPM attendanceCronPM;

    @BeforeEach
    void setUp() {
        // InjectMocks handles injection
    }

    // ===================== sendDailyEmail tests =====================

    @Test
    void sendDailyEmail_shouldCallAttendanceControllerWithCronSource() throws Exception {
        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test
    void sendDailyEmail_shouldPassNullForFirstThreeArguments() throws Exception {
        // Arrange
        ArgumentCaptor<String> arg1 = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> arg2 = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> arg3 = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> arg4 = ArgumentCaptor.forClass(String.class);

        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController).sendAttendanceEmailHtml(
                arg1.capture(), arg2.capture(), arg3.capture(), arg4.capture());

        assertNull(arg1.getValue());
        assertNull(arg2.getValue());
        assertNull(arg3.getValue());
        assertEquals("Cron", arg4.getValue());
    }

    @Test
    void sendDailyEmail_shouldNotThrowWhenControllerThrowsException() throws Exception {
        // Arrange
        doThrow(new RuntimeException("Email service unavailable"))
                .when(attendanceController)
                .sendAttendanceEmailHtml(any(), any(), any(), any());

        // Act & Assert - should not propagate exception
        assertDoesNotThrow(() -> attendanceCronPM.sendDailyEmail());

        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test
    void sendDailyEmail_shouldNotThrowWhenControllerThrowsCheckedLikeException() throws Exception {
        // Arrange
        doThrow(new IllegalStateException("Controller state error"))
                .when(attendanceController)
                .sendAttendanceEmailHtml(any(), any(), any(), any());

        // Act & Assert
        assertDoesNotThrow(() -> attendanceCronPM.sendDailyEmail());
    }

    @Test
    void sendDailyEmail_shouldCallControllerExactlyOnce() throws Exception {
        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(any(), any(), any(), eq("Cron"));
        verifyNoMoreInteractions(attendanceController);
    }

    // ===================== sendWeeklyEmail tests =====================

    @Test
    void sendWeeklyEmail_shouldCallWeeklyReportServiceToGetWeekStart() {
        // Arrange
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
        when(weeklyReportService.getWeekStartMonday(any(LocalDate.class))).thenReturn(monday);

        // Act
        attendanceCronPM.sendWeeklyEmail();

        // Assert
        verify(weeklyReportService, times(1)).getWeekStartMonday(any(LocalDate.class));
    }

    @Test
    void sendWeeklyEmail_shouldCallControllerWithPreviousMondayAndCronSource() {
        // Arrange
        LocalDate fixedToday = LocalDate.of(2024, 1, 15); // A Monday
        LocalDate currentMonday = LocalDate.of(2024, 1, 15);
        LocalDate previousMonday = LocalDate.of(2024, 1, 8);

        when(weeklyReportService.getWeekStartMonday(any(LocalDate.class))).thenReturn(currentMonday);

        // Act
        attendanceCronPM.sendWeeklyEmail();

        // Assert
        ArgumentCaptor<String> dateCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> sourceCaptor = ArgumentCaptor.forClass(String.class);

        verify(attendanceController, times(1))
                .sendWeeklyAttendanceEmailHtml(dateCaptor.capture(), sourceCaptor.capture());

        assertEquals(previousMonday.toString(), dateCaptor.getValue());
        assertEquals("Cron", sourceCaptor.getValue());
    }

    @Test
    void sendWeeklyEmail_shouldComputePreviousMondayAsOneWeekBeforeCurrentMonday() {
        // Arrange
        LocalDate currentMonday = LocalDate.of(2024, 3, 11); // A Monday